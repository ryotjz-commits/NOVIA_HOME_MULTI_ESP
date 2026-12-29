package com.noviahome.multiesp

import android.os.Bundle
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceError
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noviahome.multiesp.protocol.DeviceCommunicationManager
import com.noviahome.multiesp.ui.component.UniversalComponentRenderer
import com.noviahome.multiesp.ui.component.ComponentCapabilityPanel
import com.noviahome.multiesp.component.ComponentCapability
import com.noviahome.multiesp.ui.component.ComponentRegistryPanel
import com.noviahome.multiesp.ui.broker.BrokerAccountManagerDialog
import com.noviahome.multiesp.ui.broker.BrokerAccountCenterPanel
import com.noviahome.multiesp.ui.broker.BrokerWorkspaceScreen
import com.noviahome.multiesp.ui.dashboard.DynamicPanelManagerDialog
import com.noviahome.multiesp.ui.broker.UniversalMqttRuntimeDialog
import com.noviahome.multiesp.ui.broker.UniversalConfigurationImportDialog
import com.noviahome.multiesp.config.UniversalConfigurationExporter
import com.noviahome.multiesp.protocol.UniversalMqttRuntime
import com.noviahome.multiesp.protocol.ComponentMqttBinding
import com.noviahome.multiesp.protocol.UniversalMqttCommandDispatcher
import com.noviahome.multiesp.protocol.UniversalMqttComponentPipeline
import com.noviahome.multiesp.component.ComponentRepository
import com.noviahome.multiesp.component.ComponentDefinition
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.ComponentTelemetryEntity
import kotlinx.coroutines.flow.collect
import com.noviahome.multiesp.ui.local.LocalWebViewScreen
import com.noviahome.multiesp.ui.monitoring.FleetMonitoringOverview
import com.noviahome.multiesp.ui.monitoring.DeviceMonitoringPanel
import com.noviahome.multiesp.ui.energy.PowerMonitorPanel
import com.noviahome.multiesp.ui.automation.AutomationPanel
import com.noviahome.multiesp.ui.history.HistoryDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

data class DeviceInput(
    val deviceId: String,
    val name: String,
    val location: String,
    val relayCount: Int,
    val relayNames: String,
    val mqttHost: String,
    val mqttPort: Int,
    val mqttUsername: String,
    val mqttPassword: String,
    val mqttClientId: String,
    val mqttTls: Boolean,
    val mqttTopics: String,
    val monitoringIntervalSec: Int
)

// Premium Theme harmonized with N2 Icon Colors (Rich Blue, Cyber Cyan, Circuit Gold/Orange)
private val PremiumDarkColors = darkColorScheme(
    primary = Color(0xFF0084FF),             // Vibrant N2 Blue
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF003882),    // Dark Blue Tech Container
    onPrimaryContainer = Color(0xFFD2E8FF),
    secondary = Color(0xFF00D4FF),           // N2 Cyan / Wi-Fi Signal Light
    onSecondary = Color(0xFF00202B),
    secondaryContainer = Color(0xFF004D5C),
    onSecondaryContainer = Color(0xFFB8F4FF),
    tertiary = Color(0xFFFFA000),            // N2 Orange / Circuit Node Accent
    onTertiary = Color(0xFF331B00),
    background = Color(0xFF060B18),          // Deep Tech Cyber Blue Background
    onBackground = Color(0xFFE6EFFD),
    surface = Color(0xFF0E172C),             // Deep Card Surface
    onSurface = Color(0xFFE6EFFD),
    surfaceVariant = Color(0xFF162544),
    onSurfaceVariant = Color(0xFF98AECF),
    outline = Color(0xFF2C436E),
    outlineVariant = Color(0xFF1D2F54),
    error = Color(0xFFFF5252),
    onError = Color(0xFF450000),
    errorContainer = Color(0xFF7A0B0B),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val PremiumLightColors = lightColorScheme(
    primary = Color(0xFF0066FF),             // True N2 Blue
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0EDFF),    // Light Tech Blue Tint
    onPrimaryContainer = Color(0xFF001B44),
    secondary = Color(0xFF0099C2),           // Cyan Tech Accent
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD2F5FE),
    onSecondaryContainer = Color(0xFF002C39),
    tertiary = Color(0xFFE67E00),            // Circuit Gold Accent
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F6FC),          // Clean Soft Ice Blue-White
    onBackground = Color(0xFF0A1526),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0A1526),
    surfaceVariant = Color(0xFFEAF1FA),
    onSurfaceVariant = Color(0xFF4D6180),
    outline = Color(0xFFC7D6EB),
    outlineVariant = Color(0xFFDCE6F2),
    error = Color(0xFFD32F2F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private fun brandIconVector(iconId: String): ImageVector = when (iconId) {
    "home" -> Icons.Default.Home
    "bolt" -> Icons.Default.Bolt
    "security" -> Icons.Default.Security
    else -> Icons.Default.Hub
}

/** Reads a user-selected image URI into a bitmap without adding an image-loading dependency. */
private fun readUserImage(context: android.content.Context, uri: Uri): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val largest = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
    var sample = 1
    while (largest / sample > 1024) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
} catch (_: Exception) {
    null
}

/** Visual preferences are stored independently for Brand and App shortcut icons. */
private data class CustomIconStyle(
    val shape: String = "circle",
    val borderEnabled: Boolean = true,
    val borderWidthDp: Float = 2f,
    val borderColor: Int = 0xFF0066FF.toInt(), // Default to N2 Blue
    val backgroundColor: Int = 0x00000000
)

private fun loadIconStyle(prefs: android.content.SharedPreferences, prefix: String): CustomIconStyle = CustomIconStyle(
    shape = prefs.getString("${prefix}_shape", "rounded")?.takeIf { it == "circle" || it == "rounded" } ?: "rounded",
    borderEnabled = prefs.getBoolean("${prefix}_border_enabled", true),
    borderWidthDp = prefs.getFloat("${prefix}_border_width", 2f).coerceIn(0f, 8f),
    borderColor = prefs.getInt("${prefix}_border_color", 0xFF0066FF.toInt()),
    backgroundColor = prefs.getInt("${prefix}_background_color", 0x00000000)
)

private fun saveIconStyle(prefs: android.content.SharedPreferences, prefix: String, style: CustomIconStyle) {
    prefs.edit()
        .putString("${prefix}_shape", style.shape)
        .putBoolean("${prefix}_border_enabled", style.borderEnabled)
        .putFloat("${prefix}_border_width", style.borderWidthDp)
        .putInt("${prefix}_border_color", style.borderColor)
        .putInt("${prefix}_background_color", style.backgroundColor)
        .apply()
}

@Composable
private fun StyledIconImage(
    uriString: String?,
    style: CustomIconStyle,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit
) {
    val context = LocalContext.current
    val bitmap = remember(uriString) {
        uriString?.let { runCatching { readUserImage(context, Uri.parse(it)) }.getOrNull() }
    }
    val shape = if (style.shape == "circle") CircleShape else RoundedCornerShape(16.dp)
    val borderModifier = if (style.borderEnabled && style.borderWidthDp > 0f) {
        Modifier.border(style.borderWidthDp.dp, Color(style.borderColor), shape)
    } else Modifier
    Box(
        modifier = modifier.clip(shape).background(Color(style.backgroundColor)).then(borderModifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Ikon custom",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            fallback()
        }
    }
}

private val IconStyleColors = listOf(
    "Biru N2" to 0xFF0066FF.toInt(),
    "Sian N2" to 0xFF00D4FF.toInt(),
    "Oranye N2" to 0xFFFFA000.toInt(),
    "Putih" to 0xFFFFFFFF.toInt(),
    "Hitam" to 0xFF0A1526.toInt()
)

@Composable
private fun IconStyleEditor(style: CustomIconStyle, onChange: (CustomIconStyle) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Bentuk ikon", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = style.shape == "circle", onClick = { onChange(style.copy(shape = "circle")) }, label = { Text("Bulat") })
            FilterChip(selected = style.shape == "rounded", onClick = { onChange(style.copy(shape = "rounded")) }, label = { Text("Rounded") })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Border", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text("Garis tepi ikon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = style.borderEnabled, onCheckedChange = { onChange(style.copy(borderEnabled = it)) })
        }
        if (style.borderEnabled) {
            Text("Ketebalan ${"%.1f".format(java.util.Locale.US, style.borderWidthDp)} dp", style = MaterialTheme.typography.labelSmall)
            Slider(value = style.borderWidthDp, onValueChange = { onChange(style.copy(borderWidthDp = it)) }, valueRange = 0.5f..8f)
            Text("Warna border", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconStyleColors.forEach { (_, color) ->
                    Box(
                        Modifier.size(27.dp).clip(CircleShape).background(Color(color))
                            .border(if (style.borderColor == color) 3.dp else 1.dp, if (style.borderColor == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable { onChange(style.copy(borderColor = color)) }
                    )
                }
            }
        }
        Text("Background", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(27.dp).clip(CircleShape).background(
                    Brush.linearGradient(listOf(Color.LightGray, Color.White, Color.LightGray))
                ).border(if (style.backgroundColor == 0) 3.dp else 1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onChange(style.copy(backgroundColor = 0x00000000)) }
            )
            Text("Transparan", style = MaterialTheme.typography.labelSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconStyleColors.forEach { (_, color) ->
                Box(
                    Modifier.size(27.dp).clip(CircleShape).background(Color(color))
                        .border(if (style.backgroundColor == color) 3.dp else 1.dp, if (style.backgroundColor == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onChange(style.copy(backgroundColor = color)) }
                )
            }
        }
        Text("Gambar menggunakan mode Full / Cover agar memenuhi area ikon.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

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
    val appDatabase = remember { DeviceDatabase.getDatabase(context) }
    val brokerAccountDao = remember { appDatabase.mqttBrokerAccountDao() }
    val brokerDashboardDao = remember { appDatabase.mqttDashboardDao() }
    val brokerPanelDao = remember { appDatabase.mqttDashboardPanelDao() }
    val brokerAccounts by brokerAccountDao.observeAll().collectAsState(initial = emptyList())
    val unassignedBrokerDevices by dao.observeUnassigned().collectAsState(initial = emptyList())
    val brokerDashboards by brokerDashboardDao.observeAll().collectAsState(initial = emptyList())
    val brokerPanels by brokerPanelDao.observeAll().collectAsState(initial = emptyList())
    val componentRepository = remember(appDatabase) { ComponentRepository(appDatabase) }
    val allMqttComponents by appDatabase.deviceComponentDao().observeAll().collectAsState(initial = emptyList())
    val mqttComponentPipeline = remember(componentRepository) { UniversalMqttComponentPipeline(componentRepository) }
    var brokerManagerOpen by remember { mutableStateOf(false) }
    var configurationImportOpen by remember { mutableStateOf(false) }
    var configurationImportSource by remember { mutableStateOf("") }
    var pendingConfigurationExport by remember { mutableStateOf<String?>(null) }
    var panelManagerOpen by remember { mutableStateOf(false) }
    var mqttRuntimeOpen by remember { mutableStateOf(false) }
    var brokerWorkspaceOpen by remember { mutableStateOf(false) }
    var selectedBrokerAccountId by remember { mutableStateOf<Long?>(null) }
    val importDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                        val out = StringBuilder()
                        val buffer = CharArray(8192)
                        var total = 0
                        while (true) {
                            val count = reader.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 1_000_000) { "File JSON melebihi batas 1 MB" }
                            out.append(buffer, 0, count)
                        }
                        out.toString()
                    } ?: error("File tidak dapat dibaca")
                }
            }
            result.onSuccess { content ->
                configurationImportSource = content
                configurationImportOpen = true
            }.onFailure { error ->
                Toast.makeText(context, "Gagal membaca JSON: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = pendingConfigurationExport
        if (uri != null && content != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
                        ?: error("File tujuan tidak dapat ditulis")
                }
            }
            result.onSuccess {
                Toast.makeText(context, "Export JSON berhasil disimpan", Toast.LENGTH_LONG).show()
            }.onFailure { error ->
                Toast.makeText(context, "Export gagal: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingConfigurationExport = null
    }
    val mqttRuntimeHolder = remember { java.util.concurrent.atomic.AtomicReference<UniversalMqttRuntime?>(null) }
    val universalMqttRuntime = remember(mqttComponentPipeline) {
        UniversalMqttRuntime(onDecodedValues = { panels, values ->
            val report = mqttComponentPipeline.process(panels, values)
            values.firstOrNull()?.accountId?.let { accountId ->
                mqttRuntimeHolder.get()?.recordPipelineReport(accountId, report.accepted, report.rejected)
            }
        }).also { mqttRuntimeHolder.set(it) }
    }
    val mqttConnectionStates by universalMqttRuntime.connectionStates.collectAsState()
    val mqttCommandDispatcher = remember(universalMqttRuntime) {
        UniversalMqttCommandDispatcher(universalMqttRuntime)
    }
    // The runtime belongs to this app composition, not to individual dashboard recompositions.
    // Dispose broker clients and pending acknowledgements when the owner is removed.
    DisposableEffect(universalMqttRuntime) {
        onDispose { universalMqttRuntime.close() }
    }

    // P12: reconcile every broker session against the live account, device and component registry.
    // Component CRUD/config edits now trigger this effect immediately through allMqttComponents.
    LaunchedEffect(brokerAccounts, brokerDashboards, brokerPanels, devices, allMqttComponents) {
        val currentAccountIds = brokerAccounts.map { it.id }.toSet()
        brokerAccounts.forEach { account ->
            val dashboardIds = brokerDashboards
                .filter { it.brokerAccountId == account.id }
                .map { it.id }
                .toSet()
            val legacyPanels = brokerPanels.filter { it.dashboardId in dashboardIds }
            val ownedDeviceIds = devices
                .filter { it.brokerAccountId == account.id }
                .map { it.id }
                .toSet()
            val componentPanels = allMqttComponents
                .asSequence()
                .filter { it.deviceDbId in ownedDeviceIds && it.enabled }
                .mapNotNull { component ->
                    runCatching { ComponentMqttBinding.asInboundPanel(account.id, component) }.getOrNull()
                }
                .toList()
            universalMqttRuntime.updateSubscriptions(account.id, legacyPanels + componentPanels)
        }
        universalMqttRuntime.removeAccountsExcept(currentAccountIds)
    }

    val recentEvents by eventDao.observeRecent().collectAsState(initial = emptyList())
    var showHistory by remember { mutableStateOf(false) }
    val localPrefs = remember { context.getSharedPreferences("local_webview", android.content.Context.MODE_PRIVATE) }
    var localIp by remember { mutableStateOf(localPrefs.getString("esp_ip", "192.168.4.1") ?: "192.168.4.1") }
    var localModeOpen by remember { mutableStateOf(false) }
    var localRefreshKey by remember { mutableIntStateOf(0) }
    var localIpDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = localModeOpen) { localModeOpen = false }

    val appearancePrefs = remember {
        context.getSharedPreferences("novia_appearance", android.content.Context.MODE_PRIVATE)
    }
    // Default to DARK mode for premium tech look matching N2 icon
    var darkMode by remember {
        mutableStateOf(appearancePrefs.getString("theme_mode", "DARK") == "DARK")
    }
    // Brand identity aligned with N2 Logo
    val brandPrefs = remember {
        context.getSharedPreferences("novia_brand", android.content.Context.MODE_PRIVATE)
    }
    var brandName by remember {
        mutableStateOf(brandPrefs.getString("brand_name", "N2 HOME")?.trim().orEmpty().ifBlank { "N2 HOME" })
    }
    var brandIconId by remember {
        mutableStateOf(brandPrefs.getString("brand_icon", "hub")?.takeIf { it in setOf("home", "hub", "bolt", "security") } ?: "hub")
    }
    var brandImageUri by remember { mutableStateOf(brandPrefs.getString("brand_image_uri", null)) }
    var brandIconStyle by remember { mutableStateOf(loadIconStyle(brandPrefs, "brand_style")) }
    var brandDialogOpen by remember { mutableStateOf(false) }
    val brandImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            brandImageUri = uri.toString()
            brandPrefs.edit().putString("brand_image_uri", uri.toString()).apply()
            Toast.makeText(context, "Ikon brand diperbarui", Toast.LENGTH_SHORT).show()
        }
    }
    val themeConfig = remember { NoviaThemeConfig() }
    var editorOpen by remember { mutableStateOf(false) }
    var editingDevice by remember {
        mutableStateOf<EspDeviceEntity?>(null)
    }
    var saving by remember { mutableStateOf(false) }
    var devicePendingDelete by remember { mutableStateOf<EspDeviceEntity?>(null) }
    var selectedDeviceId by remember { mutableStateOf<Long?>(context.getSharedPreferences("novia_widget", android.content.Context.MODE_PRIVATE).getLong("selected_device_id", -1L).takeIf { it > 0L }) }

    var selectedSection by remember { mutableIntStateOf(0) }
    val panelPrefs = remember { context.getSharedPreferences("novia_panel_ui", android.content.Context.MODE_PRIVATE) }
    var panelListMode by remember { mutableStateOf(panelPrefs.getBoolean("list_mode", false)) }

    val communication = remember { DeviceCommunicationManager() }
    val relayStates = remember { mutableStateMapOf<String, Boolean>() }
    val relayBusy = remember { mutableStateMapOf<String, Boolean>() }
    // Keep the user's latest command visible while MQTT/local device state catches up.
    val pendingRelayStates = remember { mutableStateMapOf<String, Pair<Boolean, Long>>() }
    val powerEngine = remember { PowerMonitorEngine(context) }
    val localStateClient = remember { LocalEspStateClient() }
    var powerRefresh by remember { mutableIntStateOf(0) }
    // Connection truth comes from the active protocol adapter or a successful local AP probe.
    val deviceConnectivity = remember { mutableStateMapOf<Long, Boolean>() }
    val deviceCloudUnavailable = remember { mutableStateMapOf<Long, Boolean>() }
    val deviceLastStatusCheck = remember { mutableStateMapOf<Long, Long>() }
    val deviceLastOnline = remember { mutableStateMapOf<Long, Long>() }
    // Keep local AP telemetry from overriding fresh MQTT relay state.
    val deviceLastCloudReadSuccess = remember { mutableStateMapOf<Long, Long>() }
    // Relay-read freshness is tracked separately for local dashboard fallback.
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
                        deviceLastCloudReadSuccess[device.id] = SystemClock.elapsedRealtime()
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
                        val lastCloudRead = deviceLastCloudReadSuccess[localDevice.id] ?: 0L
                        val cloudFresh = lastCloudRead > 0L &&
                            SystemClock.elapsedRealtime() - lastCloudRead <= 15_000L
                        if (!cloudFresh) {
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
                    .onFailure { }
                delay(2000)
            }
        }
    }

    val colors = if (darkMode) PremiumDarkColors else PremiumLightColors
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
    // Capability tabs are scoped to the currently selected broker account when one is active.
    val workspaceDevices = remember(devices, selectedBrokerAccountId) {
        selectedBrokerAccountId?.let { accountId -> devices.filter { it.brokerAccountId == accountId } } ?: devices
    }
    val selectedDevice = workspaceDevices.firstOrNull { it.id == selectedDeviceId } ?: workspaceDevices.firstOrNull()
    val componentDatabase = appDatabase
    var componentManagerBusy by remember { mutableStateOf(false) }
    val componentFlow = remember(selectedDevice?.id) {
        selectedDevice?.let { componentDatabase.deviceComponentDao().observeEnabledForDevice(it.id) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }
    val telemetryFlow = remember(selectedDevice?.id) {
        selectedDevice?.let { componentDatabase.componentTelemetryDao().observeLatestForDevice(it.id) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }
    val registeredComponents by componentFlow.collectAsState(initial = emptyList())
    val latestComponentTelemetry by telemetryFlow.collectAsState(initial = emptyList())
    val brokerComponentFlow = remember(selectedBrokerAccountId) {
        selectedBrokerAccountId?.let { componentDatabase.deviceComponentDao().observeForBroker(it) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }
    val brokerWorkspaceComponents by brokerComponentFlow.collectAsState(initial = emptyList())
    val selectedDeviceIndex = workspaceDevices.indexOfFirst { it.id == selectedDevice?.id }.coerceAtLeast(0)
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
        typography = Typography(),
        shapes = Shapes(
            extraSmall = RoundedCornerShape((themeConfig.cardRadius / 3).coerceAtLeast(4).dp),
            small = RoundedCornerShape((themeConfig.cardRadius / 2).coerceAtLeast(6).dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp),
            extraLarge = RoundedCornerShape(24.dp)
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
                            // Tech Circuit Gradient Matching N2 Icon Colors
                            val brandStart = Color(0xFF0066FF) // N2 Electric Blue
                            val brandEnd = Color(0xFF003882)   // N2 Deep Navy
                            val brandForeground = Color.White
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
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(1.5.dp, Color(0xFF00D4FF), RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StyledIconImage(brandImageUri, brandIconStyle, Modifier.fillMaxSize().padding(1.dp)) {
                                        Icon(brandIconVector(brandIconId), contentDescription = "Ikon brand", tint = Color(0xFF00D4FF), modifier = Modifier.size(26.dp))
                                    }
                                }
                                Text(
                                    brandName,
                                    color = brandForeground,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("N2 SMART HOME CONTROLLER", color = Color(0xFF00D4FF), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold))
                            }
                            Text("MENU UTAMA", modifier = Modifier.padding(start = 28.dp, top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Router, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                label = { Text("MQTT Broker & Dashboard", fontWeight = FontWeight.SemiBold) },
                                selected = brokerManagerOpen,
                                onClick = { scope.launch { drawerState.close() }; brokerManagerOpen = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                label = { Text("Dynamic Dashboard & Panels", fontWeight = FontWeight.SemiBold) },
                                selected = panelManagerOpen,
                                onClick = { scope.launch { drawerState.close() }; panelManagerOpen = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                label = { Text("Universal MQTT Runtime", fontWeight = FontWeight.SemiBold) },
                                selected = mqttRuntimeOpen,
                                onClick = { scope.launch { drawerState.close() }; mqttRuntimeOpen = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                label = { Text("Riwayat Aktivitas", fontWeight = FontWeight.SemiBold) },
                                selected = false,
                                onClick = { scope.launch { drawerState.close() }; showHistory = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                label = { Text("Identitas Dashboard", fontWeight = FontWeight.SemiBold) },
                                selected = brandDialogOpen,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    brandDialogOpen = true
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            NavigationDrawerItem(
                                icon = { Icon(Icons.Default.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                                label = { Text("Mode Offline / Lokal", fontWeight = FontWeight.SemiBold) },
                                selected = localModeOpen,
                                onClick = { scope.launch { drawerState.close() }; localIpDialog = true },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                            if (localModeOpen) {
                                NavigationDrawerItem(
                                    icon = { Icon(Icons.Default.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                                    label = { Text("Kembali ke Dashboard APK", fontWeight = FontWeight.SemiBold) },
                                    selected = false,
                                    onClick = { scope.launch { drawerState.close() }; localModeOpen = false },
                                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
                            if (devices.isNotEmpty() && selectedSection in 1..2) {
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
                                        Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        Text(
                                            device.location.ifBlank { device.deviceId },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        dashboardListState.animateScrollToItem(2)
                                    }
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                )
                            )
                        }
                    }
                }
            }
        ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (!localModeOpen && !brokerWorkspaceOpen) Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                    shadowElevation = 1.dp
                ) {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Buka menu", tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primaryContainer,
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                )
                                            )
                                        )
                                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StyledIconImage(brandImageUri, brandIconStyle, Modifier.fillMaxSize().padding(1.dp)) {
                                        Icon(brandIconVector(brandIconId), contentDescription = "Ikon brand", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Column {
                                    Text(
                                        brandName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "N2 SMART CONTROLLER",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 1.1.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            FilledTonalIconButton(
                                onClick = { showHistory = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Icon(Icons.Default.History, contentDescription = "Riwayat aktivitas", tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(4.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    darkMode = !darkMode
                                    appearancePrefs.edit().putString("theme_mode", if (darkMode) "DARK" else "LIGHT").apply()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Icon(
                                    if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = if (darkMode) "Beralih ke mode terang" else "Beralih ke mode gelap",
                                    tint = if (darkMode) Color(0xFFFFA000) else MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                    )
                }
            },
            bottomBar = {
                if (!localModeOpen && !brokerWorkspaceOpen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 4.dp,
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        val destinations = listOf(
                            Triple("HOME", Icons.Default.Home, 0),
                            Triple("MONITOR", Icons.Default.ShowChart, 1),
                            Triple("PANEL", Icons.Default.Devices, 2),
                            Triple("PENGATURAN", Icons.Default.Settings, 3)
                        )
                        destinations.forEach { (label, icon, section) ->
                            NavigationBarItem(
                                selected = selectedSection == section,
                                onClick = { selectedSection = section },
                                icon = {
                                    Icon(
                                        icon,
                                        contentDescription = label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                alwaysShowLabel = true,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            if (localModeOpen) {
                LocalWebViewScreen(localIp, localRefreshKey, Modifier.fillMaxSize()) { localIpDialog = true }
            } else if (brokerWorkspaceOpen) {
                val workspaceAccount = brokerAccounts.firstOrNull { it.id == selectedBrokerAccountId }
                if (workspaceAccount != null) {
                    BrokerWorkspaceScreen(
                        account = workspaceAccount,
                        devices = devices.filter { it.brokerAccountId == workspaceAccount.id },
                        unassignedDevices = unassignedBrokerDevices,
                        components = brokerWorkspaceComponents,
                        onAssign = { device ->
                            scope.launch {
                                dao.assignToBroker(device.id, workspaceAccount.id)
                                Toast.makeText(context, "${device.name} ditautkan ke ${workspaceAccount.name}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        componentBusy = componentManagerBusy,
                        onSaveComponent = { deviceId, existing, definition ->
                            scope.launch {
                                componentManagerBusy = true
                                componentRepository.saveManual(deviceId, existing, definition)
                                    .onSuccess { Toast.makeText(context, "Komponen ${definition.name} disimpan", Toast.LENGTH_SHORT).show() }
                                    .onFailure { error -> Toast.makeText(context, "Gagal menyimpan komponen: ${error.message}", Toast.LENGTH_LONG).show() }
                                componentManagerBusy = false
                            }
                        },
                        onDeleteComponent = { deviceId, component ->
                            scope.launch {
                                componentManagerBusy = true
                                componentRepository.deleteManual(deviceId, component.componentKey)
                                    .onSuccess { Toast.makeText(context, "Komponen ${component.name} dihapus", Toast.LENGTH_SHORT).show() }
                                    .onFailure { error -> Toast.makeText(context, "Gagal menghapus komponen: ${error.message}", Toast.LENGTH_LONG).show() }
                                componentManagerBusy = false
                            }
                        },
                        onOpenMqttSettings = { brokerWorkspaceOpen = false; mqttRuntimeOpen = true },
                        onBack = { brokerWorkspaceOpen = false },
                        modifier = Modifier.fillMaxSize().padding(padding)
                    )
                } else {
                    brokerWorkspaceOpen = false
                }
            } else Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (devices.isNotEmpty() && selectedSection in 1..2) {
                    ScrollableTabRow(
                        selectedTabIndex = selectedDeviceIndex,
                        edgePadding = 16.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {}
                    ) {
                        workspaceDevices.forEachIndexed { index, device ->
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
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (index == selectedDeviceIndex) FontWeight.Bold else FontWeight.Normal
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

                    if (selectedSection == 0) {
                        item(key = "broker-account-center") {
                            BrokerAccountCenterPanel(
                                accounts = brokerAccounts,
                                dashboards = brokerDashboards,
                                panels = brokerPanels,
                                connectionStates = mqttConnectionStates,
                                onOpenAccount = { account ->
                                    selectedBrokerAccountId = account.id
                                    brokerWorkspaceOpen = true
                                },
                                onManageAccounts = { brokerManagerOpen = true },
                                onImportConfiguration = { importDocumentLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) },
                                onExportConfiguration = { account ->
                                    scope.launch {
                                        runCatching { UniversalConfigurationExporter.exportBroker(appDatabase, account.id) }
                                            .onSuccess { json ->
                                                pendingConfigurationExport = json
                                                exportDocumentLauncher.launch("novia_${account.name.replace(Regex("[^A-Za-z0-9_-]"), "_")}_config.json")
                                            }
                                            .onFailure { error -> Toast.makeText(context, "Export gagal: ${error.message}", Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }
                    } else if (selectedSection == 3) {
                        item(key = "settings-center") {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text("PENGATURAN", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Atur tampilan aplikasi, identitas NOVIA HOME, dan koneksi perangkat.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Tampilan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(Modifier.weight(1f)) {
                                                Text("Mode gelap")
                                                Text("Tema aplikasi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Switch(checked = darkMode, onCheckedChange = { enabled ->
                                                darkMode = enabled
                                                appearancePrefs.edit().putString("theme_mode", if (enabled) "DARK" else "LIGHT").apply()
                                            })
                                        }
                                        HorizontalDivider()
                                        Text("Identitas aplikasi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text("Nama: $brandName", style = MaterialTheme.typography.bodyMedium)
                                        OutlinedButton(onClick = { brandDialogOpen = true }, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Default.Edit, contentDescription = null)
                                            Text("Atur nama dan ikon brand", modifier = Modifier.padding(start = 8.dp))
                                        }
                                    }
                                }
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("Koneksi & akun", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        OutlinedButton(onClick = { brokerManagerOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Kelola akun broker") }
                                        OutlinedButton(onClick = { mqttRuntimeOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Konfigurasi MQTT Runtime") }
                                        OutlinedButton(onClick = { showHistory = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.History, null); Text("Riwayat aktivitas", Modifier.padding(start = 8.dp)) }
                                    }
                                }
                            }
                        }
                    } else if (selectedDevice == null) {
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
                    } else if (selectedSection == 1) {
                        item(key = "monitor-view-${selectedDevice.id}") {
                            ComponentCapabilityPanel(
                                capability = ComponentCapability.MONITOR,
                                components = registeredComponents,
                                latestTelemetry = latestComponentTelemetry,
                                onWrite = { _, _ -> }
                            )
                        }
                    } else if (selectedSection == 2) {
                        item(key = "panel-center-${selectedDevice.id}") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("PANEL KOMPONEN", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text("${registeredComponents.count { it.enabled }} komponen aktif · ${selectedDevice.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    SingleChoiceSegmentedButtonRow {
                                        SegmentedButton(selected = !panelListMode, onClick = { panelListMode = false; panelPrefs.edit().putBoolean("list_mode", false).apply() }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Card") }
                                        SegmentedButton(selected = panelListMode, onClick = { panelListMode = true; panelPrefs.edit().putBoolean("list_mode", true).apply() }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("List") }
                                    }
                                }
                                ComponentRegistryPanel(
                                    components = registeredComponents,
                                    busy = componentManagerBusy,
                                    onSave = { existing: DeviceComponentEntity?, definition: ComponentDefinition ->
                                        scope.launch {
                                            componentManagerBusy = true
                                            componentRepository.saveManual(selectedDevice.id, existing, definition)
                                                .onSuccess { Toast.makeText(context, "Komponen ${definition.name} disimpan", Toast.LENGTH_SHORT).show() }
                                                .onFailure { error -> Toast.makeText(context, "Gagal menyimpan komponen: ${error.message}", Toast.LENGTH_LONG).show() }
                                            componentManagerBusy = false
                                        }
                                    },
                                    onDelete = { component ->
                                        scope.launch {
                                            componentManagerBusy = true
                                            componentRepository.deleteManual(selectedDevice.id, component.componentKey)
                                                .onSuccess { Toast.makeText(context, "Komponen ${component.name} dihapus", Toast.LENGTH_SHORT).show() }
                                                .onFailure { error -> Toast.makeText(context, "Gagal menghapus: ${error.message}", Toast.LENGTH_LONG).show() }
                                            componentManagerBusy = false
                                        }
                                    }
                                )
                                UniversalComponentRenderer(
                                    components = registeredComponents.filter { it.enabled },
                                    latestTelemetry = latestComponentTelemetry,
                                    onWrite = { componentKey, value ->
                                        val component = registeredComponents.firstOrNull { it.componentKey == componentKey }
                                        if (component != null) scope.launch {
                                            val componentBound = selectedDevice.brokerAccountId?.let { accountId -> mqttCommandDispatcher.dispatchComponentBinding(component, accountId, value) }
                                            val result = componentBound ?: mqttCommandDispatcher.dispatch(component, value, brokerDashboards, brokerPanels)
                                            result.onFailure { error -> Toast.makeText(context, "Perintah MQTT gagal: ${error.message}", Toast.LENGTH_LONG).show() }
                                                .onSuccess { dispatch ->
                                                    if (!dispatch.handled) communication.writeComponent(selectedDevice, component, value)
                                                        .onFailure { error -> Toast.makeText(context, "Perintah komponen gagal: ${error.message}", Toast.LENGTH_LONG).show() }
                                                }
                                        }
                                    },
                                    listMode = panelListMode
                                )
                            }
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
                                    deviceLastCloudReadSuccess.remove(toDelete.id)
                                    deviceLastStatusCheck.remove(toDelete.id)
                                    deviceLastOnline.remove(toDelete.id)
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

        if (configurationImportOpen) {
            UniversalConfigurationImportDialog(
                database = appDatabase,
                onDismiss = { configurationImportOpen = false; configurationImportSource = "" },
                initialSource = configurationImportSource,
                onImported = { result ->
                    configurationImportOpen = false
                    configurationImportSource = ""
                    Toast.makeText(context, result, Toast.LENGTH_LONG).show()
                }
            )
        }

        if (brokerManagerOpen) {
            BrokerAccountManagerDialog(
                accounts = brokerAccounts,
                dashboards = brokerDashboards,
                onDismiss = { brokerManagerOpen = false },
                onAddAccount = { accountName, host, port, username, password, clientId, tls ->
                    scope.launch {
                        runCatching {
                            val accountId = brokerAccountDao.insert(MqttBrokerAccountEntity(
                                name = accountName, host = host, port = port, username = username,
                                passwordEncrypted = SecureStorage.encrypt(password), clientId = clientId, tls = tls
                            ))
                            brokerDashboardDao.insert(MqttDashboardEntity(
                                brokerAccountId = accountId, name = "Dashboard Utama", isDefault = true
                            ))
                        }.onFailure { Toast.makeText(context, "Gagal menyimpan akun broker: ${it.message}", Toast.LENGTH_LONG).show() }
                    }
                },
                onAddDashboard = { accountId, dashboardName ->
                    scope.launch {
                        runCatching { brokerDashboardDao.insert(MqttDashboardEntity(brokerAccountId = accountId, name = dashboardName, isDefault = brokerDashboards.none { it.brokerAccountId == accountId })) }
                            .onFailure { Toast.makeText(context, "Gagal membuat dashboard: ${it.message}", Toast.LENGTH_LONG).show() }
                    }
                },
                onDeleteAccount = { account ->
                    scope.launch {
                        runCatching {
                            universalMqttRuntime.removeAccount(account.id)
                            dao.unassignFromBroker(account.id)
                            brokerDashboards.filter { it.brokerAccountId == account.id }.forEach { brokerPanelDao.deleteForDashboard(it.id) }
                            brokerDashboardDao.deleteForAccount(account.id)
                            brokerAccountDao.delete(account.id)
                        }.onFailure { Toast.makeText(context, "Gagal menghapus akun broker", Toast.LENGTH_LONG).show() }
                    }
                }
            )
        }

        if (mqttRuntimeOpen) {
            UniversalMqttRuntimeDialog(
                accounts = brokerAccounts,
                dashboards = brokerDashboards,
                panels = brokerPanels,
                runtime = universalMqttRuntime,
                initialAccountId = selectedBrokerAccountId,
                onDismiss = { mqttRuntimeOpen = false }
            )
        }

        if (panelManagerOpen) {
            DynamicPanelManagerDialog(
                accounts = brokerAccounts,
                dashboards = brokerDashboards,
                panels = brokerPanels,
                onDismiss = { panelManagerOpen = false },
                onSave = { panel ->
                    scope.launch {
                        runCatching {
                            if (panel.id == 0L) brokerPanelDao.insert(panel) else brokerPanelDao.update(panel.copy(updatedAt = System.currentTimeMillis()))
                        }.onFailure { Toast.makeText(context, "Gagal menyimpan panel: ${it.message}", Toast.LENGTH_LONG).show() }
                    }
                },
                onDelete = { panel ->
                    scope.launch {
                        runCatching { brokerPanelDao.delete(panel.id) }
                            .onFailure { Toast.makeText(context, "Gagal menghapus panel", Toast.LENGTH_LONG).show() }
                    }
                }
            )
        }

        if (brandDialogOpen) {
            var editedBrand by remember(brandDialogOpen, brandName) { mutableStateOf(brandName) }
            var editedIcon by remember(brandDialogOpen, brandIconId) { mutableStateOf(brandIconId) }
            val iconOptions = listOf(
                "home" to ("Home" to Icons.Default.Home),
                "hub" to ("Hub" to Icons.Default.Hub),
                "bolt" to ("Energi" to Icons.Default.Bolt),
                "security" to ("Shield" to Icons.Default.Security)
            )
            AlertDialog(
                onDismissRequest = { brandDialogOpen = false },
                icon = { Icon(brandIconVector(brandIconId), contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = { Text("Identitas Dashboard", fontWeight = FontWeight.Bold) },
                text = {
                    Column(modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "Nama brand dan gambar ikon ini hanya berlaku untuk Dashboard dan Sidebar. Ikon aplikasi diatur terpisah.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = editedBrand,
                            onValueChange = { value -> editedBrand = value.take(24) },
                            singleLine = true,
                            label = { Text("Nama brand") },
                            placeholder = { Text("N2 HOME") },
                            supportingText = { Text("${editedBrand.length}/24 karakter") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Ikon Brand", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            iconOptions.forEach { (id, option) ->
                                val selected = editedIcon == id
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { editedIcon = id }
                                        .padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(option.second, contentDescription = option.first, tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    Text(option.first, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                StyledIconImage(brandImageUri, brandIconStyle, Modifier.fillMaxSize().padding(1.dp)) {
                                    Icon(brandIconVector(editedIcon), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(if (brandImageUri == null) "Ikon bawaan" else "Gambar galeri tersimpan", style = MaterialTheme.typography.bodyMedium)
                                Text("Tampil di Dashboard dan Sidebar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(onClick = { brandImagePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Pilih gambar dari Galeri")
                        }
                        Text("Tampilan Ikon Brand", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        IconStyleEditor(brandIconStyle) { updated ->
                            brandIconStyle = updated
                            saveIconStyle(brandPrefs, "brand_style", updated)
                        }
                        if (brandImageUri != null) {
                            TextButton(onClick = {
                                brandImageUri = null
                                brandPrefs.edit().remove("brand_image_uri").apply()
                            }) { Text("Gunakan ikon bawaan") }
                        }
                        Text("Jika tidak memilih gambar, ikon preset tetap tersedia.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val normalized = editedBrand.trim().replace(Regex("\\s+"), " ")
                        if (normalized.isNotBlank()) {
                            brandName = normalized
                            brandIconId = editedIcon
                            brandPrefs.edit()
                                .putString("brand_name", normalized)
                                .putString("brand_icon", editedIcon)
                                .apply()
                            brandDialogOpen = false
                            Toast.makeText(context, "Identitas brand disimpan", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Nama brand tidak boleh kosong", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Simpan") }
                },
                dismissButton = { TextButton(onClick = { brandDialogOpen = false }) { Text("Batal") } },
                shape = RoundedCornerShape(24.dp)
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
                shape = RoundedCornerShape(24.dp)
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
                                relayCount = input.relayCount,
                                relayNames = input.relayNames,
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

@OptIn(ExperimentalMaterial3Api::class)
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

    var relayCount by remember(old?.id) {
        mutableStateOf((old?.relayCount ?: 4).toString())
    }

    var relayNames by remember(old?.id) {
        mutableStateOf(
            (old?.relayNames ?: "Lampu Ruang Tamu,Lampu Kamar,Kipas,Pompa Air")
                .split(',').map { it.trim() }
        )
    }

    var host by remember(old?.id) {
        mutableStateOf(old?.mqttHost?.takeIf { it.isNotBlank() }
            ?: "zfff819f.aka.ap-southeast-1.emqxsl.com")
    }

    var port by remember(old?.id) {
        mutableStateOf((old?.mqttPort?.takeIf { it in 1..65535 } ?: 8883).toString())
    }

    var username by remember(old?.id) {
        mutableStateOf(old?.mqttUsername ?: "")
    }

    var password by remember(old?.id) {
        mutableStateOf(
            old?.let { runCatching { SecureStorage.decrypt(it.mqttPasswordEncrypted) }.getOrDefault("") } ?: ""
        )
    }

    var clientId by remember(old?.id) {
        mutableStateOf(old?.mqttClientId ?: "")
    }

    var tls by remember(old?.id) {
        mutableStateOf(old?.mqttTls ?: true)
    }

    var topics by remember(old?.id) {
        mutableStateOf(old?.mqttTopics ?: "")
    }
    var monitoringInterval by remember(old?.id) {
        mutableStateOf((old?.monitoringIntervalSec ?: 5).toString())
    }

    val count = relayCount.toIntOrNull() ?: 0
    val validPort = port.toIntOrNull()
    val validMonitoringInterval = monitoringInterval.toIntOrNull()

    val mqttValid = deviceId.matches(Regex("^[a-z0-9-]{1,24}$")) && host.isNotBlank() && validPort != null && validPort in 1..65535 && username.isNotBlank() && password.isNotBlank()
    val isValid = name.isNotBlank() && count in 1..32 && validMonitoringInterval != null && validMonitoringInterval in 5..3600 &&
        deviceId.matches(Regex("^[a-z0-9-]{1,24}$")) && mqttValid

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

                ConfigSection("KONEKSI MQTT · EMQX BROKER")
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

                if (!isValid) {
                    val reason = when {
                        name.isBlank() -> "Nama perangkat wajib diisi."
                        count !in 1..32 -> "Jumlah relay harus 1–32."
                        validMonitoringInterval == null || validMonitoringInterval !in 5..3600 -> "Interval monitoring harus 5–3600 detik."
                        deviceId.isBlank() -> "Device ID tidak boleh kosong."
                        !deviceId.matches(Regex("^[a-z0-9-]{1,24}$")) -> "Device ID MQTT harus 1–24 karakter: huruf kecil, angka, atau tanda hubung. Samakan dengan firmware."
                        host.isBlank() -> "Host broker MQTT wajib diisi."
                        (validPort == null || validPort !in 1..65535) -> "Port MQTT tidak valid."
                        username.isBlank() -> "Username MQTT wajib diisi."
                        password.isBlank() -> "Password MQTT wajib diisi."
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
                            "Kredensial broker disimpan terenkripsi AES-GCM. Koneksi MQTT menggunakan TLS jika diaktifkan.",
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
                            relayCount = count,
                            relayNames = (0 until count).joinToString(",") { index ->
                                relayNames.getOrNull(index)?.trim()?.takeIf { it.isNotBlank() } ?: "Relay ${index + 1}"
                            },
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
        shape = RoundedCornerShape(14.dp),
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
