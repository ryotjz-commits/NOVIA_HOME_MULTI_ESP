package com.noviahome.multiesp.component

import org.json.JSONObject

data class ComponentDefinition(
    val componentKey: String,
    val type: ComponentType,
    val name: String,
    val unit: String = type.defaultUnit,
    val writable: Boolean = type.writableByDefault,
    val enabled: Boolean = true,
    val minValue: Double? = null,
    val maxValue: Double? = null,
    val channelIndex: Int? = null,
    val configJson: String = "{}",
    val sortOrder: Int = 0,
    /** null = infer from type; non-null = explicit capability selection. */
    val capabilities: Set<ComponentCapability>? = null
) {
    fun validate(): String? = when {
        componentKey.isBlank() -> "ID komponen tidak boleh kosong"
        componentKey.length > 96 -> "ID komponen maksimal 96 karakter"
        name.isBlank() -> "Nama komponen tidak boleh kosong"
        name.length > 80 -> "Nama komponen maksimal 80 karakter"
        minValue != null && maxValue != null && minValue > maxValue -> "Nilai minimum tidak boleh melebihi maksimum"
        channelIndex != null && channelIndex < 0 -> "Indeks channel tidak valid"
        runCatching { JSONObject(configJson) }.isFailure -> "Konfigurasi komponen harus berupa JSON object yang valid"
        else -> null
    }
}
