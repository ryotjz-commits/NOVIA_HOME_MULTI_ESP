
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
    entities = [EspDeviceEntity::class, RelayEventEntity::class],
    version = 4,
    exportSchema = false
)
abstract class DeviceDatabase : RoomDatabase() {

    abstract fun deviceDao(): DeviceDao
    abstract fun relayEventDao(): RelayEventDao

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

        @Volatile
        private var INSTANCE: DeviceDatabase? = null

        fun getDatabase(context: Context): DeviceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DeviceDatabase::class.java,
                    "novia_multi_esp.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
