package com.nrfw.countdownwidget

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
    val apkSha256: String
)

sealed class UpdateCheckResult {
    data class Available(val release: AppReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Failed(val reason: String) : UpdateCheckResult()
}

object AppUpdateChecker {
    private const val PREF_NAME = "nrfw_widget_prefs"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/Venompool888/nrfw-countdown-widget/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/Venompool888/nrfw-countdown-widget/releases"

    const val AUTO_CHECK_INTERVAL_MS = 12L * 60L * 60_000L
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_API_BYTES = 128 * 1024
    private const val MAX_APK_BYTES = 100L * 1024L * 1024L
    private const val MAX_REDIRECTS = 5

    private const val KEY_LAST_CHECK_MS = "appUpdateLastCheckMs"
    private const val KEY_ETAG = "appUpdateEtag"
    private const val KEY_DISMISSED_TAG = "appUpdateDismissedTag"
    private const val KEY_TAG = "appUpdateTag"
    private const val KEY_VERSION = "appUpdateVersion"
    private const val KEY_TITLE = "appUpdateTitle"
    private const val KEY_NOTES = "appUpdateNotes"
    private const val KEY_HTML_URL = "appUpdateHtmlUrl"
    private const val KEY_APK_URL = "appUpdateApkUrl"
    private const val KEY_APK_NAME = "appUpdateApkName"
    private const val KEY_APK_SIZE = "appUpdateApkSize"
    private const val KEY_APK_SHA256 = "appUpdateApkSha256"

    fun currentVersionName(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.trim()?.ifEmpty { "1.2.0" } ?: "1.2.0"
        }.getOrDefault("1.2.0")
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val currentParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.').map { seg ->
            seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun shouldAutoCheck(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val lastCheck = sp.getLong(KEY_LAST_CHECK_MS, 0L)
        return nowMs - lastCheck >= AUTO_CHECK_INTERVAL_MS
    }

    fun isUpdateDismissed(context: Context, tagName: String): Boolean {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getString(KEY_DISMISSED_TAG, "") == tagName
    }

    fun dismissUpdate(context: Context, tagName: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISMISSED_TAG, tagName)
            .apply()
    }

    fun loadCachedRelease(context: Context): AppReleaseInfo? {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val tag = sp.getString(KEY_TAG, "")?.trim().orEmpty()
        val version = sp.getString(KEY_VERSION, "")?.trim().orEmpty()
        if (tag.isEmpty() || version.isEmpty()) return null
        return AppReleaseInfo(
            tagName = tag,
            versionName = version,
            releaseTitle = sp.getString(KEY_TITLE, "") ?: "",
            releaseNotes = sp.getString(KEY_NOTES, "") ?: "",
            htmlUrl = sp.getString(KEY_HTML_URL, RELEASES_PAGE_URL) ?: RELEASES_PAGE_URL,
            apkUrl = sp.getString(KEY_APK_URL, "") ?: "",
            apkName = sp.getString(KEY_APK_NAME, "") ?: "",
            apkSizeBytes = sp.getLong(KEY_APK_SIZE, 0L),
            apkSha256 = sp.getString(KEY_APK_SHA256, "") ?: ""
        )
    }

    fun checkForUpdate(context: Context, force: Boolean): UpdateCheckResult {
        var conn: HttpURLConnection? = null
        return try {
            val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val currentVersion = currentVersionName(context)
            val cached = loadCachedRelease(context)
            val cachedEtag = sp.getString(KEY_ETAG, "")?.trim().orEmpty()

            val url = URL(LATEST_RELEASE_API)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "NRFW-CountdownWidget/$currentVersion")
                if (!force && cachedEtag.isNotEmpty() && cached != null) {
                    setRequestProperty("If-None-Match", cachedEtag)
                }
            }

            val nowMs = System.currentTimeMillis()
            when (val code = conn.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> {
                    sp.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()
                    if (cached != null && isNewerVersion(cached.versionName, currentVersion)) {
                        UpdateCheckResult.Available(cached)
                    } else {
                        UpdateCheckResult.UpToDate(currentVersion)
                    }
                }
                HttpURLConnection.HTTP_OK -> {
                    val body = readBoundedUtf8(conn, MAX_API_BYTES)
                    val parsed = parseLatestRelease(body)
                        ?: return UpdateCheckResult.Failed("Invalid release metadata")
                    saveCachedRelease(context, parsed, conn.getHeaderField("ETag")?.trim(), nowMs)
                    if (isNewerVersion(parsed.versionName, currentVersion)) {
                        UpdateCheckResult.Available(parsed)
                    } else {
                        UpdateCheckResult.UpToDate(currentVersion)
                    }
                }
                else -> UpdateCheckResult.Failed("HTTP $code")
            }
        } catch (t: Throwable) {
            UpdateCheckResult.Failed(t.message ?: t.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    fun parseLatestRelease(raw: String): AppReleaseInfo? = runCatching {
        val obj = JSONObject(raw)
        if (obj.optBoolean("draft", false) || obj.optBoolean("prerelease", false)) {
            return@runCatching null
        }
        val tagName = obj.optString("tag_name", "").trim().take(48)
        if (tagName.isEmpty() || tagName.none { it.isDigit() }) {
            return@runCatching null
        }
        val versionName = tagName.removePrefix("v").removePrefix("V")
        val releaseTitle = obj.optString("name", tagName).trim().ifEmpty { tagName }.take(120)
        val releaseNotes = obj.optString("body", "").trim().take(2000)
        val rawHtmlUrl = obj.optString("html_url", RELEASES_PAGE_URL).trim()
        val htmlUrl = if (isAllowedHttpsUrlString(rawHtmlUrl)) rawHtmlUrl else RELEASES_PAGE_URL

        var fallbackApk: ApkAsset? = null
        var preferredApk: ApkAsset? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "").trim()
                val dlUrl = asset.optString("browser_download_url", "").trim()
                if (!name.lowercase(Locale.US).endsWith(".apk")) continue
                if (!isAllowedHttpsUrlString(dlUrl)) continue

                val rawDigest = asset.optString("digest", "").trim()
                val sha256 = rawDigest
                    .removePrefix("sha256:")
                    .removePrefix("SHA256:")
                    .trim()
                    .lowercase(Locale.US)
                    .takeIf { d -> d.length == 64 && d.all { it in '0'..'9' || it in 'a'..'f' } }
                    ?: ""

                val item = ApkAsset(
                    name = name,
                    url = dlUrl,
                    sizeBytes = asset.optLong("size", 0L),
                    sha256 = sha256
                )
                if (fallbackApk == null) fallbackApk = item
                if (preferredApk == null && !name.lowercase(Locale.US).contains("debug")) {
                    preferredApk = item
                }
            }
        }
        val chosenApk = preferredApk ?: fallbackApk

        AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            releaseTitle = releaseTitle,
            releaseNotes = releaseNotes,
            htmlUrl = htmlUrl,
            apkUrl = chosenApk?.url ?: "",
            apkName = chosenApk?.name ?: "NRFW-Countdown-Widget-$tagName.apk",
            apkSizeBytes = chosenApk?.sizeBytes ?: 0L,
            apkSha256 = chosenApk?.sha256 ?: ""
        )
    }.getOrNull()

    fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = runCatching {
        if (release.apkUrl.isBlank()) {
            throw IOException("Missing APK asset URL")
        }
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old ->
            runCatching { old.delete() }
        }

        val tempFile = File(updatesDir, "download.apk.part")
        var currentUrl = URL(release.apkUrl)
        var conn: HttpURLConnection? = null
        try {
            var hop = 0
            while (true) {
                if (!isAllowedGitHubUrl(currentUrl)) {
                    throw IOException("Untrusted download host: ${currentUrl.host}")
                }
                conn?.disconnect()
                conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "NRFW-CountdownWidget/${currentVersionName(context)}")
                }
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER ||
                    code == 307 ||
                    code == 308
                ) {
                    if (hop >= MAX_REDIRECTS) {
                        throw IOException("Too many redirects")
                    }
                    val location = conn.getHeaderField("Location")
                        ?: throw IOException("Missing redirect location")
                    currentUrl = URL(currentUrl, location)
                    hop++
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IOException("HTTP $code")
                }
                break
            }

            val expectedTotal = conn!!.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            if (expectedTotal > MAX_APK_BYTES) {
                throw IOException("APK exceeds maximum size limit")
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReportedPct = -1
            conn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        downloaded += read
                        if (downloaded > MAX_APK_BYTES) {
                            throw IOException("APK exceeded $MAX_APK_BYTES bytes")
                        }
                        output.write(buf, 0, read)
                        digest.update(buf, 0, read)
                        if (expectedTotal > 0L) {
                            val pct = ((downloaded * 100L) / expectedTotal).toInt().coerceIn(0, 100)
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.fd.sync()
                }
            }

            if (release.apkSha256.isNotBlank()) {
                val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualSha.equals(release.apkSha256, ignoreCase = true)) {
                    runCatching { tempFile.delete() }
                    throw IOException("SHA-256 verification failed")
                }
            }

            val safeName = release.apkName
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "NRFW-Countdown-Widget-${release.versionName}.apk" }
                .let { if (it.lowercase(Locale.US).endsWith(".apk")) it else "$it.apk" }
            val finalFile = File(updatesDir, safeName)
            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(100)
            finalFile
        } catch (t: Throwable) {
            runCatching { tempFile.delete() }
            throw t
        } finally {
            conn?.disconnect()
        }
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private data class ApkAsset(
        val name: String,
        val url: String,
        val sizeBytes: Long,
        val sha256: String
    )

    private fun saveCachedRelease(
        context: Context,
        release: AppReleaseInfo,
        etag: String?,
        nowMs: Long
    ) {
        val edit = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putLong(KEY_LAST_CHECK_MS, nowMs)
            .putString(KEY_TAG, release.tagName)
            .putString(KEY_VERSION, release.versionName)
            .putString(KEY_TITLE, release.releaseTitle)
            .putString(KEY_NOTES, release.releaseNotes)
            .putString(KEY_HTML_URL, release.htmlUrl)
            .putString(KEY_APK_URL, release.apkUrl)
            .putString(KEY_APK_NAME, release.apkName)
            .putLong(KEY_APK_SIZE, release.apkSizeBytes)
            .putString(KEY_APK_SHA256, release.apkSha256)
        if (!etag.isNullOrBlank()) {
            edit.putString(KEY_ETAG, etag)
        }
        edit.apply()
    }

    private fun isAllowedHttpsUrlString(raw: String): Boolean {
        return runCatching { isAllowedGitHubUrl(URL(raw)) }.getOrDefault(false)
    }

    private fun isAllowedGitHubUrl(url: URL): Boolean {
        if (!url.protocol.equals("https", ignoreCase = true)) return false
        val host = url.host.lowercase(Locale.US)
        return host == "github.com" ||
            host.endsWith(".github.com") ||
            host.endsWith(".githubusercontent.com")
    }

    @Throws(IOException::class)
    private fun readBoundedUtf8(conn: HttpURLConnection, maxBytes: Int): String {
        conn.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                total += read
                if (total > maxBytes) {
                    throw IOException("Response exceeds $maxBytes bytes")
                }
                out.write(buf, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }
}
