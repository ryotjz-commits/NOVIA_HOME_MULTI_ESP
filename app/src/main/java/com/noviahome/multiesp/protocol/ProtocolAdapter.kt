package com.noviahome.multiesp.protocol

/** Minimal adapter contract: the APK communicates with Blynk using HTTPS only. */
interface ProtocolAdapter {
    suspend fun connect(): Result<Unit>
    suspend fun publish(relayIndex: Int, value: Boolean): Result<Unit>
    suspend fun read(relayIndex: Int): Result<String>
    suspend fun disconnect()
}

data class RelayMapping(
    val name: String,
    val blynkVirtualPin: String = ""
)

data class DeviceConnectionConfig(
    val deviceId: String,
    val protocol: String,
    val relayMappings: List<RelayMapping>,
    val blynkToken: String = "",
    val blynkServer: String = "https://blynk.cloud"
)
