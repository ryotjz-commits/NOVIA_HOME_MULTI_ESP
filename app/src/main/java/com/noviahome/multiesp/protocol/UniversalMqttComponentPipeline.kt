package com.noviahome.multiesp.protocol

import com.noviahome.multiesp.MqttDashboardPanelEntity
import com.noviahome.multiesp.component.ComponentRepository

/** Bridges generic MQTT decoding to the existing device-component persistence layer. */
class UniversalMqttComponentPipeline(
    private val componentRepository: ComponentRepository
) {
    data class ProcessingReport(
        val accepted: Int,
        val rejected: List<String>
    )

    suspend fun process(
        panels: List<MqttDashboardPanelEntity>,
        decodedValues: List<DecodedMqttValue>
    ): ProcessingReport {
        val panelById = panels.associateBy { it.id }
        var accepted = 0
        val rejected = mutableListOf<String>()
        decodedValues.forEach { value ->
            val panel = panelById[value.panelId]
            if (panel == null) {
                rejected += "Panel ${value.panelId} tidak ditemukan untuk topic ${value.topic}"
                return@forEach
            }
            val binding = UniversalMqttTopicBindingResolver.resolve(panel, value)
                .getOrElse {
                    rejected += (it.message ?: "Binding tidak valid")
                    return@forEach
                }
            componentRepository.recordMqttValue(value.accountId, binding.deviceDbId, binding.source)
                .onSuccess { accepted++ }
                .onFailure { rejected += (it.message ?: "Gagal menyimpan nilai komponen") }
        }
        return ProcessingReport(accepted, rejected)
    }
}
