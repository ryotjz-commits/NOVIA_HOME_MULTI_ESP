package com.noviahome.multiesp

import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.UUID
import com.noviahome.multiesp.protocol.DeviceCommunicationManager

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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    var darkMode by remember { mutableStateOf(true) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingDevice by remember {
        mutableStateOf<EspDeviceEntity?>(null)
    }
    var saving by remember { mutableStateOf(false) }
    val communication = remember { DeviceCommunicationManager() }
    val relayStates = remember { mutableStateMapOf<String, Boolean>() }
    val relayBusy = remember { mutableStateMapOf<String, Boolean>() }
    val deviceConnectivity = remember { mutableStateMapOf<Long, Boolean>() }

    LaunchedEffect(devices.map { it.id to it.monitoringIntervalSec }) {
        communication.retainDevices(devices.map { it.id }.toSet())
        val lastPoll = mutableMapOf<Long, Long>()
        while (isActive) {
            val now = SystemClock.elapsedRealtime()
            devices.forEach { device ->
                val intervalMs = device.monitoringIntervalSec.coerceIn(1, 3600) * 1000L
                if (now - (lastPoll[device.id] ?: 0L) >= intervalMs) {
                    lastPoll[device.id] = now
                    var successfulReads = 0
                    (0 until device.relayCount).forEach { relayIndex ->
                        communication.readRelay(device, relayIndex)
                            .onSuccess { raw ->
                                successfulReads++
                                val normalized = raw.trim().lowercase()
                                val key = "${device.id}:$relayIndex"
                                val parsed = when (normalized) {
                                    "1", "true", "on", "high" -> true
                                    "0", "false", "off", "low" -> false
                                    else -> null
                                }
                                if (parsed != null) {
                                    val previous = relayStates[key]
                                    relayStates[key] = parsed
                                    if (previous != null && previous != parsed) {
                                        val relayName = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty().ifBlank { "Relay ${relayIndex + 1}" }
                                        eventDao.insert(RelayEventEntity(deviceId = device.id, deviceName = device.name, relayIndex = relayIndex, relayName = relayName, eventType = "STATE_CHANGE", detail = if (parsed) "ON" else "OFF"))
                                    }
                                }
                            }
                            .onFailure { /* Keep polling remaining relays before evaluating this device. */ }
                    }
                    deviceConnectivity[device.id] = successfulReads > 0
                }
            }
            delay(1000)
        }
    }

    val colors = if (darkMode) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("NOVIA HOME")
                            Text(
                                "MULTI-ESP CONTROLLER",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                darkMode = !darkMode
                            }
                        ) {
                            Text(if (darkMode) "LIGHT" else "DARK")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        if (!saving) {
                            editingDevice = null
                            editorOpen = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Tambah perangkat"
                    )
                }
            }
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                Text(
                    "Dashboard Perangkat",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(Modifier.height(6.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${devices.size} perangkat terdaftar")
                    TextButton(onClick = { showHistory = true }) { Text("RIWAYAT AKTIVITAS") }
                }

                Spacer(Modifier.height(16.dp))

                if (devices.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Devices,
                                contentDescription = null,
                                modifier = Modifier.size(50.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("Belum ada perangkat ESP32")
                            Text("Tekan + untuk menambahkan")
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(devices, key = { it.id }) { device ->
                            DeviceCard(
                                device = device,
                                relayStates = relayStates.filterKeys { it.startsWith("${device.id}:") },
                                online = deviceConnectivity[device.id],
                                onRelayToggle = { relayIndex, newValue ->
                                    val stateKey = "${device.id}:$relayIndex"
                                    if (relayBusy[stateKey] != true) {
                                        scope.launch {
                                            relayBusy[stateKey] = true
                                            communication.setRelay(device, relayIndex, newValue)
                                                .onSuccess {
                                                    val relayName = device.relayNames.split(',').getOrNull(relayIndex)?.trim().orEmpty().ifBlank { "Relay ${relayIndex + 1}" }
                                                    eventDao.insert(RelayEventEntity(deviceId = device.id, deviceName = device.name, relayIndex = relayIndex, relayName = relayName, eventType = "COMMAND", detail = if (newValue) "ON diminta" else "OFF diminta"))
                                                    Toast.makeText(context, "${device.name}: perintah terkirim; menunggu status aktual", Toast.LENGTH_SHORT).show()
                                                }
                                                .onFailure {
                                                    Toast.makeText(context, "Gagal mengirim: ${it.message}", Toast.LENGTH_LONG).show()
                                                }
                                            relayBusy[stateKey] = false
                                        }
                                    }
                                },
                                onEdit = {
                                    editingDevice = device
                                    editorOpen = true
                                },
                                onDelete = {
                                    scope.launch {
                                        try {
                                            communication.disconnect(device.id)
                                            eventDao.deleteForDevice(device.id)
                                            dao.deleteById(device.id)
                                            deviceConnectivity.remove(device.id)
                                            relayStates.keys.filter { it.startsWith("${device.id}:") }.forEach(relayStates::remove)
                                            Toast.makeText(
                                                context,
                                                "Perangkat dihapus",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(
                                                context,
                                                "Gagal menghapus",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showHistory) {
            AlertDialog(
                onDismissRequest = { showHistory = false },
                title = { Text("Riwayat aktivitas relay") },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                        if (recentEvents.isEmpty()) item { Text("Belum ada aktivitas tercatat.") }
                        items(recentEvents, key = { it.id }) { event ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Text("${event.deviceName} · ${event.relayName}", style = MaterialTheme.typography.titleSmall)
                                Text("${event.eventType}: ${event.detail}", style = MaterialTheme.typography.bodySmall)
                                Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(event.timestamp)), style = MaterialTheme.typography.labelSmall)
                            }
                            HorizontalDivider()
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showHistory = false }) { Text("TUTUP") } },
                dismissButton = { TextButton(onClick = { scope.launch { eventDao.deleteBefore(System.currentTimeMillis()); Toast.makeText(context, "Riwayat dibersihkan", Toast.LENGTH_SHORT).show() } }) { Text("BERSIHKAN") } }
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

                                blynkTokenEncrypted =
                                    SecureStorage.encrypt(
                                        input.blynkToken
                                    ),

                                blynkVirtualPins =
                                    input.blynkVirtualPins,

                                mqttHost = input.mqttHost,
                                mqttPort = input.mqttPort,
                                mqttUsername = input.mqttUsername,

                                mqttPasswordEncrypted =
                                    SecureStorage.encrypt(
                                        input.mqttPassword
                                    ),

                                mqttClientId = input.mqttClientId,
                                mqttTls = input.mqttTls,
                                mqttTopics = input.mqttTopics,
                                monitoringIntervalSec = input.monitoringIntervalSec
                            )

                            if (existing == null) {
                                dao.insert(entity)
                            } else {
                                dao.update(entity)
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

@Composable
fun DeviceCard(
    device: EspDeviceEntity,
    relayStates: Map<String, Boolean>,
    online: Boolean?,
    onRelayToggle: (Int, Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        device.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        device.location.ifBlank { "Lokasi belum diatur" },
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                when (device.protocol) {
                                    BLYNK -> "BLYNK HTTPS"
                                    MQTT_BROKER -> "MQTT"
                                    BLYNK_MQTT -> "BLYNK MQTT"
                                    else -> device.protocol
                                }
                            )
                        }
                    )
                    Text(
                        when (online) {
                            true -> "ONLINE"
                            false -> "GAGAL BACA STATUS"
                            null -> "BELUM DICEK"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when (online) {
                            true -> MaterialTheme.colorScheme.primary
                            false -> MaterialTheme.colorScheme.error
                            null -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text("ID: ${device.deviceId.take(8)}")
            Text("Jumlah relay: ${device.relayCount}")
            Spacer(Modifier.height(8.dp))
            (0 until device.relayCount).forEach { index ->
                val relayName = device.relayNames.split(',').getOrNull(index)?.trim()
                    ?.takeIf { it.isNotBlank() } ?: "Relay ${index + 1}"
                val key = "${device.id}:$index"
                val known = relayStates.containsKey(key)
                val isOn = relayStates[key] ?: false
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(relayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (!known) "Menunggu status aktual dari perangkat"
                            else "Status aktual: ${if (isOn) "ON" else "OFF"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(onClick = { onRelayToggle(index, true) }) { Text("ON") }
                        OutlinedButton(onClick = { onRelayToggle(index, false) }) { Text("OFF") }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDelete) {
                    Text("HAPUS")
                }

                TextButton(onClick = onEdit) {
                    Text("PENGATURAN")
                }
            }
        }
    }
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
        mutableStateOf(old?.deviceId ?: UUID.randomUUID().toString())
    }

    var name by remember(old?.id) {
        mutableStateOf(old?.name ?: "")
    }

    var location by remember(old?.id) {
        mutableStateOf(old?.location ?: "")
    }

    var protocol by remember(old?.id) {
        mutableStateOf(old?.protocol ?: BLYNK)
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
        mutableStateOf(old?.blynkVirtualPins ?: "V0,V1,V2,V3")
    }

    var host by remember(old?.id) {
        mutableStateOf(old?.mqttHost ?: "")
    }

    var port by remember(old?.id) {
        mutableStateOf((old?.mqttPort ?: 1883).toString())
    }

    var username by remember(old?.id) {
        mutableStateOf(old?.mqttUsername ?: "")
    }

    var password by remember(old?.id) {
        mutableStateOf(
            old?.let {
                runCatching {
                    SecureStorage.decrypt(it.mqttPasswordEncrypted)
                }.getOrDefault("")
            } ?: ""
        )
    }

    var clientId by remember(old?.id) {
        mutableStateOf(old?.mqttClientId ?: "")
    }

    var tls by remember(old?.id) {
        mutableStateOf(old?.mqttTls ?: false)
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

    val isValid = name.isNotBlank() &&
        count in 1..32 &&
        validPort != null &&
        validPort in 1..65535 &&
        validMonitoringInterval != null && validMonitoringInterval in 1..3600 &&
        deviceId.isNotBlank() &&
        when (protocol) {
            BLYNK -> token.isNotBlank() && pins.split(',').count { it.isNotBlank() } >= count
            BLYNK_MQTT -> token.isNotBlank() && host.isNotBlank() && pins.split(',').count { it.isNotBlank() } >= count
            // Converter mode uses HTTPS API for relay control. The custom MQTT topics
            // are configured in Blynk Data Converter, not consumed by this APK adapter.
            // Keep the mapping field optional so an informational mapping cannot block save.
            BLYNK_MQTT_CONVERTER -> token.isNotBlank() && host.isNotBlank() && pins.split(',').map { it.trim() }.count { it.matches(Regex("(?i)^v\\d+$")) } >= count
            MQTT_BROKER -> host.isNotBlank() && topics.split(',').count { it.contains('|') && it.substringBefore('|').isNotBlank() && it.substringAfter('|').isNotBlank() } >= count
            else -> false
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (old == null) {
                    "Tambah Perangkat ESP32"
                } else {
                    "Pengaturan Perangkat"
                }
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
                    name,
                    { name = it },
                    "Nama perangkat"
                )

                ConfigField(
                    location,
                    { location = it },
                    "Lokasi perangkat"
                )

                ConfigField(
                    deviceId,
                    { deviceId = it },
                    "Device ID"
                )

                ConfigField(
                    relayCount,
                    {
                        if (it.length <= 2 && it.all(Char::isDigit)) {
                            relayCount = it
                        }
                    },
                    "Jumlah relay (1–32)",
                    number = true
                )

                ConfigSection("NAMA SETIAP RELAY")
                if (count in 1..32) {
                    repeat(count) { index ->
                        val currentName = relayNames.getOrNull(index)?.takeIf { it.isNotBlank() } ?: "Relay ${index + 1}"
                        ConfigField(
                            currentName,
                            { value ->
                                val updated = relayNames.toMutableList()
                                while (updated.size <= index) updated.add("Relay ${updated.size + 1}")
                                updated[index] = value
                                relayNames = updated
                            },
                            "Nama Relay ${index + 1}"
                        )
                    }
                } else {
                    Text("Masukkan jumlah relay antara 1 dan 32 untuk mengatur nama masing-masing.", style = MaterialTheme.typography.bodySmall)
                }

                ConfigSection("PROTOKOL KONEKSI")

                ProtocolChoice(
                    protocol = protocol,
                    onChange = {
                        protocol = it
                        if (it == BLYNK_MQTT || it == BLYNK_MQTT_CONVERTER) {
                            if (host.isBlank()) host = "sgp1.blynk.cloud"
                            if (port == "1883") port = "8883"
                            if (username.isBlank()) username = "device"
                            if (it == BLYNK_MQTT && (pins.isBlank() || pins == "V0,V1,V2,V3")) {
                                pins = (0 until (relayCount.toIntOrNull() ?: 4)).joinToString(",") { "Relay${it + 1}" }
                            }
                            if (it == BLYNK_MQTT_CONVERTER && pins.isBlank()) {
                                pins = (0 until (relayCount.toIntOrNull() ?: 4)).joinToString(",") { "V$it" }
                            }
                            tls = true
                        }
                    }
                )

                when (protocol) {

                    BLYNK -> {
                        ConfigSection("BLYNK CLOUD HTTPS API")

                        ConfigField(
                            token,
                            { token = it },
                            "Blynk Auth Token",
                            secret = true
                        )

                        ConfigField(
                            pins,
                            { pins = it },
                            "Virtual Pin (contoh V0,V1,V2,V3)"
                        )

                        Text(
                            "APK memakai Device HTTPS API resmi Blynk untuk membaca dan memperbarui datastream.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    BLYNK_MQTT, BLYNK_MQTT_CONVERTER -> {
                        ConfigSection(if (protocol == BLYNK_MQTT) "BLYNK MQTT DEVICE API" else "BLYNK MQTT DATA CONVERTER")

                        ConfigField(
                            host,
                            { host = it },
                            "Blynk MQTT Regional Server (contoh sgp1.blynk.cloud)"
                        )

                        ConfigField(
                            port,
                            { port = it },
                            "Port",
                            number = true
                        )

                        Text("Username resmi Blynk: device (otomatis).", style = MaterialTheme.typography.bodySmall)

                        ConfigField(
                            token,
                            { token = it },
                            "Blynk Auth Token / Password",
                            secret = true
                        )

                        ConfigField(
                            clientId,
                            { clientId = it },
                            "Client ID"
                        )

                        if (protocol == BLYNK_MQTT) {
                            ConfigField(pins, { pins = it }, "Nama Datastream Blynk (contoh Relay1,Relay2)")
                            Text("Mode standar memakai ds/NamaDatastream dan downlink/ds/NamaDatastream. Hindari dua sesi MQTT bersamaan memakai Auth Token perangkat yang sama.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            ConfigField(pins, { pins = it }, "Virtual Pin Blynk untuk kontrol APK (V0,V1,V2,V3)")
                            ConfigField(topics, { topics = it }, "Catatan mapping Converter (opsional)")
                            Text("APK mengontrol dan membaca relay melalui Blynk HTTPS API pada Virtual Pin V0–V3. ESP32 memakai MQTT Data Converter. Pemetaan Datastream ke topic MQTT dilakukan oleh script Converter di Blynk Console; kolom catatan mapping di atas tidak dipakai untuk koneksi APK dan boleh dikosongkan.", style = MaterialTheme.typography.bodySmall)
                        }
                        TlsOption(tls) { tls = it }
                    }

                    MQTT_BROKER -> {
                        ConfigSection("MQTT BROKER MANDIRI")

                        ConfigField(
                            host,
                            { host = it },
                            "Broker Host / IP"
                        )

                        ConfigField(
                            port,
                            { port = it },
                            "Broker Port",
                            number = true
                        )

                        ConfigField(
                            username,
                            { username = it },
                            "Username"
                        )

                        ConfigField(
                            password,
                            { password = it },
                            "Password",
                            secret = true
                        )

                        ConfigField(
                            clientId,
                            { clientId = it },
                            "Client ID"
                        )

                        TlsOption(tls) { tls = it }

                        ConfigField(
                            topics,
                            { topics = it },
                            "Topic per relay: cmd/relay1|state/relay1, cmd/relay2|state/relay2"
                        )
                    }
                }

                if (!isValid) {
                    val reason = when {
                        name.isBlank() -> "Nama perangkat wajib diisi."
                        count !in 1..32 -> "Jumlah relay harus 1–32."
                        validPort == null || validPort !in 1..65535 -> "Port harus 1–65535."
                        validMonitoringInterval == null || validMonitoringInterval !in 1..3600 -> "Interval monitoring harus 1–3600 detik."
                        deviceId.isBlank() -> "Device ID tidak boleh kosong."
                        protocol == BLYNK_MQTT_CONVERTER && token.isBlank() -> "Blynk Auth Token wajib diisi."
                        protocol == BLYNK_MQTT_CONVERTER && host.isBlank() -> "Host Blynk wajib diisi (sgp1.blynk.cloud)."
                        protocol == BLYNK_MQTT_CONVERTER && pins.split(',').map { it.trim() }.count { it.matches(Regex("(?i)^v\\d+$")) } < count -> "Isi minimal $count Virtual Pin valid: V0,V1,V2,V3."
                        protocol == BLYNK && token.isBlank() -> "Blynk Auth Token wajib diisi."
                        protocol == BLYNK && pins.split(',').count { it.isNotBlank() } < count -> "Virtual Pin belum lengkap."
                        protocol == BLYNK_MQTT && (token.isBlank() || host.isBlank()) -> "Host dan Auth Token Blynk wajib diisi."
                        protocol == BLYNK_MQTT && pins.split(',').count { it.isNotBlank() } < count -> "Nama Datastream belum lengkap."
                        protocol == MQTT_BROKER && host.isBlank() -> "Host MQTT wajib diisi."
                        protocol == MQTT_BROKER -> "Mapping topic MQTT belum lengkap."
                        else -> "Periksa kembali kolom wajib."
                    }
                    Text(reason, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                ConfigSection("MONITORING")
                ConfigField(
                    monitoringInterval,
                    { value -> if (value.length <= 4 && value.all(Char::isDigit)) monitoringInterval = value },
                    "Interval monitoring (detik, 1–3600)",
                    number = true
                )

                ConfigSection("INFORMASI")

                Text(
                    "Token dan password dienkripsi sebelum disimpan. Untuk Blynk Data Converter, APK menggunakan HTTPS API dan Virtual Pin; pemetaan topic MQTT dikelola oleh script Converter di Blynk Console.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid && !saving,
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
                            mqttPort = validPort ?: 1883,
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
            Text(if (saving) "MENYIMPAN..." else "SIMPAN")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !saving
            ) {
                Text("BATAL")
            }
        }
    )
}

@Composable
fun ConfigSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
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
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = !label.contains("Topics") &&
            !label.contains("Nama relay"),
        visualTransformation = if (secret) {
            PasswordVisualTransformation()
        } else {
            androidx.compose.ui.text.input.VisualTransformation.None
        },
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
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
            selected = protocol == BLYNK,
            onClick = { onChange(BLYNK) },
            label = { Text("Blynk Cloud HTTPS API") }
        )

        FilterChip(
            selected = protocol == BLYNK_MQTT,
            onClick = { onChange(BLYNK_MQTT) },
            label = { Text("Blynk MQTT Device API") }
        )
        FilterChip(
            selected = protocol == BLYNK_MQTT_CONVERTER,
            onClick = { onChange(BLYNK_MQTT_CONVERTER) },
            label = { Text("Blynk MQTT Data Converter") }
        )
        FilterChip(
            selected = protocol == MQTT_BROKER,
            onClick = { onChange(MQTT_BROKER) },
            label = { Text("MQTT Broker Mandiri") }
        )
    }
}

@Composable
fun TlsOption(
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("TLS / SSL")
            Text(
                "Gunakan koneksi terenkripsi",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Switch(
            checked = enabled,
            onCheckedChange = onChange
        )
    }
}


                            
                   
