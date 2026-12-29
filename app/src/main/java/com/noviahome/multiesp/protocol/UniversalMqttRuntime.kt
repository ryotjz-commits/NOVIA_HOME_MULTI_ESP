package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity
import com.noviahome.multiesp.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Generic MQTT transport. It deliberately does not impose N2 topic or payload conventions. */
class UniversalMqttRuntime {
    data class MessageValue(val accountId: Long, val topic: String, val payload: String, val retained: Boolean, val receivedAt: Long)
    private val clients = ConcurrentHashMap<Long, MqttClient>()
    private val _connectionStates = MutableStateFlow<Map<Long, String>>(emptyMap())
    val connectionStates: StateFlow<Map<Long, String>> = _connectionStates
    private val _messages = MutableStateFlow<List<MessageValue>>(emptyList())
    val messages: StateFlow<List<MessageValue>> = _messages

    suspend fun connect(account: MqttBrokerAccountEntity, panels: List<MqttDashboardPanelEntity>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(account.host.isNotBlank()) { "Host broker kosong" }
            require(account.port in 1..65535) { "Port broker tidak valid" }
            disconnectInternal(account.id)
            val host = account.host.trim().removePrefix("ssl://").removePrefix("tcp://").removePrefix("mqtts://").removePrefix("mqtt://").trimEnd('/')
            require(!host.contains('/') && !host.contains(':')) { "Isi host tanpa skema dan port" }
            val scheme = if (account.tls) "ssl" else "tcp"
            val clientId = account.clientId.trim().ifBlank { "novia-${account.id}-${UUID.randomUUID().toString().take(8)}" }
            val mqtt = MqttClient("$scheme://$host:${account.port}", clientId, MemoryPersistence())
            mqtt.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    _connectionStates.value = _connectionStates.value + (account.id to "CONNECTED")
                    subscribeConfigured(mqtt, account.id, panels)
                }
                override fun connectionLost(cause: Throwable?) {
                    _connectionStates.value = _connectionStates.value + (account.id to "DISCONNECTED: ${cause?.message ?: "connection lost"}")
                }
                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    if (topic != null && message != null) {
                        val item = MessageValue(account.id, topic, String(message.payload, Charsets.UTF_8), message.isRetained, System.currentTimeMillis())
                        _messages.value = (_messages.value.filterNot { it.accountId == account.id && it.topic == topic } + item).takeLast(500)
                    }
                }
                override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
            })
            val options = MqttConnectOptions().apply {
                userName = account.username.takeIf { it.isNotBlank() }
                password = SecureStorage.decrypt(account.passwordEncrypted).takeIf { it.isNotEmpty() }?.toCharArray()
                isCleanSession = true
                connectionTimeout = 12
                keepAliveInterval = 30
                isAutomaticReconnect = true
                if (account.tls) socketFactory = javax.net.ssl.SSLSocketFactory.getDefault()
            }
            mqtt.connect(options)
            clients[account.id] = mqtt
            subscribeConfigured(mqtt, account.id, panels)
            _connectionStates.value = _connectionStates.value + (account.id to "CONNECTED")
        }.onFailure { _connectionStates.value = _connectionStates.value + (account.id to "ERROR: ${it.message ?: "unknown"}") }
    }

    private fun subscribeConfigured(client: MqttClient, accountId: Long, panels: List<MqttDashboardPanelEntity>) {
        if (!client.isConnected) return
        panels.map { it.subscribeTopic.trim() }.filter { it.isNotBlank() }.distinct().forEach { topic ->
            runCatching { client.subscribe(topic, 0) }.onFailure {
                _connectionStates.value = _connectionStates.value + (accountId to "SUBSCRIBE ERROR: ${it.message}")
            }
        }
    }

    suspend fun publish(accountId: Long, topic: String, payload: String, qos: Int = 0, retained: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(topic.isNotBlank()) { "Topic Publish belum diisi" }
            require(qos in 0..2) { "QoS harus 0, 1, atau 2" }
            val client = clients[accountId] ?: error("Broker belum terhubung")
            require(client.isConnected) { "Koneksi broker terputus" }
            client.publish(topic.trim(), MqttMessage(payload.toByteArray(Charsets.UTF_8)).apply { this.qos = qos; isRetained = retained })
        }
    }

    suspend fun disconnect(accountId: Long) = withContext(Dispatchers.IO) { disconnectInternal(accountId) }
    private fun disconnectInternal(accountId: Long) {
        clients.remove(accountId)?.let { client -> runCatching { if (client.isConnected) client.disconnect(); client.close() } }
        _connectionStates.value = _connectionStates.value + (accountId to "DISCONNECTED")
    }
    suspend fun disconnectAll() = withContext(Dispatchers.IO) { clients.keys.toList().forEach(::disconnectInternal) }
}
