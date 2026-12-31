package com.noviahome.multiesp.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.noviahome.multiesp.data.local.*
import com.noviahome.multiesp.data.repository.AppRepository
import com.noviahome.multiesp.service.MqttForegroundService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import org.json.JSONObject

private fun mqttValueMatches(actual: String, expected: String, fallbackOn: Set<String>): Boolean {
    val a = actual.trim().trim('"').lowercase()
    val e = expected.trim().trim('"').lowercase()
    if (a.isBlank()) return false
    if (a == e) return true
    val an = a.toDoubleOrNull()
    val en = e.toDoubleOrNull()
    if (an != null && en != null) return an == en
    return a in fallbackOn && (e in fallbackOn || e.isBlank())
}

class AppViewModel(
    private val repo: AppRepository,
    private val appContext: Context,
    initialThemeMode: String = "System",
    initialDarkMode: Boolean = false,
    initialAccent: String = "Cyan",
    initialTextScale: Float = 1f,
    initialCardTextScale: Float = 1f
) : ViewModel() {
    val topics = repo.topics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val accounts = repo.accounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val dashboard = repo.dashboard.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val components = repo.components.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val logs = repo.logs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val values = repo.values
    val darkMode = MutableStateFlow(initialDarkMode)
    val themeMode = MutableStateFlow(initialThemeMode)
    val accent = MutableStateFlow(initialAccent)
    val textScale = MutableStateFlow(initialTextScale.coerceIn(0.85f, 1.30f))
    // Skala tipografi khusus isi kartu dashboard, terpisah dari teks seluruh aplikasi.
    val cardTextScale = MutableStateFlow(initialCardTextScale.coerceIn(0.80f, 1.30f))
    init {
        viewModelScope.launch {
            // Status koneksi selalu diperbarui oleh connect(); jangan reset status
            // database saat Activity dibuat ulang karena MQTT manager hidup di Application.
            repo.seedIfEmpty()
            // Reconnect every saved broker whenever the user opens/restarts the app.
            // Starting from an Activity is allowed by Android foreground-service rules.
            val savedAccounts = runCatching { repo.allAccounts() }.getOrDefault(emptyList())
            val accountsNeedingConnection = savedAccounts.filterNot { repo.mqtt.isConnected(it.id) }
            if (accountsNeedingConnection.isNotEmpty()) {
                runCatching {
                    val intent = Intent(appContext, MqttForegroundService::class.java)
                    ContextCompat.startForegroundService(appContext, intent)
                }
                accountsNeedingConnection.forEach { account ->
                    runCatching { repo.mqtt.connect(account) }
                }
            }
        }
    }
    fun saveAccount(name: String, host: String, port: Int, username: String, password: String, useWebSocket: Boolean = false, useSSL: Boolean = true) = viewModelScope.launch {
        val item = AccountEntity(UUID.randomUUID().toString(), name, host, port, username, password, "n2-${UUID.randomUUID()}", useSSL = useSSL, useWebSocket = useWebSocket)
        repo.mqtt.let { /* koneksi dikelola setelah akun tersimpan */ }
        // Simpan lewat DAO melalui repository helper.
        repo.saveAccount(item)
    }
    fun connect(account: AccountEntity) = viewModelScope.launch {
        runCatching {
            val intent = Intent(appContext, MqttForegroundService::class.java)
            ContextCompat.startForegroundService(appContext, intent)
            repo.mqtt.connect(account)
        }.onFailure {
            // Jangan hentikan foreground service saat percobaan pertama gagal.
            // MqttManager masih menjalankan retry otomatis di background.
        }
    }
    fun disconnect(account: AccountEntity) = viewModelScope.launch {
        repo.mqtt.disconnect(account.id)
        if (repo.mqtt.connectedCount() == 0) appContext.stopService(Intent(appContext, MqttForegroundService::class.java))
    }
    fun toggle(componentId: String) = viewModelScope.launch {
        val component = repo.component(componentId) ?: return@launch
        val current = values.value[componentId].orEmpty()
        // Status MQTT sering datang sebagai 1/0, true/false, ON/OFF atau JSON scalar.
        // Gunakan satu normalisasi agar tombol tidak mengirim ON berulang ketika sudah aktif.
        val isOn = mqttValueMatches(current, component.valueOn, fallbackOn = setOf("1", "true", "on", "yes", "aktif"))
        val accountId = repo.accountIdForComponent(componentId) ?: return@launch
        val payload = if (isOn) component.payloadOff else component.payloadOn
        runCatching {
            repo.mqtt.publish(accountId, component, payload)
            repo.logOutbound(accountId, component.publishTopic, payload)
        }
    }
    fun addPanel(componentId: String) = viewModelScope.launch { repo.addPanel(componentId) }
    fun loadComponent(id: String, onLoaded: (ComponentEntity?) -> Unit) = viewModelScope.launch { onLoaded(repo.component(id)) }
    fun deletePanel(panelId: String) = viewModelScope.launch { repo.deletePanel(panelId) }
    fun deleteComponent(component: ComponentEntity) = viewModelScope.launch {
        val oldAccountId = repo.accountIdForComponent(component.id)
        repo.deleteComponent(component)
        oldAccountId?.let { repo.mqtt.refreshSubscriptions(it) }
    }
    fun saveTopic(topic: TopicGroupEntity, onResult: (Result<TopicGroupEntity>) -> Unit) = viewModelScope.launch {
        try {
            onResult(Result.success(repo.saveTopic(topic)))
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            onResult(Result.failure(error))
        }
    }
    fun deleteTopic(topic: TopicGroupEntity, onResult: (Result<Unit>) -> Unit = {}) = viewModelScope.launch { onResult(runCatching { repo.deleteTopic(topic) }) }
    fun resetDashboard() = viewModelScope.launch { repo.resetDashboard() }
    fun resetLogs() = viewModelScope.launch { repo.resetLogs() }
    fun resetAllLocalData() = viewModelScope.launch {
        repo.resetAllLocalData()
        appContext.stopService(Intent(appContext, MqttForegroundService::class.java))
    }
    fun publishValue(componentId: String, payload: String) = viewModelScope.launch {
        val component = repo.component(componentId) ?: return@launch
        val accountId = repo.accountIdForComponent(componentId) ?: return@launch
        runCatching { repo.mqtt.publish(accountId, component, payload); repo.logOutbound(accountId, component.publishTopic, payload) }
    }
    /** Sends the firmware timer command while preserving the channel and duration configured in payloadOn. */
    fun publishTimerStart(componentId: String, durationMs: Long, targetOn: Boolean) = viewModelScope.launch {
        val component = repo.component(componentId) ?: return@launch
        val accountId = repo.accountIdForComponent(componentId) ?: return@launch
        runCatching {
            require(durationMs in 1L..604800000L)
            val channel = JSONObject(component.payloadOn).optInt("channel", 0)
            require(channel in 1..4)
            val payload = JSONObject().put("action", "start").put("channel", channel).put("durationMs", durationMs).put("target", targetOn).put("requestId", "app-${UUID.randomUUID()}").toString()
            repo.mqtt.publish(accountId, component, payload)
            repo.logOutbound(accountId, component.publishTopic, payload)
        }
    }
    fun cloneComponent(componentId: String) = viewModelScope.launch {
        val source = repo.component(componentId) ?: return@launch
        val clone = source.copy(id = UUID.randomUUID().toString(), name = "${source.name} (salinan)")
        repo.saveComponent(clone)
        repo.addPanel(clone.id)
        repo.accountIdForComponent(clone.id)?.let { repo.mqtt.refreshSubscriptions(it) }
    }

    fun publishTimerAction(componentId: String, action: String) = viewModelScope.launch {
        val component = repo.component(componentId) ?: return@launch
        val accountId = repo.accountIdForComponent(componentId) ?: return@launch
        runCatching {
            require(action in setOf("start", "pause", "resume", "cancel")) { "Aksi timer tidak dikenal" }
            val source = if (action == "cancel" && component.payloadOff.isNotBlank()) component.payloadOff else component.payloadOn
            val command = JSONObject(source)
            require(command.optInt("channel", 0) in 1..4) { "Payload timer harus memiliki channel 1–4" }
            if (action == "start") {
                require(command.optLong("durationMs", 0L) in 1L..604800000L) { "durationMs harus 1 sampai 604800000" }
                require(command.has("target")) { "Payload start harus memiliki target 0 atau 1" }
                val target = command.optInt("target", -1)
                require(target == 0 || target == 1 || command.opt("target") is Boolean) { "target harus 0/1 atau boolean" }
            }
            command.put("action", action)
            command.put("requestId", "app-${UUID.randomUUID()}")
            val payload = command.toString()
            repo.mqtt.publish(accountId, component, payload)
            repo.logOutbound(accountId, component.publishTopic, payload)
        }.onFailure { /* MQTT error is reflected by connection/log state; do not crash UI. */ }
    }
    fun clearLogs() = viewModelScope.launch { repo.clearLogs() }
    fun exportJson(onReady: (String) -> Unit) = viewModelScope.launch { runCatching { repo.exportJson() }.onSuccess(onReady) }
    fun importJson(json: String, onResult: (Result<Unit>) -> Unit) = viewModelScope.launch {
        val result = runCatching { repo.importJson(json) }
        if (result.isSuccess) appContext.stopService(Intent(appContext, MqttForegroundService::class.java))
        onResult(result)
    }
    fun resizePanel(panel: PanelWithComponent, size: String) = viewModelScope.launch { repo.updatePanel(panel.id, panel.sortOrder, size) }
    fun movePanel(panel: PanelWithComponent, delta: Int) = viewModelScope.launch { repo.movePanel(panel.id, delta) }
    fun saveComponent(component: ComponentEntity, addToDashboard: Boolean, tileSize: String = "1x1") = viewModelScope.launch {
        val previousAccountId = repo.accountIdForComponent(component.id)
        repo.saveComponent(component)
        if (addToDashboard) repo.addPanel(component.id, tileSize)
        previousAccountId?.let { repo.mqtt.refreshSubscriptions(it) }
        val accountId = repo.accountIdForComponent(component.id)
        accountId?.let { repo.mqtt.refreshSubscriptions(it) }
        // Schedule is applied to the ESP immediately after saving its component configuration.
        if (component.type.equals("SCHEDULE", ignoreCase = true) && accountId != null) {
            runCatching {
                val command = JSONObject(component.payloadOn)
                command.put("requestId", "schedule-${UUID.randomUUID()}")
                val payload = command.toString()
                repo.mqtt.publish(accountId, component, payload)
                repo.logOutbound(accountId, component.publishTopic, payload)
            }
        }
    }
    companion object {
        fun factory(
            repo: AppRepository,
            context: Context,
            themeMode: String = "System",
            darkMode: Boolean = false,
            accent: String = "Cyan",
            textScale: Float = 1f,
            cardTextScale: Float = 1f
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AppViewModel(repo, context.applicationContext, themeMode, darkMode, accent, textScale, cardTextScale) as T
        }
    }
}
