package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.MqttDashboardPanelEntity
import org.json.JSONArray
import org.json.JSONObject

/** A decoded, panel-scoped value. Raw MQTT messages remain available for diagnostics. */
data class DecodedMqttValue(
    val accountId: Long,
    val dashboardId: Long,
    val panelId: Long,
    val panelName: String,
    val topic: String,
    val componentKey: String,
    val value: Any?,
    val unit: String,
    val receivedAt: Long
)

/**
 * Generic payload decoder driven by each panel's configJson.
 * Supported JSON shapes: {componentKey,id,value}, {value}, {components:[...]},
 * {values:[...]}, and scalar JSON/text payloads.
 */
object UniversalMqttMessageDecoder {
    fun decode(
        accountId: Long,
        panel: MqttDashboardPanelEntity,
        topic: String,
        payload: String,
        receivedAt: Long = System.currentTimeMillis()
    ): List<DecodedMqttValue> {
        if (!topicMatches(panel.subscribeTopic, topic)) return emptyList()
        val config = runCatching { JSONObject(panel.configJson) }.getOrNull() ?: JSONObject()
        val defaultKey = config.optString("componentKey").ifBlank { "panel_${panel.id}" }
        val unit = config.optString("unit")
        val path = config.optString("valuePath")
        val root = runCatching { JSONObject(payload) }.getOrNull()
        if (root != null) {
            val collection = root.optJSONArray("components") ?: root.optJSONArray("values")
            if (collection != null) {
                return buildList {
                    for (index in 0 until collection.length()) {
                        val item = collection.optJSONObject(index) ?: continue
                        val key = item.optString("componentKey", item.optString("id", defaultKey)).ifBlank { defaultKey }
                        if (!item.has("value") || item.isNull("value")) continue
                        add(DecodedMqttValue(accountId, panel.dashboardId, panel.id, panel.panelName,
                            topic, key, item.opt("value"), item.optString("unit", unit), receivedAt))
                    }
                }
            }
            val value = if (path.isNotBlank()) readPath(root, path) else root.opt("value")
            if (value == null || value == JSONObject.NULL) return emptyList()
            val key = root.optString("componentKey", root.optString("id", defaultKey)).ifBlank { defaultKey }
            return listOf(DecodedMqttValue(accountId, panel.dashboardId, panel.id, panel.panelName,
                topic, key, value, root.optString("unit", unit), receivedAt))
        }
        val array = runCatching { JSONArray(payload) }.getOrNull()
        if (array != null) {
            return buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    if (!item.has("value") || item.isNull("value")) continue
                    val key = item.optString("componentKey", item.optString("id", defaultKey)).ifBlank { defaultKey }
                    add(DecodedMqttValue(accountId, panel.dashboardId, panel.id, panel.panelName,
                        topic, key, item.opt("value"), item.optString("unit", unit), receivedAt))
                }
            }
        }
        val scalar: Any = payload.trim().toDoubleOrNull()
            ?: when (payload.trim().lowercase()) {
                "true", "on", "1" -> true
                "false", "off", "0" -> false
                else -> payload
            }
        return listOf(DecodedMqttValue(accountId, panel.dashboardId, panel.id, panel.panelName,
            topic, defaultKey, scalar, unit, receivedAt))
    }

    fun topicMatches(filter: String, topic: String): Boolean {
        if (filter.isBlank()) return false
        val expected = filter.split('/')
        val actual = topic.split('/')
        for (index in expected.indices) {
            when (expected[index]) {
                "#" -> return index == expected.lastIndex
                "+" -> if (index >= actual.size) return false
                else -> if (index >= actual.size || expected[index] != actual[index]) return false
            }
        }
        return expected.size == actual.size
    }

    private fun readPath(root: JSONObject, path: String): Any? {
        var current: Any? = root
        for (segment in path.split('.').filter { it.isNotBlank() }) {
            current = when (val node = current) {
                is JSONObject -> node.opt(segment)
                is JSONArray -> segment.toIntOrNull()?.let { node.opt(it) }
                else -> null
            }
            if (current == null || current == JSONObject.NULL) return null
        }
        return current
    }
}
