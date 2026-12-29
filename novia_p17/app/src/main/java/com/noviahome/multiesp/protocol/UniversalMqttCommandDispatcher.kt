package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.MqttDashboardEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Builds and dispatches component commands using explicit per-panel MQTT command bindings. */
class UniversalMqttCommandDispatcher(
    private val runtime: UniversalMqttRuntime
) {
    data class DispatchResult(val handled: Boolean, val topic: String? = null, val payload: String? = null, val commandId: String? = null, val acknowledgement: String? = null)

    /** Dispatches using the component's own configJson.mqtt contract (P11). */
    suspend fun dispatchComponentBinding(
        component: DeviceComponentEntity,
        brokerAccountId: Long,
        value: Any
    ): Result<DispatchResult> = runCatching {
        require(component.enabled) { "Komponen sedang dinonaktifkan" }
        require(component.writable) { "Komponen '${component.name}' hanya dapat dibaca" }
        val binding = ComponentMqttBinding.outbound(component)
            ?: return@runCatching DispatchResult(handled = false)
        val commandId = UUID.randomUUID().toString()
        val isOn = when (value) {
            is Boolean -> value
            is Number -> value.toDouble() != 0.0
            is String -> value.equals("on", true) || value.equals("true", true) || value == "1"
            else -> false
        }
        val scalar = when (value) {
            is Boolean -> value.toString()
            is Number -> value.toString()
            else -> value.toString()
        }
        val valueJson = when (value) {
            is Boolean, is Number -> scalar
            else -> JSONObject.quote(scalar)
        }
        val payload = when {
            binding.payloadTemplate.isNotBlank() -> binding.payloadTemplate
                .replace("{{value}}", scalar)
                .replace("{{valueJson}}", valueJson)
                .replace("{{componentKey}}", component.componentKey)
                .replace("{{timestamp}}", System.currentTimeMillis().toString())
                .replace("{{commandId}}", commandId)
            (value is Boolean || component.componentType.equals("SWITCH", true)) &&
                (if (isOn) binding.payloadOn else binding.payloadOff).isNotBlank() ->
                if (isOn) binding.payloadOn else binding.payloadOff
            else -> when (binding.payloadFormat) {
                "JSON" -> JSONObject().put("componentKey", component.componentKey)
                    .put("value", when (value) {
                        is Boolean -> value
                        is Number -> value
                        else -> value.toString()
                    }).put("commandId", commandId).toString()
                "NUMBER", "NUMERIC" -> (value as? Number)?.toString()
                    ?: value.toString().toDoubleOrNull()?.toString()
                    ?: error("Payload numerik membutuhkan nilai angka")
                "BOOLEAN" -> isOn.toString()
                "TEXT", "RAW" -> scalar
                else -> error("Format payload '${binding.payloadFormat}' tidak didukung")
            }
        }
        if (binding.ackTopic.isNotBlank()) {
            val ack = runtime.publishAwaitingAck(
                brokerAccountId, binding.publishTopic, payload, binding.ackTopic, commandId,
                expectedAckPayload = binding.ackExpected.takeIf { it.isNotBlank() },
                qos = binding.qos, retained = binding.retained, timeoutMs = binding.ackTimeoutMs
            ).getOrThrow()
            DispatchResult(true, binding.publishTopic, payload, commandId, "ACKNOWLEDGED: ${ack.payload}")
        } else {
            runtime.publish(brokerAccountId, binding.publishTopic, payload, binding.qos, binding.retained).getOrThrow()
            runtime.recordCommandResult(brokerAccountId, commandId, binding.publishTopic,
                "PUBLISHED_UNCONFIRMED", "Publish MQTT berhasil; ACK aplikasi tidak dikonfigurasi")
            DispatchResult(true, binding.publishTopic, payload, commandId, "NOT_CONFIGURED")
        }
    }

    /**
     * Panel configJson command contract:
     * { "deviceDbId": 7, "commands": [{ "componentKey":"lamp", "publishTopic":"home/lamp/set",
     *   "payloadOn":"ON", "payloadOff":"OFF", "payloadTemplate":"{\"value\":{{valueJson}}}",
     *   "qos":1, "retained":false }] }
     * If no matching explicit command binding exists, handled=false and caller may use another transport.
     */
    suspend fun dispatch(
        component: DeviceComponentEntity,
        value: Any,
        dashboards: List<MqttDashboardEntity>,
        panels: List<MqttDashboardPanelEntity>
    ): Result<DispatchResult> = runCatching {
        require(component.enabled) { "Komponen sedang dinonaktifkan" }
        require(component.writable) { "Komponen '${component.name}' hanya dapat dibaca" }
        val dashboardById = dashboards.associateBy { it.id }
        val candidates = panels.asSequence()
            .filter { panel -> dashboardById[panel.dashboardId]?.brokerAccountId != null }
            .mapNotNull { panel ->
                val dashboard = dashboardById[panel.dashboardId] ?: return@mapNotNull null
                val config = runCatching { JSONObject(panel.configJson) }.getOrNull() ?: return@mapNotNull null
                if (config.optLong("deviceDbId", -1L) != component.deviceDbId) return@mapNotNull null
                val commands = config.optJSONArray("commands") ?: return@mapNotNull null
                val binding = findCommand(commands, component.componentKey) ?: return@mapNotNull null
                Triple(panel, dashboard, binding)
            }.toList()
        if (candidates.isEmpty()) return@runCatching DispatchResult(handled = false)
        require(candidates.size == 1) {
            "Komponen '${component.componentKey}' memiliki lebih dari satu binding perintah MQTT; konfigurasi harus dibuat unik"
        }
        val (panel, dashboard, binding) = candidates.single()
        val topic = binding.optString("publishTopic", panel.publishTopic).trim()
        require(topic.isNotBlank()) { "Topic publish untuk '${component.componentKey}' belum diatur" }
        require(!topic.contains('+') && !topic.contains('#')) { "Topic publish tidak boleh menggunakan wildcard" }
        val commandId = UUID.randomUUID().toString()
        val payload = buildPayload(panel, binding, component, value, commandId)
        val qos = binding.optInt("qos", 0)
        require(qos in 0..2) { "QoS perintah harus 0, 1, atau 2" }
        val retained = binding.optBoolean("retained", false)
        val ackTopic = binding.optString("ackTopic").trim()
        if (ackTopic.isNotBlank()) {
            require(!ackTopic.contains('+') && !ackTopic.contains('#')) { "Topic acknowledgement harus spesifik, tanpa wildcard" }
            val timeoutMs = binding.optLong("ackTimeoutMs", 8_000L)
            val expectedAck = binding.optString("ackExpected").takeIf { it.isNotBlank() }
            val ack = runtime.publishAwaitingAck(
                dashboard.brokerAccountId, topic, payload, ackTopic, commandId,
                expectedAckPayload = expectedAck, qos = qos, retained = retained, timeoutMs = timeoutMs
            ).getOrThrow()
            DispatchResult(true, topic, payload, commandId, "ACKNOWLEDGED: ${ack.payload}")
        } else {
            runtime.publish(dashboard.brokerAccountId, topic, payload, qos, retained).getOrThrow()
            runtime.recordCommandResult(dashboard.brokerAccountId, commandId, topic,
                "PUBLISHED_UNCONFIRMED", "Publish MQTT berhasil; ACK aplikasi tidak dikonfigurasi")
            DispatchResult(handled = true, topic = topic, payload = payload, commandId = commandId, acknowledgement = "NOT_CONFIGURED")
        }
    }

    private fun findCommand(commands: JSONArray, componentKey: String): JSONObject? {
        for (index in 0 until commands.length()) {
            val item = commands.optJSONObject(index) ?: continue
            if (item.optString("componentKey").trim() == componentKey) return item
        }
        return null
    }

    private fun buildPayload(
        panel: MqttDashboardPanelEntity,
        binding: JSONObject,
        component: DeviceComponentEntity,
        value: Any,
        commandId: String
    ): String {
        val isOn = when (value) {
            is Boolean -> value
            is Number -> value.toDouble() != 0.0
            is String -> value.equals("on", true) || value.equals("true", true) || value == "1"
            else -> false
        }
        val scalar = when (value) {
            is Boolean -> value.toString()
            is Number -> value.toString()
            else -> value.toString()
        }
        val valueJson = JSONObject.quote(scalar).let {
            when (value) {
                is Boolean, is Number -> scalar
                else -> it
            }
        }
        val template = binding.optString("payloadTemplate").takeIf { it.isNotBlank() }
        if (template != null) {
            return template
                .replace("{{value}}", scalar)
                .replace("{{valueJson}}", valueJson)
                .replace("{{componentKey}}", component.componentKey)
                .replace("{{timestamp}}", System.currentTimeMillis().toString())
                .replace("{{commandId}}", commandId)
        }
        val onPayload = binding.optString("payloadOn", panel.payloadOn)
        val offPayload = binding.optString("payloadOff", panel.payloadOff)
        if (value is Boolean || component.componentType.equals("SWITCH", true)) {
            val selected = if (isOn) onPayload else offPayload
            if (selected.isNotBlank()) return selected
        }
        return when (panel.payloadFormat.trim().uppercase()) {
            "JSON" -> JSONObject().put("componentKey", component.componentKey)
                .put("value", when (value) {
                    is Boolean -> value
                    is Number -> value
                    else -> value.toString()
                }).toString()
            "NUMBER", "NUMERIC" -> (value as? Number)?.toString()
                ?: value.toString().toDoubleOrNull()?.toString()
                ?: error("Payload numerik membutuhkan nilai angka")
            "BOOLEAN" -> isOn.toString()
            "TEXT", "RAW" -> scalar
            else -> error("Format payload '${panel.payloadFormat}' tidak didukung")
        }
    }
}
