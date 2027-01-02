package com.noviahome.multiesp.data.repository

import com.noviahome.multiesp.data.local.*
import com.noviahome.multiesp.mqtt.MqttManager
import com.noviahome.multiesp.security.CredentialVault
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import org.json.JSONObject

private val Context.dashboardStateStore by preferencesDataStore(name = "n2_dashboard_state")

class AppRepository(private val dao: AppDao, val mqtt: MqttManager, private val vault: CredentialVault, private val context: Context) {
    val accounts = dao.accounts()
    val topics = dao.allTopics()
    val dashboard = dao.dashboard()
    val components = dao.allComponentsFlow()
    val logs = dao.logs()
    private val _values = MutableStateFlow<Map<String, String>>(emptyMap())
    val values = _values.asStateFlow()
    // Waktu pesan state MQTT terakhir per perangkat (accountId|baseTopic).
    // Ini dipakai sebagai heartbeat visual; cache nilai dashboard lama tidak dianggap online.
    private val _deviceLastSeen = MutableStateFlow<Map<String, Long>>(emptyMap())
    val deviceLastSeen = _deviceLastSeen.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val cachedValuesKey = stringPreferencesKey("latest_component_values_v1")

    init {
        scope.launch {
            // Restore the last known values immediately; MQTT retained/sync messages replace them as they arrive.
            runCatching {
                val cached = context.dashboardStateStore.data.first()[cachedValuesKey]
                if (!cached.isNullOrBlank()) {
                    val json = JSONObject(cached)
                    val restored = buildMap {
                        val keys = json.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            put(key, json.optString(key, ""))
                        }
                    }
                    _values.value = restored
                }
            }
            var incomingCount = 0
            mqtt.incoming.collect { message ->
                // Setiap laporan state dari firmware memperbarui heartbeat perangkat.
                // Firmware N2 menerbitkan state berkala; lebih dari 150 detik tanpa laporan dianggap offline.
                val stateMarker = "/state/"
                val stateIndex = message.topic.indexOf(stateMarker)
                if (stateIndex > 0 && !message.retained) {
                    // Pesan retained lama dari broker bukan bukti ESP masih aktif.
                    // Hanya paket state live / balasan sync yang memperbarui heartbeat.
                    val deviceBase = message.topic.substring(0, stateIndex)
                    _deviceLastSeen.update { it + ((message.accountId + "|" + deviceBase) to System.currentTimeMillis()) }
                }
                // Satu pesan rusak atau kegagalan SQLite tidak boleh mematikan collector
                // permanen; pesan berikutnya tetap harus dapat memperbarui dashboard.
                try {
                    val accountName = dao.account(message.accountId)?.name.orEmpty()
                    dao.addLog(MqttLogEntity(accountId = message.accountId, accountName = accountName,
                        topic = message.topic.take(512), payload = message.payload.take(4000), direction = "IN"))
                    incomingCount++
                    if (incomingCount % 50 == 0) dao.pruneLogs()
                    dao.componentsForAccount(message.accountId)
                        .filter { topicMatches(it.subscribeTopic, message.topic) }
                        .forEach { component ->
                            val value = extractValue(message.payload, component.jsonPath)
                            val updated = _values.updateAndGet { it + (component.id to value) }
                            // Keep the last known device snapshot across process death and app relaunch.
                            runCatching {
                                val snapshot = JSONObject()
                                updated.forEach { (id, cachedValue) -> snapshot.put(id, cachedValue) }
                                context.dashboardStateStore.edit { it[cachedValuesKey] = snapshot.toString() }
                            }
                            // ESP32 is the source of truth for SCHEDULE. Persist its reported
                            // channel settings locally so reopening the editor mirrors firmware.
                            if (component.type.equals("SCHEDULE", ignoreCase = true) && value.startsWith("{")) {
                                try {
                                    val status = JSONObject(value)
                                    val channel = status.optInt("channel", 0)
                                    val on = status.optInt("scheduleOn", -1)
                                    val off = status.optInt("scheduleOff", -1)
                                    if (channel in 1..4 && on in 0..1439 && off in 0..1439 && status.has("scheduleEnabled")) {
                                        val config = JSONObject().put("channel", channel)
                                            .put("enabled", status.optBoolean("scheduleEnabled"))
                                            .put("onMinute", on).put("offMinute", off).toString()
                                        dao.saveComponent(component.copy(payloadOn = config, payloadOff = config, payloadFormat = "JSON"))
                                    }
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    // Abaikan payload schedule tidak valid; collector tetap hidup.
                                }
                            }
                        }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Kegagalan satu pesan tidak boleh menghentikan penerimaan MQTT berikutnya.
                }
            }
        }
    }


    // MQTT topic filter matching (+ = one level, # = remaining levels).
    private fun topicMatches(filter: String, topic: String): Boolean {
        if (filter.isBlank()) return false
        val f = filter.split('/')
        val t = topic.split('/')
        var i = 0
        while (i < f.size) {
            if (f[i] == "#") return i == f.lastIndex
            if (i >= t.size || (f[i] != "+" && f[i] != t[i])) return false
            i++
        }
        return i == t.size
    }

    private fun extractValue(payload: String, path: String): String {
        if (path.isBlank()) return payload.trim()
        return runCatching {
            var node = JsonParser.parseString(payload)
            // Supports paths such as $.ch1, $.channels[0].timerActive and $.data.value.
            val tokens = Regex("([A-Za-z0-9_-]+)|\\[(\\d+)\\]")
                .findAll(path.removePrefix("$"))
                .map { it.groupValues[1].ifBlank { it.groupValues[2] } }
            for (token in tokens) {
                node = if (token.all(Char::isDigit)) node.asJsonArray.get(token.toInt())
                    else node.asJsonObject.get(token) ?: return ""
            }
            if (node.isJsonNull) "" else if (node.isJsonPrimitive) node.asString else node.toString()
        }.getOrDefault("") // Invalid JSON/path must not masquerade as a valid device state.
    }

    // Tidak membuat akun/perangkat contoh otomatis. Dashboard dimulai kosong dan
    // seluruh widget dibuat dari konfigurasi pengguna.
    suspend fun seedIfEmpty() = Unit

    suspend fun saveAccount(item: AccountEntity) = dao.saveAccount(item.copy(password = vault.encrypt(item.password)))
    suspend fun allAccounts(): List<AccountEntity> = dao.allAccounts().map { stored ->
        val clear = vault.decrypt(stored.password)
        if (clear.isNotEmpty() && !vault.isEncrypted(stored.password)) dao.saveAccount(stored.copy(password = vault.encrypt(clear)))
        stored.copy(password = clear)
    }
    suspend fun resetStaleConnectionStatuses() = dao.resetConnectionStatuses()
    suspend fun component(id: String) = dao.component(id)
    suspend fun accountIdForComponent(id: String): String? = dao.componentsForAllAccounts().firstOrNull { it.id == id }?.let { dao.accountIdForTopic(it.topicGroupId) }
    suspend fun saveComponent(item: ComponentEntity) = dao.saveComponent(item)
    suspend fun deleteComponent(item: ComponentEntity) = dao.deleteComponent(item)
    suspend fun saveTopic(item: TopicGroupEntity): TopicGroupEntity = withContext(Dispatchers.IO) {
        // Validate and persist in one explicit path. Return only after Room can read
        // the inserted row back; the UI must never treat a queued write as success.
        val name = item.name.trim()
        val base = item.baseTopic.trim().trim('/')
        require(item.id.isNotBlank()) { "ID Topic Group tidak valid. Tutup lalu buka kembali formulir." }
        require(dao.account(item.accountId) != null) { "Akun MQTT tidak ditemukan. Kembali ke halaman Akun lalu coba lagi." }
        require(name.isNotBlank()) { "Nama Topic Group wajib diisi." }
        require(base.isNotBlank()) { "Base topic wajib diisi." }
        require(name.length <= 60) { "Nama Topic Group maksimal 60 karakter." }
        require(base.length <= 200) { "Base topic maksimal 200 karakter." }
        require(!base.any { it.isWhitespace() }) { "Base topic tidak boleh mengandung spasi." }
        require(!base.contains('+') && !base.contains('#')) { "Base topic group tidak boleh memakai wildcard + atau #." }
        require(base.split('/').none { it.isBlank() }) { "Base topic memiliki segmen kosong. Periksa tanda /." }
        require(dao.topicById(item.id) == null) { "ID Topic Group sudah digunakan. Silakan buka formulir baru." }
        require(dao.topicNameExists(item.accountId, name, item.id) == 0) { "Nama Topic Group sudah digunakan pada akun ini." }
        val normalized = item.copy(name = name, baseTopic = base)
        try {
            dao.saveTopic(normalized)
        } catch (e: android.database.sqlite.SQLiteConstraintException) {
            throw IllegalStateException("Database menolak Topic Group. Periksa akun induk atau apakah group sudah pernah tersimpan.", e)
        }
        dao.topicById(item.id)
            ?: throw IllegalStateException("Penyimpanan belum terkonfirmasi oleh database. Coba lagi.")
    }
    suspend fun deleteTopic(item: TopicGroupEntity) {
        val used = dao.componentCountForTopic(item.id)
        require(used == 0) { "Topic Group masih digunakan oleh $used komponen. Pindahkan atau hapus komponennya terlebih dahulu." }
        dao.deleteTopic(item)
    }
    suspend fun resetDashboard() = dao.clearPanels()
    suspend fun resetLogs() = dao.clearLogs()
    suspend fun resetAllLocalData() {
        // Putuskan sesi sebelum menghapus akun agar callback broker lama tidak menulis log lagi.
        mqtt.disconnectAll()
        dao.clearPanels(); dao.clearComponents(); dao.clearTopics(); dao.clearAccounts(); dao.clearLogs()
        _values.value = emptyMap()
        context.dashboardStateStore.edit { it.remove(cachedValuesKey) }
    }
    suspend fun deletePanel(panelId: String) = dao.panelById(panelId)?.let { dao.deletePanel(it) }
    suspend fun clearLogs() = dao.clearLogs()
    suspend fun logOutbound(accountId: String, topic: String, payload: String) {
        val account = dao.account(accountId)
        dao.addLog(MqttLogEntity(accountId = accountId, accountName = account?.name.orEmpty(), topic = topic.take(512), payload = payload.take(4000), direction = "OUT"))
        dao.pruneLogs()
    }

    data class Backup(val version: Int = 1, val accounts: List<AccountEntity>, val topics: List<TopicGroupEntity>, val components: List<ComponentEntity>, val panels: List<PanelEntity>)
    private data class BackupImport(
        val version: Int? = null,
        val accounts: List<AccountEntity>? = null,
        val topics: List<TopicGroupEntity>? = null,
        val components: List<ComponentEntity>? = null,
        val panels: List<PanelEntity>? = null
    )
    suspend fun exportJson(): String = GsonBuilder().setPrettyPrinting().create().toJson(Backup(1, allAccounts(), dao.allTopicRows(), dao.componentsForAllAccounts(), dao.allPanels()))
    suspend fun importJson(json: String) = withContext(Dispatchers.IO) {
        require(json.length <= 5_000_000) { "File backup terlalu besar (maksimal 5 MB)." }
        val parsed = runCatching { Gson().fromJson(json, BackupImport::class.java) }
            .getOrElse { throw IllegalArgumentException("File backup tidak valid: ${it.message}") }
            ?: error("File backup tidak valid")
        require(parsed.version == 1) { "Versi backup tidak didukung" }
        val backupAccounts = parsed.accounts ?: error("Data akun pada backup tidak lengkap")
        val backupTopics = parsed.topics ?: error("Data topic group pada backup tidak lengkap")
        val backupComponents = parsed.components ?: error("Data komponen pada backup tidak lengkap")
        val backupPanels = parsed.panels ?: error("Data panel pada backup tidak lengkap")
        require(backupAccounts.size <= 100 && backupTopics.size <= 500 && backupComponents.size <= 2000 && backupPanels.size <= 2000) { "Jumlah data backup melewati batas keamanan." }
        require(backupAccounts.all { it.id.isNotBlank() && it.host.isNotBlank() && it.port in 1..65535 }) { "Data akun pada backup tidak valid." }
        require(backupTopics.all { it.id.isNotBlank() && it.name.isNotBlank() && it.baseTopic.isNotBlank() && backupAccounts.any { a -> a.id == it.accountId } }) { "Relasi atau data Topic Group pada backup tidak valid" }
        require(backupComponents.all { it.id.isNotBlank() && backupTopics.any { t -> t.id == it.topicGroupId } }) { "Relasi atau data komponen pada backup tidak valid" }
        require(backupPanels.all { it.id.isNotBlank() && backupComponents.any { c -> c.id == it.componentId } }) { "Relasi atau data panel pada backup tidak valid" }
        require(backupAccounts.map { it.id }.distinct().size == backupAccounts.size && backupTopics.map { it.id }.distinct().size == backupTopics.size && backupComponents.map { it.id }.distinct().size == backupComponents.size && backupPanels.map { it.id }.distinct().size == backupPanels.size) { "Backup memiliki ID duplikat." }
        // Semua struktur dan relasi divalidasi sebelum database lama disentuh.
        // Tutup sesi aktif agar tidak ada client lama yang tetap memakai kredensial sebelum restore.
        mqtt.disconnectAll()
        dao.replaceAllData(backupAccounts.map { it.copy(password = vault.encrypt(it.password)) }, backupTopics, backupComponents, backupPanels)
        dao.clearLogs()
    }

    suspend fun updatePanel(panelId: String, order: Int, size: String) = dao.updatePanelLayout(panelId, order, size)

    suspend fun addPanel(componentId: String, size: String = "1x1") {
        val current = dao.panelForComponent(componentId)
        if (current == null) {
            val nextOrder = (dao.allPanels().maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.savePanel(PanelEntity(UUID.randomUUID().toString(), componentId, size = size, sortOrder = nextOrder))
        } else dao.updatePanelLayout(current.id, current.sortOrder, size)
    }

    suspend fun movePanel(panelId: String, delta: Int) {
        if (delta == 0) return
        val ordered = dao.allPanels().sortedBy { it.sortOrder }.toMutableList()
        val from = ordered.indexOfFirst { it.id == panelId }
        val to = (from + delta.coerceIn(-1, 1)).coerceIn(0, ordered.lastIndex)
        if (from < 0 || from == to) return
        val moving = ordered.removeAt(from)
        ordered.add(to, moving)
        dao.updatePanelOrders(ordered.mapIndexed { index, panel -> panel.copy(sortOrder = index) })
    }
}
