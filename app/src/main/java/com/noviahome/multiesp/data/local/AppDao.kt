package com.noviahome.multiesp.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM accounts ORDER BY name") fun accounts(): Flow<List<AccountEntity>>
    @Query("SELECT * FROM accounts WHERE id=:id") suspend fun account(id: String): AccountEntity?
    @Query("SELECT COUNT(*) FROM accounts WHERE id=:id") suspend fun accountExists(id: String): Int
    @Query("SELECT COUNT(*) FROM topic_groups WHERE accountId=:accountId AND LOWER(name)=LOWER(:name) AND id != :excludeId") suspend fun topicNameExists(accountId: String, name: String, excludeId: String): Int
    @Query("SELECT * FROM topic_groups WHERE id=:id LIMIT 1") suspend fun topicById(id: String): TopicGroupEntity?
    @Query("SELECT COUNT(*) FROM components WHERE topicGroupId=:topicId") suspend fun componentCountForTopic(topicId: String): Int
    @Query("UPDATE accounts SET status = 'DISCONNECTED'") suspend fun resetConnectionStatuses()
    // Update only the status column. Never REPLACE an account row during MQTT lifecycle changes:
    // SQLite REPLACE performs DELETE+INSERT and ON DELETE CASCADE would erase topic groups/components/panels.
    @Query("UPDATE accounts SET status = :status WHERE id = :accountId") suspend fun updateAccountStatus(accountId: String, status: String): Int
    @Query("DELETE FROM panels") suspend fun clearPanels()
    @Query("DELETE FROM components") suspend fun clearComponents()
    @Query("DELETE FROM topic_groups") suspend fun clearTopics()
    @Query("DELETE FROM accounts") suspend fun clearAccounts()
    @Query("SELECT * FROM accounts") suspend fun allAccounts(): List<AccountEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveAccounts(items: List<AccountEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveTopics(items: List<TopicGroupEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveComponents(items: List<ComponentEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun savePanels(items: List<PanelEntity>)
    @Query("SELECT * FROM topic_groups") suspend fun allTopicRows(): List<TopicGroupEntity>
    @Query("SELECT * FROM panels ORDER BY sortOrder ASC") suspend fun allPanels(): List<PanelEntity>
    @Upsert suspend fun saveAccount(item: AccountEntity)
    @Delete suspend fun deleteAccount(item: AccountEntity)
    @Query("SELECT * FROM topic_groups WHERE accountId=:accountId ORDER BY name") fun topics(accountId: String): Flow<List<TopicGroupEntity>>
    @Query("SELECT * FROM topic_groups ORDER BY name") fun allTopics(): Flow<List<TopicGroupEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun saveTopic(item: TopicGroupEntity): Long
    @Delete suspend fun deleteTopic(item: TopicGroupEntity)
    @Query("SELECT * FROM components WHERE topicGroupId=:topicId ORDER BY name") fun components(topicId: String): Flow<List<ComponentEntity>>
    @Query("SELECT c.* FROM components c JOIN topic_groups t ON c.topicGroupId=t.id WHERE t.accountId=:accountId") suspend fun componentsForAccount(accountId: String): List<ComponentEntity>
    @Query("SELECT * FROM components WHERE id=:id") suspend fun component(id: String): ComponentEntity?
    @Query("SELECT * FROM components") suspend fun componentsForAllAccounts(): List<ComponentEntity>
    @Query("SELECT * FROM components ORDER BY name") fun allComponentsFlow(): Flow<List<ComponentEntity>>
    @Query("SELECT accountId FROM topic_groups WHERE id=:topicId") suspend fun accountIdForTopic(topicId: String): String?
    // Component is a parent row for panels. REPLACE performs DELETE+INSERT in SQLite;
    // with ON DELETE CASCADE that silently deletes its dashboard panel on every edit.
    // UPSERT updates the existing row in place and preserves the panel relationship.
    @Upsert suspend fun saveComponent(item: ComponentEntity)
    @Delete suspend fun deleteComponent(item: ComponentEntity)
    @Query("SELECT p.*, c.name AS componentName, c.type AS componentType, c.icon AS componentIcon, c.colorActive AS activeColor, c.valueOn AS valueOn, a.name AS accountName, c.icon AS icon, c.colorInactive AS colorInactive, c.minValue AS minValue, c.maxValue AS maxValue, c.unit AS unit, c.publishTopic AS publishTopic, c.subscribeTopic AS subscribeTopic, c.payloadOn AS payloadOn, c.payloadOff AS payloadOff, c.valueOff AS valueOff, c.qos AS qos, c.retained AS retained FROM panels p JOIN components c ON p.componentId=c.id JOIN topic_groups t ON c.topicGroupId=t.id JOIN accounts a ON t.accountId=a.id ORDER BY p.sortOrder") fun dashboard(): Flow<List<PanelWithComponent>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun savePanel(item: PanelEntity)
    @Delete suspend fun deletePanel(item: PanelEntity)
    @Query("UPDATE panels SET sortOrder=:order, size=:size WHERE id=:id") suspend fun updatePanelLayout(id: String, order: Int, size: String)
    @Query("SELECT * FROM panels WHERE componentId=:componentId LIMIT 1") suspend fun panelForComponent(componentId: String): PanelEntity?
    @Query("SELECT * FROM panels WHERE id=:id LIMIT 1") suspend fun panelById(id: String): PanelEntity?
    @Insert suspend fun addLog(item: MqttLogEntity)
    @Query("SELECT * FROM mqtt_logs ORDER BY timestamp DESC LIMIT 500") fun logs(): Flow<List<MqttLogEntity>>
    @Query("DELETE FROM mqtt_logs") suspend fun clearLogs()
    @Query("DELETE FROM mqtt_logs WHERE id NOT IN (SELECT id FROM mqtt_logs ORDER BY timestamp DESC, id DESC LIMIT 2000)") suspend fun pruneLogs()

    /** Replace imported data atomically so a failed restore never leaves a half-empty database. */
    @Transaction
    suspend fun replaceAllData(
        accounts: List<AccountEntity>,
        topics: List<TopicGroupEntity>,
        components: List<ComponentEntity>,
        panels: List<PanelEntity>
    ) {
        clearPanels()
        clearComponents()
        clearTopics()
        clearAccounts()
        saveAccounts(accounts.map { it.copy(status = "DISCONNECTED") })
        saveTopics(topics)
        saveComponents(components)
        savePanels(panels)
    }

    @Transaction
    suspend fun updatePanelOrders(items: List<PanelEntity>) {
        items.forEach { updatePanelLayout(it.id, it.sortOrder, it.size) }
    }
}

data class PanelWithComponent(
    val id: String, val componentId: String, val size: String, val sortOrder: Int,
    val showLabel: Boolean, val showValue: Boolean, val customLabel: String,
    val componentName: String, val componentType: String, val componentIcon: String, val activeColor: String,
    val valueOn: String, val accountName: String, val icon: String, val colorInactive: String, val minValue: Float, val maxValue: Float, val unit: String, val publishTopic: String, val subscribeTopic: String, val payloadOn: String, val payloadOff: String, val valueOff: String, val qos: Int, val retained: Boolean
)
