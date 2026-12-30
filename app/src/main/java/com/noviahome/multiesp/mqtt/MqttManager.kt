package com.noviahome.multiesp.mqtt

import com.hivemq.client.mqtt.MqttClient
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import com.noviahome.multiesp.data.local.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/** Satu client independen untuk setiap akun/broker. */
class MqttManager(private val dao: AppDao) {
    data class Incoming(val accountId: String, val topic: String, val payload: String)
    private data class Session(val client: Mqtt3AsyncClient, var reconnectJob: Job? = null) {
        val subscriptions = ConcurrentHashMap<String, Int>()
        val subscriptionMutex = Mutex()
        @Volatile var subscriptionsReady: Boolean = false
    }
    private val sessions = ConcurrentHashMap<String, Session>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _incoming = MutableSharedFlow<Incoming>(extraBufferCapacity = 512, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val incoming = _incoming.asSharedFlow()

    suspend fun connect(account: AccountEntity) = withContext(Dispatchers.IO) {
        disconnect(account.id)
        require(account.host.isNotBlank()) { "Host broker belum diisi" }
        require(account.port in 1..65535) { "Port broker tidak valid" }
        dao.updateAccountStatus(account.id, "CONNECTING")
        val client = MqttClient.builder().useMqttVersion3().identifier(account.clientId.ifBlank { "n2-${account.id}" })
            .serverHost(account.host.trim()).serverPort(account.port)
            .apply {
                if (account.useSSL) useSslWithDefaultConfig()
                if (account.useWebSocket) webSocketConfig().serverPath("/mqtt").applyWebSocketConfig()
            }
            .buildAsync()
        val session = Session(client)
        sessions[account.id] = session
        try {
            val builder = client.connectWith().cleanSession(account.cleanSession).keepAlive(account.keepAlive.coerceIn(10, 65535))
            val future = if (account.username.isNotBlank()) builder.simpleAuth().username(account.username)
                .password(account.password.toByteArray()).applySimpleAuth().send() else builder.send()
            future.get()
            dao.updateAccountStatus(account.id, "CONNECTED")
            subscribeAll(account.id, session)
            scheduleReconnect(account.id)
        } catch (e: Exception) {
            dao.updateAccountStatus(account.id, "ERROR")
            scheduleReconnect(account.id)
            throw e
        }
    }

    private suspend fun subscribeAll(accountId: String, session: Session) = session.subscriptionMutex.withLock {
        if (!session.client.state.isConnected || sessions[accountId] !== session) return@withLock
        val desired = dao.componentsForAccount(accountId)
            .filter { it.subscribeTopic.isNotBlank() }
            .groupBy { it.subscribeTopic.trim() }
            .mapValues { (_, components) -> components.maxOf { it.qos }.coerceIn(0, 2) }
        // Subscription changes are serialized to prevent duplicate SUBSCRIBE/UNSUBSCRIBE
        // when users save several components in quick succession.
        session.subscriptions.keys.toList().forEach { topic ->
            val oldQos = session.subscriptions[topic]
            val newQos = desired[topic]
            if (newQos == null || newQos != oldQos) {
                runCatching { session.client.unsubscribeWith().topicFilter(topic).send().get() }
                session.subscriptions.remove(topic)
            }
        }
        desired.forEach { (topic, requestedQos) ->
            if (session.subscriptions.containsKey(topic)) return@forEach
            val subscribeQos = when (requestedQos) { 1 -> MqttQos.AT_LEAST_ONCE; 2 -> MqttQos.EXACTLY_ONCE; else -> MqttQos.AT_MOST_ONCE }
            session.client.subscribeWith().topicFilter(topic).qos(subscribeQos).callback { msg ->
                val payload = msg.payload.orElse(ByteBuffer.allocate(0)).duplicate()
                val bytes = ByteArray(payload.remaining())
                payload.get(bytes)
                _incoming.tryEmit(Incoming(accountId, msg.topic.toString(), String(bytes, StandardCharsets.UTF_8)))
            }.send().get()
            session.subscriptions[topic] = requestedQos
        }
        session.subscriptionsReady = true
    }

    private fun scheduleReconnect(accountId: String) {
        val session = sessions[accountId] ?: return
        if (session.reconnectJob?.isActive == true) return
        session.reconnectJob = scope.launch {
            var delayMs = 2_000L
            while (isActive && sessions[accountId] === session) {
                delay(delayMs)
                val account = dao.account(accountId) ?: break
                try {
                    if (!session.client.state.isConnected) {
                        dao.updateAccountStatus(account.id, "CONNECTING")
                        val b = session.client.connectWith().cleanSession(account.cleanSession).keepAlive(account.keepAlive.coerceIn(10, 65535))
                        if (account.username.isNotBlank()) b.simpleAuth().username(account.username).password(account.password.toByteArray()).applySimpleAuth().send().get()
                        else b.send().get()
                        session.subscriptionMutex.withLock {
                            session.subscriptions.clear()
                            session.subscriptionsReady = false
                        }
                    }
                    // Retry only after a failed subscription or a new connection; avoid
                    // querying/re-subscribing every two seconds while healthy.
                    if (!session.subscriptionsReady) subscribeAll(accountId, session)
                    dao.updateAccountStatus(account.id, "CONNECTED")
                    delayMs = 2_000L
                } catch (_: Exception) {
                    dao.updateAccountStatus(account.id, if (session.client.state.isConnected) "SUBSCRIBE_ERROR" else "ERROR")
                    delayMs = min(delayMs * 2, 60_000L)
                }
            }
        }
    }

    suspend fun publish(accountId: String, component: ComponentEntity, payload: String) = withContext(Dispatchers.IO) {
        require(component.publishTopic.isNotBlank()) { "Publish topic belum diisi" }
        val client = sessions[accountId]?.client ?: error("Akun belum terhubung")
        require(client.state.isConnected) { "Koneksi MQTT terputus" }
        val qos = when (component.qos.coerceIn(0, 2)) { 1 -> MqttQos.AT_LEAST_ONCE; 2 -> MqttQos.EXACTLY_ONCE; else -> MqttQos.AT_MOST_ONCE }
        client.publishWith().topic(component.publishTopic).payload(payload.toByteArray()).qos(qos).retain(component.retained).send().get()
    }

    suspend fun disconnect(accountId: String) = withContext(Dispatchers.IO) {
        val session = sessions.remove(accountId) ?: return@withContext
        session.reconnectJob?.cancel()
        runCatching { session.client.disconnect().get() }
        dao.updateAccountStatus(accountId, "DISCONNECTED")
    }

    suspend fun refreshSubscriptions(accountId: String) {
        val session = sessions[accountId] ?: return
        if (session.client.state.isConnected) {
            session.subscriptionsReady = false
            subscribeAll(accountId, session)
        }
    }

    suspend fun disconnectAll() {
        sessions.keys.toList().forEach { accountId -> disconnect(accountId) }
    }

    fun connectedCount(): Int = sessions.values.count { it.client.state.isConnected }

    fun isConnected(accountId: String): Boolean = sessions[accountId]?.client?.state?.isConnected == true
}
