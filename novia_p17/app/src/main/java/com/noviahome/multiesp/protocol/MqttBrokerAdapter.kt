package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.DeviceComponentEntity

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.ConcurrentHashMap

/** MQTT adapter for the N2 firmware topic contract (PubSubClient QoS 0 + correlated ACK). */
class MqttBrokerAdapter(private val config: DeviceConnectionConfig) : ProtocolAdapter, MqttCallbackExtended {
    private var client: MqttClient? = null
    private val relayState = ConcurrentHashMap<Int, Boolean>()
    private val automationState = ConcurrentHashMap<Int, JSONObject>()
    private val timerTargets = ConcurrentHashMap<Int, Boolean>()
    private val pendingAcks = ConcurrentHashMap<String, CompletableFuture<JSONObject>>()
    private val _componentValues = MutableSharedFlow<ComponentValueUpdate>(extraBufferCapacity = 128)
    private val _componentTelemetry = MutableSharedFlow<ComponentTelemetryUpdate>(extraBufferCapacity = 256)
    val componentValues: SharedFlow<ComponentValueUpdate> = _componentValues.asSharedFlow()
    val componentTelemetry: SharedFlow<ComponentTelemetryUpdate> = _componentTelemetry.asSharedFlow()
    @Volatile private var capabilitySnapshot: ComponentCapabilitySnapshot? = null
    @Volatile private var online = false
    private val base = config.mqttTopicPrefix.trim().trimEnd('/').ifBlank { "novia/${config.deviceId}" }
    private val commandTopic get() = "$base/cmd"

    override suspend fun connect(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            require(config.deviceId.matches(Regex("^[a-z0-9-]{1,24}$"))) {
                "MQTT Device ID harus sama dengan mqtt_device firmware (1–24 huruf kecil/angka/tanda hubung)"
            }
            val host = config.mqttHost.trim()
                .removePrefix("ssl://").removePrefix("mqtts://")
                .removePrefix("tcp://").removePrefix("mqtt://")
                .trim().trimEnd('/')
            require(host.isNotBlank() && !host.contains('/') && !host.contains(':')) {
                "Host broker harus hostname saja, tanpa ssl://, port, atau path"
            }
            require(config.mqttUsername.isNotBlank()) { "Username MQTT belum diisi" }
            require(config.mqttPassword.isNotBlank()) { "Password MQTT belum diisi atau gagal dibuka dari penyimpanan aman" }
            require(config.mqttPort in 1..65535) { "Port MQTT tidak valid" }
            require(!config.mqttTls || config.mqttPort == 8883 || config.mqttPort == 8884) {
                "EMQX Cloud TLS biasanya menggunakan port 8883; periksa port broker"
            }
            val scheme = if (config.mqttTls) "ssl" else "tcp"
            val uri = "$scheme://$host:${config.mqttPort}"
            val id = config.mqttClientId.trim().ifBlank {
                "novia-app-${config.deviceId}-${UUID.randomUUID().toString().take(8)}"
            }
            val mqtt = MqttClient(uri, id, MemoryPersistence())
            mqtt.setCallback(this@MqttBrokerAdapter)
            client = mqtt
            val options = MqttConnectOptions().apply {
                userName = config.mqttUsername.trim()
                password = config.mqttPassword.toCharArray()
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 30
                isAutomaticReconnect = true
                if (config.mqttTls) socketFactory = javax.net.ssl.SSLSocketFactory.getDefault()
            }
            mqtt.connect(options)
            mqtt.subscribe("$base/state/#", 0)
            Result.success(Unit)
        } catch (t: Throwable) {
            client?.let { runCatching { if (it.isConnected) it.disconnect(); it.close() } }
            client = null
            online = false
            Result.failure(IllegalStateException(explainConnectFailure(t), t))
        }
    }

    private fun explainConnectFailure(error: Throwable): String {
        val chain = generateSequence(error) { it.cause }.toList()
        val paho = chain.filterIsInstance<MqttException>().firstOrNull()
        val root = chain.lastOrNull()
        return when (paho?.reasonCode?.toShort()) {
            MqttException.REASON_CODE_FAILED_AUTHENTICATION -> "Autentikasi ditolak broker (username/password salah)"
            MqttException.REASON_CODE_NOT_AUTHORIZED -> "Broker menolak izin akun atau ACL topic MQTT"
            MqttException.REASON_CODE_BROKER_UNAVAILABLE -> "Broker tidak tersedia; periksa host, port, dan koneksi internet"
            MqttException.REASON_CODE_INVALID_CLIENT_ID -> "Client ID MQTT ditolak broker; kosongkan Client ID agar dibuat otomatis"
            else -> root?.message?.takeIf { it.isNotBlank() }
                ?: paho?.message?.takeIf { it.isNotBlank() }
                ?: error.message?.takeIf { it.isNotBlank() }
                ?: error.javaClass.simpleName
        }
    }

    override suspend fun publish(relayIndex: Int, value: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(relayIndex in 0..3) { "Channel MQTT N2 hanya CH1–CH4" }
            val payload = JSONObject().put("channel", relayIndex + 1).put("state", if (value) 1 else 0)
            command("relay", payload)
            relayState[relayIndex] = value
        }
    }

    override suspend fun read(relayIndex: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(relayIndex in 0..3) { "Channel MQTT N2 hanya CH1–CH4" }
            val value = relayState[relayIndex] ?: run {
                // Retained relay state is normally delivered immediately after subscription.
                delay(350)
                relayState[relayIndex] ?: error("Status CH${relayIndex + 1} belum diterima dari MQTT")
            }
            if (value) "1" else "0"
        }
    }

    suspend fun startTimer(channel: Int, target: Boolean, minutes: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(channel in 1..4) { "Channel MQTT N2 hanya CH1–CH4" }
            require(minutes in 1..10080) { "Durasi timer harus 1–10080 menit" }
            command("timer", JSONObject().put("channel", channel).put("action", "start")
                .put("target", target).put("durationMs", minutes * 60_000L))
            timerTargets[channel] = target
        }
    }

    suspend fun cancelTimer(channel: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(channel in 1..4) { "Channel MQTT N2 hanya CH1–CH4" }
            command("timer", JSONObject().put("channel", channel).put("action", "cancel"))
        }
    }

    suspend fun writeSchedule(channel: Int, enabled: Boolean, onMinute: Int, offMinute: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(channel in 1..4) { "Channel MQTT N2 hanya CH1–CH4" }
            require(onMinute in 0..1439 && offMinute in 0..1439 && onMinute != offMinute) { "Jam jadwal belum valid" }
            command("schedule", JSONObject().put("channel", channel).put("enabled", enabled)
                .put("onMinute", onMinute).put("offMinute", offMinute))
            val state = automationState.getOrPut(channel) { JSONObject() }
            state.put("scheduleEnabled", enabled).put("scheduleOn", onMinute).put("scheduleOff", offMinute)
            Unit
        }
    }

    private fun publishSchedule(channel: Int, state: JSONObject) {
        val on = state.optInt("scheduleOn", 420)
        val off = state.optInt("scheduleOff", 1320)
        val enabled = state.optBoolean("scheduleEnabled", false)
        require(on in 0..1439 && off in 0..1439 && on != off) { "Jam jadwal belum valid" }
        command("schedule", JSONObject().put("channel", channel).put("enabled", enabled)
            .put("onMinute", on).put("offMinute", off))
    }

    suspend fun readAutomationState(channel: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(channel in 1..4) { "Channel MQTT N2 hanya CH1–CH4" }
            val s = automationState[channel] ?: error("Status otomatisasi CH$channel belum diterima dari MQTT")
            val timer = s.optBoolean("timerActive")
            val remaining = s.optLong("remainingMs") / 1000L
            // Keep the compact six-field automation status, restoring target from retained firmware state.
            val target = if (s.has("timerTarget")) s.optBoolean("timerTarget") else (timerTargets[channel] == true)
            listOf(if (s.optBoolean("scheduleEnabled")) "1" else "0", if (timer) "1" else "0",
                remaining.toString(), if (target) "1" else "0", s.optInt("scheduleOn", 420).toString(),
                s.optInt("scheduleOff", 1320).toString()).joinToString(",")
        }
    }

    /** Request the optional universal capability document. Firmware must publish it on state/capabilities. */
    suspend fun discoverComponents(): Result<ComponentCapabilitySnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            command("component", JSONObject().put("action", "discover"))
            // The firmware publishes retained capabilities asynchronously after the request/ACK.
            val deadline = System.currentTimeMillis() + 5_000L
            while (capabilitySnapshot == null && System.currentTimeMillis() < deadline) delay(100)
            capabilitySnapshot ?: error("Perangkat belum mengirim state/capabilities; firmware universal discovery belum tersedia")
        }
    }

    /** Full-manual command: the app registry is authoritative; no capability discovery is required. */
    suspend fun writeComponent(component: DeviceComponentEntity, value: Any): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(component.componentKey.isNotBlank() && component.componentKey.length <= 96) { "ID komponen tidak valid" }
            require(component.enabled && component.writable) { "Komponen '${component.name}' tidak aktif atau tidak dapat dikontrol" }
            if (value is Number) {
                component.minValue?.let { require(value.toDouble() >= it) { "Nilai di bawah batas minimum" } }
                component.maxValue?.let { require(value.toDouble() <= it) { "Nilai melebihi batas maksimum" } }
            }
            val payload = JSONObject()
                .put("action", "set")
                .put("componentId", component.componentKey)
                .put("componentType", component.componentType)
                .put("channelIndex", component.channelIndex ?: JSONObject.NULL)
                .put("value", value)
            command("component", payload)
        }
    }

    fun latestCapabilities(): ComponentCapabilitySnapshot? = capabilitySnapshot

    /** True only when broker transport is up and retained firmware status says the ESP32 is online. */
    fun isDeviceOnlineNow(): Boolean = client?.isConnected == true && online

    suspend fun isHardwareConnected(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching { isDeviceOnlineNow() }
    }

    private fun command(action: String, body: JSONObject) {
        val mqtt = client ?: error("MQTT belum terhubung")
        if (!mqtt.isConnected) error("Koneksi MQTT terputus")
        val requestId = UUID.randomUUID().toString()
        body.put("requestId", requestId)
        val future = CompletableFuture<JSONObject>()
        pendingAcks[requestId] = future
        try {
            mqtt.publish("$commandTopic/$action", MqttMessage(body.toString().toByteArray()).apply { qos = 0; isRetained = false })
            val ack = future.get(6, TimeUnit.SECONDS)
            if (!ack.optBoolean("ok", false)) error(ack.optString("message", "Perintah MQTT ditolak"))
        } finally { pendingAcks.remove(requestId) }
    }

    override fun messageArrived(topic: String?, message: MqttMessage?) {
        if (topic == null || message == null) return
        runCatching {
            val json = JSONObject(String(message.payload, Charsets.UTF_8))
            when {
                topic == "$base/state/ack" -> json.optString("requestId").takeIf { it.isNotBlank() }?.let { pendingAcks[it]?.complete(json) }
                topic == "$base/state/relay" -> for (i in 0..3) {
                    val raw = json.opt("ch${i + 1}")
                    if (raw is Number) relayState[i] = raw.toInt() != 0
                    if (raw is Boolean) relayState[i] = raw
                }
                topic == "$base/state/automation" -> {
                    val channels = json.optJSONArray("channels") ?: return
                    for (i in 0 until channels.length()) {
                        val item = channels.optJSONObject(i) ?: continue
                        val channel = item.optInt("channel")
                        if (channel in 1..4) {
                            automationState[channel] = item
                            if (item.optBoolean("timerActive")) {
                                timerTargets[channel] = item.optBoolean("timerTarget", false)
                            } else {
                                timerTargets.remove(channel)
                            }
                        }
                    }
                }
                topic == "$base/state/status" -> online = json.optBoolean("online", false)
                topic == "$base/state/capabilities" -> {
                    capabilitySnapshot = UniversalMqttPayloads.parseCapabilities(json)
                }
                topic == "$base/state/components" -> {
                    UniversalMqttPayloads.parseComponentValues(json).forEach { _componentValues.tryEmit(it) }
                }
                topic == "$base/state/telemetry" -> {
                    UniversalMqttPayloads.parseTelemetry(json).forEach { _componentTelemetry.tryEmit(it) }
                }
            }
        }
    }

    override fun connectionLost(cause: Throwable?) { online = false }
    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
        if (reconnect) runCatching {
            client?.subscribe("$base/state/#", 0)
            capabilitySnapshot = null
            client?.publish("$commandTopic/component", MqttMessage(JSONObject().put("action", "discover").put("requestId", UUID.randomUUID().toString()).toString().toByteArray()).apply { qos = 0; isRetained = false })
        }
    }
    override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        runCatching { client?.disconnect() }; runCatching { client?.close() }
        client = null; online = false
    }
}
