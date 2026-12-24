package com.noviahome.multiesp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** Direct AP/local HTTP fallback. Uses the same endpoints exposed by N2 firmware dashboard. */
class LocalEspCommandClient {
    private val scheduleCache = ConcurrentHashMap<String, Triple<Boolean, Int, Int>>()

    suspend fun relay(address: String, channel: Int, state: Boolean): Result<Unit> = request(address,
        "/api/relay?ch=$channel&state=${if (state) 1 else 0}")

    suspend fun timer(address: String, channel: Int, target: Boolean, minutes: Long): Result<Unit> = request(address,
        "/api/timer?ch=$channel&target=${if (target) 1 else 0}&minutes=$minutes")

    suspend fun cancelTimer(address: String, channel: Int): Result<Unit> = request(address, "/api/timercancel?ch=$channel")

    suspend fun schedule(address: String, deviceKey: String, channel: Int, enabled: Boolean? = null,
                         onMinute: Int? = null, offMinute: Int? = null): Result<Unit> {
        val key = "$deviceKey:$channel"
        val old = scheduleCache[key] ?: runCatching {
            val root = JSONObject(get(address, "/api/state"))
            val item = root.optJSONArray("channels")?.optJSONObject(channel) ?: JSONObject()
            Triple(item.optBoolean("scheduleActive"), item.optInt("scheduleOn", 420), item.optInt("scheduleOff", 1320))
        }.getOrDefault(Triple(false, 420, 1320))
        val next = Triple(enabled ?: old.first, onMinute ?: old.second, offMinute ?: old.third)
        scheduleCache[key] = next
        return request(address, "/api/schedule?ch=$channel&en=${if (next.first) 1 else 0}&on=${next.second}&off=${next.third}")
    }

    suspend fun readRelayStates(address: String): Result<List<Boolean?>> = withContext(Dispatchers.IO) {
        runCatching {
            val body = get(address, "/api/state")
            val root = JSONObject(body)
            val channels = root.optJSONArray("channels") ?: error("/api/state tidak memiliki channels")
            (0 until channels.length()).map { i ->
                val item = channels.opt(i)
                val raw = if (item is JSONObject) item.opt("relay") else item
                when (raw) { is Boolean -> raw; is Number -> raw.toInt() != 0; is String -> raw == "1" || raw.equals("on", true); else -> null }
            }
        }
    }


    suspend fun readAutomation(address: String, channel: Int): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(get(address, "/api/state"))
            val channels = root.optJSONArray("channels") ?: error("channels tidak tersedia")
            val item = channels.optJSONObject(channel) ?: error("channel tidak tersedia")
            listOf(if (item.optBoolean("scheduleActive")) "1" else "0",
                if (item.optBoolean("timerActive")) "1" else "0",
                (item.optLong("remainingMs") / 1000L).toString(), "0",
                item.optInt("scheduleOn", 420).toString(), item.optInt("scheduleOff", 1320).toString()).joinToString(",")
        }
    }

    private suspend fun request(address: String, path: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { get(address, path); Unit }
    }

    private fun get(address: String, path: String): String {
        val host = address.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        require(host.isNotBlank()) { "Alamat AP ESP32 belum diisi" }
        val connection = (URL("http://$host$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; connectTimeout = 2500; readTimeout = 2500; useCaches = false
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("ESP32 lokal HTTP $code: ${body.take(120)}")
            return body
        } finally { connection.disconnect() }
    }
}
