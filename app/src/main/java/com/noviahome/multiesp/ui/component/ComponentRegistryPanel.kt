package com.noviahome.multiesp.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.component.ComponentDefinition
import com.noviahome.multiesp.component.ComponentType

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ComponentRegistryPanel(
    componentCount: Int,
    busy: Boolean,
    onDiscover: () -> Unit,
    onManualAdd: (ComponentDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    var dialogOpen by remember { mutableStateOf(false) }
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("KOMPONEN UNIVERSAL", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("$componentCount komponen terdaftar", style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDiscover, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Radar, contentDescription = null)
                    Text(if (busy) "Memindai..." else "Auto Discovery", modifier = Modifier.padding(start = 6.dp))
                }
                OutlinedButton(onClick = { dialogOpen = true }, enabled = !busy, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Tambah Manual", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
    if (dialogOpen) ManualComponentDialog(onDismiss = { dialogOpen = false }, onSave = { definition -> onManualAdd(definition); dialogOpen = false })
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ManualComponentDialog(onDismiss: () -> Unit, onSave: (ComponentDefinition) -> Unit) {
    var key by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ComponentType.SWITCH) }
    var unit by remember { mutableStateOf(type.defaultUnit) }
    var writable by remember { mutableStateOf(type.writableByDefault) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Komponen Manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(key, { key = it }, label = { Text("ID komponen") }, singleLine = true)
                OutlinedTextField(name, { name = it }, label = { Text("Nama komponen") }, singleLine = true)
                androidx.compose.material3.ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(value = type.name, onValueChange = {}, readOnly = true, label = { Text("Tipe") }, modifier = Modifier.menuAnchor())
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ComponentType.entries.forEach { option -> DropdownMenuItem(text = { Text(option.name) }, onClick = { type = option; unit = option.defaultUnit; writable = option.writableByDefault; expanded = false }) }
                    }
                }
                OutlinedTextField(unit, { unit = it }, label = { Text("Satuan") }, singleLine = true)
                Row {
                    androidx.compose.material3.Checkbox(checked = writable, onCheckedChange = { writable = it })
                    Text("Dapat dikontrol", modifier = Modifier.padding(top = 12.dp))
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = {
            val definition = ComponentDefinition(key.trim(), type, name.trim(), unit.trim(), writable)
            error = definition.validate()
            if (error == null) onSave(definition)
        }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
