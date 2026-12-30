package com.noviahome.multiesp.service

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.noviahome.multiesp.MainActivity

class MqttForegroundService : Service() {
    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(CHANNEL, "Koneksi MQTT", NotificationManager.IMPORTANCE_LOW))
        val pending = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("N2 IOT MQTT").setContentText("Layanan koneksi MQTT aktif").setContentIntent(pending).setOngoing(true).build()
        startForeground(42, notification)
    }
    // Service ini menjaga proses tetap menjadi foreground selama koneksi dikelola aplikasi.
    // Setelah proses aplikasi dihentikan sistem, pengguna perlu membuka aplikasi dan menyambung ulang.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_NOT_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    companion object { const val CHANNEL = "mqtt_connection" }
}
