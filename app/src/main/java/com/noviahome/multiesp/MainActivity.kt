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
import androidx.compose.material.icons.filled.LightMode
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
    primary = Color(0xFF20D6C2),
    onPrimary = Color(0xFF032522),
    primaryContainer = Color(0xFF104B49),
    onPrimaryContainer = Color(0xFFC7FFF6),
    secondary = Color(0xFF4ADEB5),
    onSecondary = Color(0xFF042F1E),
    secondaryContainer = Color(0xFF0D4A33),
    onSecondaryContainer = Color(0xFFC8F7E3),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF070B14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF101A2A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val PremiumLightColors = lightColorScheme(
    primary = Color(0xFF087F78),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB9F3EA),
    onPrimaryContainer = Color(0xFF063D39),
    secondary = Color(0xFF0F9F83),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = Color(0xFFD97706),
    background = Color(0xFFF2F8F7),
    onBackground = Color(0xFF102321),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF102321),
    surfaceVariant = Color(0xFFDDEBE8),
    onSurfaceVariant = Color(0xFF48635F),
    outline = Color(0xFFB9D0CB),
    outlineVariant = Color(0xFFDDEBE8),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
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

    val dao = remember {
        DeviceDatabase.getDatabase(context).deviceDao()
    }

    val devices by dao.observeAll()
        .collectAsState(initial = emptyList())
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
    var editingDevice by remember {
        mutableStateOf<EspDeviceEntity?>(null)
    }
    var saving by remember { mutableStateOf(false) }
    var devicePendingDelete by remember { mutableStateOf<EspDeviceEntity?>(null) }
    var selectedDeviceId by remember { mutableStateOf<Long?>(context.getSharedPreferences("novia_widget", android.content.Context.MODE_PRIVATE).getLong("selected_device_id", -1L).takeIf { it > 0L }) }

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
        while (isActive) { automationClockNow = System.currentTimeMillis(); delay(1000) }
    }

    DisposableEffect(Unit) {
        onDispose {
            scope.launch {
                communication.disconnectAll()
            }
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
                                    val relayNameForPower = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty().ifBlank { "Relay ${relayIndex + 1}" }
                                    powerEngine.updateRelay(device.id, relayIndex, relayNameForPower, parsed)
                                    if (previous != null && previous != parsed) {
                                        val relayName = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty().ifBlank { "Relay ${relayIndex + 1}" }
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
                            .onFailure { }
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
            extraSmall = RoundedCornerShape((themeConfig.cardRadius / 3).coerceAtLeast(4).dp),
            small = RoundedCornerShape((themeConfig.cardRadius / 2).coerceAtLeast(6).dp),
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
                    modifier = Modifier.width(300.dp),
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                    drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        item {
                            val brandStart = parseThemeColor(themeConfig.brandStartHex, Color(0xFF0C7770))
                            val brandEnd = parseThemeColor(themeConfig.brandEndHex, Color(0xFF123C46))
                            val brandForeground =
                                if ((brandStart.luminance() + brandEnd.luminance()) / 2f > 0.48f) {
                                    Color(0xFF111827)
                                } else {
                                    Color.White
                                }

                            // Header Sidebar gaya Profil
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Brush.linearGradient(listOf(brandStart, brandEnd)))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    // Ikon Dashboard proporsional seperti avatar profil
                                    Surface(
                                        modifier = Modifier.size(52.dp),
                                        shape = CircleShape,
                                        color = brandForeground.copy(alpha = 0.16f),
                                        border = BorderStroke(1.5.dp, brandForeground.copy(alpha = 0.35f))
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Hub,
                                                contentDescription = "N2 Dashboard",
                                                tint = brandForeground,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            "N2 Dashboard",
                                            color = brandForeground,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.4.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "Smart Home Controller",
                                            color = brandForeground.copy(alpha = 0.8f),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 0.5.sp
                                            ),
                                            maxLines = 1
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = brandForeground.copy(alpha = 0.15f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (onlineDevices > 0) Color(0xFF4ADE80)
                                                            else brandForeground.copy(alpha = 0.5f)
                                                        )
                                                )
                                                Text(
                                                    "$onlineDevices/${devices.size} Online",
                                                    color = brandForeground,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                "MENU UTAMA",
                                modifier = Modifier.padding(start = 26.dp, top = 14.dp, bottom = 6.dp),
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )

                            val drawerItemColors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            )

                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                label = { Text("Tambah Perangkat ESP") },
                                selected = false,
                                colors = drawerItemColors,
                                shape = RoundedCornerShape(14.dp),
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
                                colors = drawerItemColors,
                                shape = RoundedCornerShape(14.dp),
                                onClick = { scope.launch { drawerState.close() }; showHistory = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text("Pengaturan Aplikasi") },
                                selected = false,
                                colors = drawerItemColors,
                                shape = RoundedCornerShape(14.dp),
                                onClick = { scope.launch { drawerState.close() }; showSettings = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.WifiOff, contentDescription = null) },
                                label = { Text("Mode Offline / Lokal") },
                                selected = localModeOpen,
                                colors = drawerItemColors,
                                shape = RoundedCornerShape(14.dp),
                                onClick = { scope.launch { drawerState.close() }; localIpDialog = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            if (localModeOpen) {
                                NavigationDrawerItem(
                                    icon = { Icon(Icons.Default.Hub, contentDescription = null) },
                                    label = { Text("Kembali ke Dashboard APK") },
                                    selected = false,
                                    colors = drawerItemColors,
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = { scope.launch { drawerState.close() }; localModeOpen = false },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )

                            if (devices.isNotEmpty()) {
                                Text(
                                    "PERANGKAT TERDAFTAR",
                                    modifier = Modifier.padding(start = 26.dp, top = 2.dp, bottom = 8.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        items(devices, key = { "drawer-${it.id}" }) { device ->
                            val isSelected = selectedDeviceId == device.id
                            NavigationDrawerItem(
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Memory,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                label = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                device.name,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                            Text(
                                                device.location.ifBlank { device.protocol },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when (deviceConnectivity[device.id]) {
                                                        true -> MaterialTheme.colorScheme.secondary
                                                        false -> MaterialTheme.colorScheme.error
                                                        null -> MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                )
                                        )
                                    }
                                },
                                selected = isSelected,
                                shape = RoundedCornerShape(14.dp),
                                onClick = {
                                    selectedDeviceId = device.id
                                    scope.launch {
                                        drawerState.close()
                                        dashboardListState.animateScrollToItem(2)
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
                if (!localModeOpen) Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                ) {
                    Column {
                        TopAppBar(
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Buka menu")
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(38.dp),
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Box(
                                            modifier = Modifier.background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.secondary
                                                    )
                                                )
                                            ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Hub,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            "N2",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.6.sp
                                            )
                                        )
                                        Text(
                                            "Smart Home Controller",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            actions = {
                                FilledTonalIconButton(
                                    onClick = { showHistory = true },
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.History,
                                        contentDescription = "Riwayat aktivitas",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                FilledTonalIconButton(
                                    onClick = { showSettings = true },
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Pengaturan aplikasi",
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                            }
                        )
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            },
            bottomBar = {
                if (!localModeOpen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 10.dp,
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
                                icon = {
                                    Icon(
                                        icon,
                                        contentDescription = label,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            if (localModeOpen) {
                LocalWebViewScreen(localIp, localRefreshKey, Modifier.fillMaxSize()) { localIpDialog = true }
            } else Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (devices.isNotEmpty()) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedDeviceIndex,
                        edgePadding = 16.dp,
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {}
                    ) {
                        devices.forEachIndexed { index, device ->
                            Tab(
                                selected = index == selectedDeviceIndex,
                                onClick = {
                                    selectedDeviceId = device.id
                                    scope.launch { dashboardListState.animateScrollToItem(2) }
                                },
                                text = {
                                    Text(
                                        device.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
                                    if (!saving) {
                                        editingDevice = null
                                        editorOpen = true
                                    }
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
                                onEdit = {
                                    editingDevice = selectedDevice
                                    editorOpen = true
                                },
                                onDelete = {
                                    devicePendingDelete = selectedDevice
                                },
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
                                                val relayName = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty().ifBlank { "Relay ${relayIndex + 1}" }
                                                eventDao.insert(RelayEventEntity(deviceId = device.id, deviceName = device.name, relayIndex = relayIndex, relayName = relayName, eventType = "COMMAND", detail = if (newValue) "ON diminta" else "OFF diminta"))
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

        // Delete Confirmation Dialog
        devicePendingDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { devicePendingDelete = null },
                icon = {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = { Text("Hapus Perangkat?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Perangkat \"${target.name}\" dan riwayat aktivitasnya akan dihapus permanen dari aplikasi.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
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
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Gagal menghapus", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    ) {
                        Text("Hapus")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { devicePendingDelete = null }) {
                        Text("Batal")
                    }
                }
            )
        }

        if (localIpDialog) {
            var editedIp by remember(localIpDialog, localIp) { mutableStateOf(localIp) }
            AlertDialog(
                onDismissRequest = { localIpDialog = false },
                icon = { Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = { Text("Alamat ESP32 Lokal", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Masukkan IP ESP32 yang terhubung ke jaringan Wi-Fi yang sama dengan HP.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(value = editedIp, onValueChange = { editedIp = it.trim() }, singleLine = true,
                            label = { Text("IP address") }, placeholder = { Text("192.168.4.1") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth())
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
                        } else Toast.makeText(context, "Format IP atau port tidak valid", Toast.LENGTH_SHORT).show()
                    }) { Text("Simpan & Buka") }
                },
                dismissButton = { TextButton(onClick = { localIpDialog = false }) { Text("Batal") } },
                shape = RoundedCornerShape(26.dp)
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
                icon = { Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = { Text("Pengaturan N2", fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Atur tema, warna, teks, dan bentuk komponen N2.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Mode tampilan", fontWeight = FontWeight.SemiBold)
                                        Text("Pilih otomatis, terang, atau gelap.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                listOf("SYSTEM" to "Ikuti sistem Android", "LIGHT" to "Mode terang", "DARK" to "Mode gelap").forEach { (value, label) ->
                                    Row(Modifier.fillMaxWidth().clickable {
                                        themeMode = value
                                        appearancePrefs.edit().putString("theme_mode", value).apply()
                                    }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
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
                        TextButton(onClick = {
                            val defaults = NoviaThemeConfig()
                            updateThemeConfig(defaults)
                        }, modifier = Modifier.align(Alignment.End)) { Text("Reset tema") }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Monitoring perangkat", fontWeight = FontWeight.SemiBold)
                                    Text("Interval monitoring diatur pada konfigurasi masing-masing ESP.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Text("N2 • Multi ESP Controller", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Selesai") } },
                dismissButton = {
                    if (selectedDevice != null) {
                        TextButton(onClick = {
                            showSettings = false
                            editingDevice = selectedDevice
                            editorOpen = true
                        }) { Text("Konfigurasi ESP") }
                    }
                },
                shape = RoundedCornerShape(26.dp)
            )
        }

        if (editorOpen) {
            DeviceConfigDialog(
                initialDevice = editingDevice,
                saving = saving,
                onDismiss = {
                    if (!saving) editorOpen = false
                },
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

                            Toast.makeText(
                                context,
                                "Konfigurasi berhasil disimpan",
                                Toast.LENGTH_SHORT
                            ).show()

                            editorOpen = false

                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "Gagal menyimpan: ${e.message ?: "Kesalahan"}",
                                Toast.LENGTH_LONG
                            ).show()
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
private fun LocalWebViewScreen(
    ipAddress: String,
    refreshKey: Int,
    modifier: Modifier = Modifier,
    onEditAddress: () -> Unit
) {
    val host = ipAddress.substringBefore(':')
    val port = ipAddress.substringAfter(':', "80")
    val targetUrl = "http://$host" + if (port == "80") "" else ":$port"

    var webView by remember { mutableStateOf<WebView?>(null) }
    var pageError by remember(ipAddress) { mutableStateOf<String?>(null) }
    var loading by remember(ipAddress) { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }

    BackHandler(enabled = canGoBack) {
        webView?.let { view ->
            if (view.canGoBack()) view.goBack() else canGoBack = false
        }
    }

    val activeWebView = webView
    DisposableEffect(activeWebView) {
        onDispose {
            activeWebView?.apply {
                stopLoading()
                webChromeClient = null
                webViewClient = WebViewClient()
                (parent as? android.view.ViewGroup)?.removeView(this)
                destroy()
            }
        }
    }

    Box(modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.setSupportMultipleWindows(false)
                        settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                val uri = request.url
                                return !(uri.scheme == "http" && uri.host == host && (uri.port == -1 || uri.port == port.toIntOrNull()))
                            }

                            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                                loading = true
                                pageError = null
                                canGoBack = view.canGoBack()
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                loading = false
                                canGoBack = view.canGoBack()
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest,
                                error: WebResourceError
                            ) {
                                if (request.isForMainFrame) {
                                    loading = false
                                    pageError = "Tidak dapat terhubung ke $targetUrl (${error.description})."
                                    canGoBack = view.canGoBack()
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView,
                                request: WebResourceRequest,
                                errorResponse: android.webkit.WebResourceResponse
                            ) {
                                if (request.isForMainFrame) {
                                    loading = false
                                    pageError = "ESP32 mengirim respons HTTP ${errorResponse.statusCode}. Periksa layanan dashboard pada firmware."
                                }
                            }
                        }
                        webView = this
                        tag = "$targetUrl|$refreshKey|$retryToken"
                        loadUrl(targetUrl)
                    }
                },
                update = { view ->
                    val requestKey = "$targetUrl|$refreshKey|$retryToken"
                    if (view.tag != requestKey) {
                        view.tag = requestKey
                        loading = true
                        pageError = null
                        view.loadUrl(targetUrl)
                    }
                }
            )

            if (pageError != null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Dashboard ESP32 belum dapat dibuka", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(pageError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text("Pastikan HP dan ESP32 berada pada jaringan Wi-Fi yang sama dan alamat IP benar.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            pageError = null
                            loading = true
                            webView?.reload() ?: run { retryToken++ }
                        }) { Text("Coba Lagi") }
                    }
                }
            }
        }
}

@Composable
private fun FleetMonitoringOverview(
    devices: List<EspDeviceEntity>,
    connectivity: Map<Long, Boolean>,
    lastPoll: Map<Long, Long>,
    cloudUnavailable: Map<Long, Boolean>,
    lastOnline: Map<Long, Long>,
    relayStates: Map<String, Boolean>,
    recentEvents: List<RelayEventEntity>
) {
    val onlineCount = devices.count { connectivity[it.id] == true }
    val offlineCount = devices.count { connectivity[it.id] == false }
    val relayTotal = devices.sumOf { it.relayCount }
    val relayOn = devices.sumOf { device ->
        (0 until device.relayCount).count { relayStates["${device.id}:$it"] == true }
    }
    val relayKnown = devices.sumOf { device ->
        (0 until device.relayCount).count { relayStates.containsKey("${device.id}:$it") }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("PUSAT MONITORING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text("Ringkasan seluruh ESP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
                }
                val cloudIssueCount = devices.count { cloudUnavailable[it.id] == true }
                val unverifiedCount = devices.size - onlineCount - offlineCount - cloudIssueCount
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonitoringMetric(Modifier.weight(1f), Icons.Default.Cloud, "Online", onlineCount.toString(), MaterialTheme.colorScheme.secondary)
                    MonitoringMetric(Modifier.weight(1f), Icons.Default.ErrorOutline, "Offline", offlineCount.toString(), MaterialTheme.colorScheme.error)
                    MonitoringMetric(Modifier.weight(1f), Icons.Default.WifiOff, "Cloud", cloudIssueCount.toString(), MaterialTheme.colorScheme.tertiary)
                    MonitoringMetric(Modifier.weight(1f), Icons.Default.Schedule, "Belum", unverifiedCount.coerceAtLeast(0).toString(), MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("RELAY AKTIF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$relayOn / $relayTotal ON", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Data terbaca $relayKnown/$relayTotal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (relayTotal > 0) {
                    val progress = (relayOn.toFloat() / relayTotal.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("STATUS PERANGKAT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                if (devices.isEmpty()) {
                    Text("Belum ada perangkat terdaftar.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else devices.forEach { device ->
                    val online = connectivity[device.id]
                    val tint = when {
                        online == true -> MaterialTheme.colorScheme.secondary
                        online == false -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.tertiary
                    }
                    val status = when {
                        online == true -> "ONLINE"
                        online == false -> "OFFLINE"
                        cloudUnavailable[device.id] == true -> "CLOUD TIDAK TERSEDIA"
                        else -> "BELUM DIVERIFIKASI"
                    }
                    val last = lastPoll[device.id]?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) } ?: "Belum dicek"
                    val lastSeen = lastOnline[device.id]?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) } ?: "Belum tercatat online sesi ini"
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)).padding(horizontal = 11.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(tint))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(device.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${device.relayCount} relay • Cek $last • Terakhir online $lastSeen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text(status, color = tint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("AKTIVITAS TERBARU", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("${recentEvents.size} tercatat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (recentEvents.isEmpty()) {
                    Text("Belum ada aktivitas relay yang tercatat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else recentEvents.take(5).forEach { event ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("${event.deviceName} • ${event.relayName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(event.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(event.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerMonitorPanel(
    devices: List<EspDeviceEntity>,
    snapshots: List<RelayPowerSnapshot>,
    sessions: List<PowerSession>,
    tariff: Double,
    onSetWatt: (Long, Int, Double) -> Unit,
    onReset: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    val activeWatt = snapshots.filter { it.isOn }.sumOf { it.watt }
    val totalWh = snapshots.sumOf { it.energyWh }
    val totalCost = totalWh / 1000.0 * tariff
    val rupiah = java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID"))
    val deviceNames = devices.associate { it.id to it.name }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("POWER MONITOR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                    Text("Estimasi konsumsi listrik", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text("MANUAL RESET", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                PowerMetric(Modifier.weight(1f), "Beban aktif", "${"%.1f".format(activeWatt)} W")
                PowerMetric(Modifier.weight(1f), "Energi akumulasi", "${"%.4f".format(totalWh / 1000.0)} kWh")
            }
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ESTIMASI BIAYA TOTAL RUMAH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text("Rp ${rupiah.format(totalCost)}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                    Text("Tarif asumsi Rp${rupiah.format(tariff)}/kWh • dihitung dari watt konfigurasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("KONFIGURASI BEBAN PER RELAY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            snapshots.forEach { item ->
                RelayWattConfigRow(
                    snapshot = item,
                    deviceName = deviceNames[item.deviceId].orEmpty(),
                    onSave = { watt -> onSetWatt(item.deviceId, item.relayIndex, watt) }
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("RIWAYAT SESI RELAY", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("${sessions.size} terakhir", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (sessions.isEmpty()) {
                Text("Belum ada sesi ON–OFF yang tercatat. Riwayat muncul setelah relay menyala lalu mati.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                sessions.forEach { session ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(session.relayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${"%.4f".format(session.energyWh / 1000.0)} kWh", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("${deviceNames[session.deviceId] ?: "Perangkat ${session.deviceId}"} • ${session.watt} W • ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(session.startedAt))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            OutlinedButton(onClick = { showResetConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Reset akumulasi & riwayat")
            }
            Text("Catatan: angka merupakan estimasi berdasarkan watt yang dimasukkan, bukan hasil pengukuran meter PLN. Saat status relay tidak terbaca, perhitungan menunggu pembacaan berikutnya.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset konsumsi listrik?") },
            text = { Text("Total energi dan riwayat semua relay akan dihapus. Konfigurasi watt tetap tersimpan. Relay yang sedang ON akan mulai dihitung dari waktu reset.") },
            confirmButton = {
                TextButton(onClick = { onReset(); showResetConfirm = false }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun PowerMetric(modifier: Modifier, label: String, value: String) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RelayWattConfigRow(snapshot: RelayPowerSnapshot, deviceName: String, onSave: (Double) -> Unit) {
    var wattText by remember(snapshot.deviceId, snapshot.relayIndex) { mutableStateOf(if (snapshot.watt == 0.0) "" else snapshot.watt.toString()) }
    var error by remember(snapshot.deviceId, snapshot.relayIndex) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(snapshot.relayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("$deviceName • ${if (snapshot.isOn) "ON" else "OFF"} • ${"%.5f".format(snapshot.energyWh / 1000.0)} kWh • Rp ${java.text.NumberFormat.getNumberInstance(java.util.Locale("id", "ID")).format(snapshot.costRupiah)}", style = MaterialTheme.typography.labelSmall, color = if (snapshot.isOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = wattText,
                onValueChange = { input -> wattText = input.filter { it.isDigit() || it == '.' || it == ',' }; error = false },
                modifier = Modifier.width(104.dp),
                label = { Text("Watt") },
                suffix = { Text("W") },
                singleLine = true,
                isError = error,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = {
                val parsed = wattText.replace(',', '.').toDoubleOrNull()
                if (parsed == null || parsed !in 0.0..10000.0) error = true else { onSave(parsed); error = false }
            }) { Icon(Icons.Default.CheckCircle, contentDescription = "Simpan watt relay", tint = MaterialTheme.colorScheme.primary) }
        }
        if (error) Text("Masukkan watt antara 0–10000.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun DeviceMonitoringPanel(
    device: EspDeviceEntity,
    online: Boolean?,
    cloudUnavailable: Boolean,
    lastPollMillis: Long?,
    lastOnlineMillis: Long?,
    relayCount: Int,
    knownRelayCount: Int,
    timerDeadlines: Map<String, Long>,
    timerTargets: Map<String, Boolean>,
    scheduleOnTimes: Map<String, String>,
    scheduleOffTimes: Map<String, String>,
    scheduleEnabled: Map<String, Boolean>,
    clockNow: Long
) {
    val protocolName = if (device.protocol == MQTT_BROKER) "MQTT · EMQX" else "Blynk Cloud HTTPS API · Legacy"
    val statusColor = when {
        online == true -> MaterialTheme.colorScheme.secondary
        online == false -> MaterialTheme.colorScheme.error
        cloudUnavailable -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when {
        online == true -> "TERHUBUNG"
        online == false -> "ESP32 OFFLINE"
        cloudUnavailable -> "CLOUD TIDAK TERSEDIA"
        else -> "BELUM DIVERIFIKASI"
    }
    val lastUpdate = lastPollMillis?.let { DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it)) } ?: "Belum ada pemeriksaan"
    val lastOnline = lastOnlineMillis?.let { DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(it)) } ?: "Belum tercatat online pada sesi aplikasi ini"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("MONITORING REAL-TIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                    Text("Status koneksi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(shape = RoundedCornerShape(50), color = statusColor.copy(alpha = 0.14f)) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                        Text(statusText, color = statusColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MonitoringMetric(Modifier.weight(1f), Icons.Default.Cloud, "Koneksi", when { online == true -> "Aktif"; online == false -> "Offline"; cloudUnavailable -> "Cloud error"; else -> "Belum dicek" }, statusColor)
                MonitoringMetric(Modifier.weight(1f), Icons.Default.Schedule, "Cek status", "15 detik", MaterialTheme.colorScheme.primary)
                MonitoringMetric(Modifier.weight(1f), Icons.Default.Memory, "Data relay", "$knownRelayCount/$relayCount", MaterialTheme.colorScheme.secondary)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("PROTOKOL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(protocolName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("PEMERIKSAAN STATUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(lastUpdate, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            Text("Terakhir terdeteksi online: $lastOnline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AutomationStatusSummary(device, timerDeadlines, timerTargets, scheduleOnTimes, scheduleOffTimes, scheduleEnabled, clockNow)
            Text(
                if (device.protocol == MQTT_BROKER) "Status cloud diverifikasi melalui koneksi MQTT dan status broker; AP lokal menjadi fallback ketika broker tidak tersedia." else "Status perangkat diverifikasi melalui Blynk HTTPS API. Mode ini dipertahankan untuk perangkat lama.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonitoringMetric(modifier: Modifier, icon: ImageVector, label: String, value: String, tint: Color) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutomationPanel(
    device: EspDeviceEntity,
    section: Int,
    communication: DeviceCommunicationManager,
    localAddress: String,
    timerDeadlines: MutableMap<String, Long>,
    timerTargets: MutableMap<String, Boolean>,
    scheduleOnTimes: MutableMap<String, String>,
    scheduleOffTimes: MutableMap<String, String>,
    scheduleEnabled: MutableMap<String, Boolean>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val names = device.relayNames.split(',')
    val count = minOf(device.relayCount, 4)
    if (DeviceConfigValidation.hasN2AutomationPinConflict(device.blynkVirtualPins, device.relayCount)) {
        InfoNoteCard(
            "Timer/Jadwal N2 tidak diaktifkan untuk perangkat ini karena salah satu Virtual Pin relay memakai rentang V4–V23. Kontrol relay dan monitoring tetap tersedia. Gunakan mapping relay di luar rentang tersebut agar otomatisasi N2 dapat digunakan."
        )
        return
    }
    var selected by remember(device.id, section) { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    var busy by remember(device.id, section) { mutableStateOf(false) }
    val durations = remember(device.id) { mutableStateListOf("1", "1", "1", "1") }
    val targets = remember(device.id) { mutableStateListOf(true, true, true, true) }
    val onTimes = remember(device.id) { mutableStateListOf("08:00", "08:00", "08:00", "08:00") }
    val offTimes = remember(device.id) { mutableStateListOf("17:00", "17:00", "17:00", "17:00") }
    val enabled = remember(device.id) { mutableStateListOf(false, false, false, false) }
    var clockNow by remember(device.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(device.id) {
        while (isActive) { clockNow = System.currentTimeMillis(); delay(1000) }
    }
    LaunchedEffect(device.id, section) {
        while (isActive) {
                for (i in 0 until count) {
                    communication.readAutomationPin(device, 20 + i, localAddress).onSuccess { raw ->
                        val fields = raw.trim().trim('[', ']', '"').split(',').map { it.trim().trim('"') }
                        if (fields.isNotEmpty()) {
                            enabled[i] = fields[0] == "1"
                            scheduleEnabled["${device.id}:$i"] = enabled[i]
                        }
                        if (fields.size >= 6) {
                            val key = "${device.id}:$i"
                            val seconds = fields[2].toLongOrNull()?.coerceIn(0L, 604800L) ?: 0L
                            if (fields[1] == "1" && seconds > 0L) {
                                timerDeadlines[key] = System.currentTimeMillis() + seconds * 1000L
                                timerTargets[key] = fields[3] == "1"
                            } else { timerDeadlines.remove(key); timerTargets.remove(key) }
                            fields[4].toIntOrNull()?.takeIf { it in 0..1439 }?.let {
                                onTimes[i] = "%02d:%02d".format(it / 60, it % 60); scheduleOnTimes[key] = onTimes[i]
                            }
                            fields[5].toIntOrNull()?.takeIf { it in 0..1439 }?.let {
                                offTimes[i] = "%02d:%02d".format(it / 60, it % 60); scheduleOffTimes[key] = offTimes[i]
                            }
                        }
                    }
                }
                delay(if (section == 1) 10_000L else 30_000L)
        }
    }
    val index = selected.coerceIn(0, (count - 1).coerceAtLeast(0))
    val channelName = names.getOrNull(index)?.trim().orEmpty().ifBlank { "CH${index + 1}" }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (section == 1) "Timer Otomatis" else "Jadwal Harian", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Perangkat: ${device.name}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        ElevatedCard {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PILIH CHANNEL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(value = "${index + 1}. $channelName", onValueChange = {}, readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true)
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        (0 until count).forEach { i -> DropdownMenuItem(text = { Text("CH${i + 1} · ${names.getOrNull(i)?.trim().orEmpty().ifBlank { "Channel ${i + 1}" }}") }, onClick = { selected = i; expanded = false }) }
                    }
                }
                val key = "${device.id}:$index"
                if (section == 1) {
                    val remaining = ((timerDeadlines[key] ?: 0L) - clockNow).coerceAtLeast(0L) / 1000L
                    val running = (timerDeadlines[key] ?: 0L) > clockNow
                    if (!running && timerDeadlines.containsKey(key)) timerDeadlines.remove(key)
                    StatusAutomationBox(if (running) "TIMER AKTIF" else "TIMER NONAKTIF",
                        if (running) "Aksi akhir: ${if (timerTargets[key] ?: targets[index]) "ON" else "OFF"}" else "Belum ada timer berjalan",
                        if (running) formatCountdown(remaining) else "—:—:—", running)
                    OutlinedTextField(value = durations[index], onValueChange = { durations[index] = it.filter(Char::isDigit).take(7) },
                        label = { Text("Durasi (menit)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = targets[index], onClick = { targets[index] = true }, label = { Text("Akhir ON") })
                        FilterChip(selected = !targets[index], onClick = { targets[index] = false }, label = { Text("Akhir OFF") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !busy, modifier = Modifier.weight(1f), onClick = {
                            val minutes = durations[index].toLongOrNull() ?: 0L
                            if (minutes !in 1..10080) Toast.makeText(context, "Durasi harus 1–10080 menit", Toast.LENGTH_SHORT).show()
                            else scope.launch { busy = true
                                communication.writeAutomationPin(device, 4 + index, "${if (targets[index]) "ON" else "OFF"},$minutes", localAddress)
                                    .onSuccess { timerDeadlines[key] = System.currentTimeMillis() + minutes * 60_000L; timerTargets[key] = targets[index]; Toast.makeText(context, "Timer CH${index + 1} dimulai", Toast.LENGTH_SHORT).show() }
                                    .onFailure { Toast.makeText(context, "Gagal: ${it.message}", Toast.LENGTH_LONG).show() }
                                busy = false
                            }
                        }) { Text("Mulai timer") }
                        OutlinedButton(enabled = !busy, onClick = { scope.launch { busy = true
                            communication.writeAutomationPin(device, 4 + index, "CANCEL", localAddress)
                                .onSuccess { timerDeadlines.remove(key); timerTargets.remove(key); Toast.makeText(context, "Timer dibatalkan", Toast.LENGTH_SHORT).show() }
                                .onFailure { Toast.makeText(context, "Gagal: ${it.message}", Toast.LENGTH_LONG).show() }
                            busy = false
                        } }) { Text("Batalkan") }
                    }
                } else {
                    val countdown = nextScheduleCountdown(onTimes[index], offTimes[index], enabled[index], clockNow)
                    StatusAutomationBox(if (enabled[index]) "JADWAL AKTIF" else "JADWAL NONAKTIF",
                        if (enabled[index]) "Berikutnya: ${countdown.second}" else "Jadwal belum diaktifkan",
                        if (enabled[index]) formatCountdown(countdown.first) else "—:—:—", enabled[index])
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = onTimes[index], onValueChange = { onTimes[index] = it.take(5); scheduleOnTimes[key] = onTimes[index] }, label = { Text("Jam ON") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = offTimes[index], onValueChange = { offTimes[index] = it.take(5); scheduleOffTimes[key] = offTimes[index] }, label = { Text("Jam OFF") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Aktifkan jadwal", fontWeight = FontWeight.Medium)
                        Switch(checked = enabled[index], onCheckedChange = { enabled[index] = it; scheduleEnabled[key] = it })
                    }
                    Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                        fun minute(value: String): Int? { val p = value.split(":"); if (p.size != 2) return null; val h = p[0].toIntOrNull() ?: return null; val m = p[1].toIntOrNull() ?: return null; return if (h in 0..23 && m in 0..59) h * 60 + m else null }
                        val on = minute(onTimes[index]); val off = minute(offTimes[index])
                        if (on == null || off == null || on == off) Toast.makeText(context, "Jam harus valid (HH:mm) dan berbeda", Toast.LENGTH_LONG).show()
                        else scope.launch { busy = true
                            var disabledOnDevice = false
                            val result = runCatching {
                                communication.writeAutomationPin(device, 16 + index, "0", localAddress).getOrThrow()
                                disabledOnDevice = true
                                communication.writeAutomationPin(device, 8 + index, on.toString(), localAddress).getOrThrow()
                                communication.writeAutomationPin(device, 12 + index, off.toString(), localAddress).getOrThrow()
                                if (enabled[index]) {
                                    communication.writeAutomationPin(device, 16 + index, "1", localAddress).getOrThrow()
                                }
                            }
                            if (result.isSuccess) {
                                Toast.makeText(context, "Jadwal CH${index + 1} tersimpan", Toast.LENGTH_SHORT).show()
                            } else {
                                if (disabledOnDevice) {
                                    enabled[index] = false
                                    scheduleEnabled[key] = false
                                }
                                Toast.makeText(context, "Gagal menyimpan: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                            }
                            busy = false
                        }
                    }) { Text("Simpan jadwal") }
                }
            }
        }
        Text("STATUS SEMUA CHANNEL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        (0 until count).forEach { i ->
            val key = "${device.id}:$i"
            val running = (timerDeadlines[key] ?: 0L) > clockNow
            val rem = ((timerDeadlines[key] ?: 0L) - clockNow).coerceAtLeast(0L) / 1000L
            val name = names.getOrNull(i)?.trim().orEmpty().ifBlank { "CH${i + 1}" }
            Card(onClick = { selected = i }) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("CH${i + 1} · $name", fontWeight = FontWeight.SemiBold)
                        Text(if (section == 1) { if (running) "Timer ${if (timerTargets[key] == true) "ON" else "OFF"} · ${formatCountdown(rem)}" else "Timer nonaktif" }
                            else if (enabled[i]) "Jadwal ${onTimes[i]} ON · ${offTimes[i]} OFF" else "Jadwal nonaktif",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (i == index) Icon(Icons.Default.Edit, contentDescription = "Channel dipilih", tint = MaterialTheme.colorScheme.primary)
                    else Text(if (section == 1) if (running) "AKTIF" else "—" else if (enabled[i]) "AKTIF" else "—", style = MaterialTheme.typography.labelSmall, color = if ((section == 1 && running) || (section != 1 && enabled[i])) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("Jadwal menggunakan waktu lokal ESP32 (NTP), termasuk rentang yang melewati tengah malam.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatusAutomationBox(title: String, subtitle: String, value: String, active: Boolean) {
    Surface(shape = RoundedCornerShape(12.dp), color = (if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant).copy(alpha = 0.16f)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AutomationStatusSummary(
    device: EspDeviceEntity,
    timerDeadlines: Map<String, Long>,
    timerTargets: Map<String, Boolean>,
    scheduleOnTimes: Map<String, String>,
    scheduleOffTimes: Map<String, String>,
    scheduleEnabled: Map<String, Boolean>,
    clockNow: Long
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("STATUS TIMER & JADWAL", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        (0 until minOf(device.relayCount, 4)).forEach { index ->
            AutomationRelayStatus(device, index, timerDeadlines, timerTargets, scheduleOnTimes, scheduleOffTimes, scheduleEnabled, clockNow)
        }
    }
}

@Composable
private fun AutomationRelayStatus(
    device: EspDeviceEntity,
    index: Int,
    timerDeadlines: Map<String, Long>,
    timerTargets: Map<String, Boolean>,
    scheduleOnTimes: Map<String, String>,
    scheduleOffTimes: Map<String, String>,
    scheduleEnabled: Map<String, Boolean>,
    clockNow: Long
) {
    val key = "${device.id}:$index"
    val timerDeadline = timerDeadlines[key] ?: 0L
    val timerActive = timerDeadline > clockNow
    val timerRemaining = ((timerDeadline - clockNow).coerceAtLeast(0L) / 1000L)
    val enabled = scheduleEnabled[key] ?: false
    val onTime = scheduleOnTimes[key] ?: "08:00"
    val offTime = scheduleOffTimes[key] ?: "17:00"
    val nextSchedule = nextScheduleCountdown(onTime, offTime, enabled, clockNow)
    val name = device.relayNames.split(',').getOrNull(index)?.trim().orEmpty().ifBlank { "Relay ${index + 1}" }
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Timer: ${if (timerActive) "AKTIF → ${if (timerTargets[key] == true) "ON" else "OFF"}" else "NONAKTIF"}", style = MaterialTheme.typography.labelSmall, color = if (timerActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (timerActive) formatCountdown(timerRemaining) else "—:—:—", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Jadwal: ${if (enabled) "$onTime ON · $offTime OFF" else "NONAKTIF"}", style = MaterialTheme.typography.labelSmall, color = if (enabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (enabled) "${formatCountdown(nextSchedule.first)} → ${nextSchedule.second}" else "—:—:—", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatCountdown(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (days > 0) "%d hari %02d:%02d:%02d".format(days, hours, minutes, secs)
    else "%02d:%02d:%02d".format(hours, minutes, secs)
}

private fun nextScheduleCountdown(onTime: String, offTime: String, active: Boolean, nowMillis: Long): Pair<Long, String> {
    if (!active) return 0L to "—"
    fun parse(value: String): java.time.LocalTime? = runCatching { java.time.LocalTime.parse(value) }.getOrNull()
    val now = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), java.time.ZoneId.systemDefault())
    val candidates = listOfNotNull(
        parse(onTime)?.let { now.toLocalDate().atTime(it).let { t -> if (t.isAfter(now)) t else t.plusDays(1) } to "ON" },
        parse(offTime)?.let { now.toLocalDate().atTime(it).let { t -> if (t.isAfter(now)) t else t.plusDays(1) } to "OFF" }
    )
    val next = candidates.minByOrNull { java.time.Duration.between(now, it.first).seconds } ?: return 0L to "Waktu belum valid"
    return java.time.Duration.between(now, next.first).seconds.coerceAtLeast(0L) to next.second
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
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Ringkasan Sistem",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        "Kondisi perangkat dan relay saat ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (onlineDevices > 0) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        if (onlineDevices > 0) "Aktif" else "Siaga",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (onlineDevices > 0) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChipCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Router,
                    label = "Online",
                    value = "$onlineDevices/$totalDevices",
                    accentColor = MaterialTheme.colorScheme.secondary
                )
                StatChipCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Bolt,
                    label = "Relay Aktif",
                    value = "$activeRelays/$totalRelays",
                    accentColor = MaterialTheme.colorScheme.primary
                )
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
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyDeviceState(onAddClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Devices,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Belum Ada Perangkat ESP32",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Tambahkan node ESP32 pertama Anda untuk mulai mengontrol relay melalui MQTT EMQX atau mode Blynk legacy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tambah Perangkat Sekarang")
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
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f)
                            )
                        )
                    )
                    .padding(themeConfig.spacing.dp),
                verticalArrangement = Arrangement.spacedBy(themeConfig.spacing.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "Kontrol Rumah",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            device.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(shape = RoundedCornerShape(50), color = statusTint.copy(alpha = 0.13f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(statusTint))
                                Text(
                                    statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = statusTint,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Ubah konfigurasi perangkat")
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus perangkat", tint = MaterialTheme.colorScheme.error)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Saklar perangkat", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("Ketuk saklar untuk mengubah daya", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)) {
                Text("${device.relayCount} CH", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        val relayIndices = (0 until device.relayCount).toList()
        relayIndices.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(themeConfig.spacing.dp)
            ) {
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
                        color = if (isOn) MaterialTheme.colorScheme.secondary.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isOn) MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                                        .background(accent.copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                                }
                                Text("CH ${index + 1}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (known && isOn) "ON" else "OFF",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                                Spacer(Modifier.weight(1f))
                                Switch(
                                    modifier = Modifier.padding(start = 16.dp),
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
fun DeviceCard(
    device: EspDeviceEntity,
    relayStates: Map<String, Boolean>,
    relayBusy: Map<String, Boolean> = emptyMap(),
    timerDeadlines: Map<String, Long>,
    timerTargets: Map<String, Boolean>,
    scheduleOnTimes: Map<String, String>,
    scheduleOffTimes: Map<String, String>,
    scheduleEnabled: Map<String, Boolean>,
    clockNow: Long,
    online: Boolean?,
    onRelayToggle: (Int, Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember(device.id) { mutableStateOf(true) }

    val statusColor by animateColorAsState(
        targetValue = when (online) {
            true -> MaterialTheme.colorScheme.secondary
            false -> MaterialTheme.colorScheme.error
            null -> MaterialTheme.colorScheme.tertiary
        },
        label = "statusColor"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (online == true) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            device.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                device.location.ifBlank { "Lokasi belum diatur" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .alpha(if (online == true) pulseAlpha else 1f)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                when (online) {
                                    true -> "ONLINE"
                                    false -> "OFFLINE"
                                    null -> "MENUNGGU"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = statusColor
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            if (device.protocol == MQTT_BROKER) "MQTT EMQX" else "BLYNK HTTPS",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetaTag(icon = Icons.Default.Cloud, text = "ID: ${device.deviceId.take(8)}")
                MetaTag(icon = Icons.Default.Tune, text = "${device.relayCount} Channel")
                MetaTag(icon = Icons.Default.Schedule, text = "${device.monitoringIntervalSec}s")
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        (0 until device.relayCount).forEach { index ->
                            val relayName = device.relayNames.split(',').getOrNull(index)?.trim()
                                ?.takeIf { it.isNotBlank() } ?: "Relay ${index + 1}"
                            val key = "${device.id}:$index"
                            val known = relayStates.containsKey(key)
                            val isOn = relayStates[key] ?: false
                            val isBusy = relayBusy[key] == true

                            RelayControlRow(
                                index = index,
                                relayName = relayName,
                                known = known,
                                isOn = isOn,
                                isBusy = isBusy,
                                onTurnOn = { onRelayToggle(index, true) },
                                onTurnOff = { onRelayToggle(index, false) }
                            )
                            AutomationRelayStatus(device, index, timerDeadlines, timerTargets, scheduleOnTimes, scheduleOffTimes, scheduleEnabled, clockNow)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (expanded) "Sembunyikan Channel" else "Tampilkan ${device.relayCount} Channel",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Hapus",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus", style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalIconButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Atur perangkat",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaTag(icon: ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RelayControlRow(
    index: Int,
    relayName: String,
    known: Boolean,
    isOn: Boolean,
    isBusy: Boolean,
    onTurnOn: () -> Unit,
    onTurnOff: () -> Unit
) {
    val rowBg by animateColorAsState(
        targetValue = when {
            known && isOn -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        },
        label = "relayRowBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            known && isOn -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "relayBorderColor"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = rowBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (known && isOn) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (known && isOn) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            relayName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "#${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            isBusy -> "Mengirim perintah..."
                            !known -> "Menunggu status aktual"
                            isOn -> "Aktif (ON)"
                            else -> "Nonaktif (OFF)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            isBusy -> MaterialTheme.colorScheme.primary
                            known && isOn -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(
                    checked = known && isOn,
                    onCheckedChange = { enabled ->
                        if (enabled) onTurnOn() else onTurnOff()
                    },
                    enabled = !isBusy,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                        checkedTrackColor = MaterialTheme.colorScheme.secondary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
                if (isBusy) {
                    Text("Mengirim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                } else {
                    Text(if (known && isOn) "ON" else "OFF", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (known && isOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun HistoryDialog(
    events: List<RelayEventEntity>,
    onDismiss: () -> Unit,
    onClear: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                Icons.Default.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                "Riwayat Aktivitas Relay",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            if (events.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Belum ada aktivitas tercatat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(events, key = { it.id }) { event ->
                        val isCommand = event.eventType == "COMMAND"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (isCommand) Icons.Default.Bolt else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isCommand) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${event.deviceName} · ${event.relayName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        "${if (isCommand) "Perintah" else "Status"}: ${event.detail}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        DateFormat.getDateTimeInstance().format(Date(event.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Tutup")
            }
        },
        dismissButton = {
            if (events.isNotEmpty()) {
                TextButton(onClick = onClear) {
                    Text("Bersihkan", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

@Composable
fun DeviceConfigDialog(
    initialDevice: EspDeviceEntity?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (DeviceInput) -> Unit
) {
    val old = initialDevice

    var deviceId by remember(old?.id) {
        mutableStateOf(old?.deviceId ?: "esp1")
    }

    var name by remember(old?.id) {
        mutableStateOf(old?.name ?: "")
    }

    var location by remember(old?.id) {
        mutableStateOf(old?.location ?: "")
    }

    var protocol by remember(old?.id) {
        mutableStateOf(if (old == null || old.protocol == MQTT_BROKER) MQTT_BROKER else BLYNK)
    }

    var relayCount by remember(old?.id) {
        mutableStateOf((old?.relayCount ?: 4).toString())
    }

    var relayNames by remember(old?.id) {
        mutableStateOf(
            (old?.relayNames ?: "Lampu Ruang Tamu,Lampu Kamar,Kipas,Pompa Air")
                .split(',').map { it.trim() }
        )
    }

    var token by remember(old?.id) {
        mutableStateOf(
            old?.let {
                runCatching {
                    SecureStorage.decrypt(it.blynkTokenEncrypted)
                }.getOrDefault("")
            } ?: ""
        )
    }

    var pins by remember(old?.id) {
        mutableStateOf(
            old?.blynkVirtualPins?.takeIf { value ->
                value.split(',').all { it.trim().matches(Regex("(?i)^v\\d+$")) }
            } ?: "V0,V1,V2,V3"
        )
    }

    val oldHasMqttConfig = old?.protocol == MQTT_BROKER
    var host by remember(old?.id) {
        mutableStateOf(old?.mqttHost?.takeIf { oldHasMqttConfig && it.isNotBlank() && !it.contains("blynk.cloud") }
            ?: "zfff819f.aka.ap-southeast-1.emqxsl.com")
    }

    var port by remember(old?.id) {
        mutableStateOf((old?.mqttPort?.takeIf { oldHasMqttConfig && it in 1..65535 } ?: 8883).toString())
    }

    var username by remember(old?.id) {
        mutableStateOf(old?.mqttUsername?.takeIf { oldHasMqttConfig } ?: "")
    }

    var password by remember(old?.id) {
        mutableStateOf(
            if (oldHasMqttConfig) old?.let {
                runCatching { SecureStorage.decrypt(it.mqttPasswordEncrypted) }.getOrDefault("")
            } ?: "" else ""
        )
    }

    var clientId by remember(old?.id) {
        mutableStateOf(old?.mqttClientId?.takeIf { oldHasMqttConfig } ?: "")
    }

    var tls by remember(old?.id) {
        mutableStateOf(if (oldHasMqttConfig) old?.mqttTls ?: true else true)
    }

    var topics by remember(old?.id) {
        mutableStateOf(old?.mqttTopics?.takeIf { oldHasMqttConfig } ?: "")
    }
    var monitoringInterval by remember(old?.id) {
        mutableStateOf((old?.monitoringIntervalSec ?: 5).toString())
    }

    val count = relayCount.toIntOrNull() ?: 0
    val validPort = port.toIntOrNull()
    val validMonitoringInterval = monitoringInterval.toIntOrNull()

    val mqttValid = deviceId.matches(Regex("^[a-z0-9-]{1,24}$")) && host.isNotBlank() && validPort != null && validPort in 1..65535 && username.isNotBlank() && password.isNotBlank()
    val blynkValid = token.isNotBlank() && DeviceConfigValidation.relayPinError(pins, count) == null
    val isValid = name.isNotBlank() && count in 1..32 && validMonitoringInterval != null && validMonitoringInterval in 5..3600 &&
        deviceId.isNotBlank() && (if (protocol == MQTT_BROKER) mqttValid else blynkValid)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                if (old == null) "Tambah Perangkat ESP32" else "Pengaturan Perangkat",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ConfigSection("INFORMASI PERANGKAT")

                ConfigField(
                    value = name,
                    onChange = { name = it },
                    label = "Nama perangkat"
                )

                ConfigField(
                    value = location,
                    onChange = { location = it },
                    label = "Lokasi perangkat"
                )

                ConfigField(
                    value = deviceId,
                    onChange = { deviceId = it },
                    label = "Device ID"
                )

                ConfigField(
                    value = relayCount,
                    onChange = {
                        if (it.length <= 2 && it.all(Char::isDigit)) {
                            relayCount = it
                        }
                    },
                    label = "Jumlah relay (1–32)",
                    number = true
                )

                ConfigSection("NAMA SETIAP RELAY")
                if (count in 1..32) {
                    repeat(count) { index ->
                        val currentName = relayNames.getOrNull(index)?.takeIf { it.isNotBlank() } ?: "Relay ${index + 1}"
                        ConfigField(
                            value = currentName,
                            onChange = { value ->
                                val updated = relayNames.toMutableList()
                                while (updated.size <= index) updated.add("Relay ${updated.size + 1}")
                                updated[index] = value
                                relayNames = updated
                            },
                            label = "Nama Relay ${index + 1}"
                        )
                    }
                } else {
                    Text(
                        "Masukkan jumlah relay antara 1 dan 32 untuk mengatur nama masing-masing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ConfigSection("PROTOKOL KONEKSI")
                ProtocolChoice(protocol = protocol, onChange = { protocol = it })
                if (protocol == MQTT_BROKER) {
                    ConfigSection("EMQX MQTT BROKER")
                    ConfigField(value = host, onChange = { host = it.trim() }, label = "Broker host")
                    ConfigField(value = port, onChange = { if (it.length <= 5 && it.all(Char::isDigit)) port = it }, label = "Port MQTT (TLS 8883)", number = true)
                    ConfigField(value = username, onChange = { username = it }, label = "Username MQTT")
                    ConfigField(value = password, onChange = { password = it }, label = "Password MQTT", secret = true)
                    ConfigField(value = clientId, onChange = { clientId = it }, label = "Client ID (opsional)")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = tls, onCheckedChange = { tls = it })
                        Text("Gunakan TLS (disarankan untuk EMQX Cloud)")
                    }
                    InfoNoteCard("PENTING: Device ID harus sama persis dengan MQTT Device ID pada firmware (contoh esp1), huruf kecil/angka/tanda hubung, maksimal 24 karakter. Topic firmware tetap: novia/DeviceID/cmd/{relay,timer,schedule}; status/ACK: novia/DeviceID/state/#.")
                } else {
                    ConfigSection("BLYNK HTTPS · MODE LEGACY")
                    ConfigField(value = token, onChange = { token = it }, label = "Blynk Auth Token", secret = true)
                    ConfigField(value = pins, onChange = { pins = it }, label = "Virtual Pin (contoh V0,V1,V2,V3)")
                    InfoNoteCard("Mode Blynk dipertahankan untuk perangkat lama. Gunakan MQTT untuk firmware N2 IOT yang sudah migrasi.")
                }

                if (!isValid) {
                    val reason = when {
                        name.isBlank() -> "Nama perangkat wajib diisi."
                        count !in 1..32 -> "Jumlah relay harus 1–32."
                        validMonitoringInterval == null || validMonitoringInterval !in 5..3600 -> "Interval monitoring harus 5–3600 detik."
                        deviceId.isBlank() -> "Device ID tidak boleh kosong."
                        protocol == MQTT_BROKER && !deviceId.matches(Regex("^[a-z0-9-]{1,24}$")) -> "Device ID MQTT harus 1–24 karakter: huruf kecil, angka, atau tanda hubung. Samakan dengan firmware."
                        protocol == MQTT_BROKER && host.isBlank() -> "Host broker MQTT wajib diisi."
                        protocol == MQTT_BROKER && (validPort == null || validPort !in 1..65535) -> "Port MQTT tidak valid."
                        protocol == MQTT_BROKER && username.isBlank() -> "Username MQTT wajib diisi."
                        protocol == MQTT_BROKER && password.isBlank() -> "Password MQTT wajib diisi."
                        protocol != MQTT_BROKER && token.isBlank() -> "Blynk Auth Token wajib diisi."
                        protocol != MQTT_BROKER && DeviceConfigValidation.relayPinError(pins, count) != null -> DeviceConfigValidation.relayPinError(pins, count) ?: "Periksa Virtual Pin."
                        else -> "Periksa kembali kolom wajib."
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                reason,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                ConfigSection("MONITORING")
                ConfigField(
                    value = monitoringInterval,
                    onChange = { value -> if (value.length <= 4 && value.all(Char::isDigit)) monitoringInterval = value },
                    label = "Interval monitoring (detik, 5–3600)",
                    number = true
                )

                ConfigSection("KEAMANAN")
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Password broker dan token Blynk lama dienkripsi AES-256 GCM sebelum disimpan. Koneksi MQTT menggunakan TLS jika diaktifkan.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValid && !saving,
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    onSave(
                        DeviceInput(
                            deviceId = deviceId.trim(),
                            name = name.trim(),
                            location = location.trim(),
                            protocol = protocol,
                            relayCount = count,
                            relayNames = (0 until count).joinToString(",") { index ->
                                relayNames.getOrNull(index)?.trim()?.takeIf { it.isNotBlank() } ?: "Relay ${index + 1}"
                            },
                            blynkToken = token,
                            blynkVirtualPins = pins.trim(),
                            mqttHost = host.trim(),
                            mqttPort = validPort ?: old?.mqttPort ?: 1883,
                            mqttUsername = username.trim(),
                            mqttPassword = password,
                            mqttClientId = clientId.trim(),
                            mqttTls = tls,
                            mqttTopics = topics.trim(),
                            monitoringIntervalSec = validMonitoringInterval ?: 5
                        )
                    )
                }
            ) {
                Text(if (saving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !saving
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun InfoNoteCard(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ConfigSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        ),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
fun ConfigField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    number: Boolean = false,
    secret: Boolean = false
) {
    var passwordVisible by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        singleLine = !label.contains("Topic", ignoreCase = true) &&
            !label.contains("Nama relay", ignoreCase = true),
        visualTransformation = if (secret && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        trailingIcon = if (secret) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) "Sembunyikan" else "Tampilkan"
                    )
                }
            }
        } else null,
        keyboardOptions = if (number) {
            KeyboardOptions(keyboardType = KeyboardType.Number)
        } else {
            KeyboardOptions.Default
        }
    )
}

@Composable
fun ProtocolChoice(
    protocol: String,
    onChange: (String) -> Unit
) {
    val options = listOf(MQTT_BROKER to "MQTT Broker (EMQX) · Utama", BLYNK to "Blynk HTTPS · Legacy")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) ->
            val selected = protocol == key
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onChange(key) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = null
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}
