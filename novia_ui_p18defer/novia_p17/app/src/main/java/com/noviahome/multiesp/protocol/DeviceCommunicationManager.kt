package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.DeviceComponentEntity

import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.LocalEspCommandClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/** One serialized MQTT communication session per device. */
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
            (adapterFor(device) as MqttBrokerAdapter).isHardwareConnected().getOrThrow()
        }
        if (cloud.getOrDefault(false) || localAddress.isBlank()) cloud
        else localFallback.readRelayStates(localAddress).map { true }
    }

    suspend fun startTimer(
        device: EspDeviceEntity,
        channelIndex: Int,
        target: Boolean,
        minutes: Long,
        localAddress: String = ""
    ): Result<Unit> = commandLock(device.id).withLock {
        runCatching {
            require(channelIndex in 0..3) { "Channel harus CH1–CH4" }
            require(minutes in 1..10080) { "Durasi timer harus 1–10080 menit" }
            val channel = channelIndex + 1
            val cloud = (adapterFor(device) as MqttBrokerAdapter).startTimer(channel, target, minutes)
            if (cloud.isSuccess || localAddress.isBlank()) cloud.getOrThrow()
            else {
                // The command may have reached the ESP32 even if its ACK was lost.
                // Check retained state before falling back, to avoid starting it twice.
                val state = (adapterFor(device) as MqttBrokerAdapter)
                    .readAutomationState(channel).getOrNull()?.split(',')
                val alreadyApplied = state != null && state.size >= 4 &&
                    state[1] == "1" && (state[3] == "1") == target &&
                    (state[2].toLongOrNull() ?: 0L) > 0L
                if (!alreadyApplied) {
                    localFallback.timer(localAddress, channelIndex, target, minutes).getOrThrow()
                }
            }
        }
    }

    suspend fun cancelTimer(device: EspDeviceEntity, channelIndex: Int, localAddress: String = ""): Result<Unit> =
        commandLock(device.id).withLock {
            runCatching {
                require(channelIndex in 0..3) { "Channel harus CH1–CH4" }
                val cloud = (adapterFor(device) as MqttBrokerAdapter).cancelTimer(channelIndex + 1)
                if (cloud.isSuccess || localAddress.isBlank()) cloud.getOrThrow()
                else localFallback.cancelTimer(localAddress, channelIndex).getOrThrow()
            }
        }

    suspend fun writeSchedule(
        device: EspDeviceEntity,
        channelIndex: Int,
        enabled: Boolean,
        onMinute: Int,
        offMinute: Int,
        localAddress: String = ""
    ): Result<Unit> = commandLock(device.id).withLock {
        val cloud = runCatching {
            require(channelIndex in 0..3) { "Channel harus CH1–CH4" }
            require(onMinute in 0..1439 && offMinute in 0..1439 && onMinute != offMinute) { "Jam jadwal belum valid" }
            (adapterFor(device) as MqttBrokerAdapter)
                .writeSchedule(channelIndex + 1, enabled, onMinute, offMinute).getOrThrow()
        }
        if (cloud.isSuccess || localAddress.isBlank()) cloud
        else localFallback.schedule(localAddress, device.deviceId, channelIndex, enabled, onMinute, offMinute)
            .recoverCatching { localError ->
                throw IllegalStateException(
                    "MQTT gagal (${cloud.exceptionOrNull()?.message ?: "tidak ada ACK"}); AP lokal gagal (${localError.message ?: "tidak ada respons"})",
                    localError
                )
            }
    }

    suspend fun readAutomationState(device: EspDeviceEntity, channelIndex: Int, localAddress: String = ""): Result<String> =
        readLock(device.id).withLock {
            val cloud = runCatching {
                require(channelIndex in 0..3) { "Channel harus CH1–CH4" }
                (adapterFor(device) as MqttBrokerAdapter).readAutomationState(channelIndex + 1).getOrThrow()
            }
            if (cloud.isSuccess || localAddress.isBlank()) cloud
            else localFallback.readAutomation(localAddress, channelIndex).recoverCatching { throw cloud.exceptionOrNull() ?: it }
        }

    /** Optional universal path; legacy relay/timer/schedule methods above remain untouched. */
    suspend fun discoverComponents(device: EspDeviceEntity): Result<ComponentCapabilitySnapshot> =
        readLock(device.id).withLock {
            runCatching { (adapterFor(device) as MqttBrokerAdapter).discoverComponents().getOrThrow() }
        }

    suspend fun writeComponent(device: EspDeviceEntity, component: DeviceComponentEntity, value: Any): Result<Unit> =
        commandLock(device.id).withLock {
            runCatching { (adapterFor(device) as MqttBrokerAdapter).writeComponent(component, value).getOrThrow() }
        }

    fun componentValueUpdates(deviceId: Long): kotlinx.coroutines.flow.SharedFlow<ComponentValueUpdate>? =
        (sessions[deviceId]?.adapter as? MqttBrokerAdapter)?.componentValues

    fun componentTelemetryUpdates(deviceId: Long): kotlinx.coroutines.flow.SharedFlow<ComponentTelemetryUpdate>? =
        (sessions[deviceId]?.adapter as? MqttBrokerAdapter)?.componentTelemetry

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
                val prefix = "Koneksi MQTT gagal"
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
