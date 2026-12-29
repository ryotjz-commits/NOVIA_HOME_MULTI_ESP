package com.noviahome.multiesp.ui.broker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.component.ComponentCapability
import com.noviahome.multiesp.component.ComponentCapabilityResolver

/** Broker-scoped device workspace. Legacy devices remain unassigned until explicitly attached. */
@Composable
fun BrokerWorkspaceDialog(
    account: MqttBrokerAccountEntity,
    devices: List<EspDeviceEntity>,
    unassignedDevices: List<EspDeviceEntity>,
    components: List<DeviceComponentEntity>,
    onAssign: (EspDeviceEntity) -> Unit,
    onSelectDevice: (EspDeviceEntity) -> Unit,
    onOpenMqttSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Cloud, contentDescription = null) },
        title = { Text(account.name) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text("WORKSPACE BROKER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("${account.host}:${account.port} · ${devices.size} perangkat · ${components.count { it.enabled }} komponen aktif", style = MaterialTheme.typography.bodySmall)
                    val capabilityCounts = ComponentCapability.entries.associateWith { capability ->
                        components.count { capability in ComponentCapabilityResolver.resolve(it) }
                    }
                    Text(
                        capabilityCounts.filterValues { it > 0 }.entries.joinToString("  ·  ") { "${it.key.wireName}: ${it.value}" }.ifBlank { "Belum ada komponen terdaftar" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(onClick = onOpenMqttSettings, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(Icons.Default.Cloud, contentDescription = null)
                        Text("Koneksi & konfigurasi MQTT", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                if (devices.isEmpty()) item {
                    Text("Belum ada perangkat yang dimiliki akun broker ini.", style = MaterialTheme.typography.bodyMedium)
                }
                items(devices, key = { "owned-${it.id}" }) { device ->
                    Card(Modifier.fillMaxWidth().clickable { onSelectDevice(device) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(device.name, style = MaterialTheme.typography.titleSmall)
                                val deviceComponents = components.filter { it.deviceDbId == device.id && it.enabled }
                                Text("${device.deviceId} · ${device.location}", style = MaterialTheme.typography.bodySmall)
                                Text("${deviceComponents.size} komponen aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Buka", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (unassignedDevices.isNotEmpty()) item {
                    Text("PERANGKAT BELUM DITETAPKAN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                items(unassignedDevices, key = { "unassigned-${it.id}" }) { device ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(device.name, style = MaterialTheme.typography.titleSmall)
                                Text(device.deviceId, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onAssign(device) }) {
                                Icon(Icons.Default.Link, contentDescription = null)
                                Text("Hubungkan")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
}
