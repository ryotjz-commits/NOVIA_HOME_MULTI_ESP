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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text("BROKER ACCOUNT CENTER", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text("Pilih akun MQTT untuk membuka workspace-nya.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onImportConfiguration) { Text("Import JSON") }
                FilledTonalButton(onClick = onManageAccounts) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Tambah", modifier = Modifier.padding(start = 5.dp))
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
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.padding(start = 10.dp)) {
                                    Text(account.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${account.host}:${account.port} · ${if (account.tls) "TLS" else "TCP"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(if (connected) "CONNECTED" else status, style = MaterialTheme.typography.labelSmall, color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${accountDashboards.size} workspace · $panelCount binding/panel", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Buka workspace →", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            OutlinedButton(onClick = { onExportConfiguration(account) }) { Text("Export JSON") }
                        }
                    }
                }
            }
        }
    }
}
