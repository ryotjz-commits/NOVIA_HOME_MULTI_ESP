package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity
import org.json.JSONObject

/** Component-owned MQTT contract stored inside DeviceComponentEntity.configJson under `mqtt`. */
object ComponentMqttBinding {
    data class Inbound(val subscribeTopic: String, val valuePath: String, val unit: String, val qos: Int)
    data class Outbound(
        val publishTopic: String,
        val payloadFormat: String,
        val payloadTemplate: String,
        val payloadOn: String,
        val payloadOff: String,
        val qos: Int,
        val retained: Boolean,
        val ackTopic: String,
        val ackExpected: String,
        val ackTimeoutMs: Long
    )

    fun inbound(component: DeviceComponentEntity): Inbound? {
        if (!component.enabled) return null
        val mqtt = mqttConfig(component.configJson) ?: return null
        val topic = mqtt.optString("subscribeTopic").trim()
        if (topic.isBlank()) return null
        requireValidTopicFilter(topic)
        val qos = mqtt.optInt("subscribeQos", mqtt.optInt("qos", 0))
        require(qos in 0..2) { "QoS subscribe komponen harus 0, 1, atau 2" }
        return Inbound(topic, mqtt.optString("valuePath").trim(), mqtt.optString("unit", component.unit), qos)
    }

    fun outbound(component: DeviceComponentEntity): Outbound? {
        val mqtt = mqttConfig(component.configJson) ?: return null
        val topic = mqtt.optString("publishTopic").trim()
        if (topic.isBlank()) return null
        requireValidPublishTopic(topic)
        val qos = mqtt.optInt("qos", 0)
        require(qos in 0..2) { "QoS komponen harus 0, 1, atau 2" }
        val ackTopic = mqtt.optString("ackTopic").trim()
        if (ackTopic.isNotBlank()) requireValidPublishTopic(ackTopic)
        return Outbound(
            publishTopic = topic,
            payloadFormat = mqtt.optString("payloadFormat", "JSON").uppercase(),
            payloadTemplate = mqtt.optString("payloadTemplate"),
            payloadOn = mqtt.optString("payloadOn"),
            payloadOff = mqtt.optString("payloadOff"),
            qos = qos,
            retained = mqtt.optBoolean("retained", false),
            ackTopic = ackTopic,
            ackExpected = mqtt.optString("ackExpected"),
            ackTimeoutMs = mqtt.optLong("ackTimeoutMs", 8_000L).coerceIn(250L, 120_000L)
        )
    }

    /** Converts a component-owned subscription into the existing decoder envelope. */
    fun asInboundPanel(accountId: Long, component: DeviceComponentEntity): MqttDashboardPanelEntity? {
        val binding = inbound(component) ?: return null
        val config = JSONObject()
            .put("deviceDbId", component.deviceDbId)
            .put("componentKey", component.componentKey)
            .put("fixedComponentKey", component.componentKey)
            .put("valuePath", binding.valuePath)
            .put("unit", binding.unit)
            .put("subscribeQos", binding.qos)
        return MqttDashboardPanelEntity(
            id = -component.id,
            dashboardId = -accountId,
            panelType = "COMPONENT",
            panelName = component.name,
            subscribeTopic = binding.subscribeTopic,
            payloadFormat = "JSON",
            configJson = config.toString(),
            sortOrder = component.sortOrder
        )
    }

    private fun mqttConfig(configJson: String): JSONObject? {
        val root = runCatching { JSONObject(configJson) }.getOrNull() ?: return null
        return root.optJSONObject("mqtt")
    }

    private fun requireValidTopicFilter(topic: String) {
        require(!topic.any { it.isWhitespace() }) { "Topic subscribe tidak boleh mengandung spasi" }
        val segments = topic.split('/')
        segments.forEachIndexed { index, segment ->
            require(!segment.contains('#') || (segment == "#" && index == segments.lastIndex)) {
                "Wildcard # harus menjadi segmen terakhir"
            }
            require(!segment.contains('+') || segment == "+") {
                "Wildcard + harus mengisi satu segmen penuh"
            }
        }
    }

    private fun requireValidPublishTopic(topic: String) {
        require(topic.isNotBlank() && !topic.any { it.isWhitespace() }) { "Topic publish tidak valid" }
        require(!topic.contains('+') && !topic.contains('#')) { "Topic publish tidak boleh menggunakan wildcard" }
    }
}
