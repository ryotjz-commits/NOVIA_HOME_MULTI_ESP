package com.noviahome.multiesp.ui.broker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.DeviceDatabase
import com.noviahome.multiesp.config.UniversalConfigurationImporter
import kotlinx.coroutines.launch

@Composable
fun UniversalConfigurationImportDialog(
    database: DeviceDatabase,
    onDismiss: () -> Unit,
    onImported: (String) -> Unit,
    initialSource: String = ""
) {
    var source by remember(initialSource) { mutableStateOf(initialSource) }
    var preview by remember { mutableStateOf<UniversalConfigurationImporter.Preview?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Import konfigurasi universal") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("File JSON dapat dipilih dari HOME atau ditempel di sini. Schema novia-home-universal v1 (termasuk migrasi dokumen v0 tanpa version). Import bersifat additive: membuat broker, perangkat, dan komponen baru. Password broker tidak diimpor.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = source,
                    onValueChange = { source = it; preview = null; message = null },
                    modifier = Modifier.fillMaxWidth(), minLines = 8, maxLines = 14,
                    label = { Text("JSON konfigurasi") },
                    placeholder = { Text("{\n  \"schema\": \"novia-home-universal\", ...\n}") }
                )
                OutlinedButton(enabled = !busy && source.isNotBlank(), onClick = {
                    busy = true; message = null
                    scope.launch {
                        runCatching { UniversalConfigurationImporter.preview(database, source) }
                            .onSuccess { preview = it }
                            .onFailure { message = it.message ?: "Preview gagal" }
                        busy = false
                    }
                }) { Text("Validasi & preview") }
                preview?.let { p ->
                    Text("Preview: ${p.brokerCount} broker · ${p.deviceCount} device · ${p.componentCount} component", style = MaterialTheme.typography.titleSmall)
                    p.migrationNotes.forEach { Text("Migrasi: $it", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall) }
                    p.conflicts.forEach { Text("Konflik: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    p.warnings.forEach { Text("Peringatan: $it", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall) }
                    p.errors.forEach { Text("Error: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (p.canApply) Text("Dry-run validasi berhasil. Belum ada data yang diubah; penerapan akan memakai transaksi database atomik.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (busy) CircularProgressIndicator()
            }
        },
        confirmButton = {
            Button(enabled = !busy && preview?.canApply == true, onClick = {
                busy = true; message = null
                scope.launch {
                    UniversalConfigurationImporter.apply(database, source)
                        .onSuccess { onImported("Import berhasil: ${it.brokerCount} broker, ${it.deviceCount} device, ${it.componentCount} component.") }
                        .onFailure { message = it.message ?: "Import gagal" }
                    busy = false
                }
            }) { Text("Terapkan import") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Tutup") } }
    )
}
