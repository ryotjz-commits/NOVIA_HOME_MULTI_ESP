package com.noviahome.multiesp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.noviahome.multiesp.DeviceDatabase
import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.MainActivity
import com.noviahome.multiesp.LocalEspCommandClient
import com.noviahome.multiesp.MQTT_BROKER
import com.noviahome.multiesp.R
import com.noviahome.multiesp.protocol.DeviceCommunicationManager
import com.noviahome.multiesp.protocol.MqttBrokerAdapter
import com.noviahome.multiesp.protocol.ProtocolAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Home-screen widget for relay, timer and schedule controls. */
class NoviaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { renderLoading(context, manager, it) }
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action in setOf(ACTION_REFRESH, ACTION_RELAY, ACTION_TIMER_ON, ACTION_TIMER_OFF, ACTION_TIMER_CANCEL, ACTION_SCHEDULE_TOGGLE) &&
            intent.getStringExtra(EXTRA_AUTH) != widgetSecret(context)) return
        if (action == ACTION_REFRESH) {
            refreshAll(context)
            return
        }
        if (action == ACTION_RELAY || action == ACTION_TIMER_ON || action == ACTION_TIMER_OFF ||
            action == ACTION_TIMER_CANCEL || action == ACTION_SCHEDULE_TOGGLE) {
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val device = loadDevice(context) ?: return@launch
                    val channel = intent.getIntExtra(EXTRA_CHANNEL, -1)
                    if (channel !in 0..3) return@launch
                    val localIp = context.getSharedPreferences("local_webview", Context.MODE_PRIVATE)
                        .getString("esp_ip", "192.168.4.1") ?: "192.168.4.1"
                    val communication = DeviceCommunicationManager()
                    try {
                        when (action) {
                            ACTION_RELAY -> communication.setRelay(device, channel,
                                intent.getBooleanExtra(EXTRA_STATE, false), localIp).getOrThrow()
                            ACTION_TIMER_ON -> communication.writeAutomationPin(device, 4 + channel, "ON,15", localIp).getOrThrow()
                            ACTION_TIMER_OFF -> communication.writeAutomationPin(device, 4 + channel, "OFF,15", localIp).getOrThrow()
                            ACTION_TIMER_CANCEL -> communication.writeAutomationPin(device, 4 + channel, "CANCEL", localIp).getOrThrow()
                            ACTION_SCHEDULE_TOGGLE -> {
                                val currentlyEnabled = intent.getBooleanExtra(EXTRA_STATE, false)
                                val onMinute = intent.getIntExtra(EXTRA_ON_MINUTE, 420).coerceIn(0, 1439)
                                val offMinute = intent.getIntExtra(EXTRA_OFF_MINUTE, 1320).coerceIn(0, 1439)
                                communication.writeSchedule(device, channel, !currentlyEnabled,
                                    onMinute, offMinute, localIp).getOrThrow()
                            }
                        }
                    } finally {
                        runCatching { communication.disconnect(device.id) }
                    }
                } catch (_: Throwable) {
                    // A refresh below reports the actual state; no optimistic success is shown.
                } finally {
                    refreshAll(context)
                    pending.finish()
                }
            }
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.noviahome.multiesp.widget.REFRESH"
        private const val ACTION_RELAY = "com.noviahome.multiesp.widget.RELAY"
        private const val ACTION_TIMER_ON = "com.noviahome.multiesp.widget.TIMER_ON"
        private const val ACTION_TIMER_OFF = "com.noviahome.multiesp.widget.TIMER_OFF"
        private const val ACTION_TIMER_CANCEL = "com.noviahome.multiesp.widget.TIMER_CANCEL"
        private const val ACTION_SCHEDULE_TOGGLE = "com.noviahome.multiesp.widget.SCHEDULE_TOGGLE"
        private const val EXTRA_CHANNEL = "channel"
        private const val EXTRA_STATE = "state"
        private const val EXTRA_ON_MINUTE = "on_minute"
        private const val EXTRA_OFF_MINUTE = "off_minute"
        private const val EXTRA_AUTH = "widget_auth"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private suspend fun loadDevice(context: Context): EspDeviceEntity? {
            val dao = DeviceDatabase.getDatabase(context).deviceDao()
            val wanted = context.getSharedPreferences("novia_widget", Context.MODE_PRIVATE)
                .getLong("selected_device_id", -1L)
            return if (wanted > 0) dao.getById(wanted) ?: firstDevice(context)
            else firstDevice(context)
        }

        private suspend fun firstDevice(context: Context): EspDeviceEntity? =
            DeviceDatabase.getDatabase(context).deviceDao().getFirst()

        fun refreshAll(context: Context) {
            scope.launch {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, NoviaWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return@launch
                val device = loadDevice(context)
                val localIp = context.getSharedPreferences("local_webview", Context.MODE_PRIVATE)
                    .getString("esp_ip", "192.168.4.1") ?: "192.168.4.1"
                val relay = MutableList(4) { false }
                val known = MutableList(4) { false }
                val automation = MutableList(4) { "0,0,0,0,420,1320" }
                var connection = "Belum terhubung"
                var errorText = ""
                if (device != null && device.protocol == MQTT_BROKER) {
                    val local = LocalEspCommandClient()
                    val adapter = runCatching { ProtocolAdapterFactory.create(device) as MqttBrokerAdapter }.getOrNull()
                    val cloudConnected = adapter?.connect()?.isSuccess == true
                    if (cloudConnected && adapter != null) {
                        for (i in 0 until minOf(4, device.relayCount)) {
                            adapter.read(i).onSuccess {
                                relay[i] = it == "1" || it.equals("ON", true)
                                known[i] = true
                            }
                            var automationRead: String? = null
                            repeat(3) { attempt ->
                                if (automationRead == null) {
                                    adapter.readAutomationPin(20 + i).onSuccess { automationRead = it }
                                    if (automationRead == null && attempt < 2) delay(350)
                                }
                            }
                            if (automationRead != null) automation[i] = automationRead!!
                        }
                        connection = if (adapter.isDeviceOnlineNow()) "MQTT · ESP32 online" else "MQTT terhubung · ESP32 offline"
                        adapter.disconnect()
                    } else {
                        errorText = "MQTT tidak tersedia"
                    }
                    if (known.take(device.relayCount).any { !it }) {
                        local.readRelayStates(localIp).onSuccess { states ->
                            states.take(4).forEachIndexed { i, value ->
                                if (value != null && !known[i]) { relay[i] = value; known[i] = true }
                            }
                            if (known.take(device.relayCount).any { it }) connection = "AP lokal · ESP32 terjangkau"
                        }
                    }
                    for (i in 0 until minOf(4, device.relayCount)) {
                        if (automation[i] == "0,0,0,0,420,1320") {
                            local.readAutomation(localIp, i).onSuccess { automation[i] = it }
                        }
                    }
                    if (connection == "Belum terhubung" || connection.startsWith("MQTT terhubung · ESP32 offline")) {
                        if (known.take(device.relayCount).any { it }) connection = "AP lokal · ESP32 terjangkau"
                    }
                } else if (device != null) {
                    val communication = DeviceCommunicationManager()
                    for (i in 0 until minOf(4, device.relayCount)) {
                        communication.readRelay(device, i, localIp).onSuccess {
                            relay[i] = it == "1" || it.equals("ON", true)
                            known[i] = true
                        }.onFailure { errorText = it.message ?: "Gagal membaca status" }
                        communication.readAutomationPin(device, 20 + i, localIp).onSuccess { automation[i] = it }
                    }
                    communication.isHardwareConnected(device, localIp).onSuccess {
                        connection = if (it) "ESP32 terhubung" else "Perangkat belum terdeteksi"
                    }.onFailure { connection = "Mode lokal / koneksi terbatas" }
                    runCatching { communication.disconnect(device.id) }
                } else {
                    connection = "Tambahkan perangkat di aplikasi"
                }
                ids.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.novia_widget)
                    views.setTextViewText(R.id.widget_device_name, device?.name ?: "N2 IOT")
                    views.setTextViewText(R.id.widget_connection, connection)
                    val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    views.setTextViewText(R.id.widget_updated, if (errorText.isBlank()) "Diperbarui $stamp" else "Update $stamp · periksa koneksi")
                    bindAction(context, views, R.id.widget_refresh, ACTION_REFRESH, id, -1)
                    val open = Intent(context, MainActivity::class.java)
                    val openPi = PendingIntent.getActivity(context, 9000 + id, open,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    views.setOnClickPendingIntent(R.id.widget_open_app, openPi)
                    for (i in 0..3) {
                        val n = i + 1
                        val name = device?.relayNames?.split(',')?.getOrNull(i)?.trim().orEmpty().ifBlank { "Relay $n" }
                        val stateText = if (!known[i]) "—" else if (relay[i]) "ON" else "OFF"
                        val stateColor = if (!known[i]) Color.LTGRAY else if (relay[i]) Color.rgb(45, 212, 160) else Color.rgb(203, 213, 225)
                        val parsed = automation[i].split(',')
                        val scheduleEnabled = parsed.getOrNull(0) == "1"
                        val timerActive = parsed.getOrNull(1) == "1"
                        val remaining = parsed.getOrNull(2)?.toLongOrNull() ?: 0L
                        val onMinute = parsed.getOrNull(4)?.toIntOrNull() ?: 420
                        val offMinute = parsed.getOrNull(5)?.toIntOrNull() ?: 1320
                        views.setTextViewText(channelNameId(i), name)
                        views.setTextViewText(channelStateId(i), stateText)
                        views.setTextColor(channelStateId(i), stateColor)
                        views.setTextViewText(timerStatusId(i), if (timerActive) "Timer ${formatRemaining(remaining)}" else "Timer mati")
                        views.setTextViewText(scheduleStatusId(i), "Jadwal ${if (scheduleEnabled) "ON" else "OFF"} · ${formatMinute(onMinute)}–${formatMinute(offMinute)}")
                        bindAction(context, views, relayOnId(i), ACTION_RELAY, id, i, true)
                        bindAction(context, views, relayOffId(i), ACTION_RELAY, id, i, false)
                        bindAction(context, views, timerOnId(i), ACTION_TIMER_ON, id, i)
                        bindAction(context, views, timerOffId(i), ACTION_TIMER_OFF, id, i)
                        bindAction(context, views, timerCancelId(i), ACTION_TIMER_CANCEL, id, i)
                        bindAction(context, views, scheduleToggleId(i), ACTION_SCHEDULE_TOGGLE, id, i,
                            scheduleEnabled, onMinute, offMinute)
                    }
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private fun renderLoading(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.novia_widget)
            views.setTextViewText(R.id.widget_connection, "Memuat status perangkat…")
            manager.updateAppWidget(id, views)
        }

        private fun bindAction(context: Context, views: RemoteViews, viewId: Int, action: String,
                               widgetId: Int, channel: Int, state: Boolean = false,
                               onMinute: Int = 420, offMinute: Int = 1320) {
            val intent = Intent(context, NoviaWidgetProvider::class.java).apply {
                this.action = action
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(EXTRA_CHANNEL, channel)
                putExtra(EXTRA_STATE, state)
                putExtra(EXTRA_ON_MINUTE, onMinute)
                putExtra(EXTRA_OFF_MINUTE, offMinute)
                putExtra(EXTRA_AUTH, widgetSecret(context))
            }
            val requestCode = ((widgetId and 0x7fff) shl 16) or (viewId and 0xffff)
            val pi = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(viewId, pi)
        }

        private fun widgetSecret(context: Context): String {
            val prefs = context.getSharedPreferences("novia_widget", Context.MODE_PRIVATE)
            val existing = prefs.getString("widget_auth", null)
            if (!existing.isNullOrBlank()) return existing
            val created = UUID.randomUUID().toString()
            prefs.edit().putString("widget_auth", created).apply()
            return created
        }

        private fun channelNameId(i: Int) = intArrayOf(R.id.ch1_name, R.id.ch2_name, R.id.ch3_name, R.id.ch4_name)[i]
        private fun channelStateId(i: Int) = intArrayOf(R.id.ch1_state, R.id.ch2_state, R.id.ch3_state, R.id.ch4_state)[i]
        private fun timerStatusId(i: Int) = intArrayOf(R.id.ch1_timer_status, R.id.ch2_timer_status, R.id.ch3_timer_status, R.id.ch4_timer_status)[i]
        private fun scheduleStatusId(i: Int) = intArrayOf(R.id.ch1_schedule_status, R.id.ch2_schedule_status, R.id.ch3_schedule_status, R.id.ch4_schedule_status)[i]
        private fun relayOnId(i: Int) = intArrayOf(R.id.ch1_on, R.id.ch2_on, R.id.ch3_on, R.id.ch4_on)[i]
        private fun relayOffId(i: Int) = intArrayOf(R.id.ch1_off, R.id.ch2_off, R.id.ch3_off, R.id.ch4_off)[i]
        private fun timerOnId(i: Int) = intArrayOf(R.id.ch1_timer_on, R.id.ch2_timer_on, R.id.ch3_timer_on, R.id.ch4_timer_on)[i]
        private fun timerOffId(i: Int) = intArrayOf(R.id.ch1_timer_off, R.id.ch2_timer_off, R.id.ch3_timer_off, R.id.ch4_timer_off)[i]
        private fun timerCancelId(i: Int) = intArrayOf(R.id.ch1_timer_cancel, R.id.ch2_timer_cancel, R.id.ch3_timer_cancel, R.id.ch4_timer_cancel)[i]
        private fun scheduleToggleId(i: Int) = intArrayOf(R.id.ch1_schedule_toggle, R.id.ch2_schedule_toggle, R.id.ch3_schedule_toggle, R.id.ch4_schedule_toggle)[i]
        private fun formatMinute(value: Int): String = "%02d:%02d".format(value / 60, value % 60)
        private fun formatRemaining(seconds: Long): String = "%02d:%02d".format(seconds / 60, seconds % 60)
    }
}
