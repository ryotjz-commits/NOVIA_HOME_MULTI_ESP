package com.noviahome.multiesp

import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noviahome.multiesp.protocol.DeviceCommunicationManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

const val BLYNK = "BLYNK"
const val MQTT_BROKER = "MQTT_BROKER"
const val BLYNK_MQTT = "BLYNK_MQTT"
const val BLYNK_MQTT_CONVERTER = "BLYNK_MQTT_CONVERTER"

private val SoftBorderWidth = 0.75.dp

@Composable
private fun softBorder(color: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)): BorderStroke =
    BorderStroke(SoftBorderWidth, color)

data class DeviceInput(
    val deviceId: String,
    val name: String,
    val location: String,
    val protocol: String,
    val relayCount: Int,
    val relayNames: String,
    val blynkToken: String,
    val blynkVirtualPins: String,
    val mqttHost: String,
    val mqttPort: Int,
    val mqttUsername: String,
    val mqttPassword: String,
    val mqttClientId: String,
    val mqttTls: Boolean,
    val mqttTopics: String,
    val monitoringIntervalSec: Int
)

private val PremiumDarkColors = darkColorScheme(
    primary = Color(0xFF28D2C0),
    onPrimary = Color(0xFF042623),
    primaryContainer = Color(0xFF103A3D),
    onPrimaryContainer = Color(0xFFC8F7F1),
    secondary = Color(0xFF45C99A),
    onSecondary = Color(0xFF052B1E),
    secondaryContainer = Color(0xFF103A2E),
    onSecondaryContainer = Color(0xFFC9F4E3),
    tertiary = Color(0xFFEAB349),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFE8EEF5),
    surface = Color(0xFF121824),
    onSurface = Color(0xFFE8EEF5),
    surfaceVariant = Color(0xFF1A2232),
    onSurfaceVariant = Color(0xFF9AA8BC),
    outline = Color(0xFF2B364A),
    outlineVariant = Color(0xFF232C3D),
    error = Color(0xFFF27B7B),
    onError = Color(0xFF3A0B0B),
    errorContainer = Color(0xFF4A1B1E),
    onErrorContainer = Color(0xFFFDE2E2)
)

private val PremiumLightColors = lightColorScheme(
    primary = Color(0xFF0C7B75),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5EFEA),
    onPrimaryContainer = Color(0xFF083E3B),
    secondary = Color(0xFF168F6B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD6F2E8),
    onSecondaryContainer = Color(0xFF094936),
    tertiary = Color(0xFFC67A19),
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF152026),
    surface = Color(0xFFFCFEFD),
    onSurface = Color(0xFF152026),
    surfaceVariant = Color(0xFFE8EFEA),
    onSurfaceVariant = Color(0xFF52636B),
    outline = Color(0xFFC8D5D2),
    outlineVariant = Color(0xFFDCE5E2),
    error = Color(0xFFCC3B3B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE6E6),
    onErrorContainer = Color(0xFF7D1D1D)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoviaApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoviaApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val dao = remember { DeviceDatabase.getDatabase(context).deviceDao() }
    val devices by dao.observeAll().collectAsState(initial = emptyList())
    val eventDao = remember { DeviceDatabase.getDatabase(context).relayEventDao() }
    val recentEvents by eventDao.observeRecent().collectAsState(initial = emptyList())

    var showHistory by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val localPrefs = remember { context.getSharedPreferences("local_webview", android.content.Context.MODE_PRIVATE) }
    var localIp by remember { mutableStateOf(localPrefs.getString("esp_ip", "192.168.4.1") ?: "192.168.4.1") }
    var localModeOpen by remember { mutableStateOf(false) }
    var localRefreshKey by remember { mutableIntStateOf(0) }
    var localIpDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = localModeOpen) { localModeOpen = false }

    val appearancePrefs = remember {
        context.getSharedPreferences("novia_appearance", android.content.Context.MODE_PRIVATE)
    }
    var themeMode by remember {
        mutableStateOf(appearancePrefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM")
    }
    var themeConfig by remember { mutableStateOf(loadNoviaTheme(appearancePrefs)) }
    val updateThemeConfig: (NoviaThemeConfig) -> Unit = { updated ->
        themeConfig = updated
        saveNoviaTheme(appearancePrefs, updated)
    }
    val systemDark = isSystemInDarkTheme()
    val darkMode = when (themeMode) {
        "DARK" -> true
        "LIGHT" -> false
        else -> systemDark
    }

    var editorOpen by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<EspDeviceEntity?>(null) }
    var saving by remember { mutableStateOf(false) }
    var devicePendingDelete by remember { mutableStateOf<EspDeviceEntity?>(null) }
    var selectedDeviceId by remember {
        mutableStateOf(
            context.getSharedPreferences("novia_widget", android.content.Context.MODE_PRIVATE)
                .getLong("selected_device_id", -1L).takeIf { it > 0L }
        )
    }

    var selectedSection by remember { mutableIntStateOf(0) }

    val communication = remember { DeviceCommunicationManager() }
    val relayStates = remember { mutableStateMapOf<String, Boolean>() }
    val relayBusy = remember { mutableStateMapOf<String, Boolean>() }
    val pendingRelayStates = remember { mutableStateMapOf<String, Pair<Boolean, Long>>() }
    val powerEngine = remember { PowerMonitorEngine(context) }
    val localStateClient = remember { LocalEspStateClient() }
    var powerRefresh by remember { mutableIntStateOf(0) }

    val deviceConnectivity = remember { mutableStateMapOf<Long, Boolean>() }
    val deviceCloudUnavailable = remember { mutableStateMapOf<Long, Boolean>() }
    val deviceLastStatusCheck = remember { mutableStateMapOf<Long, Long>() }
    val deviceLastOnline = remember { mutableStateMapOf<Long, Long>() }
    val deviceLastBlynkSuccess = remember { mutableStateMapOf<Long, Long>() }

    val timerDeadlines = remember { mutableStateMapOf<String, Long>() }
    val timerTargets = remember { mutableStateMapOf<String, Boolean>() }
    val scheduleOnTimes = remember { mutableStateMapOf<String, String>() }
    val scheduleOffTimes = remember { mutableStateMapOf<String, String>() }
    val scheduleEnabled = remember { mutableStateMapOf<String, Boolean>() }
    var automationClockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            automationClockNow = System.currentTimeMillis()
            delay(1000)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            scope.launch { communication.disconnectAll() }
        }
    }

    LaunchedEffect(devices.map { it.id to it.monitoringIntervalSec }) {
        communication.retainDevices(devices.map { it.id }.toSet())
        val lastPoll = mutableMapOf<Long, Long>()
        while (isActive) {
            val now = SystemClock.elapsedRealtime()
            devices.forEach { device ->
                val intervalMs = device.monitoringIntervalSec.coerceIn(5, 3600) * 1000L
                if (now - (lastPoll[device.id] ?: 0L) >= intervalMs) {
                    lastPoll[device.id] = now
                    var successfulReads = 0
                    (0 until device.relayCount).forEach { relayIndex ->
                        communication.readRelay(device, relayIndex, localIp)
                            .onSuccess { raw ->
                                val normalized = raw.trim().lowercase()
                                val key = "${device.id}:$relayIndex"
                                val parsed = when (normalized) {
                                    "1", "true", "on", "high" -> true
                                    "0", "false", "off", "low" -> false
                                    else -> null
                                }
                                if (parsed != null) {
                                    successfulReads++
                                    val pending = pendingRelayStates[key]
                                    val observedAt = SystemClock.elapsedRealtime()
                                    if (pending != null && parsed != pending.first && observedAt < pending.second) {
                                        return@onSuccess
                                    }
                                    if (pending != null) pendingRelayStates.remove(key)
                                    val previous = relayStates[key]
                                    relayStates[key] = parsed
                                    val relayNameForPower = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty()
                                        .ifBlank { "Relay ${relayIndex + 1}" }
                                    powerEngine.updateRelay(device.id, relayIndex, relayNameForPower, parsed)
                                    if (previous != null && previous != parsed) {
                                        val relayName = relayNameForPower
                                        runCatching {
                                            eventDao.insert(
                                                RelayEventEntity(
                                                    deviceId = device.id,
                                                    deviceName = device.name,
                                                    relayIndex = relayIndex,
                                                    relayName = relayName,
                                                    eventType = "STATE_CHANGE",
                                                    detail = if (parsed) "ON" else "OFF"
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                    }
                    if (successfulReads > 0) {
                        deviceLastBlynkSuccess[device.id] = SystemClock.elapsedRealtime()
                    }
                }
            }
            delay(1000)
        }
    }

    LaunchedEffect(devices.map { it.id }) {
        val lastCheck = mutableMapOf<Long, Long>()
        while (isActive) {
            val now = SystemClock.elapsedRealtime()
            devices.forEach { device ->
                val dueForCheck = lastCheck[device.id]?.let { now - it >= 15_000L } ?: true
                if (dueForCheck) {
                    lastCheck[device.id] = now
                    val checkedAt = System.currentTimeMillis()
                    communication.isHardwareConnected(device, localIp)
                        .onSuccess { connected ->
                            deviceConnectivity[device.id] = connected
                            deviceCloudUnavailable[device.id] = false
                            deviceLastStatusCheck[device.id] = checkedAt
                            if (connected) deviceLastOnline[device.id] = checkedAt
                        }
                        .onFailure {
                            deviceConnectivity.remove(device.id)
                            deviceCloudUnavailable[device.id] = true
                            deviceLastStatusCheck[device.id] = checkedAt
                        }
                }
            }
            delay(1000)
        }
    }

    LaunchedEffect(localIp, selectedDeviceId, devices) {
        val localDevice = devices.firstOrNull { it.id == selectedDeviceId }
        if (localDevice != null) {
            while (isActive) {
                runCatching { localStateClient.readRelayStates(localIp) }
                    .onSuccess { states ->
                        val lastBlynkSuccess = deviceLastBlynkSuccess[localDevice.id] ?: 0L
                        val blynkFresh = lastBlynkSuccess > 0L &&
                            SystemClock.elapsedRealtime() - lastBlynkSuccess <= 15_000L
                        if (!blynkFresh) {
                            states.take(localDevice.relayCount).forEachIndexed { relayIndex, state ->
                                if (state != null) {
                                    val stateKey = "${localDevice.id}:$relayIndex"
                                    val pending = pendingRelayStates[stateKey]
                                    val observedAt = SystemClock.elapsedRealtime()
                                    if (pending == null || state == pending.first || observedAt >= pending.second) {
                                        if (pending != null) pendingRelayStates.remove(stateKey)
                                        val relayName = localDevice.relayNames.split(',').getOrNull(relayIndex)
                                            ?.trim().orEmpty().ifBlank { "Relay ${relayIndex + 1}" }
                                        powerEngine.updateRelay(localDevice.id, relayIndex, relayName, state)
                                        relayStates[stateKey] = state
                                    }
                                }
                            }
                            powerRefresh++
                        }
                    }
                delay(2000)
            }
        }
    }

    val colors = noviaColorScheme(themeConfig, darkMode)
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val totalRelays = remember(devices) { devices.sumOf { it.relayCount } }
    val activeRelays = remember(devices, relayStates.toMap()) {
        devices.sumOf { dev ->
            (0 until dev.relayCount).count { idx -> relayStates["${dev.id}:$idx"] == true }
        }
    }
    val onlineDevices = remember(devices, deviceConnectivity.toMap()) {
        devices.count { deviceConnectivity[it.id] == true }
    }
    val powerSnapshots = remember(devices, automationClockNow, powerRefresh) { powerEngine.snapshots(devices, automationClockNow) }
    val powerSessions = remember(powerRefresh, automationClockNow) { powerEngine.recentSessions(12) }
    val selectedDevice = devices.firstOrNull { it.id == selectedDeviceId } ?: devices.firstOrNull()
    val selectedDeviceIndex = devices.indexOfFirst { it.id == selectedDevice?.id }.coerceAtLeast(0)
    val dashboardListState = rememberLazyListState()

    LaunchedEffect(devices, selectedDeviceId) {
        if (devices.isNotEmpty() && devices.none { it.id == selectedDeviceId }) {
            selectedDeviceId = devices.last().id
        } else if (selectedDeviceId != null) {
            context.getSharedPreferences("novia_widget", android.content.Context.MODE_PRIVATE)
                .edit().putLong("selected_device_id", selectedDeviceId!!).apply()
            com.noviahome.multiesp.widget.NoviaWidgetProvider.refreshAll(context)
        }
    }

    MaterialTheme(
        colorScheme = colors,
        typography = noviaTypography(Typography(), themeConfig),
        shapes = Shapes(
            extraSmall = RoundedCornerShape((themeConfig.cardRadius / 3).coerceAtLeast(6).dp),
            small = RoundedCornerShape((themeConfig.cardRadius / 2).coerceAtLeast(8).dp),
            medium = RoundedCornerShape(themeConfig.cardRadius.dp),
            large = RoundedCornerShape((themeConfig.cardRadius + 4).dp),
            extraLarge = RoundedCornerShape((themeConfig.cardRadius + 8).dp)
        )
    ) {
        CompositionLocalProvider(LocalNoviaThemeConfig provides themeConfig) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !localModeOpen,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(292.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surface
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            item {
                                val brandStart = parseThemeColor(themeConfig.brandStartHex, Color(0xFF0C7B75))
                                val brandEnd = parseThemeColor(themeConfig.brandEndHex, Color(0xFF14424D))
                                val brandForeground = if ((brandStart.luminance() + brandEnd.luminance()) / 2f > 0.48f) {
                                    Color(0xFF111827)
                                } else {
                                    Color.White
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Brush.linearGradient(listOf(brandStart, brandEnd)))
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color.White.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Hub, contentDescription = null, tint = brandForeground, modifier = Modifier.size(23.dp))
                                    }
                                    Text("N2", color = brandForeground, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp))
                                    Text("SMART HOME CONTROLLER", color = brandForeground.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp))
                                }

                                Text(
                                    "MENU UTAMA",
                                    modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                NavigationDrawerItem(
                                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    label = { Text("Tambah Perangkat ESP") },
                                    selected = false,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        if (!saving) { editingDevice = null; editorOpen = true }
                                    },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                NavigationDrawerItem(
                                    icon = { Icon(Icons.Default.History, contentDescription = null) },
                                    label = { Text("Riwayat Aktivitas") },
                                    selected = false,
                                    onClick = { scope.launch { drawerState.close() }; showHistory = true },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                NavigationDrawerItem(
                                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    label = { Text("Pengaturan Aplikasi") },
                                    selected = false,
                                    onClick = { scope.launch { drawerState.close() }; showSettings = true },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                NavigationDrawerItem(
                                    icon = { Icon(Icons.Default.WifiOff, contentDescription = null) },
                                    label = { Text("Mode Offline / Lokal") },
                                    selected = localModeOpen,
                                    onClick = { scope.launch { drawerState.close() }; localIpDialog = true },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                                if (localModeOpen) {
                                    NavigationDrawerItem(
                                        icon = { Icon(Icons.Default.Hub, contentDescription = null) },
                                        label = { Text("Kembali ke Dashboard APK") },
                                        selected = false,
                                        onClick = { scope.launch { drawerState.close() }; localModeOpen = false },
                                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    thickness = SoftBorderWidth,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                                if (devices.isNotEmpty()) {
                                    Text(
                                        "PERANGKAT TERDAFTAR",
                                        modifier = Modifier.padding(start = 28.dp, top = 4.dp, bottom = 8.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            items(devices, key = { "drawer-${it.id}" }) { device ->
                                val isSelected = selectedDeviceId == device.id
                                NavigationDrawerItem(
                                    icon = {
                                        Icon(
                                            Icons.Default.Memory,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    label = {
                                        Column {
                                            Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                device.location.ifBlank { device.protocol },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        selectedDeviceId = device.id
                                        scope.launch {
                                            drawerState.close()
                                            dashboardListState.animateScrollToItem(0)
                                        }
                                    },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                            }
                        }
                    }
                }
            ) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        if (!localModeOpen) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                shadowElevation = 0.dp,
                                border = BorderStroke(0.dp, Color.Transparent)
                            ) {
                                Column {
                                    TopAppBar(
                                        navigationIcon = {
                                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                                Icon(Icons.Default.Menu, contentDescription = "Buka menu")
                                            }
                                        },
                                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                                        title = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(
                                                            Brush.linearGradient(
                                                                listOf(
                                                                    MaterialTheme.colorScheme.primary,
                                                                    MaterialTheme.colorScheme.secondary
                                                                )
                                                            )
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Hub, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                                }
                                                Column {
                                                    Text("N2", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp))
                                                    Text(
                                                        "SMART HOME CONTROLLER",
                                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        },
                                        actions = {
                                            FilledTonalIconButton(onClick = { showHistory = true }, shape = RoundedCornerShape(11.dp)) {
                                                Icon(Icons.Default.History, contentDescription = "Riwayat aktivitas")
                                            }
                                            Spacer(Modifier.width(4.dp))
                                            FilledTonalIconButton(onClick = { showSettings = true }, shape = RoundedCornerShape(11.dp)) {
                                                Icon(Icons.Default.Settings, contentDescription = "Pengaturan aplikasi")
                                            }
                                            Spacer(Modifier.width(8.dp))
                                        }
                                    )
                                    HorizontalDivider(
                                        thickness = SoftBorderWidth,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    )
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (!localModeOpen) {
                            Column {
                                HorizontalDivider(
                                    thickness = SoftBorderWidth,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    windowInsets = NavigationBarDefaults.windowInsets
                                ) {
                                    val destinations = listOf(
                                        Triple("Home", Icons.Default.PowerSettingsNew, 0),
                                        Triple("Monitor", Icons.Default.ShowChart, 1),
                                        Triple("Jadwal", Icons.Default.CalendarMonth, 2),
                                        Triple("Timer", Icons.Default.Timer, 3),
                                        Triple("Energi", Icons.Default.Bolt, 4)
                                    )
                                    destinations.forEach { (label, icon, section) ->
                                        NavigationBarItem(
                                            selected = selectedSection == section,
                                            onClick = { selectedSection = section },
                                            icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(21.dp)) },
                                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                            alwaysShowLabel = true,
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { padding ->
                    if (localModeOpen) {
                        LocalWebViewScreen(localIp, localRefreshKey, Modifier.fillMaxSize()) { localIpDialog = true }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                        ) {
                            if (devices.isNotEmpty()) {
                                ScrollableTabRow(
                                    selectedTabIndex = selectedDeviceIndex,
                                    edgePadding = 16.dp,
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    divider = {
                                        HorizontalDivider(
                                            thickness = SoftBorderWidth,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                        )
                                    }
                                ) {
                                    devices.forEachIndexed { index, device ->
                                        Tab(
                                            selected = index == selectedDeviceIndex,
                                            onClick = {
                                                selectedDeviceId = device.id
                                                scope.launch { dashboardListState.animateScrollToItem(0) }
                                            },
                                            text = { Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                state = dashboardListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = themeConfig.spacing.dp),
                                contentPadding = PaddingValues(top = themeConfig.spacing.dp, bottom = (themeConfig.spacing * 2).dp),
                                verticalArrangement = Arrangement.spacedBy(themeConfig.spacing.dp)
                            ) {
                                if (selectedDevice == null) {
                                    item(key = "empty-device-state") {
                                        EmptyDeviceState(
                                            onAddClick = {
                                                if (!saving) { editingDevice = null; editorOpen = true }
                                            }
                                        )
                                    }
                                } else if (selectedSection == 0) {
                                    item(key = "home-overview-${selectedDevice.id}") {
                                        DashboardSummaryHeader(
                                            modifier = Modifier.fillMaxWidth(),
                                            totalDevices = devices.size,
                                            onlineDevices = onlineDevices,
                                            activeRelays = activeRelays,
                                            totalRelays = totalRelays
                                        )
                                    }
                                    item(key = "simple-switches-${selectedDevice.id}") {
                                        PremiumRelayDashboard(
                                            device = selectedDevice,
                                            relayStates = relayStates,
                                            relayBusy = relayBusy,
                                            online = deviceConnectivity[selectedDevice.id],
                                            cloudUnavailable = deviceCloudUnavailable[selectedDevice.id] == true,
                                            onEdit = { editingDevice = selectedDevice; editorOpen = true },
                                            onDelete = { devicePendingDelete = selectedDevice },
                                            onRelayToggle = { relayIndex, newValue ->
                                                val device = selectedDevice
                                                val stateKey = "${device.id}:$relayIndex"
                                                if (relayBusy[stateKey] != true) scope.launch {
                                                    relayBusy[stateKey] = true
                                                    val previousState = relayStates[stateKey]
                                                    pendingRelayStates[stateKey] = newValue to (SystemClock.elapsedRealtime() + 8_000L)
                                                    relayStates[stateKey] = newValue
                                                    communication.setRelay(device, relayIndex, newValue, localIp)
                                                        .onSuccess {
                                                            val relayName = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty()
                                                                .ifBlank { "Relay ${relayIndex + 1}" }
                                                            eventDao.insert(
                                                                RelayEventEntity(
                                                                    deviceId = device.id,
                                                                    deviceName = device.name,
                                                                    relayIndex = relayIndex,
                                                                    relayName = relayName,
                                                                    eventType = "COMMAND",
                                                                    detail = if (newValue) "ON diminta" else "OFF diminta"
                                                                )
                                                            )
                                                            Toast.makeText(context, "${device.name}: perintah terkirim", Toast.LENGTH_SHORT).show()
                                                        }
                                                        .onFailure {
                                                            pendingRelayStates.remove(stateKey)
                                                            if (previousState == null) relayStates.remove(stateKey) else relayStates[stateKey] = previousState
                                                            Toast.makeText(context, "Gagal mengirim: ${it.message}", Toast.LENGTH_LONG).show()
                                                        }
                                                    relayBusy[stateKey] = false
                                                }
                                            }
                                        )
                                    }
                                } else if (selectedSection == 1) {
                                    item(key = "monitoring-fleet-overview") {
                                        FleetMonitoringOverview(
                                            devices = devices,
                                            connectivity = deviceConnectivity,
                                            lastPoll = deviceLastStatusCheck,
                                            cloudUnavailable = deviceCloudUnavailable,
                                            lastOnline = deviceLastOnline,
                                            relayStates = relayStates,
                                            recentEvents = recentEvents
                                        )
                                    }
                                    item(key = "monitoring-${selectedDevice.id}") {
                                        DeviceMonitoringPanel(
                                            device = selectedDevice,
                                            online = deviceConnectivity[selectedDevice.id],
                                            cloudUnavailable = deviceCloudUnavailable[selectedDevice.id] == true,
                                            lastPollMillis = deviceLastStatusCheck[selectedDevice.id],
                                            lastOnlineMillis = deviceLastOnline[selectedDevice.id],
                                            relayCount = selectedDevice.relayCount,
                                            knownRelayCount = (0 until selectedDevice.relayCount).count { relayStates.containsKey("${selectedDevice.id}:$it") },
                                            timerDeadlines = timerDeadlines,
                                            timerTargets = timerTargets,
                                            scheduleOnTimes = scheduleOnTimes,
                                            scheduleOffTimes = scheduleOffTimes,
                                            scheduleEnabled = scheduleEnabled,
                                            clockNow = automationClockNow
                                        )
                                    }
                                } else if (selectedSection == 4) {
                                    item(key = "power-monitor") {
                                        PowerMonitorPanel(
                                            devices = devices,
                                            snapshots = powerSnapshots,
                                            sessions = powerSessions,
                                            tariff = powerEngine.tariff(),
                                            onSetWatt = { deviceId, relayIndex, watt ->
                                                powerEngine.setWatt(
                                                    deviceId,
                                                    relayIndex,
                                                    powerSnapshots.firstOrNull { it.deviceId == deviceId && it.relayIndex == relayIndex }?.relayName ?: "Relay ${relayIndex + 1}",
                                                    watt
                                                )
                                                powerRefresh++
                                            },
                                            onReset = {
                                                powerEngine.resetAll(devices)
                                                powerRefresh++
                                            }
                                        )
                                    }
                                } else {
                                    item(key = "automation-${selectedDevice.id}-$selectedSection") {
                                        AutomationPanel(
                                            device = selectedDevice,
                                            section = if (selectedSection == 2) 2 else 1,
                                            communication = communication,
                                            localAddress = localIp,
                                            timerDeadlines = timerDeadlines,
                                            timerTargets = timerTargets,
                                            scheduleOnTimes = scheduleOnTimes,
                                            scheduleOffTimes = scheduleOffTimes,
                                            scheduleEnabled = scheduleEnabled
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            devicePendingDelete?.let { target ->
                AlertDialog(
                    onDismissRequest = { devicePendingDelete = null },
                    containerColor = MaterialTheme.colorScheme.surface,
                    icon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    title = { Text("Hapus Perangkat?", fontWeight = FontWeight.Bold) },
                    text = { Text("Perangkat \"${target.name}\" dan riwayat aktivitasnya akan dihapus permanen dari aplikasi.", style = MaterialTheme.typography.bodyMedium) },
                    confirmButton = {
                        Button(
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                            onClick = {
                                val toDelete = target
                                devicePendingDelete = null
                                scope.launch {
                                    try {
                                        communication.disconnect(toDelete.id)
                                        eventDao.deleteForDevice(toDelete.id)
                                        dao.deleteById(toDelete.id)
                                        deviceConnectivity.remove(toDelete.id)
                                        deviceCloudUnavailable.remove(toDelete.id)
                                        deviceLastStatusCheck.remove(toDelete.id)
                                        deviceLastOnline.remove(toDelete.id)
                                        deviceLastBlynkSuccess.remove(toDelete.id)
                                        relayStates.keys.filter { it.startsWith("${toDelete.id}:") }.forEach(relayStates::remove)
                                        Toast.makeText(context, "Perangkat dihapus", Toast.LENGTH_SHORT).show()
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Gagal menghapus", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) { Text("Hapus") }
                    },
                    dismissButton = { TextButton(onClick = { devicePendingDelete = null }) { Text("Batal") } },
                    shape = RoundedCornerShape(22.dp)
                )
            }

            if (localIpDialog) {
                var editedIp by remember(localIpDialog, localIp) { mutableStateOf(localIp) }
                AlertDialog(
                    onDismissRequest = { localIpDialog = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    icon = { Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = { Text("Alamat ESP32 Lokal", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Masukkan IP ESP32 yang terhubung ke jaringan Wi-Fi yang sama dengan HP.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(
                                value = editedIp,
                                onValueChange = { editedIp = it.trim() },
                                singleLine = true,
                                label = { Text("IP address") },
                                placeholder = { Text("192.168.4.1") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Contoh: 192.168.4.1 atau 192.168.1.50:80", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val candidate = editedIp.removePrefix("http://").removePrefix("https://").trim().trimEnd('/')
                            val valid = candidate.matches(Regex("^(\\d{1,3}\\.){3}\\d{1,3}(:\\d{1,5})?$")) &&
                                candidate.substringBefore(':').split('.').all { it.toIntOrNull() in 0..255 } &&
                                candidate.substringAfter(':', "80").toIntOrNull()?.let { it in 1..65535 } == true
                            if (valid) {
                                localIp = candidate
                                localPrefs.edit().putString("esp_ip", candidate).apply()
                                localModeOpen = true
                                localIpDialog = false
                                localRefreshKey++
                            } else {
                                Toast.makeText(context, "Format IP atau port tidak valid", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("Simpan & Buka") }
                    },
                    dismissButton = { TextButton(onClick = { localIpDialog = false }) { Text("Batal") } },
                    shape = RoundedCornerShape(22.dp)
                )
            }

            if (showHistory) {
                HistoryDialog(
                    events = recentEvents,
                    onDismiss = { showHistory = false },
                    onClear = {
                        scope.launch {
                            eventDao.deleteBefore(System.currentTimeMillis())
                            Toast.makeText(context, "Riwayat dibersihkan", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            if (showSettings) {
                AlertDialog(
                    onDismissRequest = { showSettings = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    icon = { Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    title = { Text("Pengaturan N2", fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Atur tema, warna, teks, dan bentuk komponen N2.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = softBorder()
                            ) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text("Mode tampilan", fontWeight = FontWeight.SemiBold)
                                            Text("Pilih otomatis, terang, atau gelap.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    listOf("SYSTEM" to "Ikuti sistem Android", "LIGHT" to "Mode terang", "DARK" to "Mode gelap").forEach { (value, label) ->
                                        Row(
                                            Modifier.fillMaxWidth().clickable {
                                                themeMode = value
                                                appearancePrefs.edit().putString("theme_mode", value).apply()
                                            }.padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(selected = themeMode == value, onClick = {
                                                themeMode = value
                                                appearancePrefs.edit().putString("theme_mode", value).apply()
                                            })
                                            Text(label, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                            Text("THEME STUDIO", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            ThemeStudioControls(config = themeConfig, onChange = updateThemeConfig)
                            TextButton(onClick = { updateThemeConfig(NoviaThemeConfig()) }, modifier = Modifier.align(Alignment.End)) {
                                Text("Reset tema")
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Selesai") } },
                    dismissButton = {
                        if (selectedDevice != null) {
                            TextButton(onClick = { showSettings = false; editingDevice = selectedDevice; editorOpen = true }) {
                                Text("Konfigurasi ESP")
                            }
                        }
                    },
                    shape = RoundedCornerShape(22.dp)
                )
            }

            if (editorOpen) {
                DeviceConfigDialog(
                    initialDevice = editingDevice,
                    saving = saving,
                    onDismiss = { if (!saving) editorOpen = false },
                    onSave = { input ->
                        scope.launch {
                            saving = true
                            try {
                                val existing = editingDevice
                                if (existing != null) communication.disconnect(existing.id)
                                val entity = EspDeviceEntity(
                                    id = existing?.id ?: 0L,
                                    deviceId = input.deviceId,
                                    name = input.name,
                                    location = input.location,
                                    protocol = input.protocol,
                                    relayCount = input.relayCount,
                                    relayNames = input.relayNames,
                                    blynkTokenEncrypted = SecureStorage.encrypt(input.blynkToken),
                                    blynkVirtualPins = input.blynkVirtualPins,
                                    mqttHost = input.mqttHost,
                                    mqttPort = input.mqttPort,
                                    mqttUsername = input.mqttUsername,
                                    mqttPasswordEncrypted = SecureStorage.encrypt(input.mqttPassword),
                                    mqttClientId = input.mqttClientId,
                                    mqttTls = input.mqttTls,
                                    mqttTopics = input.mqttTopics,
                                    monitoringIntervalSec = input.monitoringIntervalSec
                                )
                                if (existing == null) {
                                    selectedDeviceId = dao.insert(entity)
                                } else {
                                    dao.update(entity)
                                    selectedDeviceId = existing.id
                                }
                                Toast.makeText(context, "Konfigurasi berhasil disimpan", Toast.LENGTH_SHORT).show()
                                editorOpen = false
                            } catch (e: Exception) {
                                Toast.makeText(context, "Gagal menyimpan: ${e.message ?: "Kesalahan"}", Toast.LENGTH_LONG).show()
                            } finally {
                                saving = false
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DashboardSummaryHeader(
    modifier: Modifier = Modifier,
    totalDevices: Int,
    onlineDevices: Int,
    activeRelays: Int,
    totalRelays: Int
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = softBorder(),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Ringkasan Sistem", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("Kondisi perangkat dan relay saat ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatChipCard(Modifier.weight(1f), Icons.Default.Router, "Online", "$onlineDevices/$totalDevices", MaterialTheme.colorScheme.secondary)
                StatChipCard(Modifier.weight(1f), Icons.Default.Bolt, "Relay Aktif", "$activeRelays/$totalRelays", MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun StatChipCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = softBorder()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PremiumRelayDashboard(
    device: EspDeviceEntity,
    relayStates: Map<String, Boolean>,
    relayBusy: Map<String, Boolean>,
    online: Boolean?,
    cloudUnavailable: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRelayToggle: (Int, Boolean) -> Unit
) {
    val themeConfig = LocalNoviaThemeConfig.current
    val activeCount = (0 until device.relayCount).count { relayStates["${device.id}:$it"] == true }
    val knownCount = (0 until device.relayCount).count { relayStates.containsKey("${device.id}:$it") }
    val statusLabel = when {
        online == true -> if (device.protocol == MQTT_BROKER) "Terhubung ke MQTT" else "Terhubung ke Blynk"
        online == false -> "ESP32 Offline"
        cloudUnavailable -> "Cloud tidak tersedia"
        else -> "Belum diverifikasi"
    }
    val statusTint = when (online) {
        true -> MaterialTheme.colorScheme.secondary
        false -> MaterialTheme.colorScheme.error
        null -> MaterialTheme.colorScheme.tertiary
    }

    Column(verticalArrangement = Arrangement.spacedBy(themeConfig.spacing.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(themeConfig.cardRadius.dp),
            color = MaterialTheme.colorScheme.surface,
            border = softBorder()
        ) {
            Column(
                modifier = Modifier.padding(themeConfig.spacing.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Kontrol Rumah", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(device.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Surface(
                            shape = CircleShape,
                            color = statusTint.copy(alpha = 0.12f),
                            border = BorderStroke(SoftBorderWidth, statusTint.copy(alpha = 0.25f))
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(statusTint))
                                Text(statusLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = statusTint, maxLines = 1)
                            }
                        }
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Ubah konfigurasi perangkat")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus perangkat", tint = MaterialTheme.colorScheme.error)
                    }
                }
                HorizontalDivider(thickness = SoftBorderWidth, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Relay menyala", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("$activeCount", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            Text("/ ${device.relayCount} relay", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                        }
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Status terbaca", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$knownCount dari ${device.relayCount}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Saklar perangkat", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("Ketuk saklar untuk mengubah daya", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), border = softBorder()) {
                Text("${device.relayCount} CH", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val relayIndices = (0 until device.relayCount).toList()
        relayIndices.chunked(2).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(themeConfig.spacing.dp)) {
                rowItems.forEach { index ->
                    val key = "${device.id}:$index"
                    val known = relayStates.containsKey(key)
                    val isOn = relayStates[key] == true
                    val busy = relayBusy[key] == true
                    val name = device.relayNames.split(',').getOrNull(index)?.trim().orEmpty().ifBlank { "Relay ${index + 1}" }
                    val accent = if (isOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(themeConfig.cardRadius.dp),
                        color = if (isOn) MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            SoftBorderWidth,
                            if (isOn) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                                }
                                Text("CH ${index + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    when {
                                        busy -> "Mengirim perintah…"
                                        !known -> "Menunggu status"
                                        isOn -> "Sedang menyala"
                                        else -> "Sedang mati"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (known && isOn) "ON" else "OFF",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Spacer(Modifier.weight(1f))
                                Switch(
                                    checked = known && isOn,
                                    onCheckedChange = { onRelayToggle(index, it) },
                                    enabled = !busy
                                )
                            }
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(
            "Status relay diperbarui otomatis dari perangkat. Perubahan saklar akan dikonfirmasi melalui koneksi aktif.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusAutomationBox(title: String, subtitle: String, value: String, active: Boolean) {
    val tint = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(SoftBorderWidth, tint.copy(alpha = if (active) 0.3f else 0.4f))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = tint, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ProtocolChoice(protocol: String, onChange: (String) -> Unit) {
    val options = listOf(MQTT_BROKER to "MQTT Broker (EMQX) · Utama", BLYNK to "Blynk HTTPS · Legacy")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) ->
            val selected = protocol == key
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onChange(key) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(
                    SoftBorderWidth,
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RadioButton(selected = selected, onClick = null)
                    Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal))
                }
            }
        }
    }
}
