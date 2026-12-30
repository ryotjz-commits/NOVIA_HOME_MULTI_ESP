package com.noviahome.multiesp.data.repository

import com.noviahome.multiesp.data.local.*
import com.noviahome.multiesp.mqtt.MqttManager
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID
import com.google.gson.Gson
import com.google.gson.GsonBuilder

class AppRepository(private val dao: AppDao, val mqtt: MqttManager) {
    val accounts = dao.accounts()
    val topics = dao.allTopics()
    val dashboard = dao.dashboard()
    val logs = dao.logs()
    private val _values = MutableStateFlow<Map<String, String>>(emptyMap())
    val values = _values.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            mqtt.incoming.collect { message ->
                dao.addLog(MqttLogEntity(accountId = message.accountId, accountName = dao.account(message.accountId)?.name.orEmpty(), topic = message.topic, payload = message.payload, direction = "IN"))
                dao.componentsForAccount(message.accountId).filter { it.subscribeTopic == message.topic }.forEach { component ->
                    val value = extractValue(message.payload, component.jsonPath)
                    _values.update { it + (component.id to value) }
                }
            }
        }
    }

    private fun extractValue(payload: String, path: String): String {
        if (path.isBlank()) return payload.trim()
        return runCatching {
            var node = JsonParser.parseString(payload)
            path.removePrefix("$").split('.').filter { it.isNotBlank() }.forEach { key -> node = node.asJsonObject.get(key) ?: return "" }
            if (node.isJsonPrimitive) node.asString else node.toString()
        }.getOrDefault(payload.trim()) // Payload invalid tidak boleh membuat aplikasi crash.
    }

    suspend fun seedIfEmpty() {
        if (dao.accounts().first().isNotEmpty()) return
        val accountId = UUID.randomUUID().toString()
        val topicId = UUID.randomUUID().toString()
        dao.saveAccount(AccountEntity(accountId, "Contoh EMQX", "broker.hivemq.com", 1883, clientId = "n2-${UUID.randomUUID()}"))
        dao.saveTopic(TopicGroupEntity(topicId, accountId, "Relay ESP1", "novia/esp1"))
        (1..4).forEach { ch ->
            val componentId = UUID.randomUUID().toString()
            dao.saveComponent(ComponentEntity(componentId, topicId, "Lampu $ch", publishTopic = "novia/esp1/cmd/relay", subscribeTopic = "novia/esp1/state/relay", payloadOn = "{\"ch$ch\":1}", payloadOff = "{\"ch$ch\":0}", payloadFormat = "JSON", jsonPath = "$.ch$ch", valueOn = "1", valueOff = "0"))
            dao.savePanel(PanelEntity(UUID.randomUUID().toString(), componentId, sortOrder = ch - 1))
        }
    }

    suspend fun saveAccount(item: AccountEntity) = dao.saveAccount(item)
    suspend fun component(id: String) = dao.component(id)
    suspend fun accountIdForComponent(id: String): String? = dao.componentsForAllAccounts().firstOrNull { it.id == id }?.let { dao.accountIdForTopic(it.topicGroupId) }
    suspend fun saveComponent(item: ComponentEntity) = dao.saveComponent(item)
    suspend fun clearLogs() = dao.clearLogs()

    data class Backup(val version: Int = 1, val accounts: List<AccountEntity>, val topics: List<TopicGroupEntity>, val components: List<ComponentEntity>, val panels: List<PanelEntity>)
    private data class BackupImport(
        val version: Int? = null,
        val accounts: List<AccountEntity>? = null,
        val topics: List<TopicGroupEntity>? = null,
        val components: List<ComponentEntity>? = null,
        val panels: List<PanelEntity>? = null
    )
    suspend fun exportJson(): String = GsonBuilder().setPrettyPrinting().create().toJson(Backup(1, dao.allAccounts(), dao.allTopicRows(), dao.componentsForAllAccounts(), dao.allPanels()))
    suspend fun importJson(json: String) = withContext(Dispatchers.IO) {
        val parsed = runCatching { Gson().fromJson(json, BackupImport::class.java) }
            .getOrElse { throw IllegalArgumentException("File backup tidak valid: ${it.message}") }
            ?: error("File backup tidak valid")
        require(parsed.version == 1) { "Versi backup tidak didukung" }
        val backupAccounts = parsed.accounts ?: error("Data akun pada backup tidak lengkap")
        val backupTopics = parsed.topics ?: error("Data topic group pada backup tidak lengkap")
        val backupComponents = parsed.components ?: error("Data komponen pada backup tidak lengkap")
        val backupPanels = parsed.panels ?: error("Data panel pada backup tidak lengkap")
        require(backupTopics.all { t -> backupAccounts.any { it.id == t.accountId } }) { "Relasi akun pada backup tidak valid" }
        require(backupComponents.all { c -> backupTopics.any { it.id == c.topicGroupId } }) { "Relasi topic pada backup tidak valid" }
        require(backupPanels.all { p -> backupComponents.any { it.id == p.componentId } }) { "Relasi panel pada backup tidak valid" }
        // Semua struktur dan relasi divalidasi sebelum database lama disentuh.
        dao.clearPanels(); dao.clearComponents(); dao.clearTopics(); dao.clearAccounts(); dao.clearLogs()
        backupAccounts.forEach { dao.saveAccount(it.copy(status = "DISCONNECTED")) }
        dao.saveTopics(backupTopics); dao.saveComponents(backupComponents); dao.savePanels(backupPanels)
    }

    suspend fun updatePanel(panelId: String, order: Int, size: String) = dao.updatePanelLayout(panelId, order, size)

    suspend fun addPanel(componentId: String, size: String = "1x1") {
        val current = dao.panelForComponent(componentId)
        if (current == null) dao.savePanel(PanelEntity(UUID.randomUUID().toString(), componentId, size = size, sortOrder = System.currentTimeMillis().toInt()))
        else dao.updatePanelLayout(current.id, current.sortOrder, size)
    }
}
