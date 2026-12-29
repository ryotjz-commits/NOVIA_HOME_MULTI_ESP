package com.noviahome.multiesp.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.ComponentTelemetryEntity
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.component.ComponentType

/** Focused, independent control surface for one registry component. */
@Composable
fun ComponentControlWorkspace(
    component: DeviceComponentEntity,
    telemetry: ComponentTelemetryEntity?,
    onBack: () -> Unit,
    onWrite: (String, Any) -> Unit,
    modifier: Modifier = Modifier
) {
    val type = ComponentType.fromWire(component.componentType)
    val raw: Any? = telemetry?.valueNumber ?: telemetry?.valueText?.takeIf { it.isNotBlank() }
    val isOn = when (raw) {
        is Number -> raw.toDouble() != 0.0
        is Boolean -> raw
        is String -> raw.equals("on", true) || raw.equals("true", true) || raw == "1"
        else -> false
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali") }
            Column(Modifier.weight(1f)) {
                Text(component.name, style = MaterialTheme.typography.titleLarge)
                Text("Kontrol komponen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(14.dp).size(30.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(component.name, style = MaterialTheme.typography.titleMedium)
                        Text("${type.name} · ${component.componentKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (type == ComponentType.SWITCH) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(if (isOn) "MENYALA" else "MATI", style = MaterialTheme.typography.headlineMedium, color = if (isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Status berdasarkan telemetry terakhir", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = isOn, enabled = component.writable, onCheckedChange = { onWrite(component.componentKey, it) }, modifier = Modifier.size(58.dp))
                    }
                } else {
                    Text(raw?.toString() ?: "Belum ada data", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                    Text(component.unit.ifBlank { "Nilai komponen" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!component.writable) Text("Komponen ini hanya dapat dipantau.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Channel hardware: ${component.channelIndex?.plus(1)?.let { "CH$it" } ?: "Belum dipetakan"}", style = MaterialTheme.typography.bodySmall)
                Text("Terakhir diperbarui: ${telemetry?.timestamp?.let { java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it)) } ?: "Belum tersedia"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
