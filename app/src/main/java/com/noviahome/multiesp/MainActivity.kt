package com.noviahome.multiesp

import android.os.Bundle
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
import java.util.UUID

private const val BLYNK = "BLYNK"
private const val MQTT_BROKER = "MQTT_BROKER"
private const val BLYNK_MQTT = "BLYNK_MQTT"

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
    val mqttTopics: String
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

    var darkMode by remember { mutableStateOf(true) }
    var editorOpen by remember { mutableStateOf(false) }
    var editingDevice by remember {
        mutableStateOf<EspDeviceEntity?>(null)
    }
    var saving by remember { mutableStateOf(false) }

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
                        if (devices.size < 10 && !saving) {
                            editingDevice = null
                            editorOpen = true
                        }
                    },
                    containerColor = if (devices.size < 10) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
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

                Text("${devices.size} / 10 perangkat terdaftar")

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
                                onEdit = {
                                    editingDevice = device
                                    editorOpen = true
                                },
                                onDelete = {
                                    scope.launch {
                                        try {
                                            dao.deleteById(device.id)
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

                            if (existing == null && dao.count() >= 10) {
                                Toast.makeText(
                                    context,
                                    "Maksimal 10 perangkat",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@launch
                            }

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
                                mqttTopics = input.mqttTopics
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

                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            when (device.protocol) {
                                BLYNK -> "BLYNK"
                                MQTT_BROKER -> "MQTT"
                                BLYNK_MQTT -> "BLYNK MQTT"
                                else -> device.protocol
                            }
                        )
                    }
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Text("ID: ${device.deviceId.take(8)}")
            Text("Jumlah relay: ${device.relayCount}")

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
            old?.relayNames
                ?: "Lampu Ruang Tamu,Lampu Kamar,Kipas,Pompa Air"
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

    val count = relayCount.toIntOrNull() ?: 0
    val validPort = port.toIntOrNull()

    val isValid = name.isNotBlank() &&
        count in 1..32 &&
        validPort != null &&
        validPort in 1..65535 &&
        deviceId.isNotBlank() &&
        (
            protocol == BLYNK ||
            host.isNotBlank()
        )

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

                ConfigField(
                    relayNames,
                    { relayNames = it },
                    "Nama relay (pisahkan dengan koma)"
                )

                ConfigSection("PROTOKOL KONEKSI")

                ProtocolChoice(
                    protocol = protocol,
                    onChange = { protocol = it }
                )

                when (protocol) {

                    BLYNK -> {
                        ConfigSection("BLYNK LEGACY V4.5")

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
                            "Mode kompatibilitas untuk NOVIA HOME V4.5 lama.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    BLYNK_MQTT -> {
                        ConfigSection("BLYNK MQTT DEVICE API")

                        ConfigField(
                            host,
                            { host = it },
                            "Blynk MQTT Server"
                        )

                        ConfigField(
                            port,
                            { port = it },
                            "Port",
                            number = true
                        )

                        ConfigField(
                            username,
                            { username = it },
                            "MQTT Username"
                        )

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

                        ConfigField(
                            topics,
                            { topics = it },
                            "MQTT Topics / Datastream Mapping"
                        )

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
                            "Topic kontrol dan status"
                        )
                    }
                }

                ConfigSection("INFORMASI")

                Text(
                    "Token dan password akan dienkripsi sebelum disimpan. " +
                        "Pengaturan ini belum mengaktifkan koneksi perangkat.",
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
                            relayNames = relayNames.trim(),
                            blynkToken = token,
                            blynkVirtualPins = pins.trim(),
                            mqttHost = host.trim(),
                            mqttPort = validPort ?: 1883,
                            mqttUsername = username.trim(),
                            mqttPassword = password,
                            mqttClientId = clientId.trim(),
                            mqttTls = tls,
                            mqttTopics = topics.trim()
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
            label = { Text("Blynk Legacy V4.5") }
        )

        FilterChip(
            selected = protocol == BLYNK_MQTT,
            onClick = { onChange(BLYNK_MQTT) },
            label = { Text("Blynk MQTT Device API") }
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


                            
                   
