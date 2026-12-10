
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

    // BLYNK atau MQTT
    val protocol: String,

    val relayCount: Int,
    val relayNames: String = "",

    // Blynk configuration
    val blynkTokenEncrypted: String = "",
    val blynkVirtualPins: String = "",

    // MQTT configuration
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

@Dao
interface DeviceDao {

    @Query("SELECT * FROM esp_devices ORDER BY id ASC")
    fun observeAll(): Flow<List<EspDeviceEntity>>

    @Query("SELECT COUNT(*) FROM esp_devices")
    suspend fun count(): Int

    @Query("SELECT * FROM esp_devices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EspDeviceEntity?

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
    entities = [EspDeviceEntity::class],
    version = 2,
    exportSchema = false
)
abstract class DeviceDatabase : RoomDatabase() {

    abstract fun deviceDao(): DeviceDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE esp_devices ADD COLUMN monitoringIntervalSec INTEGER NOT NULL DEFAULT 5")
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
                ).addMigrations(MIGRATION_1_2).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
