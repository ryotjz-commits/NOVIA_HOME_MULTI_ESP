package com.noviahome.multiesp.component

/** Stable type identifiers shared by app, MQTT capability payloads, and firmware. */
enum class ComponentType(val wireName: String, val defaultUnit: String, val writableByDefault: Boolean) {
    SWITCH("SWITCH", "", true),
    DIMMER("DIMMER", "%", true),
    TEMPERATURE("TEMPERATURE", "°C", false),
    HUMIDITY("HUMIDITY", "%", false),
    DISTANCE("DISTANCE", "cm", false),
    WATER_LEVEL("WATER_LEVEL", "%", false),
    VOLTAGE("VOLTAGE", "V", false),
    CURRENT("CURRENT", "A", false),
    POWER("POWER", "W", false),
    ENERGY("ENERGY", "kWh", false),
    SCHEDULE("SCHEDULE", "", true),
    TIMER("TIMER", "s", true),
    CUSTOM("CUSTOM", "", false);

    companion object {
        fun fromWire(value: String): ComponentType =
            entries.firstOrNull { it.wireName.equals(value.trim(), ignoreCase = true) } ?: CUSTOM
    }
}

enum class ComponentRegistrationSource(val wireName: String) {
    AUTO_DISCOVERY("AUTO_DISCOVERY"), MANUAL("MANUAL"), LEGACY_MIGRATION("LEGACY_MIGRATION")
}
