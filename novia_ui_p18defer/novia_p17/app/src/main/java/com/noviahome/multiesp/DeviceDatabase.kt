
package com.noviahome.multiesp

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "esp_devices", indices = [Index("brokerAccountId")])
data class EspDeviceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val deviceId: String,
    /** Owning Universal MQTT account; null keeps legacy/local devices unassigned. */
    val brokerAccountId: Long? = null,
    val name: String,
    val location: String,

    val relayCount: Int,
    val relayNames: String = "",

    // MQTT broker configuration; credentials remain encrypted at rest.
    val mqttHost: String = "",
    val mqttPort: Int = 1883,
    val mqttUsername: String = "",
    val mqttPasswordEncrypted: String = "",
    val mqttClientId: String = "",
    val mqttTls: Boolean = false,
    val mqttTopics: String = "",
    val monitoringIntervalSec: Int = 5,

    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "relay_events", indices = [Index("deviceId"), Index("timestamp")])
data class RelayEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: Long,
    val deviceName: String,
    val relayIndex: Int,
    val relayName: String,
    val eventType: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)



@Entity(tableName = "device_components", indices = [Index("deviceDbId"), Index(value = ["deviceDbId", "componentKey"], unique = true), Index("componentType")])
data class DeviceComponentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceDbId: Long,
    val componentKey: String,
    val componentType: String,
    val name: String,
    val unit: String = "",
    val writable: Boolean = false,
    val enabled: Boolean = true,
    val minValue: Double? = null,
    val maxValue: Double? = null,
    val channelIndex: Int? = null,
    val registrationSource: String = "MANUAL",
    val configJson: String = "{}",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "component_telemetry", indices = [Index(value = ["deviceDbId", "componentKey", "timestamp"]), Index("timestamp")])
data class ComponentTelemetryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceDbId: Long,
    val componentKey: String,
    val valueNumber: Double? = null,
    val valueText: String = "",
    val unit: String = "",
    val quality: String = "GOOD",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "component_events", indices = [Index(value = ["deviceDbId", "componentKey"]), Index("timestamp")])
data class ComponentEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceDbId: Long,
    val componentKey: String,
    val eventType: String,
    val detail: String = "",
    val source: String = "APP",
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface DeviceComponentDao {
    /** Global component stream used by the MQTT lifecycle coordinator. */
    @Query("SELECT * FROM device_components ORDER BY deviceDbId, sortOrder, id")
    fun observeAll(): Flow<List<DeviceComponentEntity>>

    @Query("SELECT * FROM device_components WHERE deviceDbId = :deviceDbId ORDER BY sortOrder, id")
    fun observeForDevice(deviceDbId: Long): Flow<List<DeviceComponentEntity>>
    /** Components across devices owned by one broker; used by broker-scoped workspace views. */
    @Query("SELECT c.* FROM device_components c INNER JOIN esp_devices d ON d.id = c.deviceDbId WHERE d.brokerAccountId = :accountId ORDER BY d.name, c.sortOrder, c.id")
    fun observeForBroker(accountId: Long): Flow<List<DeviceComponentEntity>>

    @Query("SELECT COUNT(*) FROM device_components c INNER JOIN esp_devices d ON d.id = c.deviceDbId WHERE d.brokerAccountId = :accountId AND c.enabled = 1")
    suspend fun countEnabledForBroker(accountId: Long): Int
    @Query("SELECT * FROM device_components WHERE deviceDbId = :deviceDbId ORDER BY sortOrder, id")
    suspend fun getForDevice(deviceDbId: Long): List<DeviceComponentEntity>
    @Query("SELECT * FROM device_components WHERE deviceDbId = :deviceDbId AND componentKey = :componentKey LIMIT 1")
    suspend fun get(deviceDbId: Long, componentKey: String): DeviceComponentEntity?
    @Query("SELECT * FROM device_components WHERE deviceDbId = :deviceDbId AND enabled = 1 ORDER BY sortOrder, id")
    fun observeEnabledForDevice(deviceDbId: Long): Flow<List<DeviceComponentEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(item: DeviceComponentEntity): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(items: List<DeviceComponentEntity>): List<Long>
    @Update suspend fun update(item: DeviceComponentEntity)
    @Query("DELETE FROM device_components WHERE deviceDbId = :deviceDbId AND componentKey = :componentKey") suspend fun delete(deviceDbId: Long, componentKey: String)
}

@Dao
interface ComponentTelemetryDao {
    @Insert suspend fun insert(item: ComponentTelemetryEntity): Long
    @Query("SELECT * FROM component_telemetry WHERE deviceDbId = :deviceDbId AND componentKey = :componentKey ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(deviceDbId: Long, componentKey: String, limit: Int = 100): Flow<List<ComponentTelemetryEntity>>
    @Query("SELECT t.* FROM component_telemetry t INNER JOIN (SELECT componentKey, MAX(timestamp) AS latest FROM component_telemetry WHERE deviceDbId = :deviceDbId GROUP BY componentKey) x ON t.componentKey = x.componentKey AND t.timestamp = x.latest WHERE t.deviceDbId = :deviceDbId")
    fun observeLatestForDevice(deviceDbId: Long): Flow<List<ComponentTelemetryEntity>>
    @Query("DELETE FROM component_telemetry WHERE timestamp < :before") suspend fun deleteBefore(before: Long)
}

@Dao
interface ComponentEventDao {
    @Insert suspend fun insert(item: ComponentEventEntity): Long
    @Query("SELECT * FROM component_events WHERE deviceDbId = :deviceDbId ORDER BY timestamp DESC LIMIT :limit")
    fun observeForDevice(deviceDbId: Long, limit: Int = 300): Flow<List<ComponentEventEntity>>
    @Query("DELETE FROM component_events WHERE timestamp < :before") suspend fun deleteBefore(before: Long)
}

@Dao
interface RelayEventDao {
    @Insert suspend fun insert(event: RelayEventEntity)
    @Query("SELECT * FROM relay_events ORDER BY timestamp DESC LIMIT 300")
    fun observeRecent(): Flow<List<RelayEventEntity>>
    @Query("DELETE FROM relay_events WHERE deviceId = :deviceId")
    suspend fun deleteForDevice(deviceId: Long)
    @Query("DELETE FROM relay_events WHERE timestamp < :before")
    suspend fun deleteBefore(before: Long)
}

@Dao
interface DeviceDao {

    @Query("SELECT * FROM esp_devices ORDER BY id ASC")
    fun observeAll(): Flow<List<EspDeviceEntity>>

    @Query("SELECT COUNT(*) FROM esp_devices")
    suspend fun count(): Int

    @Query("SELECT * FROM esp_devices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EspDeviceEntity?
    @Query("SELECT * FROM esp_devices WHERE brokerAccountId = :accountId AND deviceId = :deviceId LIMIT 1")
    suspend fun findForBrokerByDeviceId(accountId: Long, deviceId: String): EspDeviceEntity?

    @Query("SELECT * FROM esp_devices WHERE brokerAccountId = :accountId ORDER BY name, id")
    fun observeForBroker(accountId: Long): Flow<List<EspDeviceEntity>>

    @Query("SELECT * FROM esp_devices WHERE brokerAccountId = :accountId ORDER BY name, id")
    suspend fun getForBroker(accountId: Long): List<EspDeviceEntity>

    @Query("SELECT * FROM esp_devices WHERE brokerAccountId IS NULL ORDER BY name, id")
    fun observeUnassigned(): Flow<List<EspDeviceEntity>>

    @Query("UPDATE esp_devices SET brokerAccountId = :accountId WHERE id = :deviceId")
    suspend fun assignToBroker(deviceId: Long, accountId: Long)

    @Query("UPDATE esp_devices SET brokerAccountId = NULL WHERE brokerAccountId = :accountId")
    suspend fun unassignFromBroker(accountId: Long)

    @Query("SELECT * FROM esp_devices ORDER BY id ASC LIMIT 1")
    suspend fun getFirst(): EspDeviceEntity?

    @Insert
    suspend fun insert(device: EspDeviceEntity): Long

    @Update
    suspend fun update(device: EspDeviceEntity)

    @Query("DELETE FROM esp_devices WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM esp_devices")
    suspend fun deleteAll()
}


@Entity(tableName = "mqtt_broker_accounts", indices = [Index("createdAt")])
data class MqttBrokerAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int = 8883,
    val username: String = "",
    val passwordEncrypted: String = "",
    val clientId: String = "",
    val tls: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mqtt_dashboards", indices = [Index("brokerAccountId")])
data class MqttDashboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val brokerAccountId: Long,
    val name: String,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "mqtt_dashboard_panels", indices = [Index("dashboardId"), Index(value = ["dashboardId", "sortOrder"])])
data class MqttDashboardPanelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dashboardId: Long,
    val panelType: String,
    val panelName: String,
    val publishTopic: String = "",
    val subscribeTopic: String = "",
    val payloadOn: String = "",
    val payloadOff: String = "",
    val payloadFormat: String = "JSON",
    val configJson: String = "{}",
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface MqttBrokerAccountDao {
    @Query("SELECT * FROM mqtt_broker_accounts ORDER BY createdAt, id")
    fun observeAll(): Flow<List<MqttBrokerAccountEntity>>
    @Insert suspend fun insert(item: MqttBrokerAccountEntity): Long
    @Query("SELECT * FROM mqtt_broker_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MqttBrokerAccountEntity?
    @Query("SELECT * FROM mqtt_broker_accounts WHERE lower(host) = lower(:host) AND port = :port LIMIT 1")
    suspend fun findByEndpoint(host: String, port: Int): MqttBrokerAccountEntity?
    @Update suspend fun update(item: MqttBrokerAccountEntity)
    @Query("DELETE FROM mqtt_broker_accounts WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface MqttDashboardDao {
    @Query("SELECT * FROM mqtt_dashboards WHERE brokerAccountId = :accountId ORDER BY isDefault DESC, id")
    fun observeForAccount(accountId: Long): Flow<List<MqttDashboardEntity>>
    @Query("SELECT * FROM mqtt_dashboards ORDER BY brokerAccountId, isDefault DESC, id")
    fun observeAll(): Flow<List<MqttDashboardEntity>>
    @Insert suspend fun insert(item: MqttDashboardEntity): Long
    @Update suspend fun update(item: MqttDashboardEntity)
    @Query("DELETE FROM mqtt_dashboards WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM mqtt_dashboards WHERE brokerAccountId = :accountId") suspend fun deleteForAccount(accountId: Long)
}

@Dao
interface MqttDashboardPanelDao {
    @Query("SELECT * FROM mqtt_dashboard_panels WHERE dashboardId = :dashboardId ORDER BY sortOrder, id")
    fun observeForDashboard(dashboardId: Long): Flow<List<MqttDashboardPanelEntity>>
    @Query("SELECT * FROM mqtt_dashboard_panels ORDER BY dashboardId, sortOrder, id")
    fun observeAll(): Flow<List<MqttDashboardPanelEntity>>
    @Insert suspend fun insert(item: MqttDashboardPanelEntity): Long
    @Update suspend fun update(item: MqttDashboardPanelEntity)
    @Query("DELETE FROM mqtt_dashboard_panels WHERE id = :id") suspend fun delete(id: Long)
    @Query("DELETE FROM mqtt_dashboard_panels WHERE dashboardId = :dashboardId") suspend fun deleteForDashboard(dashboardId: Long)
}

@Database(
    entities = [EspDeviceEntity::class, RelayEventEntity::class, DeviceComponentEntity::class, ComponentTelemetryEntity::class, ComponentEventEntity::class, MqttBrokerAccountEntity::class, MqttDashboardEntity::class, MqttDashboardPanelEntity::class],
    version = 7,
    exportSchema = false
)
abstract class DeviceDatabase : RoomDatabase() {

    abstract fun deviceDao(): DeviceDao
    abstract fun relayEventDao(): RelayEventDao
    abstract fun deviceComponentDao(): DeviceComponentDao
    abstract fun componentTelemetryDao(): ComponentTelemetryDao
    abstract fun componentEventDao(): ComponentEventDao
    abstract fun mqttBrokerAccountDao(): MqttBrokerAccountDao
    abstract fun mqttDashboardDao(): MqttDashboardDao
    abstract fun mqttDashboardPanelDao(): MqttDashboardPanelDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE esp_devices ADD COLUMN monitoringIntervalSec INTEGER NOT NULL DEFAULT 5")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS relay_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deviceId INTEGER NOT NULL, deviceName TEXT NOT NULL, relayIndex INTEGER NOT NULL, relayName TEXT NOT NULL, eventType TEXT NOT NULL, detail TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_relay_events_deviceId ON relay_events(deviceId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_relay_events_timestamp ON relay_events(timestamp)")
            }
        }
        // Remove retired cloud-credential columns while preserving every MQTT device.
        // Old non-MQTT rows are converted to MQTT records with blank broker credentials;
        // users must enter their MQTT broker credentials before reconnecting those rows.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE esp_devices_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    deviceId TEXT NOT NULL, name TEXT NOT NULL, location TEXT NOT NULL,
                    relayCount INTEGER NOT NULL, relayNames TEXT NOT NULL,
                    mqttHost TEXT NOT NULL, mqttPort INTEGER NOT NULL, mqttUsername TEXT NOT NULL,
                    mqttPasswordEncrypted TEXT NOT NULL, mqttClientId TEXT NOT NULL, mqttTls INTEGER NOT NULL,
                    mqttTopics TEXT NOT NULL, monitoringIntervalSec INTEGER NOT NULL, createdAt INTEGER NOT NULL
                )""")
                db.execSQL("""INSERT INTO esp_devices_new (
                    id, deviceId, name, location, relayCount, relayNames,
                    mqttHost, mqttPort, mqttUsername, mqttPasswordEncrypted, mqttClientId,
                    mqttTls, mqttTopics, monitoringIntervalSec, createdAt
                ) SELECT id, deviceId, name, location, relayCount, relayNames,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttHost ELSE '' END,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttPort ELSE 8883 END,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttUsername ELSE '' END,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttPasswordEncrypted ELSE '' END,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttClientId ELSE '' END,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttTls ELSE 1 END,
                    CASE WHEN protocol = 'MQTT_BROKER' THEN mqttTopics ELSE '' END,
                    monitoringIntervalSec, createdAt FROM esp_devices""")
                db.execSQL("DROP TABLE esp_devices")
                db.execSQL("ALTER TABLE esp_devices_new RENAME TO esp_devices")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS device_components (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deviceDbId INTEGER NOT NULL, componentKey TEXT NOT NULL, componentType TEXT NOT NULL, name TEXT NOT NULL, unit TEXT NOT NULL, writable INTEGER NOT NULL, enabled INTEGER NOT NULL, minValue REAL, maxValue REAL, channelIndex INTEGER, registrationSource TEXT NOT NULL, configJson TEXT NOT NULL, sortOrder INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_device_components_deviceDbId ON device_components(deviceDbId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_device_components_deviceDbId_componentKey ON device_components(deviceDbId, componentKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_device_components_componentType ON device_components(componentType)")
                db.execSQL("CREATE TABLE IF NOT EXISTS component_telemetry (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deviceDbId INTEGER NOT NULL, componentKey TEXT NOT NULL, valueNumber REAL, valueText TEXT NOT NULL, unit TEXT NOT NULL, quality TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_component_telemetry_deviceDbId_componentKey_timestamp ON component_telemetry(deviceDbId, componentKey, timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_component_telemetry_timestamp ON component_telemetry(timestamp)")
                db.execSQL("CREATE TABLE IF NOT EXISTS component_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, deviceDbId INTEGER NOT NULL, componentKey TEXT NOT NULL, eventType TEXT NOT NULL, detail TEXT NOT NULL, source TEXT NOT NULL, timestamp INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_component_events_deviceDbId_componentKey ON component_events(deviceDbId, componentKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_component_events_timestamp ON component_events(timestamp)")
                // Existing relay configuration is mirrored, not replaced; names remain sourced from relayNames.
                db.execSQL("""WITH RECURSIVE split(deviceDbId, rest, token, idx, createdAt, relayCount) AS (
                    SELECT id, substr(coalesce(relayNames, '') || ',', instr(coalesce(relayNames, '') || ',', ',') + 1), trim(substr(coalesce(relayNames, '') || ',', 1, instr(coalesce(relayNames, '') || ',', ',') - 1)), 0, createdAt, min(max(relayCount, 0), 32) FROM esp_devices
                    UNION ALL
                    SELECT deviceDbId, substr(rest, instr(rest, ',') + 1), trim(substr(rest, 1, instr(rest, ',') - 1)), idx + 1, createdAt, relayCount
                    FROM split WHERE idx < relayCount
                )
                INSERT OR IGNORE INTO device_components (deviceDbId, componentKey, componentType, name, unit, writable, enabled, minValue, maxValue, channelIndex, registrationSource, configJson, sortOrder, createdAt, updatedAt)
                SELECT deviceDbId, 'relay_' || (idx + 1), 'SWITCH',
                    CASE WHEN token = '' THEN 'Relay ' || (idx + 1) ELSE token END,
                    '', 1, 1, NULL, NULL, idx, 'LEGACY_MIGRATION', '{}', idx, createdAt, createdAt
                FROM split WHERE idx < relayCount""")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS mqtt_broker_accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, host TEXT NOT NULL, port INTEGER NOT NULL, username TEXT NOT NULL, passwordEncrypted TEXT NOT NULL, clientId TEXT NOT NULL, tls INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mqtt_broker_accounts_createdAt ON mqtt_broker_accounts(createdAt)")
                db.execSQL("CREATE TABLE IF NOT EXISTS mqtt_dashboards (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, brokerAccountId INTEGER NOT NULL, name TEXT NOT NULL, isDefault INTEGER NOT NULL, createdAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mqtt_dashboards_brokerAccountId ON mqtt_dashboards(brokerAccountId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS mqtt_dashboard_panels (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dashboardId INTEGER NOT NULL, panelType TEXT NOT NULL, panelName TEXT NOT NULL, publishTopic TEXT NOT NULL, subscribeTopic TEXT NOT NULL, payloadOn TEXT NOT NULL, payloadOff TEXT NOT NULL, payloadFormat TEXT NOT NULL, configJson TEXT NOT NULL, sortOrder INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mqtt_dashboard_panels_dashboardId ON mqtt_dashboard_panels(dashboardId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mqtt_dashboard_panels_dashboardId_sortOrder ON mqtt_dashboard_panels(dashboardId, sortOrder)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE esp_devices ADD COLUMN brokerAccountId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_esp_devices_brokerAccountId ON esp_devices(brokerAccountId)")
            }
        }

        @Volatile
        private var INSTANCE: DeviceDatabase? = null

        fun getDatabase(context: Context): DeviceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DeviceDatabase::class.java,
                    "novia_multi_esp.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
