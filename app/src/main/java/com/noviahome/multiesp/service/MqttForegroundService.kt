package com.noviahome.multiesp.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.noviahome.multiesp.MainActivity
import com.noviahome.multiesp.N2Application
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Owns connection restoration while Android keeps this foreground service alive. */
class MqttForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var restoreJob: kotlinx.coroutines.Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Memulihkan koneksi perangkat…"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (restoreJob?.isActive != true) {
            restoreJob = serviceScope.launch {
                val repository = (application as N2Application).repository
                val savedAccounts = runCatching { repository.allAccounts() }.getOrDefault(emptyList())
                savedAccounts.forEach { account ->
                    if (!isActive) return@launch
                    try {
                        repository.mqtt.connect(account)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // MqttManager keeps a bounded exponential reconnect loop for this account.
                    }
                }
                val connected = repository.mqtt.connectedCount()
                updateNotification(if (connected > 0) "$connected broker terhubung · pemulihan otomatis aktif" else "Menunggu koneksi broker · mencoba kembali otomatis")
            }
        }
        // Android may recreate this service after process pressure. Re-read saved brokers on restart.
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Koneksi MQTT", NotificationManager.IMPORTANCE_LOW))
        }
    }

    private fun buildNotification(message: String): Notification {
        val pending = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("NOVIA HOME · Koneksi MQTT")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(pending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(message: String) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(message))
    }

    override fun onDestroy() {
        // Do not disconnect MQTT here: the process-scoped manager may still be in use by the UI.
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL = "mqtt_connection"
        private const val NOTIFICATION_ID = 42
    }
}
