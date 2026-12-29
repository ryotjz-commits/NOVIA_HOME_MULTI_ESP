package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.component.ComponentDefinition
import com.noviahome.multiesp.component.ComponentType
import org.json.JSONObject

/** Versioned payloads for the optional universal MQTT contract. Legacy relay topics remain unchanged. */
data class ComponentCapabilitySnapshot(
    val schemaVersion: Int,
    val components: List<ComponentDefinition>,
    val receivedAt: Long = System.currentTimeMillis()
)

data class ComponentValueUpdate(
    val componentKey: String,
    val value: Any?,
    val unit: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val quality: String = "GOOD"
)

data class ComponentTelemetryUpdate(
    val componentKey: String,
    val value: Double,
    val unit: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val quality: String = "GOOD"
)

internal object UniversalMqttPayloads {
    fun parseCapabilities(root: JSONObject): ComponentCapabilitySnapshot {
        val version = root.optInt("schemaVersion", root.optInt("version", 1))
        require(version in 1..2) { "Versi schema capability MQTT tidak didukung: $version" }
        val array = root.optJSONArray("components") ?: error("Payload capability tidak memiliki components")
        val items = buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val key = item.optString("id", item.optString("componentKey")).trim()
                val type = ComponentType.fromWire(item.optString("type", "CUSTOM"))
                val name = item.optString("name", key).ifBlank { key }
                val definition = ComponentDefinition(
                    componentKey = key, type = type, name = name,
                    unit = item.optString("unit", type.defaultUnit),
                    writable = item.optBoolean("writable", type.writableByDefault),
                    enabled = item.optBoolean("enabled", true),
                    minValue = item.numberOrNull("min"), maxValue = item.numberOrNull("max"),
                    channelIndex = if (item.has("channelIndex") && !item.isNull("channelIndex")) item.optInt("channelIndex") else null,
                    configJson = item.optJSONObject("config")?.toString() ?: "{}",
                    sortOrder = item.optInt("sortOrder", i)
                )
                require(definition.validate() == null) { "Capability komponen '$key' tidak valid: ${definition.validate()}" }
                add(definition)
            }
        }
        require(items.map { it.componentKey }.distinct().size == items.size) { "Capability mengandung ID komponen duplikat" }
        return ComponentCapabilitySnapshot(version, items)
    }

    fun parseComponentValues(root: JSONObject): List<ComponentValueUpdate> {
        val array = root.optJSONArray("components") ?: root.optJSONArray("values") ?: error("Payload state tidak memiliki components/values")
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val key = item.optString("id", item.optString("componentKey")).trim()
                if (key.isBlank()) continue
                val value = item.opt("value").takeUnless { it == JSONObject.NULL }
                add(ComponentValueUpdate(key, value, item.optString("unit"), item.optLong("timestamp", System.currentTimeMillis()), item.optString("quality", "GOOD")))
            }
        }
    }

    fun parseTelemetry(root: JSONObject): List<ComponentTelemetryUpdate> {
        val array = root.optJSONArray("items") ?: root.optJSONArray("telemetry") ?: error("Payload telemetry tidak memiliki items")
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val key = item.optString("id", item.optString("componentKey")).trim()
                if (key.isBlank() || !item.has("value") || item.isNull("value")) continue
                val value = item.optDouble("value", Double.NaN)
                if (!value.isFinite()) continue
                add(ComponentTelemetryUpdate(key, value, item.optString("unit"), item.optLong("timestamp", System.currentTimeMillis()), item.optString("quality", "GOOD")))
            }
        }
    }

    private fun JSONObject.numberOrNull(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key, Double.NaN).takeIf { it.isFinite() }
}
