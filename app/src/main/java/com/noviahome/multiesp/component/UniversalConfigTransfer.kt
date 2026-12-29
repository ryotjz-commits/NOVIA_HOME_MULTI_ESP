package com.noviahome.multiesp.component

import androidx.room.withTransaction
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.DeviceDatabase
import com.noviahome.multiesp.EspDeviceEntity
import org.json.JSONArray
import org.json.JSONObject

/** Versioned, broker-scoped configuration transfer. Broker credentials are deliberately excluded. */
object UniversalConfigTransfer {
    const val SCHEMA_VERSION = 1
    private const val MAX_DOCUMENT_CHARS = 2_000_000
    private const val MAX_DEVICES = 500
    private const val MAX_COMPONENTS_PER_DEVICE = 500

    data class Validation(val errors: List<String>, val deviceCount: Int, val componentCount: Int) {
        val isValid: Boolean get() = errors.isEmpty()
    }

    data class ImportResult(val devicesCreated: Int, val devicesUpdated: Int, val componentsCreated: Int, val componentsUpdated: Int)
    data class ImportPreview(
        val validation: Validation, val devicesToCreate: Int, val devicesToUpdate: Int,
        val componentsToCreate: Int, val componentsToUpdate: Int, val targetBrokerName: String
    )

    /** Read-only preview: computes the merge impact without changing the database. */
    suspend fun previewImport(database: DeviceDatabase, accountId: Long, document: String): ImportPreview {
        val validation = validate(document)
        val broker = database.mqttBrokerAccountDao().getById(accountId)
            ?: return ImportPreview(Validation(validation.errors + "Broker tujuan tidak ditemukan", validation.deviceCount, validation.componentCount), 0, 0, 0, 0, "")
        if (!validation.isValid) return ImportPreview(validation, 0, 0, 0, 0, broker.name)
        val root = JSONObject(document)
        var deviceCreate = 0; var deviceUpdate = 0; var componentCreate = 0; var componentUpdate = 0
        val devices = root.getJSONArray("devices")
        for (i in 0 until devices.length()) {
            val d = devices.getJSONObject(i)
            val existing = database.deviceDao().findForBrokerByDeviceId(accountId, d.getString("deviceId").trim())
            if (existing == null) deviceCreate++ else deviceUpdate++
            val existingKeys = existing?.let { database.deviceComponentDao().getForDevice(it.id).map { c -> c.componentKey }.toSet() }.orEmpty()
            val components = d.getJSONArray("components")
            for (j in 0 until components.length()) {
                if (components.getJSONObject(j).getString("key") in existingKeys) componentUpdate++ else componentCreate++
            }
        }
        return ImportPreview(validation, deviceCreate, deviceUpdate, componentCreate, componentUpdate, broker.name)
    }

    /** Export definitions only; no broker password, encrypted credential, telemetry, or event history. */
    suspend fun export(database: DeviceDatabase, accountId: Long): String {
        require(database.mqttBrokerAccountDao().getById(accountId) != null) { "Broker account tidak ditemukan" }
        val devices = database.deviceDao().getForBroker(accountId)
        val deviceArray = JSONArray()
        devices.forEach { device ->
            val componentArray = JSONArray()
            database.deviceComponentDao().getForDevice(device.id).forEach { c ->
                componentArray.put(JSONObject().apply {
                    put("key", c.componentKey); put("type", c.componentType); put("name", c.name)
                    put("unit", c.unit); put("writable", c.writable); put("enabled", c.enabled)
                    putNullable("minValue", c.minValue); putNullable("maxValue", c.maxValue)
                    putNullable("channelIndex", c.channelIndex); put("registrationSource", c.registrationSource)
                    put("config", JSONObject(c.configJson)); put("sortOrder", c.sortOrder)
                })
            }
            deviceArray.put(JSONObject().apply {
                put("deviceId", device.deviceId); put("name", device.name); put("location", device.location)
                put("relayCount", device.relayCount); put("relayNames", device.relayNames)
                put("components", componentArray)
            })
        }
        return JSONObject().apply {
            put("format", "NOVIA_HOME_UNIVERSAL_CONFIG"); put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("broker", JSONObject().put("name", database.mqttBrokerAccountDao().getById(accountId)!!.name)
                .put("host", database.mqttBrokerAccountDao().getById(accountId)!!.host)
                .put("port", database.mqttBrokerAccountDao().getById(accountId)!!.port)
                .put("tls", database.mqttBrokerAccountDao().getById(accountId)!!.tls))
            put("devices", deviceArray)
        }.toString(2)
    }

    fun validate(document: String): Validation {
        val errors = mutableListOf<String>()
        if (document.length > MAX_DOCUMENT_CHARS) return Validation(listOf("Dokumen melebihi batas 2 MB"), 0, 0)
        val root = runCatching { JSONObject(document) }.getOrElse {
            return Validation(listOf("Dokumen bukan JSON object yang valid: ${it.message ?: "parse error"}"), 0, 0)
        }
        if (root.optString("format") != "NOVIA_HOME_UNIVERSAL_CONFIG") errors += "Format dokumen tidak dikenali"
        if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) errors += "schemaVersion tidak didukung; versi yang didukung: $SCHEMA_VERSION"
        val devices = root.optJSONArray("devices")
        if (devices == null) return Validation(errors + "Field devices harus berupa array", 0, 0)
        if (devices.length() > MAX_DEVICES) errors += "Jumlah device melebihi batas $MAX_DEVICES"
        val seenDevices = mutableSetOf<String>()
        val seenComponents = mutableSetOf<String>()
        var componentCount = 0
        for (i in 0 until devices.length()) {
            val d = devices.optJSONObject(i)
            if (d == null) { errors += "devices[$i] harus berupa object"; continue }
            val deviceId = d.optString("deviceId").trim()
            if (deviceId.isBlank()) errors += "devices[$i].deviceId wajib diisi"
            else if (!seenDevices.add(deviceId)) errors += "deviceId duplikat: $deviceId"
            if (d.optString("name").isBlank()) errors += "devices[$i].name wajib diisi"
            if (d.optInt("relayCount", 0) < 0) errors += "devices[$i].relayCount tidak boleh negatif"
            val components = d.optJSONArray("components")
            if (components == null) { errors += "devices[$i].components harus berupa array"; continue }
            if (components.length() > MAX_COMPONENTS_PER_DEVICE) errors += "$deviceId: komponen melebihi batas $MAX_COMPONENTS_PER_DEVICE"
            for (j in 0 until components.length()) {
                componentCount++
                val c = components.optJSONObject(j)
                if (c == null) { errors += "$deviceId.components[$j] harus berupa object"; continue }
                val key = c.optString("key").trim()
                if (key.isBlank()) errors += "$deviceId: component key wajib diisi"
                else if (!seenComponents.add("$deviceId::$key")) errors += "$deviceId: component key duplikat '$key'"
                if (c.optString("type").isBlank()) errors += "$deviceId/$key: type wajib diisi"
                if (c.optString("name").isBlank()) errors += "$deviceId/$key: name wajib diisi"
                val config = c.optJSONObject("config")
                if (config == null) errors += "$deviceId/$key: config harus berupa JSON object"
                else {
                    val mqtt = config.optJSONObject("mqtt")
                    if (mqtt != null) {
                        val publish = mqtt.optString("publishTopic")
                        if (publish.contains("+") || publish.contains("#")) errors += "$deviceId/$key: publishTopic tidak boleh memakai wildcard"
                        val qos = mqtt.optInt("qos", 0)
                        if (qos !in 0..2) errors += "$deviceId/$key: QoS harus 0, 1, atau 2"
                        listOf("subscribeTopic", "publishTopic").forEach { field ->
                            if (mqtt.has(field) && !mqtt.isNull(field) && mqtt.opt(field) !is String) errors += "$deviceId/$key: $field harus berupa string"
                        }
                    }
                }
                val min = if (c.has("minValue") && !c.isNull("minValue")) c.optDouble("minValue") else null
                val max = if (c.has("maxValue") && !c.isNull("maxValue")) c.optDouble("maxValue") else null
                if (min != null && max != null && min > max) errors += "$deviceId/$key: minValue lebih besar dari maxValue"
            }
        }
        return Validation(errors.distinct(), devices.length(), componentCount)
    }

    /** Merge into an explicitly selected existing broker. All writes commit or roll back together. */
    suspend fun importMerge(database: DeviceDatabase, accountId: Long, document: String): Result<ImportResult> {
        val validation = validate(document)
        if (!validation.isValid) return Result.failure(IllegalArgumentException(validation.errors.joinToString("\n")))
        return runCatching {
            database.withTransaction {
                val broker = database.mqttBrokerAccountDao().getById(accountId)
                    ?: error("Broker tujuan tidak ditemukan")
                val root = JSONObject(document)
                val devices = root.getJSONArray("devices")
                var devicesCreated = 0; var devicesUpdated = 0
                var componentsCreated = 0; var componentsUpdated = 0
                for (i in 0 until devices.length()) {
                    val d = devices.getJSONObject(i)
                    val externalId = d.getString("deviceId").trim()
                    val existing = database.deviceDao().findForBrokerByDeviceId(accountId, externalId)
                    val device = EspDeviceEntity(
                        id = existing?.id ?: 0L, deviceId = externalId, brokerAccountId = accountId,
                        name = d.getString("name"), location = d.optString("location"),
                        relayCount = d.optInt("relayCount", 0), relayNames = d.optString("relayNames"),
                        mqttHost = broker.host, mqttPort = broker.port, mqttUsername = broker.username,
                        mqttPasswordEncrypted = existing?.mqttPasswordEncrypted ?: "",
                        mqttClientId = broker.clientId, mqttTls = broker.tls,
                        mqttTopics = existing?.mqttTopics ?: "",
                        monitoringIntervalSec = existing?.monitoringIntervalSec ?: 5,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis()
                    )
                    val deviceDbId = if (existing == null) {
                        devicesCreated++; database.deviceDao().insert(device)
                    } else {
                        devicesUpdated++; database.deviceDao().update(device); existing.id
                    }
                    val components = d.getJSONArray("components")
                    for (j in 0 until components.length()) {
                        val c = components.getJSONObject(j)
                        val key = c.getString("key").trim()
                        val old = database.deviceComponentDao().get(deviceDbId, key)
                        val item = DeviceComponentEntity(
                            id = old?.id ?: 0L, deviceDbId = deviceDbId, componentKey = key,
                            componentType = c.getString("type").uppercase(), name = c.getString("name"),
                            unit = c.optString("unit"), writable = c.optBoolean("writable"), enabled = c.optBoolean("enabled", true),
                            minValue = c.optNullableDouble("minValue"), maxValue = c.optNullableDouble("maxValue"),
                            channelIndex = if (c.isNull("channelIndex")) null else c.optInt("channelIndex"),
                            registrationSource = "IMPORT", configJson = c.getJSONObject("config").toString(),
                            sortOrder = c.optInt("sortOrder", 0), createdAt = old?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        if (old == null) {
                            check(database.deviceComponentDao().insert(item) != -1L) { "Gagal menambahkan komponen $key" }
                            componentsCreated++
                        } else { database.deviceComponentDao().update(item); componentsUpdated++ }
                    }
                }
                ImportResult(devicesCreated, devicesUpdated, componentsCreated, componentsUpdated)
            }
        }
    }

    private fun JSONObject.putNullable(key: String, value: Number?) { if (value == null) put(key, JSONObject.NULL) else put(key, value) }
    private fun JSONObject.optNullableDouble(key: String): Double? = if (!has(key) || isNull(key)) null else optDouble(key)
}
