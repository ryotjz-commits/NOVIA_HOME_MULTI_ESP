package com.noviahome.multiesp.update

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class GithubRelease(
    val tagName: String,
    val releaseName: String,
    val notes: String,
    val publishedAt: String,
    val releaseUrl: String,
    val apkUrl: String?,
    val apkSha256: String?
)

/** Pemeriksa rilis resmi GitHub. Tidak memerlukan token untuk repository publik. */
object GithubUpdateManager {
    private const val PREFS = "n2_update_state_v1"
    private const val KEY_DOWNLOAD_ID = "download_id"
    private const val KEY_EXPECTED_SHA256 = "expected_sha256"

    /** Persist download identity so a recreated Activity can still verify the completed APK. */
    fun savePendingDownload(context: Context, id: Long, expectedSha256: String) {
        require(id > 0) { "ID unduhan tidak valid." }
        require(expectedSha256.matches(Regex("[a-fA-F0-9]{64}"))) { "SHA-256 tidak valid." }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_DOWNLOAD_ID, id)
            .putString(KEY_EXPECTED_SHA256, expectedSha256.lowercase())
            .apply()
    }

    fun pendingDownloadId(context: Context): Long? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getLong(KEY_DOWNLOAD_ID, -1L).takeIf { it > 0 }

    fun pendingExpectedSha256(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY_EXPECTED_SHA256, null)

    fun clearPendingDownload(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_DOWNLOAD_ID).remove(KEY_EXPECTED_SHA256).apply()
    }

    /** Basic safe presentation cleanup for GitHub's Markdown release notes. */
    fun cleanReleaseNotes(markdown: String): String = markdown
        .replace(Regex("(?m)^#{1,6}\\s*"), "")
        .replace(Regex("\\[([^]]+)]\\((https?://[^)]+)\\)"), "${'$'}1 — ${'$'}2")
        .replace(Regex("\\*\\*(.*?)\\*\\*"), "${'$'}1")
        .replace(Regex("(?m)^[-*]\\s+"), "• ")
        .trim()

    const val OWNER = "ryotjz-commits"
    const val REPOSITORY = "NOVIA_HOME_MULTI_ESP"
    private const val RELEASE_API = "https://api.github.com/repos/$OWNER/$REPOSITORY/releases/latest"

    suspend fun checkLatest(): GithubRelease = withContext(Dispatchers.IO) {
        val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "N2-IOT-Android-Updater")
            instanceFollowRedirects = true
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IllegalStateException(when (code) {
                    404 -> "Belum ada GitHub Release stabil. Buat Release terlebih dahulu."
                    403, 429 -> "Batas permintaan GitHub tercapai. Coba beberapa saat lagi."
                    else -> "GitHub mengembalikan HTTP $code ${detail.take(180)}".trim()
                })
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name").trim()
            require(tag.isNotBlank()) { "Tag versi pada GitHub kosong." }
            val htmlUrl = json.optString("html_url")
            require(htmlUrl.startsWith("https://github.com/", ignoreCase = true)) { "Alamat release GitHub tidak valid." }
            val assets = json.optJSONArray("assets")
            var apkUrl: String? = null
            var apkSha256: String? = null
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://github.com/", ignoreCase = true)) {
                        apkUrl = url
                        apkSha256 = asset.optString("digest").removePrefix("sha256:").takeIf { it.matches(Regex("[a-fA-F0-9]{64}")) }
                        break
                    }
                }
            }
            GithubRelease(
                tagName = tag,
                releaseName = json.optString("name").ifBlank { tag },
                notes = json.optString("body").ifBlank { "Tidak ada catatan perubahan." },
                publishedAt = json.optString("published_at"),
                releaseUrl = htmlUrl,
                apkUrl = apkUrl,
                apkSha256 = apkSha256
            )
        } finally {
            connection.disconnect()
        }
    }

    fun isNewer(remoteTag: String, localVersion: String): Boolean {
        fun parts(value: String): List<Int> = value.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-').substringBefore('+').split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val remote = parts(remoteTag)
        val local = parts(localVersion)
        for (index in 0 until maxOf(remote.size, local.size)) {
            val r = remote.getOrElse(index) { 0 }
            val l = local.getOrElse(index) { 0 }
            if (r != l) return r > l
        }
        return false
    }


    /** Verifies the downloaded APK against GitHub's SHA-256 asset digest before installation. */
    fun verifyDownloadedApk(context: Context, uri: Uri, expectedSha256: String?) {
        val expected = expectedSha256?.lowercase()?.takeIf { it.matches(Regex("[a-f0-9]{64}")) }
            ?: error("GitHub Release belum menyediakan SHA-256 APK. Demi keamanan, pemasangan otomatis dibatalkan.")
        val digest = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        } ?: error("File APK hasil unduhan tidak dapat dibaca.")
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        require(actual == expected) { "Checksum APK tidak cocok. File mungkin rusak atau berubah; pemasangan dibatalkan." }
    }

    fun enqueueApkDownload(context: Context, release: GithubRelease): Long {
        val url = release.apkUrl ?: error("APK belum dilampirkan pada GitHub Release.")
        val uri = Uri.parse(url)
        require(uri.scheme == "https" && uri.host == "github.com") { "Sumber APK tidak tepercaya." }
        val request = DownloadManager.Request(uri)
            .setTitle("Pembaruan N2 IOT ${release.tagName}")
            .setDescription("Mengunduh APK resmi dari GitHub")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "N2-IOT-${release.tagName}.apk")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }
}
