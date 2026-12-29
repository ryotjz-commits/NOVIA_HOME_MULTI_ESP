package com.noviahome.multiesp.ui.broker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardEntity

@Composable
fun BrokerAccountManagerDialog(
    accounts: List<MqttBrokerAccountEntity>,
    dashboards: List<MqttDashboardEntity>,
    onDismiss: () -> Unit,
    onAddAccount: (name: String, host: String, port: Int, username: String, password: String, clientId: String, tls: Boolean) -> Unit,
    onAddDashboard: (accountId: Long, name: String) -> Unit,
    onDeleteAccount: (MqttBrokerAccountEntity) -> Unit
) {
    var addAccount by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8883") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var clientId by remember { mutableStateOf("") }
    var tls by remember { mutableStateOf(true) }
    var dashboardFor by remember { mutableStateOf<Long?>(null) }
    var dashboardName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("MQTT Broker Accounts") },
        text = {
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Setiap akun broker memiliki dashboard dan panel yang terpisah.", style = MaterialTheme.typography.bodySmall)
                accounts.forEach { account ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(account.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${account.host}:${account.port} · ${if (account.tls) "TLS" else "TCP"}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { onDeleteAccount(account) }) { Icon(Icons.Default.Delete, contentDescription = "Hapus akun") }
                            }
                            val count = dashboards.count { it.brokerAccountId == account.id }
                            Text("$count dashboard", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { dashboardFor = account.id; dashboardName = "" }) {
                                Icon(Icons.Default.Add, contentDescription = null); Text("Tambah Dashboard")
                            }
                            dashboards.filter { it.brokerAccountId == account.id }.forEach { dash ->
                                Text("• ${dash.name}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                OutlinedButton(onClick = { addAccount = !addAccount }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Dns, contentDescription = null); Text(if (addAccount) "Tutup Form Broker" else "Tambah Akun Broker")
                }
                if (addAccount) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nama akun broker") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(host, { host = it }, label = { Text("Host / Server") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(clientId, { clientId = it }, label = { Text("Client ID (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row { Checkbox(tls, { tls = it }); Text("Gunakan TLS", modifier = Modifier.padding(top = 12.dp)) }
                    Button(onClick = {
                        val p = port.toIntOrNull()
                        error = when {
                            name.isBlank() -> "Nama akun wajib diisi"
                            host.isBlank() -> "Host broker wajib diisi"
                            p == null || p !in 1..65535 -> "Port tidak valid"
                            username.isBlank() -> "Username wajib diisi"
                            password.isBlank() -> "Password wajib diisi"
                            else -> null
                        }
                        if (error == null) {
                            onAddAccount(name.trim(), host.trim(), p!!, username.trim(), password, clientId.trim(), tls)
                            name = ""; host = ""; username = ""; password = ""; clientId = ""; addAccount = false
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Simpan Akun Broker") }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } }
    )
    dashboardFor?.let { accountId ->
        AlertDialog(
            onDismissRequest = { dashboardFor = null },
            title = { Text("Dashboard Baru") },
            text = { OutlinedTextField(dashboardName, { dashboardName = it }, label = { Text("Nama dashboard") }, singleLine = true) },
            confirmButton = { TextButton(onClick = { if (dashboardName.isNotBlank()) onAddDashboard(accountId, dashboardName.trim()); dashboardFor = null }) { Text("Buat") } },
            dismissButton = { TextButton(onClick = { dashboardFor = null }) { Text("Batal") } }
        )
    }
}
