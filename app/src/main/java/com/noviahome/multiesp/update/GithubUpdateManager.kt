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

data class GithubRelease(
    val tagName: String,
    val releaseName: String,
    val notes: String,
    val publishedAt: String,
    val releaseUrl: String,
    val apkUrl: String?
)

/** Pemeriksa rilis resmi GitHub. Tidak memerlukan token untuk repository publik. */
object GithubUpdateManager {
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
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    val name = asset.optString("name")
                    val url = asset.optString("browser_download_url")
                    if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://github.com/", ignoreCase = true)) {
                        apkUrl = url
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
                apkUrl = apkUrl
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
