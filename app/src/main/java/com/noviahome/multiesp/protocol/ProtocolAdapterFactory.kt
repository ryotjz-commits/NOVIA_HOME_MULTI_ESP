package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.BLYNK
import com.noviahome.multiesp.BLYNK_MQTT
import com.noviahome.multiesp.BLYNK_MQTT_CONVERTER
import com.noviahome.multiesp.MQTT_BROKER
import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.SecureStorage

/** Selects MQTT for the migrated N2 firmware and preserves Blynk HTTPS for legacy records. */
object ProtocolAdapterFactory {
    fun create(device: EspDeviceEntity): ProtocolAdapter {
        require(device.protocol in setOf(BLYNK, BLYNK_MQTT, BLYNK_MQTT_CONVERTER, MQTT_BROKER)) {
            "Protokol perangkat tidak dikenal. Pilih Blynk Cloud HTTPS API dan simpan ulang konfigurasi."
        }

        val names = device.relayNames.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val pins = device.blynkVirtualPins.split(',').map { it.trim() }
        val relayMappings = (0 until device.relayCount).map { index ->
            RelayMapping(
                name = names.getOrNull(index) ?: "Relay ${index + 1}",
                blynkVirtualPin = pins.getOrNull(index).orEmpty()
            )
        }
        val token = runCatching { SecureStorage.decrypt(device.blynkTokenEncrypted) }.getOrDefault("")

        // Older Converter records stored their Blynk regional hostname in mqttHost.
        // Reuse it only when it is recognizably a Blynk Cloud hostname; never send
        // an old standalone broker address to the HTTPS adapter.
        val legacyHost = device.mqttHost
            .removePrefix("https://")
            .removePrefix("http://")
            .trim()
            .trimEnd('/')
        val blynkHost = legacyHost.takeIf {
            it.equals("blynk.cloud", ignoreCase = true) ||
                it.endsWith(".blynk.cloud", ignoreCase = true)
        } ?: "blynk.cloud"

        if (device.protocol == MQTT_BROKER) {
            val password = runCatching { SecureStorage.decrypt(device.mqttPasswordEncrypted) }.getOrDefault("")
            val topicPrefix = "novia/${device.deviceId}"
            val mqttConfig = DeviceConnectionConfig(
                deviceId = device.deviceId,
                protocol = MQTT_BROKER,
                relayMappings = relayMappings,
                mqttHost = device.mqttHost,
                mqttPort = device.mqttPort,
                mqttUsername = device.mqttUsername,
                mqttPassword = password,
                mqttClientId = device.mqttClientId,
                mqttTls = device.mqttTls,
                mqttTopicPrefix = topicPrefix
            )
            return MqttBrokerAdapter(mqttConfig)
        }

        val config = DeviceConnectionConfig(
            deviceId = device.deviceId,
            protocol = BLYNK,
            relayMappings = relayMappings,
            blynkToken = token,
            blynkServer = "https://$blynkHost"
        )
        return BlynkHttpAdapter(config)
    }
}
