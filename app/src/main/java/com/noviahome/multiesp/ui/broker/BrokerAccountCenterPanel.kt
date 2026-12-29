package com.noviahome.multiesp.ui.broker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardEntity
import com.noviahome.multiesp.MqttDashboardPanelEntity

/** HOME is an account selector, not a device/component dashboard. */
@Composable
fun BrokerAccountCenterPanel(
    accounts: List<MqttBrokerAccountEntity>,
    dashboards: List<MqttDashboardEntity>,
    panels: List<MqttDashboardPanelEntity>,
    connectionStates: Map<Long, String>,
    onOpenAccount: (MqttBrokerAccountEntity) -> Unit,
    onManageAccounts: () -> Unit,
    onImportConfiguration: () -> Unit,
    onExportConfiguration: (MqttBrokerAccountEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Keep the heading on its own full-width row. Placing two intrinsic-width
        // buttons beside a weighted text column caused the heading to collapse on
        // narrow phones (one or two characters per line).
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    "AKUN BROKER",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Pilih koneksi untuk membuka workspace perangkat dan komponennya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onImportConfiguration,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Import JSON", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onManageAccounts,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Tambah", modifier = Modifier.padding(start = 5.dp), maxLines = 1)
                }
            }
        }
        if (accounts.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Belum ada akun broker", style = MaterialTheme.typography.titleMedium)
                    Text("Tambahkan akun MQTT untuk mulai membuat workspace perangkat universal.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onManageAccounts) { Text("Tambah akun broker") }
                }
            }
        } else {
            accounts.forEach { account ->
                val accountDashboards = dashboards.filter { it.brokerAccountId == account.id }
                val dashboardIds = accountDashboards.map { it.id }.toSet()
                val panelCount = panels.count { it.dashboardId in dashboardIds }
                val status = connectionStates[account.id] ?: "DISCONNECTED"
                val connected = status.equals("CONNECTED", true)
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenAccount(account) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(13.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(22.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(account.name, style = MaterialTheme.typography.titleMedium)
                                Text("${account.host}:${account.port} · ${if (account.tls) "TLS aman" else "TCP"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                                color = if (connected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(if (connected) Icons.Default.CheckCircle else Icons.Default.CloudOff, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(if (connected) "Terhubung" else statusLabel(status), style = MaterialTheme.typography.labelSmall, color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccountMetric("Workspace", accountDashboards.size.toString(), Modifier.weight(1f))
                            AccountMetric("Panel", panelCount.toString(), Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalButton(onClick = { onOpenAccount(account) }, modifier = Modifier.weight(1f)) {
                                Text("Buka workspace")
                            }
                            OutlinedButton(onClick = { onExportConfiguration(account) }) { Text("Export") }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun AccountMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun statusLabel(status: String): String = when (status.uppercase()) {
    "DISCONNECTED" -> "Terputus"
    "CONNECTING" -> "Menghubungkan"
    "RECONNECTING" -> "Menyambung ulang"
    "ERROR", "FAILED" -> "Gangguan"
    else -> status.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}
