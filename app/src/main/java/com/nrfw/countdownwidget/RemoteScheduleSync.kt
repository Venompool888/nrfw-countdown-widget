package com.nrfw.countdownwidget

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

data class RemoteScheduleData(
    val revision: Int,
    val updatedAt: String,
    val ev1LabelZh: String,
    val ev1LabelEn: String,
    val ev1Sub: String,
    val ev1EpochMs: Long,
    val ev2LabelZh: String,
    val ev2LabelEn: String,
    val ev2Sub: String,
    val ev2EpochMs: Long
)

sealed class ScheduleSyncResult {
    data class Updated(val revision: Int) : ScheduleSyncResult()
    data class UpToDate(val revision: Int) : ScheduleSyncResult()
    data object SkippedCustomized : ScheduleSyncResult()
    data class Failed(val reason: String) : ScheduleSyncResult()
}

object RemoteScheduleSync {
    private const val PRIMARY_URL =
        "https://raw.githubusercontent.com/Venompool888/nrfw-countdown-widget/main/schedule.json"
    private const val MIRROR_URL =
        "https://cdn.jsdelivr.net/gh/Venompool888/nrfw-countdown-widget@main/schedule.json"

    const val FOREGROUND_THROTTLE_MS = 15L * 60_000L
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_PAYLOAD_BYTES = 32 * 1024

    private val MIN_VALID_EPOCH_MS = Instant.parse("2024-01-01T00:00:00Z").toEpochMilli()
    private val MAX_VALID_EPOCH_MS = Instant.parse("2100-01-01T00:00:00Z").toEpochMilli()

    fun parseScheduleJson(raw: String): RemoteScheduleData? = runCatching {
        val obj = JSONObject(raw)
        if (obj.optInt("schemaVersion", -1) != 1) return@runCatching null
        val revision = obj.optInt("revision", 0)
        if (revision < 1) return@runCatching null

        val updatedAt = obj.optString("updatedAt", "").trim().take(40)
        val events = obj.optJSONObject("events") ?: return@runCatching null
        val ev1 = events.optJSONObject("ev1") ?: return@runCatching null
        val ev2 = events.optJSONObject("ev2") ?: return@runCatching null

        val ev1Epoch = parseEventEpoch(ev1) ?: return@runCatching null
        val ev2Epoch = parseEventEpoch(ev2) ?: return@runCatching null

        RemoteScheduleData(
            revision = revision,
            updatedAt = updatedAt,
            ev1LabelZh = sanitizeText(ev1.optString("labelZh", ""), "公测更新"),
            ev1LabelEn = sanitizeText(ev1.optString("labelEn", ""), "Open Beta"),
            ev1Sub = sanitizeText(ev1.optString("sub", ""), "OPEN BETA"),
            ev1EpochMs = ev1Epoch,
            ev2LabelZh = sanitizeText(ev2.optString("labelZh", ""), "正式版 1.0"),
            ev2LabelEn = sanitizeText(ev2.optString("labelEn", ""), "Version 1.0"),
            ev2Sub = sanitizeText(ev2.optString("sub", ""), "FULL RELEASE"),
            ev2EpochMs = ev2Epoch
        )
    }.getOrNull()

    fun syncNow(context: Context, force: Boolean): ScheduleSyncResult {
        return try {
            val cfg = WidgetPrefs.load(context)
            val remote = WidgetPrefs.loadRemoteState(context)

            if (!force &&
                cfg.ev1TimeCustomized &&
                cfg.ev2TimeCustomized &&
                cfg.ev1TextCustomized &&
                cfg.ev2TextCustomized
            ) {
                return ScheduleSyncResult.SkippedCustomized
            }

            val ifNoneMatch = if (!force && remote.etag.isNotBlank() && remote.revision > 0) {
                remote.etag
            } else {
                null
            }

            var lastError = "unavailable"
            when (val primary = fetchAndParse(PRIMARY_URL, ifNoneMatch)) {
                is FetchOutcome.NotModified -> {
                    WidgetPrefs.markRemoteChecked(context)
                    return ScheduleSyncResult.UpToDate(remote.revision)
                }
                is FetchOutcome.Success -> {
                    val changed = WidgetPrefs.applyRemoteSchedule(context, primary.data, primary.etag)
                    return if (changed) {
                        ScheduleSyncResult.Updated(primary.data.revision)
                    } else {
                        ScheduleSyncResult.UpToDate(primary.data.revision)
                    }
                }
                is FetchOutcome.Error -> {
                    lastError = primary.reason
                }
            }

            when (val mirror = fetchAndParse(MIRROR_URL, ifNoneMatch = null)) {
                is FetchOutcome.NotModified -> {
                    WidgetPrefs.markRemoteChecked(context)
                    ScheduleSyncResult.UpToDate(remote.revision)
                }
                is FetchOutcome.Success -> {
                    val changed = WidgetPrefs.applyRemoteSchedule(context, mirror.data, etag = null)
                    if (changed) {
                        ScheduleSyncResult.Updated(mirror.data.revision)
                    } else {
                        ScheduleSyncResult.UpToDate(mirror.data.revision)
                    }
                }
                is FetchOutcome.Error -> ScheduleSyncResult.Failed(lastError.ifBlank { mirror.reason })
            }
        } catch (t: Throwable) {
            ScheduleSyncResult.Failed(t.message ?: t.javaClass.simpleName)
        }
    }

    private fun parseEventEpoch(evObj: JSONObject): Long? {
        val targetUtc = evObj.optString("targetUtc", "").trim()
        val fromIso = if (targetUtc.isNotEmpty()) {
            runCatching { Instant.parse(targetUtc).toEpochMilli() }.getOrNull()
        } else {
            null
        }
        val epochMs = fromIso ?: evObj.optLong("targetEpochMs", -1L).takeIf { it > 0L } ?: return null
        return epochMs.takeIf { it in MIN_VALID_EPOCH_MS..MAX_VALID_EPOCH_MS }
    }

    private fun sanitizeText(raw: String, fallback: String): String {
        val cleaned = raw.trim().take(40)
        return cleaned.ifEmpty { fallback }
    }

    private sealed class FetchOutcome {
        data object NotModified : FetchOutcome()
        data class Success(val data: RemoteScheduleData, val etag: String?) : FetchOutcome()
        data class Error(val reason: String) : FetchOutcome()
    }

    private fun fetchAndParse(urlStr: String, ifNoneMatch: String?): FetchOutcome {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            if (!url.protocol.equals("https", ignoreCase = true)) {
                return FetchOutcome.Error("HTTPS required")
            }
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "NRFW-CountdownWidget/1.1.0")
                if (!ifNoneMatch.isNullOrBlank()) {
                    setRequestProperty("If-None-Match", ifNoneMatch)
                }
            }

            when (val code = conn.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> FetchOutcome.NotModified
                HttpURLConnection.HTTP_OK -> {
                    val body = readBoundedUtf8(conn)
                    val parsed = parseScheduleJson(body)
                        ?: return FetchOutcome.Error("Invalid schedule schema")
                    FetchOutcome.Success(parsed, conn.getHeaderField("ETag")?.trim())
                }
                else -> FetchOutcome.Error("HTTP $code")
            }
        } catch (t: Throwable) {
            FetchOutcome.Error(t.message ?: t.javaClass.simpleName)
        } finally {
            conn?.disconnect()
        }
    }

    @Throws(IOException::class)
    private fun readBoundedUtf8(conn: HttpURLConnection): String {
        conn.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_PAYLOAD_BYTES) {
                    throw IOException("Schedule payload exceeds $MAX_PAYLOAD_BYTES bytes")
                }
                out.write(buf, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }
}
