package com.noviahome.multiesp

import android.app.Application
import com.noviahome.multiesp.data.local.AppDatabase
import com.noviahome.multiesp.data.repository.AppRepository
import com.noviahome.multiesp.mqtt.MqttManager

/** Satu graph data per proses agar Activity recreation tidak membuat client MQTT ganda. */
class N2Application : Application() {
    val repository: AppRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val dao = AppDatabase.get(this).dao()
        AppRepository(dao, MqttManager(dao))
    }
}
