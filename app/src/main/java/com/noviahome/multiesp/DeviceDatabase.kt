
package com.noviahome.multiesp

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "esp_devices")
data class EspDeviceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val deviceId: String,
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
    @Query("SELECT * FROM device_components WHERE deviceDbId = :deviceDbId ORDER BY sortOrder, id")
    fun observeForDevice(deviceDbId: Long): Flow<List<DeviceComponentEntity>>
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

@Database(
    entities = [EspDeviceEntity::class, RelayEventEntity::class, DeviceComponentEntity::class, ComponentTelemetryEntity::class, ComponentEventEntity::class],
    version = 5,
    exportSchema = false
)
abstract class DeviceDatabase : RoomDatabase() {

    abstract fun deviceDao(): DeviceDao
    abstract fun relayEventDao(): RelayEventDao
    abstract fun deviceComponentDao(): DeviceComponentDao
    abstract fun componentTelemetryDao(): ComponentTelemetryDao
    abstract fun componentEventDao(): ComponentEventDao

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

        @Volatile
        private var INSTANCE: DeviceDatabase? = null

        fun getDatabase(context: Context): DeviceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DeviceDatabase::class.java,
                    "novia_multi_esp.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
