package com.noviahome.multiesp.config

import androidx.room.withTransaction
import com.noviahome.multiesp.DeviceComponentEntity
import com.noviahome.multiesp.DeviceDatabase
import com.noviahome.multiesp.EspDeviceEntity
import com.noviahome.multiesp.MqttBrokerAccountEntity
import com.noviahome.multiesp.MqttDashboardEntity
import com.noviahome.multiesp.component.ComponentCapability
import com.noviahome.multiesp.component.ComponentType
import com.noviahome.multiesp.protocol.ComponentMqttBinding
import org.json.JSONArray
import org.json.JSONObject

/** Versioned and credential-safe importer for broker -> device -> component configuration. */
object UniversalConfigurationImporter {
    private const val SCHEMA = "novia-home-universal"
    private const val VERSION = 1

    data class Preview(val brokerCount: Int, val deviceCount: Int, val componentCount: Int,
                       val warnings: List<String>, val errors: List<String>,
                       val migrationNotes: List<String> = emptyList(),
                       val conflicts: List<String> = emptyList()) {
        val canApply: Boolean get() = errors.isEmpty()
    }
    private data class BrokerSpec(val key: String, val name: String, val host: String, val port: Int,
                                  val username: String, val clientId: String, val tls: Boolean)
    private data class ComponentSpec(val key: String, val type: String, val name: String, val unit: String,
                                     val writable: Boolean, val enabled: Boolean, val min: Double?, val max: Double?,
                                     val channel: Int?, val sort: Int, val configJson: String)
    private data class DeviceSpec(val key: String, val brokerKey: String, val deviceId: String, val name: String,
                                  val location: String, val relayCount: Int, val components: List<ComponentSpec>)
    private data class Plan(val brokers: List<BrokerSpec>, val devices: List<DeviceSpec>, val preview: Preview)

    suspend fun preview(database: DeviceDatabase, source: String): Preview {
        val plan = parse(source)
        val errors = plan.preview.errors.toMutableList()
        val conflicts = mutableListOf<String>()
        if (errors.isEmpty()) plan.brokers.forEach { broker ->
            if (database.mqttBrokerAccountDao().findByEndpoint(broker.host, broker.port) != null) {
                val detail = "Broker '${broker.key}': endpoint ${broker.host}:${broker.port} sudah terdaftar."
                errors += detail
                conflicts += detail
            }
        }
        return plan.preview.copy(errors = errors.distinct(), conflicts = conflicts.distinct())
    }

    /** Revalidates and writes all imported records in one Room transaction. */
    suspend fun apply(database: DeviceDatabase, source: String): Result<Preview> = runCatching {
        // Normalize and validate again immediately before the atomic write (TOCTOU guard).
        val plan = parse(source)
        require(plan.preview.canApply) { plan.preview.errors.joinToString("\n") }
        database.withTransaction {
            val brokerDao = database.mqttBrokerAccountDao()
            val deviceDao = database.deviceDao()
            val componentDao = database.deviceComponentDao()
            val brokerIds = linkedMapOf<String, Long>()
            plan.brokers.forEach { spec ->
                check(brokerDao.findByEndpoint(spec.host, spec.port) == null) {
                    "Broker '${spec.key}': endpoint ${spec.host}:${spec.port} sudah terdaftar"
                }
                val accountId = brokerDao.insert(MqttBrokerAccountEntity(
                    name = spec.name, host = spec.host, port = spec.port, username = spec.username,
                    passwordEncrypted = "", clientId = spec.clientId, tls = spec.tls
                ))
                brokerIds[spec.key] = accountId
                database.mqttDashboardDao().insert(MqttDashboardEntity(
                    brokerAccountId = accountId, name = "Dashboard Utama", isDefault = true
                ))
            }
            plan.devices.forEach { spec ->
                val accountId = brokerIds[spec.brokerKey] ?: error("Broker reference '${spec.brokerKey}' tidak ditemukan")
                check(deviceDao.findForBrokerByDeviceId(accountId, spec.deviceId) == null) {
                    "Device ID '${spec.deviceId}' sudah ada pada broker '${spec.brokerKey}'"
                }
                val deviceDbId = deviceDao.insert(EspDeviceEntity(
                    deviceId = spec.deviceId, brokerAccountId = accountId, name = spec.name,
                    location = spec.location, relayCount = spec.relayCount
                ))
                val rows = spec.components.map { c -> DeviceComponentEntity(
                    deviceDbId = deviceDbId, componentKey = c.key, componentType = c.type, name = c.name,
                    unit = c.unit, writable = c.writable, enabled = c.enabled, minValue = c.min,
                    maxValue = c.max, channelIndex = c.channel, registrationSource = "IMPORT",
                    configJson = c.configJson, sortOrder = c.sort
                ) }
                if (rows.isNotEmpty()) {
                    val inserted = componentDao.insertAll(rows)
                    check(inserted.all { it != -1L }) { "Gagal menyimpan komponen untuk device '${spec.key}'" }
                }
            }
        }
        plan.preview
    }

    private fun parse(source: String): Plan {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        if (source.length > 1_000_000) {
            return Plan(emptyList(), emptyList(), Preview(0, 0, 0, emptyList(), listOf("Ukuran konfigurasi melebihi batas 1 MB.")))
        }
        val root = runCatching { JSONObject(source) }.getOrElse {
            return Plan(emptyList(), emptyList(), Preview(0, 0, 0, emptyList(), listOf("Dokumen bukan JSON object yang valid.")))
        }
        val migrationNotes = mutableListOf<String>()
        if (root.optString("schema") != SCHEMA) errors += "Field schema harus '$SCHEMA'."
        val sourceVersion = if (root.has("version")) root.optInt("version", -1) else 0
        if (sourceVersion == 0) {
            // v0 was the unversioned initial universal JSON shape. Its optional fields
            // are completed with the same defaults already used by the v1 parser.
            root.put("version", VERSION)
            val legacyBrokers = root.optJSONArray("brokers")
            if (legacyBrokers != null) for (i in 0 until legacyBrokers.length()) {
                legacyBrokers.optJSONObject(i)?.let { broker ->
                    if (!broker.has("port")) broker.put("port", 8883)
                    if (!broker.has("tls")) broker.put("tls", true)
                    if (!broker.has("username")) broker.put("username", "")
                    if (!broker.has("clientId")) broker.put("clientId", "")
                }
            }
            val legacyDevices = root.optJSONArray("devices")
            if (legacyDevices != null) for (i in 0 until legacyDevices.length()) {
                legacyDevices.optJSONObject(i)?.let { device ->
                    if (!device.has("name")) device.put("name", device.optString("deviceId"))
                    if (!device.has("location")) device.put("location", "")
                    if (!device.has("relayCount")) device.put("relayCount", 0)
                    if (!device.has("components")) device.put("components", JSONArray())
                }
            }
            migrationNotes += "Schema v0 (tanpa field version) dinormalisasi ke v1; default opsional diterapkan."
        } else if (sourceVersion != VERSION) {
            errors += "Versi schema tidak didukung; versi yang diterima: $VERSION (sumber: $sourceVersion)."
        }
        if (containsCredentialField(root)) errors += "Credential (password/passwordEncrypted) tidak boleh disertakan di bagian mana pun dalam file import. Atur password broker secara manual."
        if (root.has("brokers") && root.opt("brokers") !is JSONArray) errors += "brokers harus berupa array."
        if (root.has("devices") && root.opt("devices") !is JSONArray) errors += "devices harus berupa array."

        val brokers = mutableListOf<BrokerSpec>()
        val brokerKeys = mutableSetOf<String>()
        val brokerEndpoints = mutableSetOf<String>()
        val brokerArray = root.optJSONArray("brokers") ?: JSONArray()
        for (i in 0 until brokerArray.length()) {
            val o = brokerArray.optJSONObject(i)
            if (o == null) { errors += "brokers[$i] harus object."; continue }
            val key = o.optString("key").trim(); val name = o.optString("name").trim()
            val host = o.optString("host").trim(); val port = o.optInt("port", 8883)
            if (!validKey(key)) errors += "brokers[$i].key tidak valid."
            if (!brokerKeys.add(key)) errors += "Broker key duplikat '$key'."
            if (name.isBlank() || host.isBlank() || host.any { it.isWhitespace() }) errors += "Broker '$key' membutuhkan name dan host valid."
            if (port !in 1..65535) errors += "Broker '$key' port harus 1..65535."
            if (!brokerEndpoints.add("${host.lowercase()}:$port")) errors += "Endpoint broker '$host:$port' duplikat dalam file."
            brokers += BrokerSpec(key, name, host, port, o.optString("username"), o.optString("clientId"), o.optBoolean("tls", true))
        }

        val topicOwners = linkedMapOf<String, String>()
        val devices = mutableListOf<DeviceSpec>()
        val deviceKeys = mutableSetOf<String>(); val devicePairs = mutableSetOf<String>()
        val deviceArray = root.optJSONArray("devices") ?: JSONArray()
        for (i in 0 until deviceArray.length()) {
            val o = deviceArray.optJSONObject(i)
            if (o == null) { errors += "devices[$i] harus object."; continue }
            val key = o.optString("key").trim(); val brokerKey = o.optString("brokerKey").trim()
            val deviceId = o.optString("deviceId").trim()
            if (!validKey(key) || !deviceKeys.add(key)) errors += "devices[$i].key kosong, tidak valid, atau duplikat."
            if (brokerKey !in brokerKeys) errors += "Device '$key' mereferensikan broker '$brokerKey' yang tidak ada."
            if (deviceId.isBlank()) errors += "Device '$key': deviceId tidak boleh kosong."
            if (!devicePairs.add("$brokerKey::$deviceId")) errors += "Device ID '$deviceId' duplikat pada broker '$brokerKey'."

            val components = mutableListOf<ComponentSpec>(); val componentKeys = mutableSetOf<String>()
            val componentArray = o.optJSONArray("components") ?: JSONArray()
            for (j in 0 until componentArray.length()) {
                val c = componentArray.optJSONObject(j)
                if (c == null) { errors += "Device '$key' components[$j] harus object."; continue }
                val ck = c.optString("key").trim(); val type = c.optString("type", "CUSTOM").trim().uppercase()
                val name = c.optString("name").trim()
                if (!validKey(ck) || !componentKeys.add(ck)) errors += "Device '$key': component key '$ck' kosong, tidak valid, atau duplikat."
                if (ComponentType.entries.none { it.wireName == type }) errors += "Komponen '$ck': type '$type' tidak dikenal."
                if (name.isBlank()) errors += "Komponen '$ck': name tidak boleh kosong."
                if (c.has("config") && c.opt("config") !is JSONObject) errors += "Komponen '$ck': config harus berupa JSON object."
                val config = c.optJSONObject("config") ?: JSONObject()
                collectTopicBindings(config, "$key/$ck", topicOwners, warnings)
                if (config.has("capabilities") && config.opt("capabilities") !is JSONArray) errors += "Komponen '$ck': config.capabilities harus array."
                if (c.has("capabilities") && c.opt("capabilities") !is JSONArray) errors += "Komponen '$ck': capabilities harus array."
                c.optJSONArray("capabilities")?.let { caps ->
                    val normalized = JSONArray(); val seenCaps = mutableSetOf<String>()
                    for (k in 0 until caps.length()) {
                        val cap = caps.optString(k).lowercase()
                        if (ComponentCapability.fromWire(cap) == null) errors += "Komponen '$ck': capability '$cap' tidak dikenal."
                        else if (!seenCaps.add(cap)) errors += "Komponen '$ck': capability '$cap' duplikat."
                        else normalized.put(cap)
                    }
                    config.put("capabilities", normalized)
                }
                config.optJSONArray("capabilities")?.let { configuredCaps ->
                    for (k in 0 until configuredCaps.length()) {
                        val cap = configuredCaps.optString(k)
                        if (ComponentCapability.fromWire(cap) == null) errors += "Komponen '$ck': config.capabilities '$cap' tidak dikenal."
                    }
                }
                val min = if (c.has("minValue") && !c.isNull("minValue")) c.optDouble("minValue") else null
                val max = if (c.has("maxValue") && !c.isNull("maxValue")) c.optDouble("maxValue") else null
                if (min != null && !min.isFinite()) errors += "Komponen '$ck': minValue harus finite."
                if (max != null && !max.isFinite()) errors += "Komponen '$ck': maxValue harus finite."
                if (min != null && max != null && min > max) errors += "Komponen '$ck': minValue melebihi maxValue."
                if (c.has("channelIndex") && !c.isNull("channelIndex") && c.optInt("channelIndex", -1) < 0) errors += "Komponen '$ck': channelIndex tidak boleh negatif."
                val component = DeviceComponentEntity(
                    deviceDbId = -1, componentKey = ck, componentType = type, name = name,
                    unit = c.optString("unit"), writable = c.optBoolean("writable", ComponentType.fromWire(type).writableByDefault),
                    enabled = c.optBoolean("enabled", true), minValue = min, maxValue = max,
                    channelIndex = if (c.has("channelIndex") && !c.isNull("channelIndex")) c.optInt("channelIndex") else null,
                    configJson = config.toString()
                )
                runCatching { ComponentMqttBinding.inbound(component); ComponentMqttBinding.outbound(component) }
                    .onFailure { errors += "Komponen '$ck': MQTT binding invalid (${it.message})." }
                components += ComponentSpec(ck, type, name, component.unit, component.writable, component.enabled,
                    min, max, component.channelIndex, c.optInt("sortOrder", j), config.toString())
            }
            devices += DeviceSpec(key, brokerKey, deviceId, o.optString("name", deviceId),
                o.optString("location"), o.optInt("relayCount", 0).coerceAtLeast(0), components)
        }
        if (brokerArray.length() == 0) warnings += "Tidak ada broker untuk diimpor."
        if (deviceArray.length() == 0) warnings += "Tidak ada device untuk diimpor."
        return Plan(brokers, devices, Preview(brokers.size, devices.size, devices.sumOf { it.components.size },
            warnings.distinct(), errors.distinct(), migrationNotes, emptyList()))
    }


    /** Reports duplicate literal MQTT topic bindings without guessing whether shared topics are intentional. */
    private fun collectTopicBindings(value: Any?, owner: String, owners: MutableMap<String, String>, warnings: MutableList<String>) {
        when (value) {
            is JSONObject -> {
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val child = value.opt(key)
                    if (key.contains("topic", ignoreCase = true) && child is String && child.isNotBlank() &&
                        !child.contains("+") && !child.contains("#") && !child.contains("{")) {
                        val previous = owners.putIfAbsent(child, owner)
                        if (previous != null && previous != owner)
                            warnings += "Topic literal '$child' dipakai oleh $previous dan $owner; pastikan shared-topic memang disengaja."
                    }
                    collectTopicBindings(child, owner, owners, warnings)
                }
            }
            is JSONArray -> for (i in 0 until value.length()) collectTopicBindings(value.opt(i), owner, owners, warnings)
        }
    }

    private fun containsCredentialField(value: Any?): Boolean = when (value) {
        is JSONObject -> {
            val keys = value.keys()
            var found = false
            while (keys.hasNext()) {
                val key = keys.next()
                if (key.equals("password", true) || key.equals("passwordEncrypted", true)) found = true
                if (containsCredentialField(value.opt(key))) found = true
            }
            found
        }
        is JSONArray -> (0 until value.length()).any { containsCredentialField(value.opt(it)) }
        else -> false
    }

    private fun validKey(value: String): Boolean = value.isNotBlank() && value.length <= 96 && value.all { it.isLetterOrDigit() || it in "_-.:" }
}
