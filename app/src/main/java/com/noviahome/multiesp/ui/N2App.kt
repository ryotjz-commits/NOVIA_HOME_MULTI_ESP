package com.noviahome.multiesp.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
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
    // Geser tile ke atas/bawah untuk mengubah urutan; ukuran dapat diubah dari menu tile.
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(panels.size, span = { index -> androidx.compose.foundation.lazy.grid.GridItemSpan(if (panels[index].size.startsWith("2x")) 2 else 1) }) { index ->
            val panel = panels[index]
            val value = values[panel.componentId].orEmpty()
            val active = value.isNotBlank() && (value.equals(panel.valueOn, true) || value.equals("true", true) || value.equals("ON", true))
            var dragY by remember(panel.id) { mutableFloatStateOf(0f) }
            var menu by remember(panel.id) { mutableStateOf(false) }
            val activeColor = runCatching { Color(android.graphics.Color.parseColor(panel.activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary)
            val numeric = value.toFloatOrNull()
            Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.pointerInput(panel.id, panels.size) { detectDragGestures(onDrag = { change, amount -> change.consume(); dragY += amount.y }, onDragEnd = { if (dragY < -24f) vm.movePanel(panel, -1) else if (dragY > 24f) vm.movePanel(panel, 1); dragY = 0f }) }) {
                Column(Modifier.fillMaxWidth().height(if (panel.size == "1x2" || panel.size == "2x2") 190.dp else 154.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(componentIcon(panel.icon), null, tint = activeColor, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            if (panel.showLabel) Text(panel.customLabel.ifBlank { panel.componentName }, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(panel.componentType.replace('_',' '), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box { IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Opsi komponen") }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text("Edit konfigurasi") }, onClick = { menu = false; onEdit(panel.componentId) })
                                DropdownMenuItem(text = { Text("Hapus dari dashboard") }, onClick = { vm.deletePanel(panel.id); menu = false })
                                listOf("1x1", "2x1", "1x2", "2x2").forEach { sz -> DropdownMenuItem(text = { Text("Ukuran $sz") }, onClick = { vm.resizePanel(panel, sz); menu = false }) }
                            }
                        }
                    }
                    when (panel.componentType.uppercase()) {
                        "SWITCH", "RELAY" -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(componentIcon(panel.icon), null, tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.weight(1f)); Switch(checked = active, onCheckedChange = { vm.toggle(panel.componentId) })
                        }
                        "BUTTON" -> Button(onClick = { vm.publishValue(panel.componentId, panel.payloadOn) }, modifier = Modifier.fillMaxWidth()) { Text("Kirim perintah") }
                        "SLIDER", "DIMMER" -> {
                            val current = numeric ?: panel.minValue
                            Text("${value.ifBlank { "—" }}${panel.unit}", style = MaterialTheme.typography.titleLarge, color = activeColor)
                            var sliderValue by remember(panel.id, value) { mutableFloatStateOf(current.coerceIn(panel.minValue, panel.maxValue)) }
                            Slider(value = sliderValue, onValueChange = { sliderValue = it }, valueRange = panel.minValue..panel.maxValue.coerceAtLeast(panel.minValue + 0.01f), onValueChangeFinished = { vm.publishValue(panel.componentId, sliderValue.toInt().toString()) })
                        }
                        "GAUGE", "SENSOR" -> {
                            Text("${value.ifBlank { "Menunggu data" }}${if (value.isBlank()) "" else panel.unit}", style = MaterialTheme.typography.headlineSmall, color = activeColor)
                            if (numeric != null && panel.maxValue > panel.minValue) LinearProgressIndicator(progress = { ((numeric-panel.minValue)/(panel.maxValue-panel.minValue)).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth(), color = activeColor)
                        }
                        "TEXT_DISPLAY", "TEXT" -> Text(value.ifBlank { "Menunggu data MQTT…" }, style = MaterialTheme.typography.bodyLarge, maxLines = 3)
                        "TIMER" -> Column { Text(value.ifBlank { "Belum ada status timer" }, style = MaterialTheme.typography.titleMedium); OutlinedButton(onClick = { vm.publishValue(panel.componentId, panel.payloadOn) }) { Text("Mulai") } }
                        "COLOR_PICKER", "RGB" -> Text(value.ifBlank { "Warna belum diterima" }, style = MaterialTheme.typography.titleMedium, color = activeColor)
                        "ROOM", "FLOOR", "GROUP" -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.MeetingRoom, null, tint = activeColor); Spacer(Modifier.width(8.dp)); Text(value.ifBlank { "Area / grup" }) }
                        else -> Text(value.ifBlank { "Menunggu data MQTT…" }, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (panel.showValue && panel.componentType !in listOf("SLIDER", "DIMMER", "GAUGE", "SENSOR", "TEXT_DISPLAY", "TEXT", "TIMER", "COLOR_PICKER", "RGB")) Text("Status: ${value.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    "timer" -> Icons.Default.Timer
    "widgets", "devices" -> Icons.Default.Widgets
    else -> Icons.Default.Widgets
}

@Composable
private fun AccountsScreen(accounts: List<AccountEntity>, topics: List<TopicGroupEntity>, vm: AppViewModel) {
    var dialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }; var host by remember { mutableStateOf("") }; var port by remember { mutableStateOf("8883") }; var username by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var websocket by remember { mutableStateOf(false) }; var tls by remember { mutableStateOf(true) }; var topicAccount by remember { mutableStateOf<AccountEntity?>(null) }; var topicName by remember { mutableStateOf("") }; var topicBase by remember { mutableStateOf("") }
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
                            OutlinedButton(onClick = { topicAccount = account; topicName = ""; topicBase = "" }) { Text("Tambah Topic Group") }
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
    topicAccount?.let { account -> AlertDialog(onDismissRequest = { topicAccount = null }, title = { Text("Topic Group baru") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Broker: ${account.name}")
        OutlinedTextField(topicName, { topicName = it }, label = { Text("Nama group") }, singleLine = true)
        OutlinedTextField(topicBase, { topicBase = it }, label = { Text("Base topic MQTT") }, singleLine = true, placeholder = { Text("contoh: n2/device01") })
    } }, confirmButton = { TextButton(onClick = { if (topicName.isNotBlank() && topicBase.isNotBlank()) vm.saveTopic(TopicGroupEntity(UUID.randomUUID().toString(), account.id, topicName.trim(), topicBase.trim().trim('/'))); topicAccount = null }) { Text("Simpan") } }, dismissButton = { TextButton(onClick = { topicAccount = null }) { Text("Batal") } }) }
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
    var pub by remember { mutableStateOf(existing?.publishTopic.orEmpty()) }; var sub by remember { mutableStateOf(existing?.subscribeTopic.orEmpty()) }
    var onPayload by remember { mutableStateOf(existing?.payloadOn ?: "ON") }; var offPayload by remember { mutableStateOf(existing?.payloadOff ?: "OFF") }
    var jsonPath by remember { mutableStateOf(existing?.jsonPath.orEmpty()) }; var valueOn by remember { mutableStateOf(existing?.valueOn ?: "1") }; var valueOff by remember { mutableStateOf(existing?.valueOff ?: "0") }
    var icon by remember { mutableStateOf(existing?.icon ?: "widgets") }; var activeColor by remember { mutableStateOf(existing?.colorActive ?: "#00BCD4") }
    var minValue by remember { mutableStateOf((existing?.minValue ?: 0f).toString()) }; var maxValue by remember { mutableStateOf((existing?.maxValue ?: 100f).toString()) }; var unit by remember { mutableStateOf(existing?.unit.orEmpty()) }
    var qos by remember { mutableStateOf((existing?.qos ?: 0).toString()) }; var retained by remember { mutableStateOf(existing?.retained ?: false) }
    var size by remember { mutableStateOf("1x1") }; var addToDashboard by remember { mutableStateOf(existing == null) }
    var topicId by remember { mutableStateOf(existing?.topicGroupId ?: topics.firstOrNull()?.id.orEmpty()) }
    val colorOptions = listOf("#00BCD4", "#A3E635", "#E879F9", "#FB923C", "#A78BFA")
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (existing == null) "Komponen baru" else "Edit komponen") }, text = {
        Column(Modifier.heightIn(max = 590.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = runCatching { Color(android.graphics.Color.parseColor(activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary).copy(alpha = .14f))) { Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(when (type) { "SLIDER", "DIMMER" -> Icons.Default.Tune; "GAUGE", "SENSOR" -> Icons.Default.Speed; "TIMER" -> Icons.Default.Timer; "ROOM", "FLOOR", "GROUP" -> Icons.Default.MeetingRoom; "BUTTON" -> Icons.Default.TouchApp; else -> Icons.Default.Widgets }, null, Modifier.size(if (size == "2x2") 48.dp else 34.dp), tint = runCatching { Color(android.graphics.Color.parseColor(activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary)); Text(name.ifBlank { "Preview komponen" }, fontWeight = FontWeight.SemiBold); Text("LIVE PREVIEW · $size", style = MaterialTheme.typography.labelSmall) } }
            OutlinedTextField(name, { name = it }, label = { Text("Nama komponen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Topic Group", style = MaterialTheme.typography.labelMedium)
            var topicMenu by remember { mutableStateOf(false) }
            Box { OutlinedButton(onClick = { topicMenu = true }, modifier = Modifier.fillMaxWidth()) { Text(topics.firstOrNull { it.id == topicId }?.name ?: "Pilih topic group") }; DropdownMenu(topicMenu, { topicMenu = false }) { topics.forEach { t -> DropdownMenuItem(text = { Text(t.name) }, onClick = { topicId = t.id; topicMenu = false }) } } }
            var typeMenu by remember { mutableStateOf(false) }
            Box { OutlinedButton(onClick = { typeMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("Tipe: $type"); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(typeMenu, { typeMenu = false }) { listOf("SWITCH", "RELAY", "BUTTON", "SLIDER", "DIMMER", "GAUGE", "SENSOR", "TEXT_DISPLAY", "COLOR_PICKER", "RGB", "TIMER", "ROOM", "FLOOR", "GROUP").forEach { t -> DropdownMenuItem(text = { Text(t) }, onClick = { type = t; typeMenu = false }) } } }
            Text("Icon & warna aktif", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("widgets", "power", "sensors", "thermostat", "light", "settings").forEach { key -> FilterChip(icon == key, { icon = key }, label = { Text(key) }) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { colorOptions.forEach { c -> FilterChip(activeColor == c, { activeColor = c }, label = { Text("●") }) } }
            OutlinedTextField(pub, { pub = it }, label = { Text("Publish Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(sub, { sub = it }, label = { Text("Subscribe Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedButton(onClick = { val base = topics.firstOrNull { it.id == topicId }?.baseTopic.orEmpty().trim('/'); if (base.isNotBlank()) { pub = "$base/cmd"; sub = "$base/state" } }, modifier = Modifier.weight(1f)) { Text("Salin dari Base Topic") } }
            if (type in listOf("SWITCH", "RELAY", "BUTTON", "COLOR_PICKER", "RGB", "TIMER")) {
                OutlinedTextField(onPayload, { onPayload = it }, label = { Text("Payload ON / nilai publish") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(offPayload, { offPayload = it }, label = { Text("Payload OFF") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
            OutlinedTextField(jsonPath, { jsonPath = it }, label = { Text("JSONPath, contoh $.data.value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(valueOn, { valueOn = it }, label = { Text("Value ON") }, modifier = Modifier.weight(1f)); OutlinedTextField(valueOff, { valueOff = it }, label = { Text("Value OFF") }, modifier = Modifier.weight(1f)) }
            if (type in listOf("SLIDER", "DIMMER", "GAUGE", "SENSOR")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(minValue, { minValue = it }, label = { Text("Min") }, modifier = Modifier.weight(1f)); OutlinedTextField(maxValue, { maxValue = it }, label = { Text("Max") }, modifier = Modifier.weight(1f)); OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(qos, { qos = it.filter(Char::isDigit).take(1) }, label = { Text("QoS 0-2") }, modifier = Modifier.weight(1f)); Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) { Text("Retained"); Switch(retained, { retained = it }) } }
            Text("Ukuran Tile")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { listOf("1x1", "2x1", "1x2", "2x2").forEach { sz -> FilterChip(size == sz, { size = sz }, label = { Text(sz) }) } }
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(addToDashboard, { addToDashboard = it }); Text("Tampilkan di Dashboard") }
            if (topics.isEmpty()) Text("Buat Topic Group terlebih dahulu.", color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = {
        val id = existing?.id ?: UUID.randomUUID().toString()
        if (name.isNotBlank() && topicId.isNotBlank() && (pub.isNotBlank() || sub.isNotBlank() || type in listOf("ROOM", "FLOOR", "GROUP"))) {
            onSave(ComponentEntity(id, topicId, name, type, pub.trim(), sub.trim(), onPayload, offPayload, if (onPayload.trim().startsWith("{") || offPayload.trim().startsWith("{")) "JSON" else "RAW_TEXT", jsonPath, valueOn, valueOff, minValue.toFloatOrNull() ?: 0f, maxValue.toFloatOrNull() ?: 100f, unit, qos.toIntOrNull()?.coerceIn(0, 2) ?: 0, retained, icon, activeColor), addToDashboard, size)
        }
    }) { Text("Simpan") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } })
}
