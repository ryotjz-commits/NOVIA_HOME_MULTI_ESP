package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity
import com.noviahome.multiesp.SecureStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Generic MQTT transport. It deliberately does not impose N2 topic or payload conventions. */
class UniversalMqttRuntime(
    private val onDecodedValues: suspend (List<MqttDashboardPanelEntity>, List<DecodedMqttValue>) -> Unit = { _, _ -> }
) {
    data class MessageValue(
        val accountId: Long,
        val topic: String,
        val payload: String,
        val retained: Boolean,
        val receivedAt: Long
    )

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val clients = ConcurrentHashMap<Long, MqttClient>()
    private val desiredSubscriptions = ConcurrentHashMap<Long, Set<String>>()
    private val desiredSubscriptionQos = ConcurrentHashMap<Long, Map<String, Int>>()
    private val panelBindings = ConcurrentHashMap<Long, List<MqttDashboardPanelEntity>>()
    private val activeSubscriptions = ConcurrentHashMap<Long, MutableSet<String>>()
    // Serializes desired/active subscription reconciliation per broker without coupling brokers.
    private val accountLocks = ConcurrentHashMap<Long, Any>()
    private val stateLock = Any()
    private val messageLock = Any()
    private data class PendingAck(
        val accountId: Long,
        val topic: String,
        val commandId: String,
        val expectedPayload: String?,
        val deferred: CompletableDeferred<MessageValue>
    )
    private val pendingAcks = ConcurrentHashMap<String, PendingAck>()
    private val _acknowledgements = MutableStateFlow<Map<String, String>>(emptyMap())
    val acknowledgements: StateFlow<Map<String, String>> = _acknowledgements

    private val _connectionStates = MutableStateFlow<Map<Long, String>>(emptyMap())
    val connectionStates: StateFlow<Map<Long, String>> = _connectionStates
    private val _messages = MutableStateFlow<List<MessageValue>>(emptyList())
    val messages: StateFlow<List<MessageValue>> = _messages
    private val _decodedValues = MutableStateFlow<List<DecodedMqttValue>>(emptyList())
    val decodedValues: StateFlow<List<DecodedMqttValue>> = _decodedValues

    /** Connects one account without affecting any other broker session. */
    suspend fun connect(
        account: MqttBrokerAccountEntity,
        panels: List<MqttDashboardPanelEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(account.host.isNotBlank()) { "Host broker kosong" }
            require(account.port in 1..65535) { "Port broker tidak valid" }
            val topics = panels.map { it.subscribeTopic.trim() }
                .filter { it.isNotBlank() }.toSet()
            desiredSubscriptions[account.id] = topics
            desiredSubscriptionQos[account.id] = subscriptionQosFor(panels)
            panelBindings[account.id] = panels.toList()

            disconnectInternal(account.id)
            val host = account.host.trim()
                .removePrefix("ssl://").removePrefix("tcp://")
                .removePrefix("mqtts://").removePrefix("mqtt://").trimEnd('/')
            require(!host.contains('/') && !host.contains(':')) {
                "Isi host tanpa skema dan port"
            }

            val scheme = if (account.tls) "ssl" else "tcp"
            val clientId = account.clientId.trim().ifBlank {
                "novia-${account.id}-${UUID.randomUUID().toString().take(8)}"
            }
            val mqtt = MqttClient(
                "$scheme://$host:${account.port}", clientId, MemoryPersistence()
            )
            mqtt.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    setConnectionState(account.id, "CONNECTED")
                    // Paho calls this after initial connect and every automatic reconnect.
                    subscribeDesired(mqtt, account.id)
                }

                override fun connectionLost(cause: Throwable?) {
                    activeSubscriptions.remove(account.id)
                    setConnectionState(
                        account.id,
                        "DISCONNECTED: ${cause?.message ?: "connection lost"}"
                    )
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    if (topic.isNullOrBlank() || message == null) return
                    val item = MessageValue(
                        accountId = account.id,
                        topic = topic,
                        payload = String(message.payload, Charsets.UTF_8),
                        retained = message.isRetained,
                        receivedAt = System.currentTimeMillis()
                    )
                    pendingAcks.values.firstOrNull { pending ->
                        pending.accountId == account.id && pending.topic == topic &&
                            (pending.expectedPayload == null || pending.expectedPayload == item.payload ||
                                runCatching { org.json.JSONObject(item.payload).optString("commandId") == pending.commandId }.getOrDefault(false))
                    }?.let { pending ->
                        pending.deferred.complete(item)
                        synchronized(stateLock) {
                            _acknowledgements.value = _acknowledgements.value + (pending.commandId to "ACKNOWLEDGED")
                        }
                    }
                    synchronized(messageLock) {
                        _messages.value = (
                            _messages.value.filterNot {
                                it.accountId == account.id && it.topic == topic
                            } + item
                        ).takeLast(MAX_MESSAGES)
                        val panels = panelBindings[account.id].orEmpty()
                        val decoded = panels.flatMap { panel ->
                            UniversalMqttMessageDecoder.decode(account.id, panel, topic, item.payload, item.receivedAt)
                        }
                        if (decoded.isNotEmpty()) {
                            _decodedValues.value = (_decodedValues.value + decoded).takeLast(MAX_DECODED_VALUES)
                            // Persistence is deliberately off the Paho callback thread.
                            ioScope.launch { runCatching { onDecodedValues(panels, decoded) } }
                        }
                    }
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
            })

            val options = MqttConnectOptions().apply {
                userName = account.username.takeIf { it.isNotBlank() }
                password = SecureStorage.decrypt(account.passwordEncrypted)
                    .takeIf { it.isNotEmpty() }?.toCharArray()
                isCleanSession = true
                connectionTimeout = CONNECT_TIMEOUT_SECONDS
                keepAliveInterval = KEEP_ALIVE_SECONDS
                isAutomaticReconnect = true
                if (account.tls) {
                    socketFactory = javax.net.ssl.SSLSocketFactory.getDefault()
                }
            }

            // Register before connect so the callback can always resolve this session.
            clients[account.id] = mqtt
            try {
                mqtt.connect(options)
                setConnectionState(account.id, "CONNECTED")
                // Do not subscribe here: connectComplete owns initial and reconnect subscribe.
            } catch (error: Throwable) {
                clients.remove(account.id, mqtt)
                runCatching { mqtt.close() }
                throw error
            }
        }.onFailure {
            setConnectionState(account.id, "ERROR: ${it.message ?: "unknown"}")
        }
    }

    /** Replaces the desired topic set after a dashboard/panel configuration change. */
    suspend fun updateSubscriptions(
        accountId: Long,
        panels: List<MqttDashboardPanelEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val topics = panels.map { it.subscribeTopic.trim() }
                .filter { it.isNotBlank() }.toSet()
            synchronized(accountLocks.computeIfAbsent(accountId) { Any() }) {
                desiredSubscriptions[accountId] = topics
                desiredSubscriptionQos[accountId] = subscriptionQosFor(panels)
                panelBindings[accountId] = panels.toList()
                val client = clients[accountId] ?: return@synchronized
                require(client.isConnected) { "Broker belum terhubung" }
                synchronizeSubscriptionsLocked(client, accountId, topics)
            }
        }
    }

    private fun subscriptionQosFor(panels: List<MqttDashboardPanelEntity>): Map<String, Int> =
        panels.filter { it.subscribeTopic.isNotBlank() }
            .groupBy { it.subscribeTopic.trim() }
            .mapValues { (_, bindings) ->
                bindings.maxOf { panel ->
                    runCatching { org.json.JSONObject(panel.configJson).optInt("subscribeQos", DEFAULT_QOS) }
                        .getOrDefault(DEFAULT_QOS).coerceIn(0, 2)
                }
            }

    private fun subscribeDesired(client: MqttClient, accountId: Long) {
        if (!client.isConnected) return
        synchronized(accountLocks.computeIfAbsent(accountId) { Any() }) {
            synchronizeSubscriptionsLocked(client, accountId, desiredSubscriptions[accountId].orEmpty())
        }
    }

    /** Must be called while holding accountLocks[accountId]. */
    private fun synchronizeSubscriptionsLocked(
        client: MqttClient,
        accountId: Long,
        desired: Set<String>
    ) {
        if (!client.isConnected) return
        val active = activeSubscriptions.computeIfAbsent(accountId) {
            ConcurrentHashMap.newKeySet<String>()
        }
        (active - desired).forEach { topic ->
            runCatching { client.unsubscribe(topic) }
                .onSuccess { active.remove(topic) }
                .onFailure {
                    setConnectionState(accountId, "UNSUBSCRIBE ERROR: ${it.message}")
                }
        }
        (desired - active).forEach { topic ->
            runCatching { client.subscribe(topic, DEFAULT_QOS) }
                .onSuccess { active.add(topic) }
                .onFailure {
                    setConnectionState(accountId, "SUBSCRIBE ERROR: ${it.message}")
                }
        }
    }

    suspend fun publish(
        accountId: Long,
        topic: String,
        payload: String,
        qos: Int = DEFAULT_QOS,
        retained: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedTopic = topic.trim()
            require(normalizedTopic.isNotBlank()) { "Topic Publish belum diisi" }
            require(!normalizedTopic.contains('+') && !normalizedTopic.contains('#')) {
                "Topic publish tidak boleh menggunakan wildcard + atau #"
            }
            require(qos in 0..2) { "QoS harus 0, 1, atau 2" }
            val client = clients[accountId] ?: error("Broker belum terhubung")
            require(client.isConnected) { "Koneksi broker terputus" }
            val message = MqttMessage(payload.toByteArray(Charsets.UTF_8)).apply {
                this.qos = qos
                isRetained = retained
            }
            client.publish(normalizedTopic, message)
        }
    }

    /** Publishes a command and waits for an application-level acknowledgement on ackTopic.
     * MQTT delivery completion alone is not treated as device execution acknowledgement.
     */
    suspend fun publishAwaitingAck(
        accountId: Long,
        topic: String,
        payload: String,
        ackTopic: String,
        commandId: String,
        expectedAckPayload: String? = null,
        qos: Int = 1,
        retained: Boolean = false,
        timeoutMs: Long = 8_000L
    ): Result<MessageValue> = withContext(Dispatchers.IO) {
        runCatching {
            require(ackTopic.isNotBlank()) { "Topic acknowledgement belum diisi" }
            require(timeoutMs in 500L..120_000L) { "Timeout acknowledgement harus 500–120000 ms" }
            require(commandId.isNotBlank()) { "Command ID kosong" }
            val client = clients[accountId] ?: error("Broker belum terhubung")
            require(client.isConnected) { "Koneksi broker terputus" }
            val pending = PendingAck(accountId, ackTopic, commandId, expectedAckPayload, CompletableDeferred())
            check(pendingAcks.putIfAbsent(commandId, pending) == null) { "Command ID duplikat" }
            synchronized(stateLock) { _acknowledgements.value = _acknowledgements.value + (commandId to "WAITING_ACK") }
            var temporarySubscription = false
            try {
                val active = activeSubscriptions.computeIfAbsent(accountId) { ConcurrentHashMap.newKeySet<String>() }
                synchronized(active) {
                    if (ackTopic !in active) {
                        client.subscribe(ackTopic, 1)
                        active.add(ackTopic)
                        temporarySubscription = ackTopic !in desiredSubscriptions[accountId].orEmpty()
                    }
                }
                publish(accountId, topic, payload, qos, retained).getOrThrow()
                withTimeout(timeoutMs) { pending.deferred.await() }
            } catch (timeout: TimeoutCancellationException) {
                synchronized(stateLock) { _acknowledgements.value = _acknowledgements.value + (commandId to "TIMEOUT") }
                throw IllegalStateException("Perangkat belum mengirim acknowledgement dalam ${timeoutMs} ms")
            } catch (error: Throwable) {
                synchronized(stateLock) { _acknowledgements.value = _acknowledgements.value + (commandId to "FAILED: ${error.message}") }
                throw error
            } finally {
                pendingAcks.remove(commandId, pending)
                if (temporarySubscription && client.isConnected) {
                    runCatching { client.unsubscribe(ackTopic) }
                    activeSubscriptions[accountId]?.remove(ackTopic)
                }
            }
        }
    }

    suspend fun disconnect(accountId: Long) = withContext(Dispatchers.IO) {
        disconnectInternal(accountId)
    }

    /** Removes stale sessions after broker accounts are deleted from the account registry. */
    suspend fun removeAccountsExcept(accountIds: Set<Long>) = withContext(Dispatchers.IO) {
        (clients.keys + desiredSubscriptions.keys + desiredSubscriptionQos.keys + panelBindings.keys)
            .toSet().filterNot { it in accountIds }.forEach { removeAccount(it) }
    }

    /** Permanently clears a broker session and its in-memory bindings when the account is deleted. */
    suspend fun removeAccount(accountId: Long) = withContext(Dispatchers.IO) {
        disconnectInternal(accountId)
        desiredSubscriptions.remove(accountId)
        desiredSubscriptionQos.remove(accountId)
        panelBindings.remove(accountId)
        synchronized(messageLock) {
            _messages.value = _messages.value.filterNot { it.accountId == accountId }
            _decodedValues.value = _decodedValues.value.filterNot { it.accountId == accountId }
        }
        synchronized(stateLock) { _connectionStates.value = _connectionStates.value - accountId }
        accountLocks.remove(accountId)
    }

    private fun disconnectInternal(accountId: Long) {
        synchronized(accountLocks.computeIfAbsent(accountId) { Any() }) {
            clients.remove(accountId)?.let { client ->
                runCatching { if (client.isConnected) client.disconnect() }
                runCatching { client.close() }
            }
            activeSubscriptions.remove(accountId)
            pendingAcks.values.filter { it.accountId == accountId }.forEach {
                it.deferred.completeExceptionally(IllegalStateException("Broker disconnected"))
                pendingAcks.remove(it.commandId, it)
            }
            setConnectionState(accountId, "DISCONNECTED")
        }
    }

    suspend fun disconnectAll() = withContext(Dispatchers.IO) {
        clients.keys.toList().forEach(::disconnectInternal)
    }

    /** Called by the owning application lifecycle when the runtime is permanently disposed. */
    suspend fun shutdown() = withContext(Dispatchers.IO) { close() }

    /** Synchronous disposal hook for the owner; safe to call more than once. */
    fun close() {
        // Never perform broker I/O on the Android main thread during composition disposal.
        ioScope.launch {
            clients.keys.toList().forEach(::disconnectInternal)
            pendingAcks.values.forEach { it.deferred.completeExceptionally(IllegalStateException("Runtime disposed")) }
            pendingAcks.clear()
            ioScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
    }

    private fun setConnectionState(accountId: Long, state: String) {
        synchronized(stateLock) {
            _connectionStates.value = _connectionStates.value + (accountId to state)
        }
    }

    private companion object {
        const val DEFAULT_QOS = 0
        const val CONNECT_TIMEOUT_SECONDS = 12
        const val KEEP_ALIVE_SECONDS = 30
        const val MAX_MESSAGES = 500
        const val MAX_DECODED_VALUES = 1000
    }
}
