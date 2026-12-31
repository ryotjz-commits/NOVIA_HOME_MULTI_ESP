package com.noviahome.multiesp

import android.app.Application
import com.noviahome.multiesp.data.local.AppDatabase
import com.noviahome.multiesp.data.repository.AppRepository
import com.noviahome.multiesp.mqtt.MqttManager
import com.noviahome.multiesp.security.CredentialVault

/** Satu graph data per proses agar Activity recreation tidak membuat client MQTT ganda. */
class N2Application : Application() {
    val credentialVault: CredentialVault by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { CredentialVault() }
    val repository: AppRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val dao = AppDatabase.get(this).dao()
        AppRepository(dao, MqttManager(dao, credentialVault), credentialVault, this)
    }
}
