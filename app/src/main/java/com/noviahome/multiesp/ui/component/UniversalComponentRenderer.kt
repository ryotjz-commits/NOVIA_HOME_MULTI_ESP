package com.noviahome.multiesp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.ComponentTelemetryEntity
import com.noviahome.multiesp.component.ComponentType

/** Universal dashboard renderer. Legacy relay tiles remain rendered by PremiumRelayDashboard. */
@Composable
fun UniversalComponentRenderer(
    components: List<DeviceComponentEntity>,
    latestTelemetry: List<ComponentTelemetryEntity>,
    liveValues: Map<String, Any?> = emptyMap(),
    pendingKeys: Set<String> = emptySet(),
    onWrite: (String, Any) -> Unit = { _, _ -> },
    onOpen: (DeviceComponentEntity) -> Unit = {},
    listMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (components.isEmpty()) return
    val telemetryByKey = latestTelemetry.associateBy { it.componentKey }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("KOMPONEN PERANGKAT", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        val rows = if (listMode) components.map { listOf(it) } else components.chunked(2)
        rows.forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { component ->
                    val type = ComponentType.fromWire(component.componentType)
                    val telemetry = telemetryByKey[component.componentKey]
                    val raw = liveValues[component.componentKey] ?: telemetry?.valueNumber ?: telemetry?.valueText
                    Card(
                        modifier = Modifier.weight(1f).clickable { onOpen(component) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Icon(componentIcon(type), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(7.dp).size(19.dp))
                                }
                                Text(component.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            }
                            when (type) {
                                ComponentType.SWITCH -> {
                                    val reported = when (raw) { is Boolean -> raw; is Number -> raw.toInt() != 0; is String -> raw.equals("on", true) || raw == "1"; else -> false }
                                    val checked = reported
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (component.componentKey in pendingKeys) "Mengirim…" else if (checked) "Aktif" else "Nonaktif", style = MaterialTheme.typography.bodyMedium, color = if (component.componentKey in pendingKeys) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                                        Switch(checked = checked, enabled = component.writable && component.componentKey !in pendingKeys, onCheckedChange = { next -> onWrite(component.componentKey, next) })
                                    }
                                }
                                ComponentType.DIMMER -> {
                                    val number = (raw as? Number)?.toFloat() ?: raw?.toString()?.toFloatOrNull() ?: 0f
                                    Text("${number.toInt()} ${component.unit.ifBlank { "%" }}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    val min = (component.minValue ?: 0.0).toFloat()
                                    val max = (component.maxValue ?: 100.0).toFloat().takeIf { it > min } ?: (min + 1f)
                                    Slider(value = number.coerceIn(min, max), onValueChange = { onWrite(component.componentKey, it.toDouble()) }, enabled = component.writable && component.componentKey !in pendingKeys, valueRange = min..max)
                                }
                                else -> {
                                    val display = when (raw) { is Number -> String.format(java.util.Locale.getDefault(), "%.1f", raw.toDouble()); null -> "—"; else -> raw.toString() }
                                    Text(display, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(component.unit.ifBlank { type.defaultUnit }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (telemetry?.quality?.equals("GOOD", true) == false) Text("Kualitas: ${telemetry.quality}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(type.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!component.writable) Text("Baca saja", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (rowItems.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            }
        }
    }
}


private fun componentIcon(type: ComponentType) = when (type) {
    ComponentType.SWITCH -> Icons.Default.PowerSettingsNew
    ComponentType.DIMMER -> Icons.Default.Tune
    ComponentType.TEMPERATURE -> Icons.Default.DeviceThermostat
    ComponentType.HUMIDITY -> Icons.Default.WaterDrop
    ComponentType.DISTANCE -> Icons.Default.Straighten
    ComponentType.WATER_LEVEL -> Icons.Default.Opacity
    ComponentType.VOLTAGE, ComponentType.CURRENT, ComponentType.POWER, ComponentType.ENERGY -> Icons.Default.ElectricBolt
    ComponentType.SCHEDULE -> Icons.Default.Schedule
    ComponentType.TIMER -> Icons.Default.Timer
    ComponentType.CUSTOM -> Icons.Default.HelpOutline
}
