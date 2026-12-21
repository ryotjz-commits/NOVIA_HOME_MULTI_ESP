package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.BLYNK
import com.noviahome.multiesp.BLYNK_MQTT
import com.noviahome.multiesp.BLYNK_MQTT_CONVERTER
import com.noviahome.multiesp.MQTT_BROKER
import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.SecureStorage

/**
 * All APK traffic is routed through the Blynk Cloud HTTPS Device API.
 * Legacy MQTT protocol identifiers remain accepted so existing Room rows
 * can still be opened and migrated without changing the database schema.
 */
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
