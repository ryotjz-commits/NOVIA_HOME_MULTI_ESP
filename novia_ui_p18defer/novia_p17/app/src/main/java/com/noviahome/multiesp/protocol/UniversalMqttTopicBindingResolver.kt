package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.MqttDashboardPanelEntity
import org.json.JSONArray
import org.json.JSONObject

/** Resolved persistence target for one decoded MQTT value. */
data class ResolvedComponentBinding(
    val deviceDbId: Long,
    val componentKey: String,
    val source: DecodedMqttValue
)

/**
 * Resolves dashboard-panel values to registered device components.
 *
 * Panel configJson contract:
 * {
 *   "deviceDbId": 12,
 *   "bindings": [
 *     {"sourceKey":"temperature", "componentKey":"room_temp"}
 *   ]
 * }
 * If bindings is omitted, source componentKey is used unchanged.
 */
object UniversalMqttTopicBindingResolver {
    fun resolve(
        panel: MqttDashboardPanelEntity,
        value: DecodedMqttValue
    ): Result<ResolvedComponentBinding> = runCatching {
        require(panel.id == value.panelId) { "Nilai MQTT tidak berasal dari panel ini" }
        val config = JSONObject(panel.configJson)
        val deviceDbId = config.optLong("deviceDbId", -1L)
        require(deviceDbId > 0L) {
            "Panel '${panel.panelName}' belum memiliki deviceDbId di configJson"
        }
        val fixedKey = config.optString("fixedComponentKey").trim()
        val targetKey = fixedKey.ifBlank { resolveComponentKey(config.optJSONArray("bindings"), value.componentKey) }
        require(targetKey.isNotBlank()) { "Binding komponen untuk '${value.componentKey}' kosong" }
        ResolvedComponentBinding(deviceDbId, targetKey, value.copy(componentKey = targetKey))
    }

    private fun resolveComponentKey(bindings: JSONArray?, sourceKey: String): String {
        if (bindings == null) return sourceKey
        for (index in 0 until bindings.length()) {
            val item = bindings.optJSONObject(index) ?: continue
            val source = item.optString("sourceKey", item.optString("componentKey"))
            if (source == sourceKey) {
                return item.optString("targetKey", item.optString("componentKey", sourceKey)).trim()
            }
        }
        return sourceKey
    }
}
