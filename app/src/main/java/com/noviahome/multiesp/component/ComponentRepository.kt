package com.noviahome.multiesp.component

import androidx.room.withTransaction
import com.noviahome.multiesp.ComponentEventEntity
import com.noviahome.multiesp.ComponentTelemetryEntity
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.DeviceDatabase
import com.noviahome.multiesp.protocol.DecodedMqttValue
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

/** Persistence boundary for the full-manual dynamic component registry. */
class ComponentRepository(private val database: DeviceDatabase) {
    private val components = database.deviceComponentDao()
    private val telemetry = database.componentTelemetryDao()
    private val events = database.componentEventDao()
    private val devices = database.deviceDao()

    fun observeComponents(deviceDbId: Long): Flow<List<DeviceComponentEntity>> =
        components.observeForDevice(deviceDbId)

    /** Broker-wide component stream, always scoped through device ownership. */
    fun observeBrokerComponents(accountId: Long): Flow<List<DeviceComponentEntity>> =
        components.observeForBroker(accountId)

    suspend fun countEnabledForBroker(accountId: Long): Int =
        components.countEnabledForBroker(accountId)

    suspend fun getForDevice(deviceDbId: Long): List<DeviceComponentEntity> =
        components.getForDevice(deviceDbId)

    suspend fun addManual(deviceDbId: Long, definition: ComponentDefinition): Result<Long> =
        register(deviceDbId, definition, ComponentRegistrationSource.MANUAL)

    suspend fun saveManual(deviceDbId: Long, existing: DeviceComponentEntity?, definition: ComponentDefinition): Result<Unit> {
        definition.validate()?.let { return Result.failure(IllegalArgumentException(it)) }
        return runCatching {
            if (existing == null) {
                val inserted = components.insert(definition.toEntity(deviceDbId, ComponentRegistrationSource.MANUAL))
                check(inserted != -1L) { "ID komponen sudah digunakan" }
            } else {
                val current = components.get(deviceDbId, existing.componentKey)
                    ?: error("Komponen yang akan diedit tidak ditemukan")
                components.update(definition.toEntity(deviceDbId, ComponentRegistrationSource.MANUAL).copy(
                    id = current.id, createdAt = current.createdAt, updatedAt = System.currentTimeMillis()
                ))
            }
        }
    }

    suspend fun deleteManual(deviceDbId: Long, componentKey: String): Result<Unit> = runCatching {
        components.delete(deviceDbId, componentKey)
    }

    /** Auto-discovery refreshes device-owned metadata but never overwrites manual configuration. */
    suspend fun applyDiscovery(deviceDbId: Long, discovered: List<ComponentDefinition>): Result<Int> {
        val invalid = discovered.firstOrNull { it.validate() != null }
        if (invalid != null) return Result.failure(IllegalArgumentException(invalid.validate()))
        return runCatching {
            database.withTransaction {
                var inserted = 0
                discovered.distinctBy { it.componentKey }.forEach { item ->
                    val existing = components.get(deviceDbId, item.componentKey)
                    if (existing == null) {
                        val id = components.insert(item.toEntity(deviceDbId, ComponentRegistrationSource.AUTO_DISCOVERY))
                        if (id != -1L) inserted++
                    } else if (existing.registrationSource == ComponentRegistrationSource.AUTO_DISCOVERY.wireName ||
                        existing.registrationSource == ComponentRegistrationSource.LEGACY_MIGRATION.wireName) {
                        components.update(item.toEntity(deviceDbId, ComponentRegistrationSource.AUTO_DISCOVERY).copy(id = existing.id, createdAt = existing.createdAt))
                    }
                }
                inserted
            }
        }
    }

    suspend fun recordTelemetry(item: ComponentTelemetryEntity): Long = telemetry.insert(item)

    /** Persist only when the MQTT account owns the target device and component. */
    suspend fun recordMqttValue(accountId: Long, deviceDbId: Long, value: DecodedMqttValue): Result<Long> = runCatching {
        database.withTransaction {
            val owner = devices.getById(deviceDbId) ?: error("Perangkat tujuan tidak ditemukan")
            check(owner.brokerAccountId == accountId) {
                "Binding MQTT ditolak: perangkat bukan milik broker account $accountId"
            }
            val component = components.get(deviceDbId, value.componentKey)
                ?: error("Komponen '${value.componentKey}' belum terdaftar pada perangkat $deviceDbId")
            check(component.enabled) { "Komponen '${value.componentKey}' sedang dinonaktifkan" }
            val numeric = when (val raw = value.value) {
                is Number -> raw.toDouble().takeIf { it.isFinite() }
                is Boolean -> if (raw) 1.0 else 0.0
                is String -> raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
                else -> null
            }
            val textValue = when (val raw = value.value) {
                null -> ""
                is JSONObject -> raw.toString()
                is JSONArray -> raw.toString()
                else -> raw.toString()
            }
            telemetry.insert(ComponentTelemetryEntity(
                deviceDbId = deviceDbId,
                componentKey = component.componentKey,
                valueNumber = numeric,
                valueText = textValue,
                unit = value.unit.ifBlank { component.unit },
                quality = "GOOD",
                timestamp = value.receivedAt
            ))
        }
    }
    fun observeTelemetry(deviceDbId: Long, componentKey: String, limit: Int = 100) =
        telemetry.observeRecent(deviceDbId, componentKey, limit.coerceIn(1, 1000))
    suspend fun recordEvent(item: ComponentEventEntity): Long = events.insert(item)
    fun observeEvents(deviceDbId: Long, limit: Int = 300) =
        events.observeForDevice(deviceDbId, limit.coerceIn(1, 1000))

    private suspend fun register(deviceDbId: Long, definition: ComponentDefinition, source: ComponentRegistrationSource): Result<Long> {
        definition.validate()?.let { return Result.failure(IllegalArgumentException(it)) }
        return runCatching { components.insert(definition.toEntity(deviceDbId, source)) }
            .mapCatching { id -> if (id == -1L) throw IllegalStateException("ID komponen sudah terdaftar") else id }
    }

    private fun ComponentDefinition.toEntity(deviceDbId: Long, source: ComponentRegistrationSource) =
        DeviceComponentEntity(
            deviceDbId = deviceDbId, componentKey = componentKey, componentType = type.wireName,
            name = name, unit = unit, writable = writable, enabled = enabled,
            minValue = minValue, maxValue = maxValue, channelIndex = channelIndex,
            registrationSource = source.wireName,
            configJson = capabilities?.let { ComponentCapabilityResolver.withCapabilities(configJson, it) } ?: configJson,
            sortOrder = sortOrder
        )
}
