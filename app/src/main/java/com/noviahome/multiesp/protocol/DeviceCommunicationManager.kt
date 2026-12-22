package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.EspDeviceEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/** One serialized communication session per device; changed settings replace the old session. */
class DeviceCommunicationManager {
    private data class Session(val device: EspDeviceEntity, val adapter: ProtocolAdapter)
    private val sessions = ConcurrentHashMap<Long, Session>()
    // Keep session creation/disposal serialized, but separate read and command
    // lanes. A slow status poll must not hold up a user's relay command.
    private val sessionLocks = ConcurrentHashMap<Long, Mutex>()
    private val commandLocks = ConcurrentHashMap<Long, Mutex>()
    private val readLocks = ConcurrentHashMap<Long, Mutex>()
    private fun sessionLock(id: Long) = sessionLocks.getOrPut(id) { Mutex() }
    private fun commandLock(id: Long) = commandLocks.getOrPut(id) { Mutex() }
    private fun readLock(id: Long) = readLocks.getOrPut(id) { Mutex() }

    suspend fun setRelay(device: EspDeviceEntity, relayIndex: Int, value: Boolean): Result<Unit> =
        commandLock(device.id).withLock { runCatching { adapterFor(device).publish(relayIndex, value).getOrThrow() } }

    suspend fun readRelay(device: EspDeviceEntity, relayIndex: Int): Result<String> =
        readLock(device.id).withLock { runCatching { adapterFor(device).read(relayIndex).getOrThrow() } }

    /** Uses Blynk's hardware-presence endpoint; datastream reads are not proof of device presence. */
    suspend fun isHardwareConnected(device: EspDeviceEntity): Result<Boolean> =
        readLock(device.id).withLock {
            runCatching {
                val adapter = adapterFor(device) as? BlynkHttpAdapter
                    ?: error("Pemeriksaan status perangkat memerlukan Blynk HTTPS API")
                adapter.isHardwareConnected().getOrThrow()
            }
        }

    suspend fun writeAutomationPin(device: EspDeviceEntity, pinNumber: Int, value: String): Result<Unit> =
        commandLock(device.id).withLock {
            runCatching {
                val adapter = adapterFor(device) as? BlynkHttpAdapter
                    ?: error("Timer/Jadwal memerlukan koneksi Blynk HTTPS API")
                adapter.writeAutomationPin(pinNumber, value).getOrThrow()
            }
        }

    suspend fun readAutomationPin(device: EspDeviceEntity, pinNumber: Int): Result<String> =
        readLock(device.id).withLock {
            runCatching {
                val adapter = adapterFor(device) as? BlynkHttpAdapter
                    ?: error("Pembacaan Timer/Jadwal memerlukan koneksi Blynk HTTPS API")
                adapter.readAutomationPin(pinNumber).getOrThrow()
            }
        }

    private suspend fun adapterFor(device: EspDeviceEntity): ProtocolAdapter =
        sessionLock(device.id).withLock {
            val current = sessions[device.id]
            if (current != null && current.device == device) return@withLock current.adapter
            if (current != null) {
                sessions.remove(device.id, current)
                runCatching { current.adapter.disconnect() }
            }
            val adapter = ProtocolAdapterFactory.create(device)
            adapter.connect().getOrThrow()
            sessions[device.id] = Session(device, adapter)
            adapter
        }

    suspend fun disconnect(deviceId: Long) = commandLock(deviceId).withLock {
        readLock(deviceId).withLock {
            sessionLock(deviceId).withLock {
                sessions.remove(deviceId)?.adapter?.disconnect()
            }
        }
    }

    suspend fun retainDevices(existingIds: Set<Long>) {
        sessions.keys.filterNot(existingIds::contains).forEach { disconnect(it) }
    }

    suspend fun disconnectAll() {
        sessions.keys.toList().forEach { disconnect(it) }
    }
}
