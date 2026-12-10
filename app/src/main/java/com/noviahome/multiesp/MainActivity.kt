package com.noviahome.multiesp

import android.os.Bundle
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
import androidx.compose.ui.unit.dp

data class EspDevice(
    val id: Int,
    val name: String,
    val location: String,
    val protocol: String,
    val relayCount: Int
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NoviaApp()
        }
    }
}

@Composable
fun NoviaApp() {
    var darkMode by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }

    var devices by remember {
        mutableStateOf(
            listOf(
                EspDevice(
                    1,
                    "NOVIA HOME",
                    "Rumah Utama",
                    "BLYNK",
                    4
                )
            )
        )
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
                            onClick = { darkMode = !darkMode }
                        ) {
                            Text(if (darkMode) "LIGHT" else "DARK")
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showDialog = true }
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
                        items(devices, key = { it.id }) { device ->
                            DeviceCard(
                                device = device,
                                onDelete = {
                                    devices = devices.filter {
                                        it.id != device.id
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
                onDismiss = { showDialog = false },
                onSave = { name, location, protocol, relayCount ->
                    if (devices.size < 10) {
                        val newId = (devices.maxOfOrNull { it.id } ?: 0) + 1

                        devices = devices + EspDevice(
                            newId,
                            name,
                            location,
                            protocol,
                            relayCount
                        )
                    }
                    showDialog = false
                }
            )
        }
    }
}

@Composable
fun DeviceCard(
    device: EspDevice,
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
                Text(
                    device.name,
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    device.protocol,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(8.dp))

            Text("Lokasi: ${device.location}")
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
        title = { Text("Tambah Perangkat ESP32") },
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
                    label = { Text("Lokasi") },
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
                        if (it.all(Char::isDigit)) {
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
