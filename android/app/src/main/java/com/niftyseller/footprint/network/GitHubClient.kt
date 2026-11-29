package com.niftyseller.footprint.network

import com.niftyseller.footprint.config.AppConfig
import com.niftyseller.footprint.model.DailyRelease
import com.niftyseller.footprint.model.ReleaseAsset
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

class GitHubClient {
    fun listStage1Releases(): List<DailyRelease> {
        val url = URL("https://api.github.com/repos/${AppConfig.REPO_OWNER}/${AppConfig.REPO_NAME}/releases?per_page=100")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = AppConfig.CONNECT_TIMEOUT_MS
            readTimeout = 30_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "NiftySellerFootprint/0.3")
        }
        try {
            if (conn.responseCode != 200) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(300)
                throw IOException("GitHub API ${conn.responseCode}: $err")
            }
            val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            return (0 until arr.length()).mapNotNull { i ->
                val release = arr.getJSONObject(i)
                val tag = release.optString("tag_name")
                if (!tag.startsWith(AppConfig.RELEASE_TAG_PREFIX)) return@mapNotNull null
                val date = runCatching { LocalDate.parse(tag.removePrefix(AppConfig.RELEASE_TAG_PREFIX)) }.getOrNull()
                    ?: return@mapNotNull null
                val assetsJson = release.optJSONArray("assets") ?: JSONArray()
                val assets = (0 until assetsJson.length()).map { j ->
                    val asset = assetsJson.getJSONObject(j)
                    ReleaseAsset(asset.optString("name"), asset.optLong("size", -1L), asset.optString("browser_download_url"))
                }
                DailyRelease(date, tag, assets)
            }.sortedBy { it.date }
        } finally {
            conn.disconnect()
        }
    }

    fun downloadAsset(urlStr: String): ByteArray {
        val url = URL(urlStr)
        require(url.protocol == "https" && url.host in setOf("github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com")) {
            "Unexpected GitHub asset host: ${url.host}"
        }
        val conn = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = AppConfig.CONNECT_TIMEOUT_MS
            readTimeout = AppConfig.READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "NiftySellerFootprint/0.3")
        }
        try {
            if (conn.responseCode !in 200..299) throw IOException("Asset HTTP ${conn.responseCode}")
            if (conn.contentLengthLong > AppConfig.MAX_ASSET_BYTES) throw IOException("Asset exceeds size limit")
            val output = ByteArrayOutputStream()
            conn.inputStream.use { input ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > AppConfig.MAX_ASSET_BYTES) throw IOException("Asset exceeds size limit")
                    output.write(buffer, 0, count)
                }
            }
            return output.toByteArray()
        } finally {
            conn.disconnect()
        }
    }
}
