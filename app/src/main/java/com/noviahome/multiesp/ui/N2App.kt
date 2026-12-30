package com.noviahome.multiesp.ui

import androidx.compose.foundation.*
import androidx.compose.ui.platform.LocalContext
import android.app.TimePickerDialog
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.noviahome.multiesp.data.local.*
import java.util.UUID

@Composable
fun N2App(vm: AppViewModel) {
    val nav = rememberNavController()
    val accounts by vm.accounts.collectAsState()
    val panels by vm.dashboard.collectAsState()
    val logs by vm.logs.collectAsState()
    val values by vm.values.collectAsState()
    var showEditor by remember { mutableStateOf(false) }
    var selectedComponent by remember { mutableStateOf<ComponentEntity?>(null) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                listOf("Dashboard", "Akun", "Log", "Pengaturan").forEachIndexed { index, label ->
                    val selected = nav.currentBackStackEntryAsState().value?.destination?.route == listOf("dashboard", "accounts", "logs", "settings")[index]
                    NavigationBarItem(selected, { nav.navigate(listOf("dashboard", "accounts", "logs", "settings")[index]) { launchSingleTop = true } },
                        icon = { Icon(listOf(Icons.Default.Dashboard, Icons.Default.Cloud, Icons.Default.Terminal, Icons.Default.Settings)[index], null) }, label = { Text(label) })
                }
            }
        },
        floatingActionButton = {
            if (nav.currentBackStackEntryAsState().value?.destination?.route == "dashboard") FloatingActionButton(onClick = { showEditor = true }, containerColor = MaterialTheme.colorScheme.primary) { Icon(Icons.Default.Add, "Tambah panel", tint = Color.White) }
        }
    ) { padding ->
        NavHost(navController = nav, startDestination = "dashboard", modifier = Modifier.padding(padding)) {
            composable("dashboard") {
                DashboardScreen(accounts, panels, values, vm, onAdd = { showEditor = true }, onEdit = { id -> vm.loadComponent(id) { selectedComponent = it; if (it != null) showEditor = true } })
            }
            composable("accounts") { AccountsScreen(accounts, vm.topics.collectAsState().value, vm) }
            composable("logs") { LogsScreen(logs, vm) }
            composable("settings") { SettingsScreen(vm) }
        }
    }
    if (showEditor) ComponentEditorDialog(accounts, vm.topics.collectAsState().value, selectedComponent, onDismiss = { showEditor = false; selectedComponent = null }, onSave = { component, add, size -> vm.saveComponent(component, add, size); showEditor = false; selectedComponent = null })
}

@Composable
private fun DashboardScreen(accounts: List<AccountEntity>, panels: List<PanelWithComponent>, values: Map<String, String>, vm: AppViewModel, onAdd: () -> Unit, onEdit: (String) -> Unit) {
    var accountFilter by remember { mutableStateOf("Semua") }
    val visiblePanels = if (accountFilter == "Semua") panels else panels.filter { it.accountName == accountFilter }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("N2 IOT MQTT", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Smart control, simplified", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { vm.darkMode.value = !vm.darkMode.value }) { Icon(if (vm.darkMode.value) Icons.Default.LightMode else Icons.Default.DarkMode, "Tema") }
        }
        Spacer(Modifier.height(18.dp))
        Text("BROKER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
            (listOf("Semua") + accounts.map { it.name }).forEach { name -> FilterChip(selected = accountFilter == name, onClick = { accountFilter = name }, label = { Text(name) }) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Panel perangkat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${visiblePanels.size} tile", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(12.dp))
        if (visiblePanels.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.Widgets, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp)); Text("Dashboard masih kosong", style = MaterialTheme.typography.titleMedium)
                Text("Tambahkan komponen untuk mulai mengontrol perangkat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp)); Button(onClick = onAdd) { Text("Tambah Panel") }
            }
        } else {
            LazyVerticalGridCompat(visiblePanels, values, vm, onEdit)
        }
    }
}

@Composable
private fun LazyVerticalGridCompat(panels: List<PanelWithComponent>, values: Map<String, String>, vm: AppViewModel, onEdit: (String) -> Unit) {
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(panels.size, key = { panels[it].id }, span = { index ->
            androidx.compose.foundation.lazy.grid.GridItemSpan(if (panels[index].size.startsWith("2x")) maxLineSpan else 1)
        }) { index ->
            val panel = panels[index]
            val value = values[panel.componentId].orEmpty()
            val active = value.isNotBlank() && (value.equals(panel.valueOn, true) || value.equals("true", true) || value.equals("ON", true))
            var menu by remember(panel.id) { mutableStateOf(false) }
            val activeColor = runCatching { Color(android.graphics.Color.parseColor(panel.activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary)
            val numeric = value.toFloatOrNull()
            val tileHeight = when (panel.size) { "1x2", "2x2" -> 210.dp; else -> 164.dp }
            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth().heightIn(min = tileHeight).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = activeColor.copy(alpha = .12f)) {
                            Icon(componentIcon(panel.icon), null, tint = activeColor, modifier = Modifier.padding(8.dp).size(20.dp))
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            if (panel.showLabel) Text(panel.customLabel.ifBlank { panel.componentName }, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(panel.componentType.replace('_',' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Opsi komponen") }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text("Edit konfigurasi") }, onClick = { menu = false; onEdit(panel.componentId) })
                                DropdownMenuItem(text = { Text("Pindah ke atas") }, onClick = { menu = false; vm.movePanel(panel, -1) })
                                DropdownMenuItem(text = { Text("Pindah ke bawah") }, onClick = { menu = false; vm.movePanel(panel, 1) })
                                listOf("1x1", "2x1", "1x2", "2x2").forEach { sz -> DropdownMenuItem(text = { Text("Ukuran $sz") }, onClick = { vm.resizePanel(panel, sz); menu = false }) }
                                DropdownMenuItem(text = { Text("Hapus dari dashboard") }, onClick = { vm.deletePanel(panel.id); menu = false })
                            }
                        }
                    }
                    when (panel.componentType.uppercase()) {
                        "SWITCH", "RELAY" -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (value.isBlank()) "Menunggu status" else if (active) "Aktif" else "Nonaktif", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.weight(1f))
                            Switch(checked = active, onCheckedChange = { vm.toggle(panel.componentId) })
                        }
                        "BUTTON" -> Button(onClick = { vm.publishValue(panel.componentId, panel.payloadOn) }, modifier = Modifier.fillMaxWidth()) { Text("Kirim perintah") }
                        "SLIDER", "DIMMER" -> {
                            val current = numeric ?: panel.minValue
                            Text("${value.ifBlank { "—" }}${panel.unit}", style = MaterialTheme.typography.titleLarge, color = activeColor)
                            var sliderValue by remember(panel.id, value) { mutableFloatStateOf(current.coerceIn(panel.minValue, panel.maxValue.coerceAtLeast(panel.minValue))) }
                            Slider(value = sliderValue, onValueChange = { sliderValue = it }, valueRange = panel.minValue..panel.maxValue.coerceAtLeast(panel.minValue + 0.01f), onValueChangeFinished = { vm.publishValue(panel.componentId, sliderValue.toInt().toString()) })
                        }
                        "GAUGE", "SENSOR" -> {
                            Text("${value.ifBlank { "Menunggu data" }}${if (value.isBlank()) "" else panel.unit}", style = MaterialTheme.typography.headlineSmall, color = activeColor, maxLines = 2)
                            if (numeric != null && panel.maxValue > panel.minValue) LinearProgressIndicator(progress = { ((numeric-panel.minValue)/(panel.maxValue-panel.minValue)).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth(), color = activeColor)
                        }
                        "TEXT_DISPLAY", "TEXT" -> Text(value.ifBlank { "Menunggu data MQTT…" }, style = MaterialTheme.typography.bodyLarge, maxLines = 4)
                        "SCHEDULE" -> Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(value.ifBlank { "Jadwal harian · menunggu status" }, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Aktifkan jadwal", modifier = Modifier.weight(1f))
                                Switch(checked = active, onCheckedChange = { vm.publishScheduleAction(panel.componentId, it) })
                            }
                        }
                        "TIMER" -> Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(value.ifBlank { "Status timer menunggu data MQTT" }, style = MaterialTheme.typography.titleMedium)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(onClick = { vm.publishTimerAction(panel.componentId, "start") }, modifier = Modifier.weight(1f)) { Text("Mulai") }
                                OutlinedButton(onClick = { vm.publishTimerAction(panel.componentId, "pause") }, modifier = Modifier.weight(1f)) { Text("Jeda") }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { vm.publishTimerAction(panel.componentId, "resume") }, modifier = Modifier.weight(1f)) { Text("Lanjut") }
                                OutlinedButton(onClick = { vm.publishTimerAction(panel.componentId, "cancel") }, modifier = Modifier.weight(1f)) { Text("Batal") }
                            }
                        }
                        "COLOR_PICKER", "RGB" -> Text(value.ifBlank { "Menunggu data warna" }, style = MaterialTheme.typography.titleMedium, color = activeColor)
                        "ROOM", "FLOOR", "GROUP" -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.MeetingRoom, null, tint = activeColor); Spacer(Modifier.width(8.dp)); Text(value.ifBlank { "Area / grup" }) }
                        else -> Text(value.ifBlank { "Menunggu data MQTT…" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (panel.showValue && panel.componentType !in listOf("SLIDER", "DIMMER", "GAUGE", "SENSOR", "TEXT_DISPLAY", "TEXT", "TIMER", "SCHEDULE", "COLOR_PICKER", "RGB")) {
                        Text("Nilai: ${value.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun componentIcon(key: String) = when (key.lowercase()) {
    "power", "relay", "switch" -> Icons.Default.PowerSettingsNew
    "thermostat", "temperature" -> Icons.Default.Thermostat
    "light", "lightbulb" -> Icons.Default.Lightbulb
    "sensors", "sensor" -> Icons.Default.Sensors
    "settings" -> Icons.Default.Settings
    "timer", "schedule" -> Icons.Default.Timer
    "widgets", "devices" -> Icons.Default.Widgets
    else -> Icons.Default.Widgets
}

@Composable
private fun AccountsScreen(accounts: List<AccountEntity>, topics: List<TopicGroupEntity>, vm: AppViewModel) {
    var dialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }; var host by remember { mutableStateOf("") }; var port by remember { mutableStateOf("8883") }; var username by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var websocket by remember { mutableStateOf(false) }; var tls by remember { mutableStateOf(true) }; var topicAccount by remember { mutableStateOf<AccountEntity?>(null) }; var topicName by remember { mutableStateOf("") }; var topicBase by remember { mutableStateOf("") }; var topicSaving by remember { mutableStateOf(false) }; var topicError by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Akun / Broker", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        if (accounts.isEmpty()) Text("Belum ada akun MQTT.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(accounts) { account ->
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(account.name, fontWeight = FontWeight.SemiBold); Text("${account.host}:${account.port}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall) }
                            Text(account.status, color = if (account.status == "CONNECTED") Color(0xFF2E9D69) else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(onClick = { if (account.status == "CONNECTED") vm.disconnect(account) else vm.connect(account) }) { Text(if (account.status == "CONNECTED") "Disconnect" else "Connect") }
                            OutlinedButton(onClick = { topicAccount = account; topicName = ""; topicBase = ""; topicError = null; topicSaving = false }) { Text("Tambah Topic Group") }
                        }
                        topics.filter { it.accountId == account.id }.forEach { topic -> Text("• ${topic.name}  ·  ${topic.baseTopic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f)); Button(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Tambah Akun") }
    }
    if (dialog) AlertDialog(onDismissRequest = { dialog = false }, title = { Text("Akun MQTT baru") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nama akun") }, singleLine = true)
            OutlinedTextField(host, { host = it }, label = { Text("Host broker") }, singleLine = true)
            OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true)
            OutlinedTextField(username, { username = it }, label = { Text("Username broker (opsional)") }, singleLine = true)
            OutlinedTextField(password, { password = it }, label = { Text("Password broker (opsional)") }, singleLine = true)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("TLS / SSL", modifier = Modifier.weight(1f)); Switch(tls, { tls = it }); }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("MQTT over WebSocket", modifier = Modifier.weight(1f)); Switch(websocket, { websocket = it }); }
            Text("EMQX N2 Smart menggunakan MQTT TLS port 8883. Sesuaikan dengan broker yang dipakai.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton(onClick = { if (name.isNotBlank() && host.isNotBlank()) vm.saveAccount(name, host, port.toIntOrNull() ?: if (websocket) { if (tls) 443 else 80 } else { if (tls) 8883 else 1883 }, username, password, websocket, tls); dialog = false }) { Text("Simpan") } }, dismissButton = { TextButton(onClick = { dialog = false }) { Text("Batal") } })
    topicAccount?.let { account ->
        AlertDialog(
            onDismissRequest = { if (!topicSaving) topicAccount = null },
            title = { Text("Topic Group baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Broker: ${account.name}", style = MaterialTheme.typography.labelMedium)
                    OutlinedTextField(
                        value = topicName,
                        onValueChange = { topicName = it; topicError = null },
                        label = { Text("Nama group") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), enabled = !topicSaving
                    )
                    OutlinedTextField(
                        value = topicBase,
                        onValueChange = { topicBase = it; topicError = null },
                        label = { Text("Base topic MQTT") }, singleLine = true,
                        placeholder = { Text("contoh: novia/esp1") },
                        supportingText = { Text("Tanpa wildcard + atau #. Topic lengkap diatur pada masing-masing komponen.") },
                        modifier = Modifier.fillMaxWidth(), enabled = !topicSaving
                    )
                    topicError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (topicSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(enabled = !topicSaving, onClick = {
                    val n = topicName.trim(); val b = topicBase.trim().trim('/')
                    when {
                        n.isBlank() -> topicError = "Nama Topic Group wajib diisi."
                        b.isBlank() -> topicError = "Base topic wajib diisi."
                        else -> {
                            topicSaving = true
                            vm.saveTopic(TopicGroupEntity(UUID.randomUUID().toString(), account.id, n, b)) { result ->
                                topicSaving = false
                                result.onSuccess { saved ->
                                    // Close only after repository has read the committed row back.
                                    topicAccount = null
                                    topicName = ""
                                    topicBase = ""
                                    topicError = null
                                }.onFailure { error ->
                                    topicError = error.message?.takeIf { it.isNotBlank() }
                                        ?: "Gagal menyimpan Topic Group. Periksa akun dan database, lalu coba lagi."
                                }
                            }
                        }
                    }
                }) { Text(if (topicSaving) "Menyimpan…" else "Simpan") }
            },
            dismissButton = { TextButton(enabled = !topicSaving, onClick = { topicAccount = null }) { Text("Batal") } }
        )
    }
}

@Composable
private fun LogsScreen(logs: List<MqttLogEntity>, vm: AppViewModel) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Log MQTT", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); TextButton(onClick = vm::clearLogs) { Text("Clear") } }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(logs) { log -> Card(shape = RoundedCornerShape(14.dp)) { Column(Modifier.padding(12.dp)) {
                Text("${log.direction} · ${log.accountName} · ${log.topic}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                Text(log.payload, style = MaterialTheme.typography.bodySmall)
                Text(java.text.DateFormat.getTimeInstance().format(java.util.Date(log.timestamp)), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            } } }
        }
    }
}

@Composable
private fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    var notice by remember { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportJson { json -> runCatching { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) } }.onSuccess { notice = "Backup berhasil disimpan" }.onFailure { notice = "Gagal menyimpan: ${it.message}" } }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("File tidak dapat dibaca") }.onSuccess { json -> vm.importJson(json) { result -> notice = result.fold({ "Restore berhasil" }, { "Restore gagal: ${it.message}" }) } }.onFailure { notice = "Gagal membaca: ${it.message}" }
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Tema", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) { Text("Mode gelap", modifier = Modifier.weight(1f)); Switch(vm.darkMode.value, { vm.darkMode.value = it }) }
        Text("Warna aksen", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Cyan", "Lime", "Magenta", "Orange", "Purple").forEach { FilterChip(vm.accent.value == it, { vm.accent.value = it }, label = { Text(it) }) } }
        HorizontalDivider()
        Text("Backup & Restore", style = MaterialTheme.typography.titleMedium)
        Text("Ekspor atau pulihkan akun, topic group, komponen, dan susunan tile dalam satu file JSON.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { exportLauncher.launch("N2IotMqtt-backup.json") }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FileUpload, null); Spacer(Modifier.width(8.dp)); Text("Export konfigurasi JSON") }
        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(8.dp)); Text("Import / Restore JSON") }
        if (notice.isNotBlank()) Text(notice, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ComponentEditorDialog(accounts: List<AccountEntity>, topics: List<TopicGroupEntity>, existing: ComponentEntity?, onDismiss: () -> Unit, onSave: (ComponentEntity, Boolean, String) -> Unit) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var type by remember { mutableStateOf(existing?.type ?: "TEXT_DISPLAY") }
    var pub by remember { mutableStateOf(existing?.publishTopic.orEmpty()) }
    var sub by remember { mutableStateOf(existing?.subscribeTopic.orEmpty()) }
    var onPayload by remember { mutableStateOf(existing?.payloadOn ?: "") }
    var offPayload by remember { mutableStateOf(existing?.payloadOff ?: "") }
    var jsonPath by remember { mutableStateOf(existing?.jsonPath.orEmpty()) }
    var valueOn by remember { mutableStateOf(existing?.valueOn ?: "1") }
    var valueOff by remember { mutableStateOf(existing?.valueOff ?: "0") }
    var icon by remember { mutableStateOf(existing?.icon ?: "widgets") }
    var activeColor by remember { mutableStateOf(existing?.colorActive ?: "#00BCD4") }
    var minValue by remember { mutableStateOf((existing?.minValue ?: 0f).toString()) }
    var maxValue by remember { mutableStateOf((existing?.maxValue ?: 100f).toString()) }
    var unit by remember { mutableStateOf(existing?.unit.orEmpty()) }
    var qos by remember { mutableStateOf((existing?.qos ?: 0).toString()) }
    var retained by remember { mutableStateOf(existing?.retained ?: false) }
    var size by remember { mutableStateOf("1x1") }
    var addToDashboard by remember { mutableStateOf(existing == null) }
    var topicId by remember { mutableStateOf(existing?.topicGroupId ?: topics.firstOrNull()?.id.orEmpty()) }
    var topicMenu by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val initialCommand = remember(existing?.id) { runCatching { JSONObject(existing?.payloadOn.orEmpty()) }.getOrNull() }
    var channel by remember { mutableIntStateOf(initialCommand?.optInt("channel", 1)?.coerceIn(1, 4) ?: 1) }
    var timerMinutes by remember { mutableStateOf(((initialCommand?.optLong("durationMs", 60000L) ?: 60000L) / 60000L).toString()) }
    var timerSeconds by remember { mutableStateOf((((initialCommand?.optLong("durationMs", 60000L) ?: 60000L) / 1000L) % 60L).toString()) }
    var timerTargetOn by remember { mutableStateOf(run {
        val target = initialCommand?.opt("target")
        target == null || target == JSONObject.NULL || target == true || target.toString() == "1"
    }) }
    var scheduleEnabled by remember { mutableStateOf(runCatching { JSONObject(existing?.payloadOn.orEmpty()).optBoolean("enabled", true) }.getOrDefault(true)) }
    var scheduleOn by remember { mutableStateOf(runCatching { val n = JSONObject(existing?.payloadOn.orEmpty()).optInt("onMinute", 480); "%02d:%02d".format(n / 60, n % 60) }.getOrDefault("08:00")) }
    var scheduleOff by remember { mutableStateOf(runCatching { val n = JSONObject(existing?.payloadOn.orEmpty()).optInt("offMinute", 1320); "%02d:%02d".format(n / 60, n % 60) }.getOrDefault("22:00")) }
    val context = LocalContext.current
    val colorOptions = listOf("#00BCD4", "#A3E635", "#E879F9", "#FB923C", "#A78BFA")
    val needsPublish = type in listOf("SWITCH", "RELAY", "BUTTON", "SLIDER", "DIMMER", "COLOR_PICKER", "RGB", "TIMER", "SCHEDULE")
    val needsSubscribe = type !in listOf("ROOM", "FLOOR", "GROUP")

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (existing == null) "Buat komponen" else "Edit komponen", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Atur tampilan dan komunikasi MQTT secara manual", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Tutup") }
                }
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = runCatching { Color(android.graphics.Color.parseColor(activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary).copy(alpha = .12f))) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(when (type) { "SLIDER", "DIMMER" -> Icons.Default.Tune; "GAUGE", "SENSOR" -> Icons.Default.Speed; "TIMER", "SCHEDULE" -> Icons.Default.Timer; "ROOM", "FLOOR", "GROUP" -> Icons.Default.MeetingRoom; "BUTTON" -> Icons.Default.TouchApp; else -> Icons.Default.Widgets }, null, Modifier.size(34.dp), tint = runCatching { Color(android.graphics.Color.parseColor(activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(12.dp))
                            Column { Text(name.ifBlank { "Preview komponen" }, fontWeight = FontWeight.SemiBold); Text("${type.replace('_',' ')} · $size", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                    Text("IDENTITAS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(name, { name = it; error = "" }, label = { Text("Nama komponen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Box {
                        OutlinedButton(onClick = { topicMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(topics.firstOrNull { it.id == topicId }?.name ?: "Pilih Topic Group", modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(topicMenu, { topicMenu = false }) { topics.forEach { t -> DropdownMenuItem(text = { Text(t.name) }, onClick = { topicId = t.id; topicMenu = false }) } }
                    }
                    Box {
                        OutlinedButton(onClick = { typeMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Jenis: ${type.replace('_',' ')}", modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(typeMenu, { typeMenu = false }) { listOf("SWITCH", "RELAY", "BUTTON", "SLIDER", "DIMMER", "GAUGE", "SENSOR", "TEXT_DISPLAY", "COLOR_PICKER", "RGB", "TIMER", "SCHEDULE", "ROOM", "FLOOR", "GROUP").forEach { t -> DropdownMenuItem(text = { Text(t.replace('_',' ')) }, onClick = { type = t; typeMenu = false }) } }
                    }
                    Text("TAMPILAN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Ikon", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) { listOf("widgets", "power", "sensors", "thermostat", "light", "settings", "timer", "devices").forEach { key -> FilterChip(icon == key, { icon = key }, label = { Text(key) }) } }
                    Text("Warna aktif", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { colorOptions.forEach { c -> FilterChip(activeColor == c, { activeColor = c }, label = { Text("●") }) } }
                    Text("KOMUNIKASI MQTT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(pub, { pub = it.trim(); error = "" }, label = { Text("Publish Topic (opsional untuk sensor)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sub, { sub = it.trim(); error = "" }, label = { Text("Subscribe Topic (opsional untuk tombol) ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (needsPublish && type == "TIMER") {
                        Text("Gunakan topic novia/{deviceId}/cmd/timer. Durasi 1 detik sampai 7 hari.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Channel", modifier = Modifier.weight(1f))
                            (1..4).forEach { n -> FilterChip(channel == n, { channel = n }, label = { Text("$n") }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(timerMinutes, { timerMinutes = it.filter(Char::isDigit).take(5) }, label = { Text("Menit") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(timerSeconds, { timerSeconds = it.filter(Char::isDigit).take(2) }, label = { Text("Detik") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Target setelah timer", modifier = Modifier.weight(1f)); FilterChip(timerTargetOn, { timerTargetOn = true }, label = { Text("ON") }); FilterChip(!timerTargetOn, { timerTargetOn = false }, label = { Text("OFF") }) }
                    } else if (needsPublish && type == "SCHEDULE") {
                        Text("Gunakan topic novia/{deviceId}/cmd/schedule. Jadwal berulang setiap hari, memakai waktu NTP lokal, dan mendukung rentang melewati tengah malam.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Channel", modifier = Modifier.weight(1f)); (1..4).forEach { n -> FilterChip(channel == n, { channel = n }, label = { Text("$n") }) } }
                        OutlinedButton(onClick = { val parts = scheduleOn.split(":"); TimePickerDialog(context, { _, h, m -> scheduleOn = "%02d:%02d".format(h, m) }, parts[0].toIntOrNull() ?: 8, parts[1].toIntOrNull() ?: 0, true).show() }, modifier = Modifier.fillMaxWidth()) { Text("Waktu ON  $scheduleOn") }
                        OutlinedButton(onClick = { val parts = scheduleOff.split(":"); TimePickerDialog(context, { _, h, m -> scheduleOff = "%02d:%02d".format(h, m) }, parts[0].toIntOrNull() ?: 22, parts[1].toIntOrNull() ?: 0, true).show() }, modifier = Modifier.fillMaxWidth()) { Text("Waktu OFF  $scheduleOff") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Jadwal aktif", modifier = Modifier.weight(1f)); Switch(scheduleEnabled, { scheduleEnabled = it }) }
                    } else if (needsPublish) {
                        Text("Payload dikirim persis seperti teks di bawah. Sesuaikan dengan format command firmware.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(onPayload, { onPayload = it }, label = { Text("Payload aksi / ON") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        if (type in listOf("SWITCH", "RELAY")) OutlinedTextField(offPayload, { offPayload = it }, label = { Text("Payload OFF / aksi kedua") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    if (needsSubscribe) {
                        OutlinedTextField(jsonPath, { jsonPath = it }, label = { Text("JSONPath nilai, contoh $.ch1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(valueOn, { valueOn = it }, label = { Text("Nilai ON") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(valueOff, { valueOff = it }, label = { Text("Nilai OFF") }, modifier = Modifier.weight(1f))
                        }
                    }
                    if (type in listOf("SLIDER", "DIMMER", "GAUGE", "SENSOR")) {
                        Text("Rentang tampilan", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(minValue, { minValue = it }, label = { Text("Min") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(maxValue, { maxValue = it }, label = { Text("Maks") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(qos, { qos = it.filter(Char::isDigit).take(1) }, label = { Text("QoS 0–2") }, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        Text("Retained")
                        Switch(retained, { retained = it })
                    }
                    Text("LAYOUT DASHBOARD", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("1x1", "2x1", "1x2", "2x2").forEach { sz -> FilterChip(size == sz, { size = sz }, label = { Text(sz) }) } }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(addToDashboard, { addToDashboard = it }); Text("Tampilkan di dashboard") }
                    if (topics.isEmpty()) Text("Buat Topic Group terlebih dahulu.", color = MaterialTheme.colorScheme.error)
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Batal") }
                    Button(onClick = {
                        when {
                            name.isBlank() -> error = "Nama komponen wajib diisi."
                            topicId.isBlank() -> error = "Pilih Topic Group terlebih dahulu."
                            needsPublish && pub.isBlank() -> error = "Publish Topic wajib diisi untuk jenis komponen ini."
                            needsSubscribe && sub.isBlank() -> error = "Subscribe Topic wajib diisi untuk jenis komponen ini."
                            type == "TIMER" && ((timerMinutes.toLongOrNull() ?: -1L) < 0L || (timerSeconds.toLongOrNull() ?: -1L) !in 0L..59L || ((timerMinutes.toLongOrNull() ?: 0L) * 60L + (timerSeconds.toLongOrNull() ?: 0L)) !in 1L..604800L) -> error = "Durasi timer harus 1 detik sampai 7 hari."
                            type == "SCHEDULE" && (scheduleOn.toMinuteOfDay() == null || scheduleOff.toMinuteOfDay() == null) -> error = "Waktu jadwal tidak valid."
                            minValue.toFloatOrNull() == null || maxValue.toFloatOrNull() == null -> error = "Nilai minimum dan maksimum harus berupa angka."
                            (minValue.toFloatOrNull() ?: 0f) >= (maxValue.toFloatOrNull() ?: 100f) -> error = "Nilai maksimum harus lebih besar dari minimum."
                            else -> {
                                val id = existing?.id ?: UUID.randomUUID().toString()
                                val finalOn = when (type) {
                                    "TIMER" -> JSONObject().put("channel", channel).put("action", "start").put("durationMs", ((timerMinutes.toLongOrNull() ?: 0L) * 60L + (timerSeconds.toLongOrNull() ?: 0L)) * 1000L).put("target", if (timerTargetOn) 1 else 0).toString()
                                    "SCHEDULE" -> JSONObject().put("channel", channel).put("enabled", scheduleEnabled).put("onMinute", scheduleOn.toMinuteOfDay()).put("offMinute", scheduleOff.toMinuteOfDay()).toString()
                                    else -> onPayload
                                }
                                val finalOff = if (type == "TIMER") JSONObject().put("channel", channel).put("action", "cancel").toString() else if (type == "SCHEDULE") JSONObject().put("channel", channel).put("enabled", false).put("onMinute", scheduleOn.toMinuteOfDay()).put("offMinute", scheduleOff.toMinuteOfDay()).toString() else offPayload
                                val finalPath = when (type) { "TIMER" -> "\$.channels[${channel - 1}].remainingMs"; "SCHEDULE" -> "\$.channels[${channel - 1}].scheduleEnabled"; else -> jsonPath.trim() }
                                onSave(ComponentEntity(id, topicId, name.trim(), type, pub.trim(), sub.trim(), finalOn, finalOff, if (type in listOf("TIMER", "SCHEDULE") || finalOn.trim().startsWith("{") || finalOff.trim().startsWith("{")) "JSON" else "RAW_TEXT", finalPath, valueOn, valueOff, minValue.toFloatOrNull() ?: 0f, maxValue.toFloatOrNull() ?: 100f, unit, qos.toIntOrNull()?.coerceIn(0, 2) ?: 0, retained, icon, activeColor), addToDashboard, size)
                            }
                        }
                    }, modifier = Modifier.weight(1f)) { Text("Simpan komponen") }
                }
            }
        }
    }
}


private fun String.toMinuteOfDay(): Int? {
    val parts = split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    return if (h in 0..23 && m in 0..59) h * 60 + m else null
}
