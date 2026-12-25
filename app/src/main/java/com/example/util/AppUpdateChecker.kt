package com.example.util

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String,
    val downloadPageUrl: String,
    val hasUpdate: Boolean,
    val releaseTitle: String = "",
    val publishedAt: String = "",
    val apkAssetName: String = "",
    val apkAssetSizeBytes: Long = 0L,
    val checkedAtMs: Long = System.currentTimeMillis()
) {
    fun formattedApkSize(): String? {
        if (apkAssetSizeBytes <= 0L) return null
        val mb = apkAssetSizeBytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format("%.1f MB", mb) else "${(apkAssetSizeBytes / 1024L).coerceAtLeast(1L)} KB"
    }
}

data class WhatsNewEntry(
    val version: String,
    val title: String,
    val highlights: List<String>
)

object AppUpdateChecker {
    private const val RELEASES_API_URL =
        "https://api.github.com/repos/aki28nk/Bentoki-Notes/releases/latest"
    private const val RELEASES_WEB_URL =
        "https://github.com/aki28nk/Bentoki-Notes/releases"

    val BUILT_IN_WHATS_NEW: List<WhatsNewEntry> = listOf(
        WhatsNewEntry(
            version = "v${BuildConfig.VERSION_NAME}",
            title = "Latest Bentoki Notes Release",
            highlights = listOf(
                "Separate Social page with one-tap sharing of personal notes",
                "AI Translator for notes, selected text & voice notes (80+ languages)",
                "Voice Studio: all world languages + real voice note playback",
                "A4 Ruled & Unruled paper sheets with true Eraser Intensity & Redo",
                "Focus blur on text selection, inline task renaming & live cross-device sync",
                "Admin Center with secret code sharing, What's New & auto update check"
            )
        ),
        WhatsNewEntry(
            version = "v1.0-polish",
            title = "Design & Brand Refresh",
            highlights = listOf(
                "Minimalist Bentoki 'b' launcher icon & launch screen",
                "White default frosted glass with Grey/White/Black color options",
                "Crop & Rotate photo editor, font selector & auto-hiding text size slider",
                "Pinned Back button inside Settings & smoother Thanos trash animation"
            )
        )
    )

    suspend fun checkLatestRelease(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        val primary = fetchReleaseJson(RELEASES_API_URL)
        val json = if (primary != null) {
            primary
        } else {
            val listConn = try {
                (URL("https://api.github.com/repos/aki28nk/Bentoki-Notes/releases?per_page=5").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "BentokiNotes/${BuildConfig.VERSION_NAME}")
                }
            } catch (e: Exception) {
                return@withContext Result.failure(e)
            }
            try {
                if (listConn.responseCode == 404) {
                    return@withContext Result.success(
                        AppUpdateInfo(
                            currentVersion = BuildConfig.VERSION_NAME,
                            latestVersion = BuildConfig.VERSION_NAME,
                            releaseNotes = "No published GitHub release yet. You are running the latest installed build.",
                            downloadPageUrl = RELEASES_WEB_URL,
                            hasUpdate = false
                        )
                    )
                }
                if (listConn.responseCode !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Update check unavailable (HTTP ${listConn.responseCode})"))
                }
                val body = listConn.inputStream.bufferedReader().use { it.readText() }
                val arr = org.json.JSONArray(body)
                if (arr.length() == 0) {
                    return@withContext Result.success(
                        AppUpdateInfo(
                            currentVersion = BuildConfig.VERSION_NAME,
                            latestVersion = BuildConfig.VERSION_NAME,
                            releaseNotes = "No published GitHub release yet. You are running the latest installed build.",
                            downloadPageUrl = RELEASES_WEB_URL,
                            hasUpdate = false
                        )
                    )
                }
                var best: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (!obj.optBoolean("draft", false)) {
                        best = obj
                        break
                    }
                }
                best ?: return@withContext Result.success(
                    AppUpdateInfo(
                        currentVersion = BuildConfig.VERSION_NAME,
                        latestVersion = BuildConfig.VERSION_NAME,
                        releaseNotes = "No published GitHub release yet.",
                        downloadPageUrl = RELEASES_WEB_URL,
                        hasUpdate = false
                    )
                )
            } finally {
                listConn.disconnect()
            }
        }

        val rawTag = json.optString("tag_name", BuildConfig.VERSION_NAME)
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .trim()
        val htmlUrl = json.optString("html_url", RELEASES_WEB_URL).let {
            if (it.startsWith("https://github.com/")) it else RELEASES_WEB_URL
        }
        val notes = json.optString("body", "").trim().take(1200)
        val releaseTitle = json.optString("name", "").trim()
        val publishedDate = json.optString("published_at", "").take(10)

        var apkName = ""
        var apkSize = 0L
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkName = name
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        val newer = isVersionNewer(rawTag, BuildConfig.VERSION_NAME)
        Result.success(
            AppUpdateInfo(
                currentVersion = BuildConfig.VERSION_NAME,
                latestVersion = rawTag.ifBlank { BuildConfig.VERSION_NAME },
                releaseNotes = notes.ifBlank { "New improvements and fixes are available." },
                downloadPageUrl = htmlUrl,
                hasUpdate = newer,
                releaseTitle = releaseTitle,
                publishedAt = publishedDate,
                apkAssetName = apkName,
                apkAssetSizeBytes = apkSize
            )
        )
    }

    private fun fetchReleaseJson(urlString: String): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BentokiNotes/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(body)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun isVersionNewer(candidate: String, current: String): Boolean {
        val cleanCand = candidate.trim().removePrefix("v").removePrefix("V")
        val cleanCur = current.trim().removePrefix("v").removePrefix("V")
        val cParts = Regex("\\d+").findAll(cleanCand).mapNotNull { it.value.toIntOrNull() }.toList()
        val curParts = Regex("\\d+").findAll(cleanCur).mapNotNull { it.value.toIntOrNull() }.toList()
        if (cParts.isEmpty() || curParts.isEmpty()) return false
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val c = cParts.getOrElse(i) { 0 }
            val cur = curParts.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        return false
    }
}
