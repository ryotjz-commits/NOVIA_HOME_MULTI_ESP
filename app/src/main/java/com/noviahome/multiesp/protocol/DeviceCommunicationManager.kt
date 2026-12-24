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
    private val retryAfter = ConcurrentHashMap<Long, Long>()
    private val sessionLocks = ConcurrentHashMap<Long, Mutex>()
    private val commandLocks = ConcurrentHashMap<Long, Mutex>()
    private val readLocks = ConcurrentHashMap<Long, Mutex>()
    private fun sessionLock(id: Long) = sessionLocks.getOrPut(id) { Mutex() }
    private fun commandLock(id: Long) = commandLocks.getOrPut(id) { Mutex() }
    private fun readLock(id: Long) = readLocks.getOrPut(id) { Mutex() }

    suspend fun setRelay(device: EspDeviceEntity, relayIndex: Int, value: Boolean, localAddress: String = ""): Result<Unit> =
        commandLock(device.id).withLock {
            val cloud = runCatching { adapterFor(device).publish(relayIndex, value).getOrThrow() }
            val transportStillConnected = (sessions[device.id]?.adapter as? MqttBrokerAdapter)?.isDeviceOnlineNow() == true
            if (cloud.isSuccess || localAddress.isBlank() || transportStillConnected) cloud
            else localFallback.relay(localAddress, relayIndex, value).recoverCatching { throw cloud.exceptionOrNull() ?: it }
        }

    suspend fun readRelay(device: EspDeviceEntity, relayIndex: Int, localAddress: String = ""): Result<String> =
        readLock(device.id).withLock {
            val cloud = runCatching { adapterFor(device).read(relayIndex).getOrThrow() }
            val transportStillConnected = (sessions[device.id]?.adapter as? MqttBrokerAdapter)?.isDeviceOnlineNow() == true
            if (cloud.isSuccess || localAddress.isBlank() || transportStillConnected) cloud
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
                val transportStillConnected = (sessions[device.id]?.adapter as? MqttBrokerAdapter)?.isDeviceOnlineNow() == true
                if (cloud.isSuccess || localAddress.isBlank() || device.protocol != com.noviahome.multiesp.MQTT_BROKER || transportStillConnected) cloud.getOrThrow()
                else {
                    val channel = when (pinNumber) { in 4..7 -> pinNumber - 4; in 8..11 -> pinNumber - 8; in 12..15 -> pinNumber - 12; in 16..19 -> pinNumber - 16; else -> -1 }
                    require(channel in 0..3) { "Virtual Pin otomatisasi tidak dikenal" }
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

    suspend fun readAutomationPin(device: EspDeviceEntity, pinNumber: Int, localAddress: String = ""): Result<String> =
        readLock(device.id).withLock {
            val cloud = runCatching {
                when (val adapter = adapterFor(device)) {
                    is BlynkHttpAdapter -> adapter.readAutomationPin(pinNumber).getOrThrow()
                    is MqttBrokerAdapter -> adapter.readAutomationPin(pinNumber).getOrThrow()
                    else -> error("Adapter tidak mendukung pembacaan otomatisasi")
                }
            }
            val transportStillConnected = (sessions[device.id]?.adapter as? MqttBrokerAdapter)?.isDeviceOnlineNow() == true
            if (cloud.isSuccess || localAddress.isBlank() || transportStillConnected || device.protocol != com.noviahome.multiesp.MQTT_BROKER) cloud
            else localFallback.readAutomation(localAddress, pinNumber - 20).recoverCatching { throw cloud.exceptionOrNull() ?: it }
        }

    private suspend fun adapterFor(device: EspDeviceEntity): ProtocolAdapter = sessionLock(device.id).withLock {
        val current = sessions[device.id]
        if (current != null && current.device == device) return@withLock current.adapter
        if (current != null) {
            sessions.remove(device.id, current)
            runCatching { current.adapter.disconnect() }
        }
        val retryAt = retryAfter[device.id] ?: 0L
        if (System.currentTimeMillis() < retryAt) error("Broker belum tersedia; mencoba ulang otomatis sebentar lagi")
        val adapter = ProtocolAdapterFactory.create(device)
        try {
            adapter.connect().getOrThrow()
            retryAfter.remove(device.id)
            sessions[device.id] = Session(device, adapter)
            adapter
        } catch (e: Throwable) {
            retryAfter[device.id] = System.currentTimeMillis() + 15_000L
            runCatching { adapter.disconnect() }
            throw e
        }
    }

    suspend fun disconnect(deviceId: Long) = commandLock(deviceId).withLock {
        readLock(deviceId).withLock {
            sessionLock(deviceId).withLock { sessions.remove(deviceId)?.adapter?.disconnect(); retryAfter.remove(deviceId) }
        }
    }
    suspend fun retainDevices(existingIds: Set<Long>) { sessions.keys.filterNot(existingIds::contains).forEach { disconnect(it) } }
    suspend fun disconnectAll() { sessions.keys.toList().forEach { disconnect(it) } }
}
