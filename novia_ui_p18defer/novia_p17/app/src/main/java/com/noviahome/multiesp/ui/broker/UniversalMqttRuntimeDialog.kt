package com.noviahome.multiesp.ui.broker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity
import com.noviahome.multiesp.protocol.UniversalMqttRuntime
import com.noviahome.multiesp.ui.dashboard.PanelTypeIcon
import kotlinx.coroutines.launch

@Composable
fun UniversalMqttRuntimeDialog(
    accounts: List<MqttBrokerAccountEntity>,
    dashboards: List<MqttDashboardEntity>,
    panels: List<MqttDashboardPanelEntity>,
    runtime: UniversalMqttRuntime,
    initialAccountId: Long? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val connections by runtime.connectionStates.collectAsState()
    val messages by runtime.messages.collectAsState()
    val decodedValues by runtime.decodedValues.collectAsState()
    val diagnostics by runtime.diagnostics.collectAsState()
    val diagnosticEvents by runtime.diagnosticEvents.collectAsState()
    val commandTraces by runtime.commandTraces.collectAsState()
    var dashboardId by remember(dashboards, initialAccountId) { mutableLongStateOf(dashboards.firstOrNull { it.brokerAccountId == initialAccountId }?.id ?: dashboards.firstOrNull()?.id ?: 0L) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val dashboard = dashboards.firstOrNull { it.id == dashboardId }
    val account = accounts.firstOrNull { it.id == dashboard?.brokerAccountId }
    val dashboardPanels = panels.filter { it.dashboardId == dashboardId }
    // A broker may own multiple dashboards; all their subscriptions share one session.
    val accountDashboardIds = dashboards
        .filter { it.brokerAccountId == account?.id }
        .map { it.id }
        .toSet()
    val accountPanels = panels.filter { it.dashboardId in accountDashboardIds }
    fun topicMatches(filter: String, topic: String): Boolean {
        val f = filter.split('/')
        val t = topic.split('/')
        var i = 0
        while (i < f.size) {
            if (f[i] == "#") return i == f.lastIndex
            if (i >= t.size || (f[i] != "+" && f[i] != t[i])) return false
            i++
        }
        return i == t.size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(account?.let { "Workspace · ${it.name}" } ?: "Workspace MQTT") },
        text = {
            Column(Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kelola koneksi akun, dashboard, binding topic, dan lalu lintas MQTT pada workspace broker ini.", style = MaterialTheme.typography.bodySmall)
                dashboards.forEach { item ->
                    FilterChip(selected = dashboardId == item.id, onClick = { dashboardId = item.id }, label = {
                        Text("${item.name} · ${accounts.firstOrNull { a -> a.id == item.brokerAccountId }?.name ?: "Broker"}")
                    })
                }
                if (account != null) {
                    val state = connections[account.id] ?: "BELUM TERHUBUNG"
                    Text("Broker: ${account.name}", style = MaterialTheme.typography.titleSmall)
                    Text("Status: $state", color = if (state == "CONNECTED") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !busy, onClick = {
                            scope.launch {
                                busy = true
                                runtime.connect(account, accountPanels).onSuccess { feedback = "Broker terhubung; topic dari seluruh dashboard akun telah didaftarkan." }
                                    .onFailure { feedback = "Gagal terhubung: ${it.message}" }
                                busy = false
                            }
                        }) { Text(if (busy) "Menghubungkan…" else "Connect") }
                        OutlinedButton(onClick = { scope.launch { runtime.disconnect(account.id); feedback = "Broker diputus." } }) { Text("Disconnect") }
                    }
                } else Text("Belum ada akun broker untuk dashboard ini.")
                feedback?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
                HorizontalDivider()
                Text("Runtime Diagnostics", style = MaterialTheme.typography.titleSmall)
                if (account != null) {
                    val diag = diagnostics[account.id] ?: UniversalMqttRuntime.BrokerDiagnostics()
                    Text("Subscription: ${diag.activeTopics.size} aktif / ${diag.desiredTopics.size} diinginkan", style = MaterialTheme.typography.bodySmall)
                    Text("RX ${diag.receivedMessages} · Decode ${diag.decodedValues} · Tidak cocok ${diag.unmatchedMessages} · Ditolak ${diag.telemetryRejected}", style = MaterialTheme.typography.bodySmall)
                    Text("Subscribe error ${diag.subscribeErrors} · Unsubscribe error ${diag.unsubscribeErrors}", style = MaterialTheme.typography.bodySmall)
                    Text("Publish sukses ${diag.publishSuccess} · gagal ${diag.publishErrors}", style = MaterialTheme.typography.bodySmall)
                    diag.lastError?.let { Text("Error terakhir: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (diag.activeTopics.isNotEmpty()) {
                        Text("Topic aktif", style = MaterialTheme.typography.labelMedium)
                        diag.activeTopics.sorted().forEach { topic -> Text("• $topic", style = MaterialTheme.typography.bodySmall) }
                    }
                    val recentCommands = commandTraces.filter { it.accountId == account.id }.takeLast(10).asReversed()
                    if (recentCommands.isNotEmpty()) {
                        Text("Command lifecycle", style = MaterialTheme.typography.labelMedium)
                        recentCommands.forEach { command ->
                            Text("${command.state} · ${command.commandId.take(8)} · ${command.topic}", style = MaterialTheme.typography.labelSmall)
                            Text(command.detail, style = MaterialTheme.typography.bodySmall,
                                color = when (command.state) {
                                    "FAILED", "TIMEOUT" -> MaterialTheme.colorScheme.error
                                    "ACKNOWLEDGED" -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                })
                        }
                    }
                    val recentDiagnostics = diagnosticEvents.filter { it.accountId == account.id }.takeLast(12).asReversed()
                    if (recentDiagnostics.isNotEmpty()) {
                        Text("Log terbaru", style = MaterialTheme.typography.labelMedium)
                        recentDiagnostics.forEach { event ->
                            Text("${event.severity} · ${event.action}${event.topic?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.labelSmall)
                            Text(event.detail, style = MaterialTheme.typography.bodySmall, color = if (event.severity == "ERROR") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else Text("Pilih broker untuk melihat diagnostik runtime.", style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text("Panel Dashboard", style = MaterialTheme.typography.titleSmall)
                dashboardPanels.forEach { panel ->
                    val latest = messages.lastOrNull { it.accountId == account?.id && topicMatches(panel.subscribeTopic, it.topic) }
                    val decoded = decodedValues.lastOrNull { it.accountId == account?.id && it.panelId == panel.id }
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                                    PanelTypeIcon(panel, modifier = Modifier.padding(9.dp))
                                }
                                Column {
                                    Text(panel.panelName, style = MaterialTheme.typography.titleSmall)
                                    Text(panel.panelType.replace('_', ' '), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (panel.subscribeTopic.isNotBlank()) {
                                Text("RX: ${latest?.payload ?: "Menunggu data dari ${panel.subscribeTopic}"}", style = MaterialTheme.typography.bodySmall)
                                if (decoded != null) {
                                    Text("Nilai: ${decoded.componentKey} = ${decoded.value}${decoded.unit}",
                                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (panel.publishTopic.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (panel.panelType in listOf("SWITCH", "BUTTON")) {
                                        Button(enabled = account != null, onClick = {
                                            scope.launch { runtime.publish(account!!.id, panel.publishTopic, panel.payloadOn).onFailure { feedback = "Publish gagal: ${it.message}" }.onSuccess { feedback = "Payload ON terkirim." } }
                                        }) { Text("ON / Kirim") }
                                        if (panel.panelType == "SWITCH") OutlinedButton(enabled = account != null, onClick = {
                                            scope.launch { runtime.publish(account!!.id, panel.publishTopic, panel.payloadOff).onFailure { feedback = "Publish gagal: ${it.message}" }.onSuccess { feedback = "Payload OFF terkirim." } }
                                        }) { Text("OFF") }
                                    } else {
                                        OutlinedButton(enabled = account != null, onClick = {
                                            scope.launch { runtime.publish(account!!.id, panel.publishTopic, panel.payloadOn).onFailure { feedback = "Publish gagal: ${it.message}" }.onSuccess { feedback = "Payload terkirim." } }
                                        }) { Text("Kirim Value") }
                                    }
                                }
                            }
                        }
                    }
                }
                if (dashboardPanels.isEmpty()) Text("Belum ada panel pada dashboard ini.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
}
