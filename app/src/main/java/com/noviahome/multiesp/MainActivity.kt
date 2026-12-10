
package com.noviahome.multiesp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.util.UUID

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
    val database = remember {
        DeviceDatabase.getDatabase(context)
    }
    val dao = remember {
        database.deviceDao()
    }

    val scope = rememberCoroutineScope()

    var darkMode by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    // Mengambil data langsung dari Room
    val devices by dao.observeAll()
        .collectAsState(initial = emptyList())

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
                            onClick = { darkMode = !darkMode }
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
                showDialog = true
            }
        },
        containerColor = if (devices.size < 10 && !saving) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Tambah perangkat",
            tint = if (devices.size < 10 && !saving) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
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

                Text(
                    "${devices.size} / 10 perangkat terdaftar",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(Modifier.height(20.dp))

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
                                modifier = Modifier.size(48.dp)
                            )

                            Spacer(Modifier.height(12.dp))

                            Text("Belum ada perangkat ESP32")
                            Text("Tekan + untuk menambahkan perangkat")
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            devices,
                            key = { it.id }
                        ) { device ->

                            DeviceCard(
                                device = device,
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
                                                "Gagal menghapus perangkat",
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

        if (showDialog) {
            AddDeviceDialog(
                onDismiss = {
                    if (!saving) showDialog = false
                },
                onSave = { name, location, protocol, relayCount ->

                    if (!saving) {
                        scope.launch {
                            saving = true

                            try {
                                if (dao.count() >= 10) {
                                    Toast.makeText(
                                        context,
                                        "Maksimal 10 perangkat",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    val relayNames = (1..relayCount)
                                        .joinToString(",") {
                                            "Relay $it"
                                        }

                                    val device = EspDeviceEntity(
                                        deviceId = UUID.randomUUID()
                                            .toString(),
                                        name = name,
                                        location = location,
                                        protocol = protocol,
                                        relayCount = relayCount,
                                        relayNames = relayNames
                                    )

                                    dao.insert(device)

                                    Toast.makeText(
                                        context,
                                        "Perangkat berhasil disimpan",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }

                                showDialog = false

                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Gagal menyimpan perangkat",
                                    Toast.LENGTH_LONG
                                ).show()
                            } finally {
                                saving = false
                            }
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
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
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
                        device.location,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text(
                    device.protocol,
                    color = MaterialTheme.colorScheme.primary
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
            }
        }
    }
}

@Composable
fun AddDeviceDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf("BLYNK") }
    var relayCount by remember { mutableStateOf("4") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Tambah Perangkat ESP32")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama perangkat") },
                    singleLine = true
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Lokasi perangkat") },
                    singleLine = true
                )

                Text("Protokol koneksi")

                Row {
                    FilterChip(
                        selected = protocol == "BLYNK",
                        onClick = { protocol = "BLYNK" },
                        label = { Text("Blynk") }
                    )

                    Spacer(Modifier.width(8.dp))

                    FilterChip(
                        selected = protocol == "MQTT",
                        onClick = { protocol = "MQTT" },
                        label = { Text("MQTT") }
                    )
                }

                OutlinedTextField(
                    value = relayCount,
                    onValueChange = {
                        if (it.length <= 2 && it.all(Char::isDigit)) {
                            relayCount = it
                        }
                    },
                    label = { Text("Jumlah relay (1–32)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() &&
                    (relayCount.toIntOrNull() ?: 0) in 1..32,
                onClick = {
                    onSave(
                        name.trim(),
                        location.trim(),
                        protocol,
                        relayCount.toInt()
                    )
                }
            ) {
                Text("SIMPAN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("BATAL")
            }
        }
    )
}
