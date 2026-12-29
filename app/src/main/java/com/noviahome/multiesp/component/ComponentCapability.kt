package com.noviahome.multiesp.component

import com.noviahome.multiesp.DeviceComponentEntity
import org.json.JSONArray
import org.json.JSONObject

/** Logical capabilities are independent from a component's visual/type renderer. */
enum class ComponentCapability(val wireName: String) {
    CONTROL("control"),
    MONITOR("monitor"),
    SCHEDULE("schedule"),
    TIMER("timer"),
    ENERGY("energy");

    companion object {
        fun fromWire(value: String): ComponentCapability? =
            entries.firstOrNull { it.wireName.equals(value.trim(), ignoreCase = true) }
    }
}

data class ComponentViewDescriptor(
    val componentKey: String,
    val title: String,
    val capabilities: Set<ComponentCapability>,
    val sortOrder: Int
)

/**
 * Resolves tab membership from the shared component registry.
 * Explicit `capabilities` in configJson override type inference, so imported/custom
 * components can participate in any combination of views without schema migrations.
 */
object ComponentCapabilityResolver {
    fun resolve(component: DeviceComponentEntity): Set<ComponentCapability> =
        if (component.enabled) configuredFor(component) else emptySet()

    /** Returns configured capabilities even when the component is disabled, for editing UI. */
    fun configuredFor(component: DeviceComponentEntity): Set<ComponentCapability> {
        val explicit = readExplicitCapabilities(component.configJson)
        return explicit ?: defaultForType(component.componentType)
    }

    fun componentsFor(
        components: List<DeviceComponentEntity>,
        capability: ComponentCapability
    ): List<DeviceComponentEntity> = components
        .asSequence()
        .filter { capability in resolve(it) }
        .sortedWith(compareBy<DeviceComponentEntity> { it.sortOrder }.thenBy { it.id })
        .toList()

    fun descriptors(components: List<DeviceComponentEntity>): List<ComponentViewDescriptor> =
        components.filter { it.enabled }.map {
            ComponentViewDescriptor(it.componentKey, it.name, resolve(it), it.sortOrder)
        }

    fun withCapabilities(configJson: String, capabilities: Set<ComponentCapability>): String {
        val config = runCatching { JSONObject(configJson) }.getOrElse { JSONObject() }
        val array = JSONArray()
        capabilities.sortedBy { it.wireName }.forEach { array.put(it.wireName) }
        config.put("capabilities", array)
        return config.toString()
    }

    private fun readExplicitCapabilities(configJson: String): Set<ComponentCapability>? = runCatching {
        val config = JSONObject(configJson)
        if (!config.has("capabilities")) return null
        val raw = config.optJSONArray("capabilities") ?: return emptySet()
        buildSet {
            for (index in 0 until raw.length()) {
                ComponentCapability.fromWire(raw.optString(index))?.let(::add)
            }
        }
    }.getOrNull()

    fun defaultForType(type: String): Set<ComponentCapability> = when (type.trim().uppercase()) {
        "SWITCH", "DIMMER", "RELAY", "ACTUATOR" -> setOf(
            ComponentCapability.CONTROL, ComponentCapability.SCHEDULE, ComponentCapability.TIMER
        )
        "TEMPERATURE", "HUMIDITY", "DISTANCE", "WATER_LEVEL", "BINARY_SENSOR", "SENSOR" ->
            setOf(ComponentCapability.MONITOR)
        "VOLTAGE", "CURRENT", "POWER" -> setOf(
            ComponentCapability.MONITOR, ComponentCapability.ENERGY
        )
        "ENERGY" -> setOf(ComponentCapability.MONITOR, ComponentCapability.ENERGY)
        "SCHEDULE" -> setOf(ComponentCapability.SCHEDULE)
        "TIMER" -> setOf(ComponentCapability.TIMER)
        else -> setOf(ComponentCapability.MONITOR)
    }
}
