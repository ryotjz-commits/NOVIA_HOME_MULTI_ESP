package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.SecureStorage

/** Creates the sole supported cloud transport: MQTT. */
object ProtocolAdapterFactory {
    fun create(device: EspDeviceEntity): ProtocolAdapter {
        val password = runCatching { SecureStorage.decrypt(device.mqttPasswordEncrypted) }.getOrDefault("")
        return MqttBrokerAdapter(
            DeviceConnectionConfig(
                deviceId = device.deviceId,
                mqttHost = device.mqttHost,
                mqttPort = device.mqttPort,
                mqttUsername = device.mqttUsername,
                mqttPassword = password,
                mqttClientId = device.mqttClientId,
                mqttTls = device.mqttTls,
                mqttTopicPrefix = "novia/${device.deviceId}"
            )
        )
    }
}
