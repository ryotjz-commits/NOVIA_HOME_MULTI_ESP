package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.LocalEspCommandClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/** One serialized communication session per device; MQTT is the cloud path for MQTT_BROKER rows. */
class DeviceCommunicationManager {
    private data class Session(val device: EspDeviceEntity, val adapter: ProtocolAdapter)
    private val sessions = ConcurrentHashMap<Long, Session>()
    private val localFallback = LocalEspCommandClient()
    private val sessionLocks = ConcurrentHashMap<Long, Mutex>()
    private val commandLocks = ConcurrentHashMap<Long, Mutex>()
    private val readLocks = ConcurrentHashMap<Long, Mutex>()
    private fun sessionLock(id: Long) = sessionLocks.getOrPut(id) { Mutex() }
    private fun commandLock(id: Long) = commandLocks.getOrPut(id) { Mutex() }
    private fun readLock(id: Long) = readLocks.getOrPut(id) { Mutex() }

    suspend fun setRelay(device: EspDeviceEntity, relayIndex: Int, value: Boolean, localAddress: String = ""): Result<Unit> =
        commandLock(device.id).withLock {
            val cloud = runCatching { adapterFor(device).publish(relayIndex, value).getOrThrow() }
            // Do not trust a cached MQTT online/LWT flag to decide local fallback.
            // A router can disappear while Paho still reports a stale connection.
            // If the MQTT command/ACK failed, try the ESP32 AP directly.
            if (cloud.isSuccess || localAddress.isBlank()) cloud
            else localFallback.relay(localAddress, relayIndex, value).recoverCatching { localError ->
                throw IllegalStateException(
                    "MQTT gagal (${cloud.exceptionOrNull()?.message ?: "tidak ada ACK"}); AP lokal gagal (${localError.message ?: "tidak ada respons"})",
                    localError
                )
            }
        }

    suspend fun readRelay(device: EspDeviceEntity, relayIndex: Int, localAddress: String = ""): Result<String> =
        readLock(device.id).withLock {
            val cloud = runCatching { adapterFor(device).read(relayIndex).getOrThrow() }
            if (cloud.isSuccess || localAddress.isBlank()) cloud
            else localFallback.readRelayStates(localAddress).mapCatching { states ->
                val value = states.getOrNull(relayIndex) ?: error("Status relay lokal tidak tersedia")
                if (value) "1" else "0"
            }
        }

    suspend fun isHardwareConnected(device: EspDeviceEntity, localAddress: String = ""): Result<Boolean> = readLock(device.id).withLock {
        val cloud = runCatching {
            when (val adapter = adapterFor(device)) {
                is BlynkHttpAdapter -> adapter.isHardwareConnected().getOrThrow()
                is MqttBrokerAdapter -> adapter.isHardwareConnected().getOrThrow()
                else -> error("Adapter tidak mendukung pemeriksaan status")
            }
        }
        if (cloud.getOrDefault(false) || localAddress.isBlank()) cloud
        else localFallback.readRelayStates(localAddress).map { true }
    }

    suspend fun writeAutomationPin(device: EspDeviceEntity, pinNumber: Int, value: String, localAddress: String = ""): Result<Unit> =
        commandLock(device.id).withLock {
            runCatching {
                val cloud = runCatching {
                    when (val adapter = adapterFor(device)) {
                        is BlynkHttpAdapter -> adapter.writeAutomationPin(pinNumber, value).getOrThrow()
                        is MqttBrokerAdapter -> adapter.writeAutomationPin(pinNumber, value).getOrThrow()
                        else -> error("Adapter tidak mendukung timer/jadwal")
                    }
                }
                if (cloud.isSuccess || localAddress.isBlank() || device.protocol != com.noviahome.multiesp.MQTT_BROKER) cloud.getOrThrow()
                else {
                    val channel = when (pinNumber) { in 4..7 -> pinNumber - 4; in 8..11 -> pinNumber - 8; in 12..15 -> pinNumber - 12; in 16..19 -> pinNumber - 16; else -> -1 }
                    require(channel in 0..3) { "Virtual Pin otomatisasi tidak dikenal" }
                    // A timer command may have reached the ESP32 even when its MQTT ACK was lost.
                    // Verify the retained state before issuing a second timer over the AP path.
                    if (pinNumber in 4..7 && !value.equals("CANCEL", true)) {
                        val requested = value.split(',')
                        val requestedTarget = requested.firstOrNull()?.trim()?.equals("ON", true) == true
                        val cloudState = (adapterFor(device) as? MqttBrokerAdapter)
                            ?.readAutomationPin(20 + channel)
                            ?.getOrNull()
                        val fields = cloudState?.split(',')
                        val alreadyApplied = fields != null && fields.size >= 4 &&
                            fields[1] == "1" && (fields[3] == "1") == requestedTarget &&
                            (fields[2].toLongOrNull() ?: 0L) > 0L
                        if (alreadyApplied) return@runCatching
                    }
                    val local = when (pinNumber) {
                        in 4..7 -> if (value.equals("CANCEL", true)) localFallback.cancelTimer(localAddress, channel) else {
                            val p = value.split(','); require(p.size == 2); localFallback.timer(localAddress, channel, p[0].equals("ON", true), p[1].toLong())
                        }
                        in 8..11 -> localFallback.schedule(localAddress, device.deviceId, channel, onMinute = value.toInt())
                        in 12..15 -> localFallback.schedule(localAddress, device.deviceId, channel, offMinute = value.toInt())
                        else -> localFallback.schedule(localAddress, device.deviceId, channel, enabled = value == "1")
                    }
                    local.getOrThrow()
                }
            }
        }

    suspend fun writeSchedule(device: EspDeviceEntity, channel: Int, enabled: Boolean,
                              onMinute: Int, offMinute: Int, localAddress: String = ""): Result<Unit> =
        commandLock(device.id).withLock {
            val cloud = runCatching {
                require(channel in 0..3) { "Channel harus CH1–CH4" }
                require(onMinute in 0..1439 && offMinute in 0..1439 && onMinute != offMinute) { "Jam jadwal belum valid" }
                when (val adapter = adapterFor(device)) {
                    is MqttBrokerAdapter -> adapter.writeSchedule(channel + 1, enabled, onMinute, offMinute).getOrThrow()
                    is BlynkHttpAdapter -> {
                        adapter.writeAutomationPin(8 + channel, onMinute.toString()).getOrThrow()
                        adapter.writeAutomationPin(12 + channel, offMinute.toString()).getOrThrow()
                        adapter.writeAutomationPin(16 + channel, if (enabled) "1" else "0").getOrThrow()
                    }
                    else -> error("Adapter tidak mendukung jadwal")
                }
            }
            if (cloud.isSuccess || localAddress.isBlank() || device.protocol != com.noviahome.multiesp.MQTT_BROKER) cloud
            else localFallback.schedule(localAddress, device.deviceId, channel, enabled, onMinute, offMinute)
                .recoverCatching { localError ->
                    throw IllegalStateException(
                        "MQTT gagal (${cloud.exceptionOrNull()?.message ?: "tidak ada ACK"}); AP lokal gagal (${localError.message ?: "tidak ada respons"})",
                        localError
                    )
                }
        }

    suspend fun readAutomationPin(device: EspDeviceEntity, pinNumber: Int, localAddress: String = ""): Result<String> =
        readLock(device.id).withLock {
            val cloud = runCatching {
                when (val adapter = adapterFor(device)) {
                    is BlynkHttpAdapter -> adapter.readAutomationPin(pinNumber).getOrThrow()
                    is MqttBrokerAdapter -> adapter.readAutomationPin(pinNumber).getOrThrow()
                    else -> error("Adapter tidak mendukung pembacaan otomatisasi")
                }
            }
            if (cloud.isSuccess || localAddress.isBlank() || device.protocol != com.noviahome.multiesp.MQTT_BROKER) cloud
            else localFallback.readAutomation(localAddress, pinNumber - 20).recoverCatching { throw cloud.exceptionOrNull() ?: it }
        }

    private suspend fun adapterFor(device: EspDeviceEntity): ProtocolAdapter = sessionLock(device.id).withLock {
        val current = sessions[device.id]
        if (current != null && current.device == device) return@withLock current.adapter
        if (current != null) {
            sessions.remove(device.id, current)
            runCatching { current.adapter.disconnect() }
        }
        val adapter = ProtocolAdapterFactory.create(device)
        try {
            adapter.connect().getOrElse { cause ->
                val detail = cause.message?.takeIf { it.isNotBlank() } ?: cause.javaClass.simpleName
                val prefix = if (device.protocol == com.noviahome.multiesp.MQTT_BROKER) "Koneksi MQTT gagal" else "Koneksi perangkat gagal"
                throw IllegalStateException("$prefix: $detail", cause)
            }
            sessions[device.id] = Session(device, adapter)
            adapter
        } catch (e: Throwable) {
            runCatching { adapter.disconnect() }
            throw e
        }
    }

    suspend fun disconnect(deviceId: Long) = commandLock(deviceId).withLock {
        readLock(deviceId).withLock {
            sessionLock(deviceId).withLock { sessions.remove(deviceId)?.adapter?.disconnect() }
        }
    }
    suspend fun retainDevices(existingIds: Set<Long>) { sessions.keys.filterNot(existingIds::contains).forEach { disconnect(it) } }
    suspend fun disconnectAll() { sessions.keys.toList().forEach { disconnect(it) } }
}
