package com.noviahome.multiesp.ui

import android.app.TimePickerDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.Settings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.navigation.compose.*
import com.noviahome.multiesp.data.local.*
import com.noviahome.multiesp.update.GithubRelease
import com.noviahome.multiesp.update.GithubUpdateManager
import com.noviahome.multiesp.BuildConfig
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun N2App(vm: AppViewModel) {
    val nav = rememberNavController()
    val accounts by vm.accounts.collectAsState()
    val panels by vm.dashboard.collectAsState()
    val logs by vm.logs.collectAsState()
    val values by vm.values.collectAsState()
    val topics by vm.topics.collectAsState()
    val components by vm.components.collectAsState()
    val deviceLastSeen by vm.deviceLastSeen.collectAsState()
    val phoneNetworkConnected by rememberPhoneNetworkConnection()
    var showEditor by remember { mutableStateOf(false) }
    var selectedComponent by remember { mutableStateOf<ComponentEntity?>(null) }
    var fabVisible by remember { mutableStateOf(false) }
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route ?: "dashboard"
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val routes = listOf("dashboard", "monitoring", "accounts", "logs", "local", "settings")
    val labels = listOf("Dashboard", "Monitoring", "Akun MQTT", "Log Aktivitas", "Lokal", "Pengaturan")
    val icons = listOf(Icons.Default.Dashboard, Icons.Default.MonitorHeart, Icons.Default.Cloud, Icons.Default.Terminal, Icons.Default.Wifi, Icons.Default.Settings)

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Jangan buka drawer dengan gesture saat halaman lokal aktif; swipe dipakai WebView untuk scroll.
        gesturesEnabled = currentRoute != "local",
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(min = 250.dp, max = 310.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("NOVIA HOME", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("N2 IOT MQTT", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                routes.forEachIndexed { index, route ->
                    NavigationDrawerItem(
                        label = { Text(labels[index]) },
                        icon = { Icon(icons[index], contentDescription = null) },
                        selected = currentRoute == route,
                        onClick = {
                            nav.navigate(route) { launchSingleTop = true; popUpTo("dashboard") { saveState = true }; restoreState = true }
                            fabVisible = false
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("Smart control, simplified", modifier = Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                // WebView lokal memakai seluruh area aplikasi tanpa toolbar/sidebar APK.
                if (currentRoute != "local") {
                    CenterAlignedTopAppBar(
                        title = { Text(labels.getOrElse(routes.indexOf(currentRoute)) { "NOVIA HOME" }, fontWeight = FontWeight.SemiBold) },
                        navigationIcon = { IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.Menu, "Buka sidebar") } },
                        actions = {
                            IconButton(onClick = {
                                val currentlyDark = vm.themeMode.value == "Dark" || (vm.themeMode.value == "System" && vm.darkMode.value)
                                val nextDark = !currentlyDark
                                vm.darkMode.value = nextDark
                                vm.themeMode.value = if (nextDark) "Dark" else "Light"
                            }) {
                                Icon(if (vm.themeMode.value == "Dark" || (vm.themeMode.value == "System" && vm.darkMode.value)) Icons.Default.LightMode else Icons.Default.DarkMode, "Ganti tema")
                            }
                        }
                    )
                }
            },
            floatingActionButton = {
                AnimatedVisibility(visible = currentRoute == "dashboard" && fabVisible, enter = fadeIn() + scaleIn(), exit = fadeOut() + scaleOut()) {
                    SmallFloatingActionButton(
                        onClick = { showEditor = true },
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp)
                    ) { Icon(Icons.Default.Add, "Tambah komponen", modifier = Modifier.size(20.dp)) }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                // Ringkasan tiga lapis koneksi: jaringan HP/APK, broker MQTT, dan perangkat ESP.
                // Disembunyikan pada mode WebView agar dashboard lokal tetap benar-benar penuh.
                if (currentRoute != "local") {
                    ConnectionStatusBar(
                        phoneOnline = phoneNetworkConnected,
                        mqttOnline = accounts.any { it.status.equals("CONNECTED", true) },
                        devices = topics.mapNotNull { topic ->
                            val base = topic.baseTopic.trim().trim('/')
                            val hasStateSubscription = components.any { component ->
                                component.topicGroupId == topic.id && component.subscribeTopic.contains("/state/")
                            }
                            if (!hasStateSubscription) null else {
                                val key = topic.accountId + "|" + base
                                DeviceStatus(topic.name.ifBlank { base.substringAfterLast('/') }, deviceLastSeen[key] ?: 0L, true)
                            }
                        }.distinctBy { it.name },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                NavHost(navController = nav, startDestination = "dashboard", modifier = Modifier.weight(1f)) {
                    composable("dashboard") {
                        DashboardScreen(accounts, panels, values, vm,
                            onAdd = { showEditor = true },
                            onEdit = { id -> vm.loadComponent(id) { selectedComponent = it; if (it != null) showEditor = true } },
                            onScrollActive = { fabVisible = it }
                        )
                    }
                    composable("monitoring") { MonitoringScreen(components, accounts, values) }
                    composable("accounts") { AccountsScreen(accounts, topics, vm) }
                    composable("logs") { LogsScreen(logs, vm) }
                    composable("local") { LocalWebViewScreen(onExit = { nav.popBackStack() }) }
                    composable("settings") { SettingsScreen(vm) }
                }
            }
        }
    }
    if (showEditor) ComponentEditorDialog(accounts, vm.topics.collectAsState().value, selectedComponent, onDuplicate = { selectedComponent?.let { vm.cloneComponent(it.id) }; showEditor = false; selectedComponent = null }, onDismiss = { showEditor = false; selectedComponent = null }, onSave = { component, add, size -> vm.saveComponent(component, add, size); showEditor = false; selectedComponent = null })
}


private data class DeviceStatus(val name: String, val lastSeen: Long, val hasStateSubscription: Boolean)

@Composable
private fun rememberPhoneNetworkConnection(): State<Boolean> {
    val context = LocalContext.current
    val connected = remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        fun update() {
            val network = manager.activeNetwork
            val capabilities = network?.let { manager.getNetworkCapabilities(it) }
            connected.value = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { update() }
            override fun onLost(network: Network) { update() }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) { update() }
        }
        update()
        runCatching { manager.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { manager.unregisterNetworkCallback(callback) } }
    }
    return connected
}

@Composable
private fun ConnectionStatusBar(
    phoneOnline: Boolean,
    mqttOnline: Boolean,
    devices: List<DeviceStatus>,
    modifier: Modifier = Modifier
) {
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { kotlinx.coroutines.delay(5_000L); clock = System.currentTimeMillis() }
    }
    val onlineDevices = devices.count { it.hasStateSubscription && it.lastSeen > 0L && clock - it.lastSeen <= 150_000L }
    val espColor = when {
        devices.isEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant
        onlineDevices == devices.size -> Color(0xFF16865B)
        onlineDevices > 0 -> Color(0xFFB7791F)
        else -> MaterialTheme.colorScheme.error
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        ConnectionPill("APK", if (phoneOnline) "Online" else "Offline", if (phoneOnline) Color(0xFF16865B) else MaterialTheme.colorScheme.error, Icons.Default.Smartphone, Modifier.weight(1f))
        ConnectionPill("MQTT", if (mqttOnline) "Online" else "Offline", if (mqttOnline) Color(0xFF16865B) else MaterialTheme.colorScheme.error, Icons.Default.Cloud, Modifier.weight(1f))
        val espLabel = when {
            devices.isEmpty() -> "Belum ada"
            onlineDevices == devices.size -> if (devices.size == 1) "Online" else "$onlineDevices/${devices.size}"
            onlineDevices > 0 -> "$onlineDevices/${devices.size}"
            else -> "Offline"
        }
        ConnectionPill("ESP", espLabel, espColor, Icons.Default.Memory, Modifier.weight(1f))
    }
}

@Composable
private fun ConnectionPill(label: String, status: String, color: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = color.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = "$label $status", tint = color, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(status, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun LocalWebViewScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("n2_local_webview", Context.MODE_PRIVATE) }
    var ipAddress by remember { mutableStateOf(prefs.getString("last_ip", "") ?: "") }
    var activeUrl by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    // Satu tombol kembali keluar dari WebView dan kembali ke halaman APK sebelumnya.
    BackHandler(enabled = activeUrl != null) {
        webView?.stopLoading()
        onExit()
    }

    fun connect() {
        val host = ipAddress.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        val valid = host.matches(Regex("^(?:(?:25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])\\.){3}(?:25[0-5]|2[0-4][0-9]|1?[0-9]?[0-9])(?::[0-9]{1,5})?$"))
        if (!valid) { error = "Masukkan alamat IPv4 yang valid, contoh 192.168.0.2"; return }
        val url = "http://$host"
        prefs.edit().putString("last_ip", host).apply()
        error = null
        activeUrl = url
    }

    if (activeUrl == null) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Kontrol perangkat melalui jaringan lokal.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = ipAddress, onValueChange = { ipAddress = it; error = null },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("IP ESP32 / ESP8266") },
                placeholder = { Text("Contoh: 192.168.0.2") },
                leadingIcon = { Icon(Icons.Default.Router, contentDescription = null) },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri)
            )
            Button(onClick = { connect() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Link, null); Spacer(Modifier.width(8.dp)); Text("Hubungkan")
            }
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Wifi, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
                    Text("Masukkan IP perangkat untuk membuka dashboard lokal.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    } else {
        // Full area WebView: tidak ada padding, header, refresh, atau drawer yang menangkap swipe.
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx -> WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    isVerticalScrollBarEnabled = true
                    isHorizontalScrollBarEnabled = true
                    webViewClient = WebViewClient()
                    webView = this
                    loadUrl(activeUrl!!)
                } },
                update = { view -> webView = view }
            )
            // Kontrol tunggal untuk keluar dari tampilan lokal dan kembali ke APK.
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 4.dp
            ) {
                IconButton(onClick = {
                    webView?.stopLoading()
                    onExit()
                }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Kembali ke aplikasi")
                }
            }
        }
    }
}

private fun Modifier.drawBehindBorderTop(color: Color) = this.drawBehind {
    drawLine(
        color = color,
        start = Offset(0f, 0f),
        end = Offset(size.width, 0f),
        strokeWidth = 1.dp.toPx()
    )
}

@Composable
private fun DashboardScreen(accounts: List<AccountEntity>, panels: List<PanelWithComponent>, values: Map<String, String>, vm: AppViewModel, onAdd: () -> Unit, onEdit: (String) -> Unit, onScrollActive: (Boolean) -> Unit) {
    var accountFilter by remember { mutableStateOf("Semua") }
    var brokerMenuExpanded by remember { mutableStateOf(false) }
    val visiblePanels = if (accountFilter == "Semua") panels else panels.filter { it.accountName == accountFilter }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        // Satu baris ringkas menggantikan label BROKER, chip filter, dan judul panel terpisah.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
        ) {
            Text(
                "Perangkat",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            Box {
                TextButton(
                    onClick = { brokerMenuExpanded = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 34.dp)
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = "Filter broker", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(accountFilter, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = brokerMenuExpanded,
                    onDismissRequest = { brokerMenuExpanded = false }
                ) {
                    (listOf("Semua") + accounts.map { it.name }).distinct().forEach { name ->
                        DropdownMenuItem(
                            text = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = if (accountFilter == name) ({ Icon(Icons.Default.Check, contentDescription = null) }) else null,
                            onClick = {
                                accountFilter = name
                                brokerMenuExpanded = false
                            }
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    "${visiblePanels.size} tile",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        if (visiblePanels.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Icon(
                            Icons.Default.Widgets,
                            null,
                            Modifier
                                .padding(12.dp)
                                .size(40.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Dashboard masih kosong", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Tambahkan komponen untuk mulai mengontrol perangkat.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAdd, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Tambah Panel")
                    }
                }
            }
        } else {
            LazyVerticalGridCompat(visiblePanels, values, vm, onEdit, onScrollActive)
        }
    }
}

@Composable
private fun LazyVerticalGridCompat(panels: List<PanelWithComponent>, values: Map<String, String>, vm: AppViewModel, onEdit: (String) -> Unit, onScrollActive: (Boolean) -> Unit) {
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) {
            onScrollActive(true)
        } else {
            kotlinx.coroutines.delay(1800)
            onScrollActive(false)
        }
    }
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 132.dp),
        contentPadding = PaddingValues(bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        state = gridState
    ) {
        items(panels.size, key = { panels[it].id }, span = { index ->
            androidx.compose.foundation.lazy.grid.GridItemSpan(if (panels[index].size.startsWith("2x")) maxLineSpan else 1)
        }) { index ->
            val panel = panels[index]
            val value = values[panel.componentId].orEmpty()
            val active = mqttUiValueMatches(value, panel.valueOn)
            var menu by remember(panel.id) { mutableStateOf(false) }
            val themePrimary = MaterialTheme.colorScheme.primary
            val configuredActiveColor = if (panel.activeColor == "@THEME_ACTIVE") themePrimary else parseUiColor(panel.activeColor, themePrimary)
            val configuredInactiveColor = if (panel.colorInactive == "@THEME_INACTIVE") MaterialTheme.colorScheme.onSurfaceVariant else parseUiColor(panel.colorInactive, MaterialTheme.colorScheme.onSurfaceVariant)
            val activeColor by animateColorAsState(
                targetValue = if (active) configuredActiveColor else configuredInactiveColor,
                animationSpec = tween(260),
                label = "tileActiveColor"
            )
            val numeric = value.toFloatOrNull()
            val cardTextScale = vm.cardTextScale.collectAsState().value
            val parentDensity = LocalDensity.current
            val tileHeight = when (panel.size) { "1x2", "2x2" -> 168.dp; else -> 134.dp }

            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (active) activeColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
                ),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompositionLocalProvider(LocalDensity provides Density(density = parentDensity.density, fontScale = parentDensity.fontScale * cardTextScale)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = tileHeight)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = activeColor.copy(alpha = if (active) 0.18f else 0.10f)
                        ) {
                            Icon(
                                componentIcon(panel.icon),
                                null,
                                tint = if (active) configuredActiveColor else configuredInactiveColor,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            if (panel.showLabel) {
                                Text(
                                    panel.customLabel.ifBlank { panel.componentName },
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    softWrap = true,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    panel.componentType.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                componentChannel(panel.payloadOn)?.let { channel ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        modifier = Modifier.widthIn(min = 34.dp)
                                    ) {
                                        Text(
                                            "CH$channel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { menu = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    "Opsi komponen",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text("Edit konfigurasi") }, onClick = { menu = false; onEdit(panel.componentId) })
                                DropdownMenuItem(text = { Text("Pindah ke atas") }, onClick = { menu = false; vm.movePanel(panel, -1) })
                                DropdownMenuItem(text = { Text("Pindah ke bawah") }, onClick = { menu = false; vm.movePanel(panel, 1) })
                                listOf("1x1", "2x1", "1x2", "2x2").forEach { sz -> DropdownMenuItem(text = { Text("Ukuran $sz") }, onClick = { vm.resizePanel(panel, sz); menu = false }) }
                                DropdownMenuItem(text = { Text("Hapus dari dashboard", color = MaterialTheme.colorScheme.error) }, onClick = { vm.deletePanel(panel.id); menu = false })
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f, fill = true))

                    when (panel.componentType.uppercase()) {
                        "SWITCH", "RELAY" -> Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (value.isBlank()) "Menunggu" else if (active) "Aktif" else "Nonaktif",
                                color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.weight(1f))
                            Switch(
                                checked = active,
                                onCheckedChange = { vm.toggle(panel.componentId) },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = configuredActiveColor,
                                    checkedThumbColor = Color.White,
                                    uncheckedTrackColor = configuredInactiveColor.copy(alpha = 0.30f),
                                    uncheckedThumbColor = configuredInactiveColor
                                )
                            )
                        }
                        "BUTTON" -> Button(
                            onClick = { vm.publishValue(panel.componentId, panel.payloadOn) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = activeColor)
                        ) { Text("Kirim perintah") }
                        "SLIDER", "DIMMER" -> {
                            val current = numeric ?: panel.minValue
                            Text("${value.ifBlank { "—" }}${panel.unit}", style = MaterialTheme.typography.titleLarge, color = activeColor)
                            var sliderValue by remember(panel.id, value) { mutableFloatStateOf(current.coerceIn(panel.minValue, panel.maxValue.coerceAtLeast(panel.minValue))) }
                            Slider(
                                value = sliderValue,
                                onValueChange = { sliderValue = it },
                                valueRange = panel.minValue..panel.maxValue.coerceAtLeast(panel.minValue + 0.01f),
                                onValueChangeFinished = { vm.publishValue(panel.componentId, sliderValue.toInt().toString()) },
                                colors = SliderDefaults.colors(thumbColor = activeColor, activeTrackColor = activeColor)
                            )
                        }
                        "GAUGE", "SENSOR" -> {
                            Text("${value.ifBlank { "Menunggu data" }}${if (value.isBlank()) "" else panel.unit}", style = MaterialTheme.typography.headlineSmall, color = activeColor, maxLines = 2)
                            if (numeric != null && panel.maxValue > panel.minValue) {
                                LinearProgressIndicator(
                                    progress = { ((numeric - panel.minValue) / (panel.maxValue - panel.minValue)).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = activeColor,
                                    trackColor = activeColor.copy(alpha = 0.15f)
                                )
                            }
                        }
                        "TEXT_DISPLAY", "TEXT" -> Text(value.ifBlank { "Menunggu data MQTT…" }, style = MaterialTheme.typography.bodyLarge, maxLines = 4)
                        "TIMER" -> {
                            var showTimerPicker by remember(panel.componentId) { mutableStateOf(false) }
                            var minutes by remember(panel.componentId) { mutableStateOf("1") }
                            var seconds by remember(panel.componentId) { mutableStateOf("0") }
                            var targetOn by remember(panel.componentId) { mutableStateOf(true) }
                            Text(value.ifBlank { "Status timer menunggu data MQTT" }, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Button(onClick = { showTimerPicker = true }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp)) { Text("Mulai", style = MaterialTheme.typography.labelMedium) }
                                OutlinedButton(onClick = { vm.publishTimerAction(panel.componentId, "pause") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp)) { Text("Jeda", style = MaterialTheme.typography.labelMedium) }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                OutlinedButton(onClick = { vm.publishTimerAction(panel.componentId, "resume") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp)) { Text("Lanjut", style = MaterialTheme.typography.labelMedium) }
                                OutlinedButton(onClick = { vm.publishTimerAction(panel.componentId, "cancel") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp)) { Text("Batal", style = MaterialTheme.typography.labelMedium) }
                            }
                            if (showTimerPicker) AlertDialog(
                                onDismissRequest = { showTimerPicker = false },
                                title = { Text("Atur durasi TIMER · ${componentChannel(panel.payloadOn)?.let { "CH$it" } ?: "Channel belum dipilih"}") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(4) }, label = { Text("Menit") }, modifier = Modifier.weight(1f))
                                            OutlinedTextField(seconds, { seconds = it.filter(Char::isDigit).take(2) }, label = { Text("Detik") }, modifier = Modifier.weight(1f))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text("Target setelah selesai", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                            FilterChip(targetOn, { targetOn = true }, label = { Text("ON") })
                                            FilterChip(!targetOn, { targetOn = false }, label = { Text("OFF") })
                                        }
                                    }
                                },
                                confirmButton = { TextButton(onClick = { val total = (minutes.toLongOrNull() ?: 0L) * 60L + (seconds.toLongOrNull() ?: 0L); if (total in 1L..604800L) { vm.publishTimerStart(panel.componentId, total * 1000L, targetOn); showTimerPicker = false } }) { Text("Mulai TIMER") } },
                                dismissButton = { TextButton(onClick = { showTimerPicker = false }) { Text("Batal") } }
                            )
                        }
                        "SCHEDULE" -> {
                            val schedule = remember(value) { runCatching { JSONObject(value) }.getOrNull() }
                            val enabled = schedule?.optBoolean("scheduleEnabled", false) ?: false
                            val on = schedule?.optInt("scheduleOn", -1) ?: -1
                            val off = schedule?.optInt("scheduleOff", -1) ?: -1
                            val window = schedule?.optBoolean("windowActive", false) ?: false
                            Text(if (schedule == null) "Menunggu sinkronisasi jadwal ESP32" else "${if (enabled) "Jadwal aktif" else "Jadwal nonaktif"} · ${if (window) "Periode ON" else "Di luar periode ON"}", style = MaterialTheme.typography.titleSmall)
                            if (schedule != null) Text("ON ${if (on >= 0) "%02d:%02d".format(on / 60, on % 60) else "—"}  ·  OFF ${if (off >= 0) "%02d:%02d".format(off / 60, off % 60) else "—"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        "COLOR_PICKER", "RGB" -> Text(value.ifBlank { "Menunggu data warna" }, style = MaterialTheme.typography.titleMedium, color = activeColor)
                        "ROOM", "FLOOR", "GROUP" -> Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.MeetingRoom, null, tint = activeColor); Spacer(Modifier.width(6.dp)); Text(value.ifBlank { "Area / grup" }) }
                        else -> Text(value.ifBlank { "Menunggu data MQTT…" }, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    if (panel.showValue && panel.componentType !in listOf("SLIDER", "DIMMER", "GAUGE", "SENSOR", "TEXT_DISPLAY", "TEXT", "TIMER", "COLOR_PICKER", "RGB")) {
                        Text("Nilai: ${value.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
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
    "timer" -> Icons.Default.Timer
    "widgets", "devices" -> Icons.Default.Widgets
    else -> Icons.Default.Widgets
}

@Composable
private fun AccountsScreen(accounts: List<AccountEntity>, topics: List<TopicGroupEntity>, vm: AppViewModel) {
    var dialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }; var host by remember { mutableStateOf("") }; var port by remember { mutableStateOf("8883") }; var username by remember { mutableStateOf("") }; var password by remember { mutableStateOf("") }; var websocket by remember { mutableStateOf(false) }; var tls by remember { mutableStateOf(true) }; var topicAccount by remember { mutableStateOf<AccountEntity?>(null) }; var topicName by remember { mutableStateOf("") }; var topicBase by remember { mutableStateOf("") }; var topicSaving by remember { mutableStateOf(false) }; var topicError by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text("Akun / Broker", style = MaterialTheme.typography.headlineSmall)
        Text("Kelola koneksi broker MQTT dan Topic Group.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        if (accounts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Belum ada akun MQTT.", modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(accounts) { account ->
                val connected = account.status == "CONNECTED"
                val statusColor = if (connected) Color(0xFF16865B) else MaterialTheme.colorScheme.onSurfaceVariant
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, if (connected) statusColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(account.name, style = MaterialTheme.typography.titleMedium)
                                Text("${account.host}:${account.port}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = statusColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    account.status,
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { if (connected) vm.disconnect(account) else vm.connect(account) },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(if (connected) "Disconnect" else "Connect") }
                            OutlinedButton(
                                onClick = { topicAccount = account; topicName = ""; topicBase = ""; topicError = null; topicSaving = false },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Tambah Topic Group") }
                        }
                        val accountTopics = topics.filter { it.accountId == account.id }
                        if (accountTopics.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                accountTopics.forEach { topic ->
                                    Text("• ${topic.name}  ·  ${topic.baseTopic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { dialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text("Tambah Akun")
        }
    }
    if (dialog) AlertDialog(onDismissRequest = { dialog = false }, title = { Text("Akun MQTT baru") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Nama akun") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(host, { host = it }, label = { Text("Host broker") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(username, { username = it }, label = { Text("Username broker (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text("Password broker (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) { Text("TLS / SSL", modifier = Modifier.weight(1f)); Switch(tls, { tls = it }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("MQTT over WebSocket", modifier = Modifier.weight(1f)); Switch(websocket, { websocket = it }) }
            Text("EMQX N2 Smart menggunakan MQTT TLS port 8883. Sesuaikan dengan broker yang dipakai.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton(onClick = { if (name.isNotBlank() && host.isNotBlank()) vm.saveAccount(name, host, port.toIntOrNull() ?: if (websocket) { if (tls) 443 else 80 } else { if (tls) 8883 else 1883 }, username, password, websocket, tls); dialog = false }) { Text("Simpan") } }, dismissButton = { TextButton(onClick = { dialog = false }) { Text("Batal") } })
    topicAccount?.let { account ->
        AlertDialog(
            onDismissRequest = { if (!topicSaving) topicAccount = null },
            title = { Text("Topic Group baru") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                result.onSuccess {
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
private fun MonitoringScreen(components: List<ComponentEntity>, accounts: List<AccountEntity>, values: Map<String, String>) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text("Monitoring N2 IOT", style = MaterialTheme.typography.headlineSmall)
        Text("Broker, perangkat, dan status seluruh komponen dinamis.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            accounts.forEach { account ->
                val connected = account.status.equals("CONNECTED", true)
                val statusColor = if (connected) Color(0xFF16865B) else MaterialTheme.colorScheme.onSurfaceVariant
                Card(
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Cloud, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(account.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    if (connected) "TERHUBUNG" else account.status.uppercase(),
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text("Broker: ${account.host}:${account.port}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Username: ${account.username.ifBlank { "Tidak diatur" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Client ID: ${account.clientId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("TLS: ${if (account.useSSL) "Aktif" else "Nonaktif"} · WebSocket: ${if (account.useWebSocket) "Aktif" else "Nonaktif"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Monitoring komponen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${components.size} komponen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(6.dp))
        if (components.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Belum ada komponen untuk dipantau.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(components, key = { it.id }) { component ->
                val raw = values[component.id].orEmpty()
                val channel = componentChannel(component.payloadOn)
                val statusColor = if (raw.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF16865B)
                val detail = when {
                    raw.isBlank() -> "Menunggu data MQTT"
                    component.type.equals("SCHEDULE", true) && raw.startsWith("{") -> runCatching {
                        val obj = JSONObject(raw); val enabled = obj.optBoolean("scheduleEnabled", false)
                        val on = obj.optInt("scheduleOn", -1); val off = obj.optInt("scheduleOff", -1)
                        val window = obj.optBoolean("windowActive", false)
                        "Jadwal ${if (enabled) "aktif" else "nonaktif"} · ON ${if (on >= 0) "%02d:%02d".format(on / 60, on % 60) else "—"} · OFF ${if (off >= 0) "%02d:%02d".format(off / 60, off % 60) else "—"} · ${if (window) "Periode ON" else "Di luar periode ON"}"
                    }.getOrDefault(raw)
                    component.type.equals("TIMER", true) -> runCatching {
                        val obj = JSONObject(raw); val remaining = obj.optLong("remainingMs", -1L)
                        when { obj.optBoolean("timerPaused") -> "Timer dijeda · sisa ${remaining.coerceAtLeast(0) / 1000}s"; obj.optBoolean("timerActive") -> "Timer aktif · sisa ${remaining.coerceAtLeast(0) / 1000}s"; else -> "Timer tidak aktif" }
                    }.getOrElse { raw.toLongOrNull()?.let { if (it > 0) "Timer aktif · sisa ${it / 1000}s" else "Timer tidak aktif" } ?: raw }
                    component.type.equals("RELAY", true) || component.type.equals("SWITCH", true) -> if (raw.equals(component.valueOn, true) || raw.equals("true", true) || raw.equals("ON", true)) "Relay AKTIF" else if (raw.equals(component.valueOff, true) || raw.equals("false", true) || raw.equals("OFF", true)) "Relay NONAKTIF" else "Status: $raw"
                    else -> raw
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(when (component.type.uppercase()) { "TIMER" -> Icons.Default.Timer; "SCHEDULE" -> Icons.Default.Schedule; "RELAY", "SWITCH" -> Icons.Default.Power; else -> Icons.Default.Sensors }, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(component.name, fontWeight = FontWeight.SemiBold)
                                Text(component.type.replace('_', ' ') + (channel?.let { " · CH$it" } ?: ""), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    if (raw.isBlank()) "MENUNGGU" else "DATA MASUK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text("Publish: ${component.publishTopic.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Subscribe: ${component.subscribeTopic.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(detail, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun componentChannel(payload: String): Int? = runCatching {
    JSONObject(payload).optInt("channel", 0).takeIf { it in 1..4 }
}.getOrNull()

@Composable
private fun LogsScreen(logs: List<MqttLogEntity>, vm: AppViewModel) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Log MQTT", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = vm::clearLogs) { Text("Clear") }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(logs) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${log.direction} · ${log.accountName} · ${log.topic}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(log.payload, style = MaterialTheme.typography.bodySmall)
                        Text(java.text.DateFormat.getTimeInstance().format(java.util.Date(log.timestamp)), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val topics by vm.topics.collectAsState()
    var notice by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<TopicGroupEntity?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<GithubRelease?>(null) }
    var updateMessage by remember { mutableStateOf("Belum diperiksa") }
    var checkingUpdate by remember { mutableStateOf(false) }
    var pendingDownloadId by remember { mutableStateOf(GithubUpdateManager.pendingDownloadId(context)) }
    val scope = rememberCoroutineScope()
    val activeDownloadId by rememberUpdatedState(pendingDownloadId)

    suspend fun refreshLatestRelease() {
        checkingUpdate = true
        updateMessage = "Memeriksa GitHub Release..."
        try {
            val release = GithubUpdateManager.checkLatest()
            updateInfo = release
            updateMessage = if (GithubUpdateManager.isNewer(release.tagName, BuildConfig.VERSION_NAME)) {
                if (release.apkUrl == null) "Versi ${release.tagName} tersedia, tetapi APK belum dilampirkan pada Release."
                else if (release.apkSha256 == null) "Pembaruan ${release.tagName} tersedia, tetapi GitHub belum menyediakan checksum SHA-256 APK."
                else "Pembaruan tersedia: ${release.tagName}"
            } else "Aplikasi sudah menggunakan versi terbaru (${BuildConfig.VERSION_NAME})."
        } catch (error: Exception) {
            updateMessage = "Pemeriksaan gagal: ${error.message ?: "Periksa koneksi internet."}"
        } finally {
            checkingUpdate = false
        }
    }

    LaunchedEffect(Unit) {
        if (updateInfo == null) refreshLatestRelease()
    }
    // Recover a DownloadManager task that completed while this screen/process was absent.
    LaunchedEffect(Unit) {
        val savedId = GithubUpdateManager.pendingDownloadId(context) ?: return@LaunchedEffect
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = manager.query(DownloadManager.Query().setFilterById(savedId))
        cursor.use {
            if (it != null && it.moveToFirst()) {
                val statusColumn = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val status = if (statusColumn >= 0) it.getInt(statusColumn) else DownloadManager.STATUS_FAILED
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    val apkUri = manager.getUriForDownloadedFile(savedId)
                    if (apkUri != null) {
                        runCatching {
                            GithubUpdateManager.verifyDownloadedApk(context, apkUri, GithubUpdateManager.pendingExpectedSha256(context))
                        }.onSuccess {
                            if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                                updateMessage = "APK terverifikasi. Izinkan pemasangan dari sumber ini untuk melanjutkan."
                                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } else {
                                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(installIntent)
                                updateMessage = "Checksum cocok. Installer Android dibuka."
                            }
                            GithubUpdateManager.clearPendingDownload(context)
                            pendingDownloadId = null
                        }.onFailure {
                            updateMessage = "Unduhan sebelumnya ditolak: ${it.message}"
                            GithubUpdateManager.clearPendingDownload(context)
                            pendingDownloadId = null
                        }
                    }
                } else if (status == DownloadManager.STATUS_FAILED) {
                    updateMessage = "Unduhan sebelumnya gagal. Silakan mulai unduhan kembali."
                    GithubUpdateManager.clearPendingDownload(context)
                    pendingDownloadId = null
                }
            } else {
                GithubUpdateManager.clearPendingDownload(context)
                pendingDownloadId = null
            }
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                val completedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (activeDownloadId != null && completedId == activeDownloadId) {
                    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    val cursor = manager.query(DownloadManager.Query().setFilterById(completedId))
                    cursor.use {
                        if (it != null && it.moveToFirst()) {
                            val statusIndex = it.getColumnIndex(DownloadManager.COLUMN_STATUS)
                            val status = if (statusIndex >= 0) it.getInt(statusIndex) else DownloadManager.STATUS_FAILED
                            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                                val apkUri = manager.getUriForDownloadedFile(completedId)
                                if (apkUri != null) {
                                    val expectedDigest = GithubUpdateManager.pendingExpectedSha256(context)
                                    runCatching { GithubUpdateManager.verifyDownloadedApk(context, apkUri, expectedDigest) }
                                        .onSuccess {
                                            if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                                                updateMessage = "APK terverifikasi. Izinkan pemasangan dari sumber ini untuk melanjutkan."
                                                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            } else {
                                                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(installIntent)
                                                updateMessage = "Checksum SHA-256 cocok. Installer Android dibuka."
                                            }
                                        }
                                        .onFailure { updateMessage = "APK tidak dipasang: ${it.message}" }
                                } else updateMessage = "APK terunduh, tetapi URI file tidak tersedia. Periksa folder Download."
                            } else {
                                val reasonIndex = it.getColumnIndex(DownloadManager.COLUMN_REASON)
                                val reason = if (reasonIndex >= 0) it.getInt(reasonIndex) else -1
                                updateMessage = "Unduhan gagal (kode $reason). Periksa koneksi lalu coba lagi."
                            }
                        }
                    }
                    GithubUpdateManager.clearPendingDownload(context)
                    pendingDownloadId = null
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportJson { json -> runCatching { context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) } }.onSuccess { notice = "Backup berhasil disimpan" }.onFailure { notice = "Gagal menyimpan: ${it.message}" } }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("File tidak dapat dibaca") }.onSuccess { json -> vm.importJson(json) { result -> notice = result.fold({ "Restore berhasil" }, { "Restore gagal: ${it.message}" }) } }.onFailure { notice = "Gagal membaca: ${it.message}" }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Pengaturan", style = MaterialTheme.typography.headlineSmall)
        Text("Pembaruan aplikasi", style = MaterialTheme.typography.titleMedium)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("N2 IOT · Versi ${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
                        Text("Sumber: GitHub / ${GithubUpdateManager.REPOSITORY}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (checkingUpdate) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                Text(updateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { scope.launch { refreshLatestRelease() } },
                        enabled = !checkingUpdate,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Periksa update") }
                    if (updateInfo != null) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo!!.releaseUrl))) }
                                .onFailure { updateMessage = "Tidak dapat membuka halaman GitHub: ${it.message}" }
                        }, shape = RoundedCornerShape(10.dp)) { Text("Release") }
                    }
                }
                val release = updateInfo
                if (release != null) {
                    Text(release.releaseName.ifBlank { "NOVIA HOME ${release.tagName}" }, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    if (release.publishedAt.isNotBlank()) Text("Rilis: ${release.publishedAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(GithubUpdateManager.cleanReleaseNotes(release.notes).take(1200), style = MaterialTheme.typography.bodySmall, maxLines = 8, overflow = TextOverflow.Ellipsis)
                    if (GithubUpdateManager.isNewer(release.tagName, BuildConfig.VERSION_NAME) && release.apkUrl != null && release.apkSha256 != null) {
                        Button(
                            onClick = {
                                runCatching { GithubUpdateManager.enqueueApkDownload(context, release) }
                                    .onSuccess { id ->
                                        runCatching { GithubUpdateManager.savePendingDownload(context, id, release.apkSha256!!) }
                                            .onSuccess { pendingDownloadId = id; updateMessage = "Unduhan dimulai. ID unduhan disimpan agar dapat dipulihkan." }
                                            .onFailure { updateMessage = "Unduhan berjalan, tetapi status tidak dapat disimpan: ${it.message}" }
                                    }
                                    .onFailure { updateMessage = "Tidak dapat memulai unduhan: ${it.message}" }
                            },
                            enabled = pendingDownloadId == null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) { Text("Unduh & pasang pembaruan") }
                    }
                }
                Text("Pembaruan hanya diambil dari GitHub Release resmi. Android tetap meminta persetujuan sebelum memasang APK.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Tampilan", style = MaterialTheme.typography.titleMedium)
        Text("Mode tema", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("System", "Light", "Dark").forEach { mode ->
                FilterChip(
                    selected = vm.themeMode.value == mode,
                    onClick = { vm.themeMode.value = mode; vm.darkMode.value = mode == "Dark" },
                    label = { Text(when (mode) { "System" -> "Sistem"; else -> mode }) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
        Text("Warna aksen", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            listOf("Cyan", "Lime", "Magenta", "Orange", "Purple", "Blue", "Red").forEach {
                FilterChip(vm.accent.value == it, { vm.accent.value = it }, label = { Text(it) }, shape = RoundedCornerShape(12.dp))
            }
        }
        Text("Ukuran teks", style = MaterialTheme.typography.titleMedium)
        val textScale = vm.textScale.collectAsState().value
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Kecil", style = MaterialTheme.typography.labelSmall)
            Slider(value = textScale, onValueChange = { vm.textScale.value = it }, valueRange = 0.85f..1.30f, steps = 8, modifier = Modifier.weight(1f))
            Text("Besar", style = MaterialTheme.typography.labelSmall)
        }
        Text("${(textScale * 100).toInt()}% · Pratinjau ukuran teks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.textScale.value = 0.9f }) { Text("Kecil") }
            OutlinedButton(onClick = { vm.textScale.value = 1f }) { Text("Normal") }
            OutlinedButton(onClick = { vm.textScale.value = 1.15f }) { Text("Besar") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Ukuran teks kartu", style = MaterialTheme.typography.titleMedium)
        Text("Mengatur nama perangkat, status, channel, jadwal, dan nilai pada kartu Dashboard.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val cardTextScale = vm.cardTextScale.collectAsState().value
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Kecil", style = MaterialTheme.typography.labelSmall)
            Slider(value = cardTextScale, onValueChange = { vm.cardTextScale.value = it }, valueRange = 0.80f..1.30f, steps = 9, modifier = Modifier.weight(1f))
            Text("Besar", style = MaterialTheme.typography.labelSmall)
        }
        Text("${(cardTextScale * 100).toInt()}% · Pratinjau teks kartu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.cardTextScale.value = 0.9f }) { Text("Kecil") }
            OutlinedButton(onClick = { vm.cardTextScale.value = 1f }) { Text("Normal") }
            OutlinedButton(onClick = { vm.cardTextScale.value = 1.15f }) { Text("Besar") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Manajemen Topic Group", style = MaterialTheme.typography.titleMedium)
        Text("Hapus hanya group yang tidak lagi digunakan komponen. Group yang masih dipakai akan ditolak agar relasi data tidak rusak.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (topics.isEmpty()) Text("Belum ada Topic Group.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        topics.forEach { topic ->
            Card(
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(topic.name, fontWeight = FontWeight.SemiBold)
                        Text(topic.baseTopic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { deleteTarget = topic }) { Icon(Icons.Default.DeleteOutline, "Hapus Topic Group", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Backup & Restore", style = MaterialTheme.typography.titleMedium)
        Text("Ekspor atau pulihkan akun, topic group, komponen, dan susunan tile dalam satu file JSON.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Button(onClick = { exportLauncher.launch("N2IotMqtt-backup.json") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) { Icon(Icons.Default.FileUpload, null, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(6.dp)); Text("Export konfigurasi JSON") }
        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp)) { Icon(Icons.Default.FileDownload, null, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(6.dp)); Text("Import / Restore JSON") }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Pemeliharaan", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { vm.resetLogs(); notice = "Log MQTT dibersihkan" }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Hapus log MQTT") }
        OutlinedButton(onClick = { vm.resetDashboard(); notice = "Panel dashboard dikosongkan. Komponen tetap tersimpan." }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Reset susunan Dashboard") }
        Button(onClick = { confirmReset = true }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Reset seluruh data lokal") }
        Text("Reset seluruh data akan menghapus akun broker, Topic Group, komponen, panel, dan log dari perangkat ini. Data di broker/ESP32 tidak dihapus.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (notice.isNotBlank()) Text(notice, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
    deleteTarget?.let { target -> AlertDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Hapus Topic Group?") }, text = { Text("Group '${target.name}' hanya dapat dihapus jika tidak dipakai komponen. Komponen dan panel tidak akan dihapus otomatis.") }, confirmButton = { TextButton(onClick = { vm.deleteTopic(target) { result -> notice = result.fold({ "Topic Group dihapus" }, { it.message ?: "Gagal menghapus group" }) }; deleteTarget = null }) { Text("Hapus", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal") } }) }
    if (confirmReset) AlertDialog(onDismissRequest = { confirmReset = false }, title = { Text("Reset seluruh data lokal?") }, text = { Text("Tindakan ini tidak dapat dibatalkan. Export backup terlebih dahulu jika data masih diperlukan.") }, confirmButton = { TextButton(onClick = { vm.resetAllLocalData(); confirmReset = false; notice = "Seluruh data lokal telah direset" }) { Text("Reset", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Batal") } })
}

private fun mqttUiValueMatches(actual: String, expected: String): Boolean {
    val a = actual.trim().trim('"').lowercase()
    val e = expected.trim().trim('"').lowercase()
    if (a.isBlank()) return false
    if (a == e) return true
    val an = a.toDoubleOrNull(); val en = e.toDoubleOrNull()
    if (an != null && en != null) return an == en
    return a in setOf("1", "true", "on", "yes", "aktif")
}

private fun parseUiColor(value: String, fallback: Color): Color = runCatching {
    Color(android.graphics.Color.parseColor(value))
}.getOrDefault(fallback)

@Composable
private fun ColorPalette(options: List<String>, selectedColor: String, onSelect: (String) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)
    ) {
        options.forEach { hex ->
            val selected = selectedColor.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape)
                    .background(parseUiColor(hex, Color.Gray))
                    .border(if (selected) 3.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape)
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) Icon(Icons.Default.Check, contentDescription = "Warna dipilih", tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun ComponentEditorDialog(accounts: List<AccountEntity>, topics: List<TopicGroupEntity>, existing: ComponentEntity?, onDuplicate: () -> Unit, onDismiss: () -> Unit, onSave: (ComponentEntity, Boolean, String) -> Unit) {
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
    var activeColor by remember { mutableStateOf(existing?.colorActive?.takeUnless { it == "@THEME_ACTIVE" } ?: "#00BCD4") }
    var activeFollowsTheme by remember { mutableStateOf(existing?.colorActive == "@THEME_ACTIVE") }
    var inactiveColor by remember { mutableStateOf(existing?.colorInactive?.takeUnless { it == "@THEME_INACTIVE" } ?: "#64748B") }
    var inactiveFollowsTheme by remember { mutableStateOf(existing?.colorInactive == "@THEME_INACTIVE") }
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
    var scheduleChannel by remember { mutableIntStateOf(runCatching { JSONObject(existing?.payloadOn.orEmpty()).optInt("channel", 1).coerceIn(1, 4) }.getOrDefault(1)) }
    var timerChannel by remember { mutableIntStateOf(runCatching { JSONObject(existing?.payloadOn.orEmpty()).optInt("channel", 1).coerceIn(1, 4) }.getOrDefault(1)) }
    var scheduleOn by remember { mutableStateOf(runCatching { val n = JSONObject(existing?.payloadOn.orEmpty()).optInt("onMinute", 480); "%02d:%02d".format(n / 60, n % 60) }.getOrDefault("08:00")) }
    var scheduleOff by remember { mutableStateOf(runCatching { val n = JSONObject(existing?.payloadOn.orEmpty()).optInt("offMinute", 1320); "%02d:%02d".format(n / 60, n % 60) }.getOrDefault("22:00")) }
    var scheduleEnabled by remember { mutableStateOf(runCatching { JSONObject(existing?.payloadOn.orEmpty()).optBoolean("enabled", true) }.getOrDefault(true)) }
    // Warna aktif dan nonaktif disimpan terpisah pada ComponentEntity.
    val colorOptions = listOf(
        "#2563EB", "#06B6D4", "#14B8A6", "#22C55E",
        "#84CC16", "#EAB308", "#F97316", "#EF4444",
        "#EC4899", "#A855F7", "#8B5CF6", "#64748B"
    )
    val needsPublish = type in listOf("SWITCH", "RELAY", "BUTTON", "SLIDER", "DIMMER", "COLOR_PICKER", "RGB", "TIMER", "SCHEDULE")
    val needsSubscribe = type !in listOf("ROOM", "FLOOR", "GROUP")

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().heightIn(max = 760.dp)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (existing == null) "Buat komponen" else "Edit komponen", style = MaterialTheme.typography.titleLarge)
                        Text("Atur tampilan dan komunikasi MQTT secara manual", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Tutup") }
                }
                Spacer(Modifier.height(8.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = runCatching { Color(android.graphics.Color.parseColor(activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary).copy(alpha = .12f))) {
                        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(when (type) { "SLIDER", "DIMMER" -> Icons.Default.Tune; "GAUGE", "SENSOR" -> Icons.Default.Speed; "TIMER" -> Icons.Default.Timer; "ROOM", "FLOOR", "GROUP" -> Icons.Default.MeetingRoom; "BUTTON" -> Icons.Default.TouchApp; else -> Icons.Default.Widgets }, null, Modifier.size(34.dp), tint = runCatching { Color(android.graphics.Color.parseColor(activeColor)) }.getOrDefault(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(8.dp))
                            Column { Text(name.ifBlank { "Preview komponen" }, fontWeight = FontWeight.SemiBold); Text("${type.replace('_', ' ')} · $size", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                    Text("IDENTITAS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(name, { name = it; error = "" }, label = { Text("Nama komponen") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Box {
                        OutlinedButton(onClick = { topicMenu = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text(topics.firstOrNull { it.id == topicId }?.name ?: "Pilih Topic Group", modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(topicMenu, { topicMenu = false }) { topics.forEach { t -> DropdownMenuItem(text = { Text(t.name) }, onClick = { topicId = t.id; topicMenu = false }) } }
                    }
                    Box {
                        OutlinedButton(onClick = { typeMenu = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Jenis: ${type.replace('_', ' ')}", modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }
                        DropdownMenu(typeMenu, { typeMenu = false }) { listOf("SWITCH", "RELAY", "BUTTON", "SLIDER", "DIMMER", "GAUGE", "SENSOR", "TEXT_DISPLAY", "COLOR_PICKER", "RGB", "TIMER", "SCHEDULE", "ROOM", "FLOOR", "GROUP").forEach { t -> DropdownMenuItem(text = { Text(t.replace('_', ' ')) }, onClick = { type = t; typeMenu = false }) } }
                    }
                    Text("TAMPILAN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Ikon", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) { listOf("widgets", "power", "sensors", "thermostat", "light", "settings", "timer", "devices").forEach { key -> FilterChip(icon == key, { icon = key }, label = { Text(key) }) } }
                    Text("Warna aktif", style = MaterialTheme.typography.labelMedium)
                    Text("Warna indikator saat perangkat ON", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ikuti warna tema", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = activeFollowsTheme, onCheckedChange = { activeFollowsTheme = it })
                    }
                    if (!activeFollowsTheme) {
                        ColorPalette(colorOptions, activeColor, { activeColor = it })
                        OutlinedTextField(
                            value = activeColor, onValueChange = { candidate ->
                                val normalized = candidate.trim().uppercase()
                                if (normalized.matches(Regex("^#[0-9A-F]{0,6}$"))) activeColor = normalized
                            }, label = { Text("HEX aktif") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    } else Text("Menggunakan warna utama tema aplikasi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Warna nonaktif", style = MaterialTheme.typography.labelMedium)
                    Text("Warna indikator saat perangkat OFF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Ikuti warna tema", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = inactiveFollowsTheme, onCheckedChange = { inactiveFollowsTheme = it })
                    }
                    if (!inactiveFollowsTheme) {
                        ColorPalette(colorOptions, inactiveColor, { inactiveColor = it })
                        OutlinedTextField(
                            value = inactiveColor, onValueChange = { candidate ->
                                val normalized = candidate.trim().uppercase()
                                if (normalized.matches(Regex("^#[0-9A-F]{0,6}$"))) inactiveColor = normalized
                            }, label = { Text("HEX nonaktif") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                    } else Text("Menggunakan warna nonaktif tema aplikasi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("KOMUNIKASI MQTT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(pub, { pub = it.trim(); error = "" }, label = { Text("Publish Topic (opsional untuk sensor)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sub, { sub = it.trim(); error = "" }, label = { Text("Subscribe Topic (opsional untuk tombol) ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (needsPublish && type == "SCHEDULE") {
                        val context = LocalContext.current
                        Text("Jadwal harian dikelola ESP32. Saat disimpan, konfigurasi langsung dikirim ke firmware; perubahan dari ESP32 akan disinkronkan kembali melalui state/automation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Channel", modifier = Modifier.weight(1f))
                            (1..4).forEach { ch -> FilterChip(selected = scheduleChannel == ch, onClick = { scheduleChannel = ch; jsonPath = "$.channels[${ch - 1}]" }, label = { Text(ch.toString()) }) }
                        }
                        fun showScheduleTime(current: String, update: (String) -> Unit) {
                            val parts = current.split(":"); val h = parts.getOrNull(0)?.toIntOrNull() ?: 8; val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
                            TimePickerDialog(context, { _, hour, minute -> update("%02d:%02d".format(hour, minute)) }, h, m, true).show()
                        }
                        OutlinedButton(onClick = { showScheduleTime(scheduleOn) { scheduleOn = it } }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Waktu ON  $scheduleOn") }
                        OutlinedButton(onClick = { showScheduleTime(scheduleOff) { scheduleOff = it } }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Waktu OFF  $scheduleOff") }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Jadwal aktif", modifier = Modifier.weight(1f)); Switch(scheduleEnabled, { scheduleEnabled = it }) }
                        Text("Topic perintah: novia/{deviceId}/cmd/schedule · Status: novia/{deviceId}/state/automation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (needsPublish && type == "TIMER") {
                        Text("TIMER N2 menggunakan pemilih durasi saat tombol Mulai ditekan. Payload JSON dibuat otomatis oleh aplikasi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Channel relay", modifier = Modifier.weight(1f))
                            (1..4).forEach { ch -> FilterChip(timerChannel == ch, { timerChannel = ch }, label = { Text("CH$ch") }) }
                        }
                    } else if (needsPublish) {
                        Text("Payload dikirim persis seperti teks di bawah. Sesuaikan dengan format command firmware.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(onPayload, { onPayload = it }, label = { Text("Payload aksi / ON") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        if (type in listOf("SWITCH", "RELAY")) OutlinedTextField(offPayload, { offPayload = it }, label = { Text("Payload OFF / aksi kedua") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    if (needsSubscribe) {
                        val displayPath = if (type == "SCHEDULE") "$.channels[${scheduleChannel - 1}]" else jsonPath
                        OutlinedTextField(displayPath, { jsonPath = it }, label = { Text(if (type == "SCHEDULE") "JSONPath status channel (otomatis)" else "JSONPath nilai, contoh $.ch1") }, singleLine = true, modifier = Modifier.fillMaxWidth(), readOnly = type == "SCHEDULE")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(valueOn, { valueOn = it }, label = { Text("Nilai ON") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(valueOff, { valueOff = it }, label = { Text("Nilai OFF") }, modifier = Modifier.weight(1f))
                        }
                    }
                    if (type in listOf("SLIDER", "DIMMER", "GAUGE", "SENSOR")) {
                        Text("Rentang tampilan", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(minValue, { minValue = it }, label = { Text("Min") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(maxValue, { maxValue = it }, label = { Text("Maks") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, modifier = Modifier.weight(1f))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(qos, { qos = it.filter(Char::isDigit).take(1) }, label = { Text("QoS 0–2") }, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text("Retained")
                        Switch(retained, { retained = it })
                    }
                    Text("LAYOUT DASHBOARD", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { listOf("1x1", "2x1", "1x2", "2x2").forEach { sz -> FilterChip(size == sz, { size = sz }, label = { Text(sz) }) } }
                    Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(addToDashboard, { addToDashboard = it }); Text("Tampilkan di dashboard") }
                    if (topics.isEmpty()) Text("Buat Topic Group terlebih dahulu.", color = MaterialTheme.colorScheme.error)
                    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (existing != null) OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp)) { Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(4.dp)); Text("Duplikat") }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Batal") }
                    Button(onClick = {
                        when {
                            name.isBlank() -> error = "Nama komponen wajib diisi."
                            topicId.isBlank() -> error = "Pilih Topic Group terlebih dahulu."
                            needsPublish && pub.isBlank() -> error = "Publish Topic wajib diisi untuk jenis komponen ini."
                            needsSubscribe && sub.isBlank() -> error = "Subscribe Topic wajib diisi untuk jenis komponen ini."
                            !activeColor.matches(Regex("^#[0-9A-Fa-f]{6}$")) -> error = "Warna aktif harus berupa HEX 6 digit, contoh #2563EB."
                            !inactiveColor.matches(Regex("^#[0-9A-Fa-f]{6}$")) -> error = "Warna nonaktif harus berupa HEX 6 digit, contoh #64748B."
                            minValue.toFloatOrNull() == null || maxValue.toFloatOrNull() == null -> error = "Nilai minimum dan maksimum harus berupa angka."
                            (minValue.toFloatOrNull() ?: 0f) >= (maxValue.toFloatOrNull() ?: 100f) -> error = "Nilai maksimum harus lebih besar dari minimum."
                            else -> {
                                val id = existing?.id ?: UUID.randomUUID().toString()
                                val finalOn = if (type == "TIMER") JSONObject().put("action", "start").put("channel", timerChannel).put("durationMs", 60000L).put("target", true).toString() else if (type == "SCHEDULE") {
                                    fun minuteOfDay(v: String): Int { val p = v.split(":"); return (p[0].toInt() * 60 + p[1].toInt()).coerceIn(0, 1439) }
                                    JSONObject().put("channel", scheduleChannel).put("enabled", scheduleEnabled).put("onMinute", minuteOfDay(scheduleOn)).put("offMinute", minuteOfDay(scheduleOff)).toString()
                                } else onPayload
                                val finalOff = if (type == "TIMER") JSONObject().put("action", "cancel").put("channel", timerChannel).toString() else if (type == "SCHEDULE") finalOn else offPayload
                                val finalPath = if (type == "SCHEDULE") "$.channels[${scheduleChannel - 1}]" else if (type == "TIMER") "$.channels[${timerChannel - 1}].remainingMs" else jsonPath.trim()
                                onSave(ComponentEntity(id, topicId, name.trim(), type, pub.trim(), sub.trim(), finalOn, finalOff, if (finalOn.trim().startsWith("{") || finalOff.trim().startsWith("{")) "JSON" else "RAW_TEXT", finalPath, valueOn, valueOff, minValue.toFloatOrNull() ?: 0f, maxValue.toFloatOrNull() ?: 100f, unit, qos.toIntOrNull()?.coerceIn(0, 2) ?: 0, retained, icon, if (activeFollowsTheme) "@THEME_ACTIVE" else activeColor, if (inactiveFollowsTheme) "@THEME_INACTIVE" else inactiveColor), addToDashboard, size)
                            }
                        }
                    }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { Text("Simpan") }
                }
            }
        }
    }
}
