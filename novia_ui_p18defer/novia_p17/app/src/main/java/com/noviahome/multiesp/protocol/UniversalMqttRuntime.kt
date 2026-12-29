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

    data class BrokerDiagnostics(
        val desiredTopics: Set<String> = emptySet(),
        val activeTopics: Set<String> = emptySet(),
        val receivedMessages: Long = 0,
        val decodedValues: Long = 0,
        val unmatchedMessages: Long = 0,
        val telemetryRejected: Long = 0,
        val subscribeErrors: Long = 0,
        val unsubscribeErrors: Long = 0,
        val publishSuccess: Long = 0,
        val publishErrors: Long = 0,
        val lastMessageAt: Long? = null,
        val lastError: String? = null
    )

    data class DiagnosticEvent(
        val accountId: Long,
        val timestamp: Long,
        val severity: String,
        val action: String,
        val topic: String? = null,
        val detail: String
    )

    /** Bounded, broker-scoped command lifecycle record. MQTT delivery is distinct from device ACK. */
    data class CommandTrace(
        val accountId: Long,
        val commandId: String,
        val topic: String,
        val ackTopic: String? = null,
        val state: String,
        val createdAt: Long,
        val updatedAt: Long,
        val detail: String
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
    private val diagnosticsLock = Any()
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
    private val _diagnostics = MutableStateFlow<Map<Long, BrokerDiagnostics>>(emptyMap())
    val diagnostics: StateFlow<Map<Long, BrokerDiagnostics>> = _diagnostics
    private val _diagnosticEvents = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val diagnosticEvents: StateFlow<List<DiagnosticEvent>> = _diagnosticEvents
    private val _commandTraces = MutableStateFlow<List<CommandTrace>>(emptyList())
    val commandTraces: StateFlow<List<CommandTrace>> = _commandTraces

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
            updateDiagnostics(account.id) { it.copy(desiredTopics = topics) }
            logDiagnostic(account.id, "INFO", "BINDINGS_UPDATED", detail = "${topics.size} desired topic(s)")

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
                    updateDiagnostics(account.id) { it.copy(activeTopics = emptySet(), lastError = cause?.message ?: "connection lost") }
                    logDiagnostic(account.id, "ERROR", "CONNECTION_LOST", detail = cause?.message ?: "connection lost")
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
                    // Prefer an explicit commandId. A static expected payload is accepted only
                    // when it identifies exactly one pending command on this broker/topic.
                    val payloadCommandId = runCatching {
                        org.json.JSONObject(item.payload).optString("commandId").takeIf { it.isNotBlank() }
                    }.getOrNull()
                    val pendingForTopic = pendingAcks.values.filter {
                        it.accountId == account.id && it.topic == topic
                    }
                    val correlatedAck = if (payloadCommandId != null) {
                        pendingForTopic.singleOrNull { it.commandId == payloadCommandId }
                    } else {
                        pendingForTopic.filter { it.expectedPayload != null && it.expectedPayload == item.payload }
                            .singleOrNull()
                    }
                    correlatedAck?.let { pending ->
                        if (pending.deferred.complete(item)) {
                            updateCommandTrace(pending.commandId, "ACKNOWLEDGED", "Application ACK diterima", item.topic)
                            synchronized(stateLock) {
                                _acknowledgements.value = _acknowledgements.value + (pending.commandId to "ACKNOWLEDGED")
                            }
                        }
                    }
                    synchronized(messageLock) {
                        _messages.value = (
                            _messages.value.filterNot {
                                it.accountId == account.id && it.topic == topic
                            } + item
                        ).takeLast(MAX_MESSAGES)
                        val panels = panelBindings[account.id].orEmpty()
                        updateDiagnostics(account.id) { it.copy(receivedMessages = it.receivedMessages + 1, lastMessageAt = item.receivedAt) }
                        val decoded = mutableListOf<DecodedMqttValue>()
                        panels.forEach { panel ->
                            runCatching { UniversalMqttMessageDecoder.decode(account.id, panel, topic, item.payload, item.receivedAt) }
                                .onSuccess { decoded.addAll(it) }
                                .onFailure { error ->
                                    logDiagnostic(account.id, "WARNING", "DECODE_REJECTED", topic, error.message ?: "Payload tidak dapat didekode")
                                }
                        }
                        if (decoded.isNotEmpty()) {
                            _decodedValues.value = (_decodedValues.value + decoded).takeLast(MAX_DECODED_VALUES)
                            updateDiagnostics(account.id) { it.copy(decodedValues = it.decodedValues + decoded.size) }
                            // Persistence is deliberately off the Paho callback thread.
                            ioScope.launch {
                                runCatching { onDecodedValues(panels, decoded) }
                                    .onFailure { logDiagnostic(account.id, "ERROR", "TELEMETRY_PERSIST_FAILED", topic, it.message ?: "Gagal menyimpan telemetry") }
                            }
                        } else {
                            updateDiagnostics(account.id) { it.copy(unmatchedMessages = it.unmatchedMessages + 1) }
                            logDiagnostic(account.id, "WARNING", "UNMATCHED_MESSAGE", topic, "Pesan diterima tetapi tidak cocok dengan binding decoder")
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
                updateDiagnostics(accountId) { it.copy(desiredTopics = topics) }
                logDiagnostic(accountId, "INFO", "BINDINGS_UPDATED", detail = "${topics.size} desired topic(s)")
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
                .onSuccess {
                    active.remove(topic)
                    logDiagnostic(accountId, "INFO", "UNSUBSCRIBED", topic, "Subscription dilepas")
                }
                .onFailure {
                    updateDiagnostics(accountId) { d -> d.copy(unsubscribeErrors = d.unsubscribeErrors + 1, lastError = it.message) }
                    logDiagnostic(accountId, "ERROR", "UNSUBSCRIBE_FAILED", topic, it.message ?: "Unsubscribe gagal")
                    setConnectionState(accountId, "UNSUBSCRIBE ERROR: ${it.message}")
                }
        }
        (desired - active).forEach { topic ->
            val qos = desiredSubscriptionQos[accountId]?.get(topic) ?: DEFAULT_QOS
            runCatching { client.subscribe(topic, qos) }
                .onSuccess {
                    active.add(topic)
                    logDiagnostic(accountId, "INFO", "SUBSCRIBED", topic, "Subscription aktif · QoS $qos")
                }
                .onFailure {
                    updateDiagnostics(accountId) { d -> d.copy(subscribeErrors = d.subscribeErrors + 1, lastError = it.message) }
                    logDiagnostic(accountId, "ERROR", "SUBSCRIBE_FAILED", topic, it.message ?: "Subscribe gagal")
                    setConnectionState(accountId, "SUBSCRIBE ERROR: ${it.message}")
                }
        }
        updateDiagnostics(accountId) { it.copy(activeTopics = active.toSet()) }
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
            updateDiagnostics(accountId) { it.copy(publishSuccess = it.publishSuccess + 1) }
            logDiagnostic(accountId, "INFO", "PUBLISH_SENT", normalizedTopic, "Publish berhasil dikirim · QoS $qos")
        }.onFailure {
            updateDiagnostics(accountId) { d -> d.copy(publishErrors = d.publishErrors + 1, lastError = it.message) }
            logDiagnostic(accountId, "ERROR", "PUBLISH_FAILED", topic, it.message ?: "Publish gagal")
        }
    }

    /** Records a command that does not require an application-level ACK. */
    fun recordCommandResult(
        accountId: Long,
        commandId: String,
        topic: String,
        state: String,
        detail: String,
        ackTopic: String? = null
    ) {
        val now = System.currentTimeMillis()
        synchronized(diagnosticsLock) {
            val existing = _commandTraces.value.firstOrNull { it.commandId == commandId && it.accountId == accountId }
            val trace = CommandTrace(accountId, commandId, topic, ackTopic, state,
                existing?.createdAt ?: now, now, detail)
            _commandTraces.value = (_commandTraces.value.filterNot {
                it.accountId == accountId && it.commandId == commandId
            } + trace).takeLast(MAX_COMMAND_TRACES)
        }
        logDiagnostic(accountId, if (state == "FAILED" || state == "TIMEOUT") "ERROR" else "INFO",
            "COMMAND_$state", topic, detail)
    }

    private fun updateCommandTrace(commandId: String, state: String, detail: String, topic: String? = null) {
        synchronized(diagnosticsLock) {
            val index = _commandTraces.value.indexOfLast { it.commandId == commandId }
            if (index < 0) return
            val current = _commandTraces.value[index]
            // An ACK can arrive on the Paho callback thread before publish() returns.
            // Never let a late PUBLISHED update downgrade a terminal command state.
            if (current.state in setOf("ACKNOWLEDGED", "TIMEOUT", "FAILED") &&
                state !in setOf("ACKNOWLEDGED", "TIMEOUT", "FAILED")) return
            _commandTraces.value = _commandTraces.value.toMutableList().also { list ->
                list[index] = current.copy(state = state, updatedAt = System.currentTimeMillis(),
                    topic = topic ?: current.topic, detail = detail)
            }
        }
        logDiagnostic(currentAccountForCommand(commandId), if (state == "FAILED" || state == "TIMEOUT") "ERROR" else "INFO",
            "COMMAND_$state", topic, detail)
    }

    private fun currentAccountForCommand(commandId: String): Long =
        _commandTraces.value.lastOrNull { it.commandId == commandId }?.accountId ?: -1L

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
            recordCommandResult(accountId, commandId, topic, "WAITING_ACK", "Menunggu acknowledgement perangkat", ackTopic)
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
                updateCommandTrace(commandId, "PUBLISHED", "Publish berhasil; menunggu ACK aplikasi", topic)
                withTimeout(timeoutMs) { pending.deferred.await() }
            } catch (timeout: TimeoutCancellationException) {
                updateCommandTrace(commandId, "TIMEOUT", "ACK tidak diterima dalam ${timeoutMs} ms", topic)
                synchronized(stateLock) { _acknowledgements.value = _acknowledgements.value + (commandId to "TIMEOUT") }
                throw IllegalStateException("Perangkat belum mengirim acknowledgement dalam ${timeoutMs} ms")
            } catch (error: Throwable) {
                updateCommandTrace(commandId, "FAILED", error.message ?: "Command gagal", topic)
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
        synchronized(diagnosticsLock) {
            _diagnostics.value = _diagnostics.value - accountId
            _diagnosticEvents.value = _diagnosticEvents.value.filterNot { it.accountId == accountId }
            _commandTraces.value = _commandTraces.value.filterNot { it.accountId == accountId }
        }
        accountLocks.remove(accountId)
    }

    private fun disconnectInternal(accountId: Long) {
        synchronized(accountLocks.computeIfAbsent(accountId) { Any() }) {
            clients.remove(accountId)?.let { client ->
                runCatching { if (client.isConnected) client.disconnect() }
                runCatching { client.close() }
            }
            activeSubscriptions.remove(accountId)
            updateDiagnostics(accountId) { it.copy(activeTopics = emptySet()) }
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

    /** Records component-pipeline validation or persistence rejections for the diagnostics view. */
    fun recordPipelineReport(accountId: Long, accepted: Int, rejected: List<String>) {
        if (accepted > 0) logDiagnostic(accountId, "INFO", "TELEMETRY_ACCEPTED", detail = "$accepted nilai telemetry tersimpan")
        if (rejected.isNotEmpty()) {
            updateDiagnostics(accountId) { it.copy(telemetryRejected = it.telemetryRejected + rejected.size) }
            rejected.take(10).forEach { reason ->
                logDiagnostic(accountId, "WARNING", "TELEMETRY_REJECTED", detail = reason)
            }
        }
    }

    private fun updateDiagnostics(accountId: Long, transform: (BrokerDiagnostics) -> BrokerDiagnostics) {
        synchronized(diagnosticsLock) {
            val current = _diagnostics.value[accountId] ?: BrokerDiagnostics()
            _diagnostics.value = _diagnostics.value + (accountId to transform(current))
        }
    }

    private fun logDiagnostic(
        accountId: Long,
        severity: String,
        action: String,
        topic: String? = null,
        detail: String
    ) {
        val event = DiagnosticEvent(accountId, System.currentTimeMillis(), severity, action, topic, detail)
        synchronized(diagnosticsLock) {
            _diagnosticEvents.value = (_diagnosticEvents.value + event).takeLast(MAX_DIAGNOSTIC_EVENTS)
        }
        if (severity == "ERROR" || severity == "WARNING") {
            updateDiagnostics(accountId) { it.copy(lastError = detail) }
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
        const val MAX_DIAGNOSTIC_EVENTS = 300
        const val MAX_COMMAND_TRACES = 200
    }
}
