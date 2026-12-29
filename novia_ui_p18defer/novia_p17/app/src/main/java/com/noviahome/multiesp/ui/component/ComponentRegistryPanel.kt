package com.noviahome.multiesp.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.component.ComponentDefinition
import com.noviahome.multiesp.component.ComponentType
import com.noviahome.multiesp.component.ComponentCapability
import com.noviahome.multiesp.component.ComponentCapabilityResolver

/** Full-manual component manager. Registry is owned by the app, not firmware discovery. */
@Composable
fun ComponentRegistryPanel(
    components: List<DeviceComponentEntity>,
    busy: Boolean,
    onSave: (DeviceComponentEntity?, ComponentDefinition) -> Unit,
    onDelete: (DeviceComponentEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf<DeviceComponentEntity?>(null) }
    var dialogOpen by remember { mutableStateOf(false) }
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("COMPONENT MANAGER", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text("${components.size} komponen dikonfigurasi manual", style = MaterialTheme.typography.bodySmall)
            Button(onClick = { editing = null; dialogOpen = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Tambah Komponen", modifier = Modifier.padding(start = 6.dp))
            }
            components.forEach { component ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(component.name, style = MaterialTheme.typography.titleSmall)
                        Text("${component.componentKey} · ${component.componentType} · ${component.unit.ifBlank { "tanpa satuan" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Views: ${ComponentCapabilityResolver.resolve(component).joinToString { it.wireName }.ifBlank { "tidak ditampilkan" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(if (component.channelIndex != null) "Mapping: CH${component.channelIndex + 1}" else "Mapping hardware belum diatur", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { editing = component; dialogOpen = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                    IconButton(onClick = { onDelete(component) }, enabled = !busy) { Icon(Icons.Default.Delete, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.error) }
                }
                HorizontalDivider()
            }
        }
    }
    if (dialogOpen) ManualComponentDialog(
        initial = editing,
        onDismiss = { dialogOpen = false },
        onSave = { definition -> onSave(editing, definition); dialogOpen = false }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualComponentDialog(
    initial: DeviceComponentEntity?,
    onDismiss: () -> Unit,
    onSave: (ComponentDefinition) -> Unit
) {
    var key by remember(initial?.id) { mutableStateOf(initial?.componentKey.orEmpty()) }
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var type by remember(initial?.id) { mutableStateOf(ComponentType.fromWire(initial?.componentType ?: "SWITCH")) }
    var unit by remember(initial?.id) { mutableStateOf(initial?.unit ?: type.defaultUnit) }
    var writable by remember(initial?.id) { mutableStateOf(initial?.writable ?: type.writableByDefault) }
    var enabled by remember(initial?.id) { mutableStateOf(initial?.enabled ?: true) }
    var configJson by remember(initial?.id) { mutableStateOf(initial?.configJson ?: "{}") }
    var channel by remember(initial?.id) { mutableStateOf(initial?.channelIndex?.plus(1)?.toString().orEmpty()) }
    var capabilities by remember(initial?.id) {
        mutableStateOf(initial?.let { ComponentCapabilityResolver.configuredFor(it) } ?: ComponentCapabilityResolver.defaultForType(type.wireName))
    }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Komponen" else "Edit Komponen") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(key, { key = it }, label = { Text("ID komponen") }, singleLine = true, enabled = initial == null)
                OutlinedTextField(name, { name = it }, label = { Text("Nama komponen") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(value = type.name, onValueChange = {}, readOnly = true, label = { Text("Tipe") }, modifier = Modifier.menuAnchor())
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ComponentType.entries.forEach { option -> DropdownMenuItem(text = { Text(option.name) }, onClick = { type = option; unit = option.defaultUnit; writable = option.writableByDefault; capabilities = ComponentCapabilityResolver.defaultForType(option.wireName); expanded = false }) }
                    }
                }
                OutlinedTextField(unit, { unit = it }, label = { Text("Satuan") }, singleLine = true)
                OutlinedTextField(channel, { channel = it.filter(Char::isDigit).take(2) }, label = { Text("Channel relay (1–32, opsional)") }, singleLine = true)
                Row {
                    Checkbox(checked = writable, onCheckedChange = { writable = it })
                    Text("Dapat dikontrol", modifier = Modifier.padding(top = 12.dp))
                }
                Row {
                    Checkbox(checked = enabled, onCheckedChange = { enabled = it })
                    Text("Komponen aktif", modifier = Modifier.padding(top = 12.dp))
                }
                Text("Tampilkan pada fitur", style = MaterialTheme.typography.labelLarge)
                ComponentCapability.entries.forEach { capability ->
                    Row {
                        Checkbox(checked = capability in capabilities, onCheckedChange = { checked ->
                            capabilities = if (checked) capabilities + capability else capabilities - capability
                        })
                        Text(capability.wireName.uppercase(), modifier = Modifier.padding(top = 12.dp))
                    }
                }
                OutlinedTextField(
                    value = configJson, onValueChange = { configJson = it },
                    label = { Text("Konfigurasi komponen (JSON)") },
                    supportingText = { Text("Simpan metadata tambahan, misalnya unit, skala, atau konfigurasi hasil impor. Binding MQTT aktif saat dipetakan melalui pipeline/panel broker.") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp), minLines = 4, maxLines = 8
                )
                Text("Mapping channel menghubungkan komponen ke output perangkat. Capability menentukan tab dinamis tempat komponen ditampilkan.", style = MaterialTheme.typography.bodySmall)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            val channelNumber = channel.toIntOrNull()
            val definition = ComponentDefinition(
                componentKey = key.trim(), type = type, name = name.trim(), unit = unit.trim(), writable = writable,
                channelIndex = channelNumber?.minus(1), enabled = enabled,
                configJson = configJson.trim().ifBlank { "{}" },
                capabilities = capabilities
            )
            error = when {
                definition.validate() != null -> definition.validate()
                channel.isNotBlank() && (channelNumber == null || channelNumber !in 1..32) -> "Channel harus 1–32"
                else -> null
            }
            if (error == null) onSave(definition)
        }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
