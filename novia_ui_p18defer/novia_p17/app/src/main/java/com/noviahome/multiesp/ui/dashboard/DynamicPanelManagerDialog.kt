package com.noviahome.multiesp.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.Alignment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity

private val panelTypes = listOf(
    "BUTTON", "SWITCH", "SLIDER", "TEXT_INPUT", "TEXT_OUTPUT", "NODE_STATUS",
    "COMBO_BOX", "RADIO_BUTTONS", "LED_INDICATOR", "MULTI_STATE_INDICATOR",
    "PROGRESS", "GAUGE", "COLOR_PICKER", "DATETIME_PICKER", "LINE_GRAPH"
)

@Composable
fun DynamicPanelManagerDialog(
    accounts: List<MqttBrokerAccountEntity>,
    dashboards: List<MqttDashboardEntity>,
    panels: List<MqttDashboardPanelEntity>,
    onDismiss: () -> Unit,
    onSave: (MqttDashboardPanelEntity) -> Unit,
    onDelete: (MqttDashboardPanelEntity) -> Unit
) {
    var selectedDashboardId by remember(dashboards) { mutableStateOf(dashboards.firstOrNull()?.id ?: 0L) }
    var editing by remember { mutableStateOf<MqttDashboardPanelEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var panelType by remember { mutableStateOf("SWITCH") }
    var panelName by remember { mutableStateOf("") }
    var publishTopic by remember { mutableStateOf("") }
    var subscribeTopic by remember { mutableStateOf("") }
    var payloadOn by remember { mutableStateOf("ON") }
    var payloadOff by remember { mutableStateOf("OFF") }
    var payloadFormat by remember { mutableStateOf("TEXT") }
    var configJson by remember { mutableStateOf("{}") }
    var typeMenu by remember { mutableStateOf(false) }
    var formatMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun resetEditor(item: MqttDashboardPanelEntity? = null) {
        editing = item
        panelType = item?.panelType ?: "SWITCH"
        panelName = item?.panelName ?: ""
        publishTopic = item?.publishTopic ?: ""
        subscribeTopic = item?.subscribeTopic ?: ""
        payloadOn = item?.payloadOn ?: "ON"
        payloadOff = item?.payloadOff ?: "OFF"
        payloadFormat = item?.payloadFormat ?: "TEXT"
        configJson = item?.configJson ?: "{}"
        error = null
        showEditor = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dashboard & Panel Manager") },
        text = {
            Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Panel disimpan terpisah untuk setiap akun broker dan dashboard.", style = MaterialTheme.typography.bodySmall)
                dashboards.forEach { dashboard ->
                    val accountName = accounts.firstOrNull { it.id == dashboard.brokerAccountId }?.name ?: "Broker tidak diketahui"
                    Card(onClick = { selectedDashboardId = dashboard.id }) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(dashboard.name, style = MaterialTheme.typography.titleSmall)
                                    Text(accountName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selectedDashboardId == dashboard.id) Text("Dipilih", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                Text("Panel pada dashboard terpilih", style = MaterialTheme.typography.titleSmall)
                val selectedPanels = panels.filter { it.dashboardId == selectedDashboardId }.sortedBy { it.sortOrder }
                if (selectedPanels.isEmpty()) Text("Belum ada panel. Tekan Tambah Panel untuk membuat panel pertama.", style = MaterialTheme.typography.bodySmall)
                selectedPanels.forEach { panel ->
                    Card {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                                PanelTypeIcon(panel, modifier = Modifier.padding(9.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(panel.panelName, style = MaterialTheme.typography.titleSmall)
                                Text("${panel.panelType.replace('_', ' ')} · ${panel.publishTopic.ifBlank { "Tanpa publish" }}", style = MaterialTheme.typography.bodySmall)
                                Text("Subscribe: ${panel.subscribeTopic.ifBlank { "Tidak diatur" }}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { resetEditor(panel) }) { Icon(Icons.Default.Edit, contentDescription = "Edit panel") }
                            IconButton(onClick = { onDelete(panel) }) { Icon(Icons.Default.Delete, contentDescription = "Hapus panel") }
                        }
                    }
                }
                OutlinedButton(onClick = { resetEditor() }, enabled = selectedDashboardId != 0L, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null); Text("Tambah Panel")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Tambah Panel" else "Edit Panel") },
            text = {
                Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { typeMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            PanelTypeIcon(panelType)
                            Spacer(Modifier.width(8.dp))
                            Text("Tipe Panel: ${panelType.replace('_', ' ')}")
                        }
                        DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                            panelTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.replace('_', ' ')) },
                                    leadingIcon = { PanelTypeIcon(type) },
                                    onClick = { panelType = type; typeMenu = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(panelName, { panelName = it }, label = { Text("Panel name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(publishTopic, { publishTopic = it }, label = { Text("Topic (Publish)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subscribeTopic, { subscribeTopic = it }, label = { Text("Sub Topic (Subscribe)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(payloadOn, { payloadOn = it }, label = { Text("Payload ON / Value") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(payloadOff, { payloadOff = it }, label = { Text("Payload OFF") }, modifier = Modifier.fillMaxWidth())
                    Box {
                        OutlinedButton(onClick = { formatMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Payload format: $payloadFormat") }
                        DropdownMenu(expanded = formatMenu, onDismissRequest = { formatMenu = false }) {
                            listOf("TEXT", "JSON", "NUMBER").forEach { format -> DropdownMenuItem(text = { Text(format) }, onClick = { payloadFormat = format; formatMenu = false }) }
                        }
                    }
                    OutlinedTextField(configJson, { configJson = it }, label = { Text("Parser / display config JSON") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    error = when {
                        panelName.isBlank() -> "Nama panel wajib diisi"
                        publishTopic.isBlank() && subscribeTopic.isBlank() -> "Isi minimal Topic Publish atau Sub Topic Subscribe"
                        !configJson.trim().startsWith("{") || !configJson.trim().endsWith("}") -> "Config harus berupa objek JSON"
                        else -> null
                    }
                    if (error == null) {
                        val old = editing
                        onSave(MqttDashboardPanelEntity(
                            id = old?.id ?: 0L, dashboardId = selectedDashboardId, panelType = panelType,
                            panelName = panelName.trim(), publishTopic = publishTopic.trim(), subscribeTopic = subscribeTopic.trim(),
                            payloadOn = payloadOn, payloadOff = payloadOff, payloadFormat = payloadFormat,
                            configJson = configJson, sortOrder = old?.sortOrder ?: panels.count { it.dashboardId == selectedDashboardId }
                        ))
                        showEditor = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Batal") } }
        )
    }
}
