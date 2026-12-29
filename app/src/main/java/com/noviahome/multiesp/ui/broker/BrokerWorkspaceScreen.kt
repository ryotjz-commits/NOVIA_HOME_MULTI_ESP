package com.noviahome.multiesp.ui.broker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.component.ComponentCapability
import com.noviahome.multiesp.component.ComponentCapabilityResolver

/** Full-page broker workspace with an in-page device/component detail view. */
@Composable
fun BrokerWorkspaceScreen(
    account: MqttBrokerAccountEntity,
    devices: List<EspDeviceEntity>,
    unassignedDevices: List<EspDeviceEntity>,
    components: List<DeviceComponentEntity>,
    onAssign: (EspDeviceEntity) -> Unit,
    onOpenMqttSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var detailDeviceId by remember(account.id) { mutableStateOf<Long?>(null) }
    val detailDevice = devices.firstOrNull { it.id == detailDeviceId }
    BackHandler(enabled = true) {
        if (detailDeviceId != null) detailDeviceId = null else onBack()
    }

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (detailDeviceId != null) detailDeviceId = null else onBack() }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
            }
            Column(Modifier.weight(1f)) {
                Text(if (detailDevice == null) account.name else detailDevice.name, style = MaterialTheme.typography.titleLarge)
                Text(if (detailDevice == null) "Broker workspace" else "Detail perangkat · Component Registry", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider()
        if (detailDevice != null) {
            val deviceComponents = components.filter { it.deviceDbId == detailDevice.id }
            LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("IDENTITAS PERANGKAT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(detailDevice.deviceId, style = MaterialTheme.typography.titleMedium)
                            Text(detailDevice.location.ifBlank { "Lokasi belum diatur" }, style = MaterialTheme.typography.bodySmall)
                            Text("${deviceComponents.count { it.enabled }} komponen aktif dari ${deviceComponents.size}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item { Text("COMPONENT REGISTRY", style = MaterialTheme.typography.titleMedium) }
                if (deviceComponents.isEmpty()) item { Text("Belum ada komponen untuk perangkat ini.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(deviceComponents, key = { "component-${it.id}" }) { component ->
                    val capabilities = ComponentCapabilityResolver.resolve(component)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(component.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                AssistChip(onClick = {}, enabled = false, label = { Text(if (component.enabled) "Aktif" else "Nonaktif") })
                            }
                            Text("${component.componentKey} · ${component.componentType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                capabilities.forEach { capability ->
                                    SuggestionChip(onClick = {}, label = { Text(capability.wireName) })
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("WORKSPACE BROKER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("${account.host}:${account.port}", style = MaterialTheme.typography.titleMedium)
                            Text("${devices.size} perangkat · ${components.count { it.enabled }} komponen aktif", style = MaterialTheme.typography.bodyMedium)
                            val counts = ComponentCapability.entries.associateWith { cap -> components.count { it.enabled && cap in ComponentCapabilityResolver.resolve(it) } }
                            Text(counts.filterValues { it > 0 }.entries.joinToString("  ·  ") { "${it.key.wireName}: ${it.value}" }.ifBlank { "Belum ada komponen terdaftar" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FilledTonalButton(onClick = onOpenMqttSettings) { Icon(Icons.Default.Cloud, null); Spacer(Modifier.width(6.dp)); Text("Koneksi & konfigurasi MQTT") }
                        }
                    }
                }
                item { Text("PERANGKAT DI BROKER INI", style = MaterialTheme.typography.titleMedium) }
                if (devices.isEmpty()) item { Text("Belum ada perangkat yang dimiliki akun broker ini.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(devices, key = { "owned-${it.id}" }) { device ->
                    val count = components.count { it.deviceDbId == device.id && it.enabled }
                    Card(Modifier.fillMaxWidth().clickable { detailDeviceId = device.id }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Devices, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(device.name, style = MaterialTheme.typography.titleSmall)
                                Text("${device.deviceId} · $count komponen aktif", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Detail", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (unassignedDevices.isNotEmpty()) {
                    item { Text("PERANGKAT BELUM DITETAPKAN", style = MaterialTheme.typography.titleMedium) }
                    items(unassignedDevices, key = { "unassigned-${it.id}" }) { device ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) { Text(device.name, style = MaterialTheme.typography.titleSmall); Text(device.deviceId, style = MaterialTheme.typography.bodySmall) }
                                OutlinedButton(onClick = { onAssign(device) }) { Icon(Icons.Default.Link, null); Text("Hubungkan") }
                            }
                        }
                    }
                }
            }
        }
    }
}
