package com.noviahome.multiesp.protocol

/** MQTT transport contract used by the NOVIA HOME Android client. */
interface ProtocolAdapter {
    suspend fun connect(): Result<Unit>
    suspend fun publish(relayIndex: Int, value: Boolean): Result<Unit>
    suspend fun read(relayIndex: Int): Result<String>
    suspend fun disconnect()
}

data class DeviceConnectionConfig(
    val deviceId: String,
    val mqttHost: String = "",
    val mqttPort: Int = 8883,
    val mqttUsername: String = "",
    val mqttPassword: String = "",
    val mqttClientId: String = "",
    val mqttTls: Boolean = true,
    val mqttTopicPrefix: String = ""
)
