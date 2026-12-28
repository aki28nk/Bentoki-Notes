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
    val apkDownloadUrl: String = "",
    val checkedAtMs: Long = System.currentTimeMillis(),
    val source: String = "settings"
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
            title = "Release Polish, Verified Updates & GitHub Sync Ready",
            highlights = listOf(
                "Bumped release to v1.9.3 (Build 13) with clean, verified changelog history",
                "Verified in-app APK updater with ZIP/APK magic-byte & HTML rejection checks",
                "Full Super Share QR generator, CameraX scanner & Nearby Wi-Fi AirDrop animations",
                "Hardened Google Sign-In, Firebase Auth & App Check R8 keep rules",
                "Zero hardcoded secrets in source code or workflow files"
            )
        ),
        WhatsNewEntry(
            version = "v1.9.2",
            title = "Super Share QR, Nearby AirDrop & Verified In-App Updates",
            highlights = listOf(
                "Live QR code generator & share card plus real CameraX QR scanner with gallery fallback",
                "Real nearby Wi-Fi AirDrop discovery with two-way Accept/Decline & celebration animations",
                "Verified in-app APK downloader with ZIP/APK integrity check & Package Installer chooser",
                "Hardened Google Sign-In, Firebase Auth & App Check R8 keep rules",
                "Fixed non-APK HTML fallback handling and improved update version tracking"
            )
        ),
        WhatsNewEntry(
            version = "v1.9.1",
            title = "In-App APK Updater & Signing Consistency",
            highlights = listOf(
                "In-app APK streaming with live progress bar and Android Package Installer chooser",
                "Consistent signing verification and SHA-1 checks for smooth in-place updates",
                "Zero hardcoded secrets in source code; all keys kept safely enclosed"
            )
        ),
        WhatsNewEntry(
            version = "v1.5",
            title = "Real Cat Audio, Locked Stickers & Admin Accounts",
            highlights = listOf(
                "Synthesized formant cat sounds (Meow, Grrrr, Big Eye) on ASCII cat & mood tap",
                "Stickers stay locked in place after paste until you tap Move to reposition",
                "Admin Center account editor for all users (profile, @username, status & admin roles)"
            )
        ),
        WhatsNewEntry(
            version = "v1.4",
            title = "Cloud Sign-In & Slim Build",
            highlights = listOf(
                "Hardened Google Sign-In & Firebase initialization with R8 keep rules",
                "Seamless Guest-to-Cloud upgrade across Auth, Profile, and Social screens",
                "Slim under-5 MB APK with compressed visuals and 120Hz animations"
            )
        ),
        WhatsNewEntry(
            version = "v1.0",
            title = "Core Workspace & Collaboration",
            highlights = listOf(
                "Separate Social page with one-tap sharing of personal notes",
                "AI Translator for notes, selected text & voice notes (80+ languages)",
                "Voice Studio: all world languages + real voice note playback",
                "A4 Ruled & Unruled paper sheets with true Eraser Intensity & Redo",
                "Phone-style Settings hub with Developer Options & embedded Admin Center"
            )
        )
    )

    fun fromWhatsNewAnnouncement(announcement: com.example.data.WhatsNewAnnouncement?): AppUpdateInfo {
        if (announcement == null || announcement.version.isBlank()) {
            return AppUpdateInfo(
                currentVersion = BuildConfig.VERSION_NAME,
                latestVersion = BuildConfig.VERSION_NAME,
                releaseNotes = "You are on the latest Bentoki Notes version. New releases appear right here automatically.",
                downloadPageUrl = RELEASES_WEB_URL,
                hasUpdate = false,
                releaseTitle = "Up to Date",
                source = "settings"
            )
        }
        val cleanVer = announcement.version.trim().removePrefix("v").removePrefix("V").trim()
        val newer = isVersionNewer(cleanVer, BuildConfig.VERSION_NAME)
        val dateStr = announcement.updatedAt?.toDate()?.let {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(it)
        }.orEmpty()
        return AppUpdateInfo(
            currentVersion = BuildConfig.VERSION_NAME,
            latestVersion = cleanVer.ifBlank { BuildConfig.VERSION_NAME },
            releaseNotes = announcement.message.trim().ifBlank { "A new Bentoki Notes update is ready to install." },
            downloadPageUrl = RELEASES_WEB_URL,
            hasUpdate = newer,
            releaseTitle = announcement.title.trim().ifBlank { "Bentoki Notes Update" },
            publishedAt = dateStr,
            source = "settings"
        )
    }

    fun merge(github: AppUpdateInfo?, pushed: com.example.data.WhatsNewAnnouncement?): AppUpdateInfo {
        val pushedInfo = fromWhatsNewAnnouncement(pushed)
        if (github == null) return pushedInfo
        if (!pushedInfo.hasUpdate) return github
        if (!github.hasUpdate) {
            return pushedInfo.copy(
                downloadPageUrl = github.downloadPageUrl.ifBlank { RELEASES_WEB_URL },
                apkAssetName = github.apkAssetName,
                apkAssetSizeBytes = github.apkAssetSizeBytes,
                apkDownloadUrl = github.apkDownloadUrl
            )
        }
        val githubAhead = isVersionNewer(github.latestVersion, pushedInfo.latestVersion)
        val sameVersion = !githubAhead && !isVersionNewer(pushedInfo.latestVersion, github.latestVersion)
        return when {
            githubAhead -> github
            sameVersion -> pushedInfo.copy(
                downloadPageUrl = github.downloadPageUrl.ifBlank { RELEASES_WEB_URL },
                apkAssetName = github.apkAssetName,
                apkAssetSizeBytes = github.apkAssetSizeBytes,
                apkDownloadUrl = github.apkDownloadUrl,
                publishedAt = github.publishedAt.ifBlank { pushedInfo.publishedAt },
                source = "release+settings"
            )
            else -> pushedInfo.copy(
                downloadPageUrl = github.downloadPageUrl.ifBlank { RELEASES_WEB_URL }
            )
        }
    }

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
        var apkDownloadUrl = ""
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkName = name
                    apkSize = asset.optLong("size", 0L)
                    val candidateUrl = asset.optString("browser_download_url", "")
                    if (candidateUrl.startsWith("https://github.com/") || candidateUrl.startsWith("https://objects.githubusercontent.com/")) {
                        apkDownloadUrl = candidateUrl
                    }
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
                apkAssetSizeBytes = apkSize,
                apkDownloadUrl = apkDownloadUrl,
                source = "github_release"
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
