package com.noviahome.multiesp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.ComponentTelemetryEntity
import com.noviahome.multiesp.component.ComponentCapability
import com.noviahome.multiesp.component.ComponentCapabilityResolver
import org.json.JSONObject

/** Dynamic feature view over the shared component registry; it owns no separate device data. */
@Composable
fun ComponentCapabilityPanel(
    capability: ComponentCapability,
    components: List<DeviceComponentEntity>,
    latestTelemetry: List<ComponentTelemetryEntity>,
    onWrite: (String, Any) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val matching = ComponentCapabilityResolver.componentsFor(components, capability)
    var openedComponentKey by remember(capability) { mutableStateOf<String?>(null) }
    var listMode by remember(capability) { mutableStateOf(false) }
    val openedComponent = matching.firstOrNull { it.componentKey == openedComponentKey }
    if (openedComponent != null) {
        ComponentControlWorkspace(
            component = openedComponent,
            telemetry = latestTelemetry.firstOrNull { it.componentKey == openedComponent.componentKey },
            onBack = { openedComponentKey = null },
            onWrite = onWrite,
            modifier = modifier
        )
        return
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            when (capability) {
                ComponentCapability.MONITOR -> "MONITOR · KOMPONEN TELEMETRI"
                ComponentCapability.SCHEDULE -> "JADWAL · KOMPONEN OTOMATISASI"
                ComponentCapability.TIMER -> "TIMER · KOMPONEN DURASI"
                ComponentCapability.ENERGY -> "ENERGI · KOMPONEN PENGUKURAN"
                ComponentCapability.CONTROL -> "KONTROL · KOMPONEN AKTUATOR"
            },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        if (matching.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Text(
                    "Belum ada komponen dengan capability '${capability.wireName}'. Tambahkan komponen melalui Component Manager atau impor konfigurasi JSON.",
                    Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium
                )
            }
        } else if (capability == ComponentCapability.SCHEDULE || capability == ComponentCapability.TIMER) {
            matching.forEach { component ->
                val config = runCatching { JSONObject(component.configJson) }.getOrElse { JSONObject() }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(component.name, style = MaterialTheme.typography.titleMedium)
                        Text("${component.componentType} · ${component.componentKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val target = config.optString("targetComponentKey").ifBlank { config.optString("target") }
                        if (target.isNotBlank()) Text("Target: $target", style = MaterialTheme.typography.bodyMedium)
                        val expression = when (capability) {
                            ComponentCapability.SCHEDULE -> config.optString("cron").ifBlank { config.optString("time") }
                            else -> config.optString("durationSeconds").ifBlank { config.optString("duration") }
                        }
                        if (expression.isNotBlank()) Text(if (capability == ComponentCapability.SCHEDULE) "Waktu: $expression" else "Durasi: $expression", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (config.optBoolean("enabled", true)) "Konfigurasi aktif" else "Konfigurasi nonaktif",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (config.optBoolean("enabled", true)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Mesin eksekusi ${if (capability == ComponentCapability.SCHEDULE) "jadwal" else "timer"} akan memakai binding komponen ini.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            if (matching.any { it.componentType.equals("SWITCH", true) }) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    androidx.compose.material3.TextButton(onClick = { listMode = false }) { Text(if (!listMode) "✓ Grid" else "Grid") }
                    androidx.compose.material3.TextButton(onClick = { listMode = true }) { Text(if (listMode) "✓ List" else "List") }
                }
            }
            UniversalComponentRenderer(
                components = matching,
                latestTelemetry = latestTelemetry,
                onWrite = onWrite,
                onOpen = { openedComponentKey = it.componentKey },
                listMode = listMode
            )
        }
    }
}
