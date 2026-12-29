package com.noviahome.multiesp.ui.automation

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
import com.noviahome.multiesp.*
import com.noviahome.multiesp.protocol.DeviceCommunicationManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutomationPanel(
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
                    communication.readAutomationState(device, i, localAddress).onSuccess { raw ->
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
        ElevatedCard(shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("PILIH CHANNEL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(value = "${index + 1}. $channelName", onValueChange = {}, readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(12.dp))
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
                        label = { Text("Durasi (menit)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = targets[index], onClick = { targets[index] = true }, label = { Text("Akhir ON") })
                        FilterChip(selected = !targets[index], onClick = { targets[index] = false }, label = { Text("Akhir OFF") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(enabled = !busy, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), onClick = {
                            val minutes = durations[index].toLongOrNull() ?: 0L
                            if (minutes !in 1..10080) Toast.makeText(context, "Durasi harus 1–10080 menit", Toast.LENGTH_SHORT).show()
                            else scope.launch { busy = true
                                communication.startTimer(device, index, targets[index], minutes, localAddress)
                                    .onSuccess { timerDeadlines[key] = System.currentTimeMillis() + minutes * 60_000L; timerTargets[key] = targets[index]; Toast.makeText(context, "Timer CH${index + 1} dimulai", Toast.LENGTH_SHORT).show() }
                                    .onFailure { Toast.makeText(context, "Gagal: ${it.message}", Toast.LENGTH_LONG).show() }
                                busy = false
                            }
                        }) { Text("Mulai timer") }
                        OutlinedButton(enabled = !busy, shape = RoundedCornerShape(12.dp), onClick = { scope.launch { busy = true
                            communication.cancelTimer(device, index, localAddress)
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
                        OutlinedTextField(value = onTimes[index], onValueChange = { onTimes[index] = it.take(5); scheduleOnTimes[key] = onTimes[index] }, label = { Text("Jam ON") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                        OutlinedTextField(value = offTimes[index], onValueChange = { offTimes[index] = it.take(5); scheduleOffTimes[key] = offTimes[index] }, label = { Text("Jam OFF") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Aktifkan jadwal", fontWeight = FontWeight.Medium)
                        Switch(checked = enabled[index], onCheckedChange = { enabled[index] = it; scheduleEnabled[key] = it })
                    }
                    Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), onClick = {
                        fun minute(value: String): Int? { val p = value.split(":"); if (p.size != 2) return null; val h = p[0].toIntOrNull() ?: return null; val m = p[1].toIntOrNull() ?: return null; return if (h in 0..23 && m in 0..59) h * 60 + m else null }
                        val on = minute(onTimes[index]); val off = minute(offTimes[index])
                        if (on == null || off == null || on == off) Toast.makeText(context, "Jam harus valid (HH:mm) dan berbeda", Toast.LENGTH_LONG).show()
                        else scope.launch { busy = true
                            val result = communication.writeSchedule(device, index, enabled[index], on, off, localAddress)
                            if (result.isSuccess) {
                                Toast.makeText(context, "Jadwal CH${index + 1} tersimpan", Toast.LENGTH_SHORT).show()
                            } else {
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
            Card(onClick = { selected = i }, shape = RoundedCornerShape(14.dp)) {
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
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
internal fun AutomationStatusSummary(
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
internal fun AutomationRelayStatus(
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
                Text(if (timerActive) formatCountdown(timerRemaining) else "—:—:—", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (timerActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Jadwal: ${if (enabled) "$onTime ON · $offTime OFF" else "NONAKTIF"}", style = MaterialTheme.typography.labelSmall, color = if (enabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (enabled) "${formatCountdown(nextSchedule.first)} → ${nextSchedule.second}" else "—:—:—", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

internal fun formatCountdown(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val days = seconds / 86400
    val hours = (seconds % 86400) / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (days > 0) "%d hari %02d:%02d:%02d".format(days, hours, minutes, secs)
    else "%02d:%02d:%02d".format(hours, minutes, secs)
}

internal fun nextScheduleCountdown(onTime: String, offTime: String, active: Boolean, nowMillis: Long): Pair<Long, String> {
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
