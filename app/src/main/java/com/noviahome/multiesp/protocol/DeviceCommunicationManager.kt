package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.EspDeviceEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/** One serialized communication session per device; changed settings replace the old session. */
class DeviceCommunicationManager {
    private data class Session(val device: EspDeviceEntity, val adapter: ProtocolAdapter)
    private val sessions = ConcurrentHashMap<Long, Session>()
    private val deviceLocks = ConcurrentHashMap<Long, Mutex>()
    private fun lockFor(deviceId: Long) = deviceLocks.getOrPut(deviceId) { Mutex() }

    suspend fun setRelay(device: EspDeviceEntity, relayIndex: Int, value: Boolean): Result<Unit> =
        lockFor(device.id).withLock { runCatching { adapterFor(device).publish(relayIndex, value).getOrThrow() } }

    suspend fun readRelay(device: EspDeviceEntity, relayIndex: Int): Result<String> =
        lockFor(device.id).withLock { runCatching { adapterFor(device).read(relayIndex).getOrThrow() } }

    suspend fun writeAutomationPin(device: EspDeviceEntity, pinNumber: Int, value: String): Result<Unit> =
        lockFor(device.id).withLock {
            runCatching {
                val adapter = adapterFor(device) as? BlynkHttpAdapter
                    ?: error("Timer/Jadwal memerlukan Blynk HTTPS API atau Blynk MQTT Data Converter")
                adapter.writeAutomationPin(pinNumber, value).getOrThrow()
            }
        }

    suspend fun readAutomationPin(device: EspDeviceEntity, pinNumber: Int): Result<String> =
        lockFor(device.id).withLock {
            runCatching {
                val adapter = adapterFor(device) as? BlynkHttpAdapter
                    ?: error("Pembacaan Timer/Jadwal memerlukan Blynk HTTPS API atau Blynk MQTT Data Converter")
                adapter.readAutomationPin(pinNumber).getOrThrow()
            }
        }

    private suspend fun adapterFor(device: EspDeviceEntity): ProtocolAdapter {
        val current = sessions[device.id]
        if (current != null && current.device == device) return current.adapter
        if (current != null) {
            sessions.remove(device.id, current)
            runCatching { current.adapter.disconnect() }
        }
        val adapter = ProtocolAdapterFactory.create(device)
        adapter.connect().getOrThrow()
        sessions[device.id] = Session(device, adapter)
        return adapter
    }

    suspend fun disconnect(deviceId: Long) = lockFor(deviceId).withLock {
        sessions.remove(deviceId)?.adapter?.disconnect()
    }

    suspend fun retainDevices(existingIds: Set<Long>) {
        sessions.keys.filterNot(existingIds::contains).forEach { disconnect(it) }
    }

    suspend fun disconnectAll() {
        sessions.keys.toList().forEach { disconnect(it) }
    }
}
