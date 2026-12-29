package com.noviahome.multiesp.config

import com.noviahome.multiesp.DeviceDatabase
import org.json.JSONArray
import org.json.JSONObject

/** Exports the exact schema accepted by UniversalConfigurationImporter. Secrets and runtime data are excluded. */
object UniversalConfigurationExporter {
    suspend fun exportBroker(database: DeviceDatabase, accountId: Long): String {
        val broker = requireNotNull(database.mqttBrokerAccountDao().getById(accountId)) { "Broker account tidak ditemukan" }
        val brokerKey = "broker_${broker.id}"
        val brokerArray = JSONArray().put(JSONObject().apply {
            put("key", brokerKey)
            put("name", broker.name)
            put("host", broker.host)
            put("port", broker.port)
            put("username", broker.username)
            put("clientId", broker.clientId)
            put("tls", broker.tls)
        })
        val deviceArray = JSONArray()
        database.deviceDao().getForBroker(accountId).forEach { device ->
            val components = JSONArray()
            database.deviceComponentDao().getForDevice(device.id).forEach { component ->
                val config = JSONObject(component.configJson)
                removeSecrets(config)
                components.put(JSONObject().apply {
                    put("key", component.componentKey)
                    put("type", component.componentType)
                    put("name", component.name)
                    put("unit", component.unit)
                    put("writable", component.writable)
                    put("enabled", component.enabled)
                    put("minValue", component.minValue ?: JSONObject.NULL)
                    put("maxValue", component.maxValue ?: JSONObject.NULL)
                    put("channelIndex", component.channelIndex ?: JSONObject.NULL)
                    put("sortOrder", component.sortOrder)
                    put("config", config)
                })
            }
            deviceArray.put(JSONObject().apply {
                put("key", "device_${device.id}")
                put("brokerKey", brokerKey)
                put("deviceId", device.deviceId)
                put("name", device.name)
                put("location", device.location)
                put("relayCount", device.relayCount)
                put("components", components)
            })
        }
        val document = JSONObject().apply {
            put("schema", "novia-home-universal")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("brokers", brokerArray)
            put("devices", deviceArray)
        }.toString(2)
        require(document.length <= 1_000_000) { "Konfigurasi hasil export melebihi batas import 1 MB" }
        return document
    }

    private fun removeSecrets(value: JSONObject) {
        val secretKeys = setOf("password", "passwordencrypted", "secret", "token", "accesstoken", "apikey")
        val keys = value.keys().asSequence().toList()
        keys.forEach { key ->
            if (key.lowercase() in secretKeys) {
                value.remove(key)
            } else {
                when (val child = value.opt(key)) {
                    is JSONObject -> removeSecrets(child)
                    is JSONArray -> removeSecrets(child)
                }
            }
        }
    }

    private fun removeSecrets(value: JSONArray) {
        for (index in 0 until value.length()) {
            when (val child = value.opt(index)) {
                is JSONObject -> removeSecrets(child)
                is JSONArray -> removeSecrets(child)
            }
        }
    }
}
