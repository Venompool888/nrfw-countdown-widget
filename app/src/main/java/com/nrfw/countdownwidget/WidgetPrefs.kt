package com.nrfw.countdownwidget

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import java.util.Calendar
import java.util.TimeZone

enum class AppLang(val tag: String) {
    EN("en"),
    ZH("zh");

    companion object {
        fun fromTag(tag: String?): AppLang? = when {
            tag.isNullOrBlank() -> null
            tag.lowercase().startsWith("zh") -> ZH
            tag.lowercase().startsWith("en") -> EN
            else -> null
        }
    }
}

enum class ArtStyle(val id: String, val label: String) {
    SCULPTED("sculpted", "圣涡 · 千手浮雕"),
    CRIMSON("crimson", "血幕 · 油画长卷"),
    CATHEDRAL("cathedral", "圣堂 · 无框悬浮"),
    MANUSCRIPT("manuscript", "古卷 · 双生圣谕");

    companion object {
        fun fromId(id: String?): ArtStyle = entries.firstOrNull { it.id == id } ?: SCULPTED
    }
}

enum class HeaderStyle(val id: String, val label: String, val labelEn: String) {
    EN_FORGED("en-forged", "锻金英文 · 自适应尺寸", "Forged English · Adaptive"),
    CN_FORGED("cn-forged", "锻金中文「恶意不息」· 自适应", "Forged Chinese · Adaptive"),
    BILINGUAL_FORGED("bilingual-forged", "双语合璧「恶意不息 · NRFTW」", "Bilingual Lockup · CN + EN"),
    EN_COMPACT("en-compact", "双行锻金英文 · 紧凑徽标", "Forged English · Compact Stack"),
    BREACH_LOGO("breach-logo", "官方金剑原标", "Official Golden Blade Logo"),
    TOGETHER_LOGO("together-logo", "Steam 双人版烟雾徽标", "Steam Together Smoke Crest"),
    MINIMAL("minimal", "极简无标题（最大倒计时）", "Minimal (No Header)");

    fun displayLabel(lang: AppLang): String = if (lang == AppLang.ZH) label else labelEn

    companion object {
        fun fromId(id: String?): HeaderStyle = when (id) {
            "wide-1line", "wide-2line", "wide-inline" -> EN_FORGED
            "cn-gold" -> CN_FORGED
            else -> entries.firstOrNull { it.id == id } ?: EN_FORGED
        }
    }
}

enum class ColonStyle(val id: String, val label: String) {
    COLON("colon", "冒号分隔 (:)"),
    RUBY("ruby", "赤金星点 (·)"),
    HAN("han", "中文单位 (时 分)");

    companion object {
        fun fromId(id: String?): ColonStyle = entries.firstOrNull { it.id == id } ?: COLON
    }
}

enum class WidgetSize(val id: String, val widthPx: Int, val heightPx: Int) {
    SIZE_4X2("4x2", 984, 504),
    SIZE_4X3("4x3", 984, 804),
    SIZE_4X1("4x1", 984, 224),
    SIZE_2X2("2x2", 588, 588);

    companion object {
        fun fromId(id: String?): WidgetSize = entries.firstOrNull { it.id == id } ?: SIZE_4X2
    }
}

data class ActiveEventDisplay(
    val label: String,
    val sub: String,
    val targetMs: Long,
    val isEndPhase: Boolean
)

data class WidgetConfig(
    val appLang: AppLang,
    val artStyle: ArtStyle,
    val headerStyle: HeaderStyle,
    val compact2x2Minimal: Boolean,
    val iconFile: String,
    val numFont: String,
    val colonStyle: ColonStyle,
    val goldTexture: Boolean,
    val ev1Label: String,
    val ev1Sub: String,
    val ev1EpochMs: Long,
    val ev2Label: String,
    val ev2Sub: String,
    val ev2EpochMs: Long,
    val ev1TimeCustomized: Boolean = false,
    val ev2TimeCustomized: Boolean = false,
    val ev1TextCustomized: Boolean = false,
    val ev2TextCustomized: Boolean = false,
    val ev1EndLabel: String = "Beta Ends",
    val ev1EndSub: String = "BETA CLOSES",
    val ev1EndEpochMs: Long = WidgetPrefs.defaultEv1EndMs(),
    val ev1EndTimeCustomized: Boolean = false
) {
    fun activeEv1(nowMs: Long = System.currentTimeMillis()): ActiveEventDisplay {
        return if (ev1EndEpochMs > ev1EpochMs && nowMs >= ev1EpochMs) {
            ActiveEventDisplay(
                label = if (!ev1TextCustomized) ev1EndLabel else ev1Label,
                sub = if (!ev1TextCustomized) ev1EndSub else ev1Sub,
                targetMs = ev1EndEpochMs,
                isEndPhase = true
            )
        } else {
            ActiveEventDisplay(
                label = ev1Label,
                sub = ev1Sub,
                targetMs = ev1EpochMs,
                isEndPhase = false
            )
        }
    }
}

data class RemoteScheduleState(
    val revision: Int,
    val updatedAt: String,
    val lastSyncMs: Long,
    val lastCheckMs: Long,
    val etag: String,
    val ev1LabelZh: String,
    val ev1LabelEn: String,
    val ev1Sub: String,
    val ev1EpochMs: Long,
    val ev1EndLabelZh: String,
    val ev1EndLabelEn: String,
    val ev1EndSub: String,
    val ev1EndEpochMs: Long,
    val ev2LabelZh: String,
    val ev2LabelEn: String,
    val ev2Sub: String,
    val ev2EpochMs: Long
)

object WidgetPrefs {
    private const val PREF_NAME = "nrfw_widget_prefs"
    private const val KEY_EV1_MIGRATED_UTC_17 = "ev1MigratedUtc20261217T17Z"
    private const val KEY_EV2_MIGRATED_UTC_20270311 = "ev2MigratedUtc20270311T00Z"

    private const val KEY_EV1_TIME_CUSTOMIZED = "ev1TimeCustomized"
    private const val KEY_EV1_END_TIME_CUSTOMIZED = "ev1EndTimeCustomized"
    private const val KEY_EV2_TIME_CUSTOMIZED = "ev2TimeCustomized"
    private const val KEY_EV1_TEXT_CUSTOMIZED = "ev1TextCustomized"
    private const val KEY_EV2_TEXT_CUSTOMIZED = "ev2TextCustomized"

    private const val KEY_REMOTE_REVISION = "remoteRevision"
    private const val KEY_REMOTE_UPDATED_AT = "remoteUpdatedAt"
    private const val KEY_REMOTE_LAST_SYNC_MS = "remoteLastSyncMs"
    private const val KEY_REMOTE_LAST_CHECK_MS = "remoteLastCheckMs"
    private const val KEY_REMOTE_ETAG = "remoteEtag"
    private const val KEY_REMOTE_EV1_LABEL_ZH = "remoteEv1LabelZh"
    private const val KEY_REMOTE_EV1_LABEL_EN = "remoteEv1LabelEn"
    private const val KEY_REMOTE_EV1_SUB = "remoteEv1Sub"
    private const val KEY_REMOTE_EV1_EPOCH_MS = "remoteEv1EpochMs"
    private const val KEY_REMOTE_EV1_END_LABEL_ZH = "remoteEv1EndLabelZh"
    private const val KEY_REMOTE_EV1_END_LABEL_EN = "remoteEv1EndLabelEn"
    private const val KEY_REMOTE_EV1_END_SUB = "remoteEv1EndSub"
    private const val KEY_REMOTE_EV1_END_EPOCH_MS = "remoteEv1EndEpochMs"
    private const val KEY_REMOTE_EV2_LABEL_ZH = "remoteEv2LabelZh"
    private const val KEY_REMOTE_EV2_LABEL_EN = "remoteEv2LabelEn"
    private const val KEY_REMOTE_EV2_SUB = "remoteEv2Sub"
    private const val KEY_REMOTE_EV2_EPOCH_MS = "remoteEv2EpochMs"

    private const val BUILTIN_EV1_LABEL_ZH = "公测更新"
    private const val BUILTIN_EV1_LABEL_EN = "Open Beta"
    private const val BUILTIN_EV1_SUB = "OPEN BETA"
    private const val BUILTIN_EV1_END_LABEL_ZH = "公测结束"
    private const val BUILTIN_EV1_END_LABEL_EN = "Beta Ends"
    private const val BUILTIN_EV1_END_SUB = "BETA CLOSES"
    private const val BUILTIN_EV2_LABEL_ZH = "正式版 1.0"
    private const val BUILTIN_EV2_LABEL_EN = "Version 1.0"
    private const val BUILTIN_EV2_SUB = "FULL RELEASE"

    val ICON_CHOICES = listOf(
        "app_icon_many_hands.png" to "千千之手（黄金涡旋）",
        "uiLoadingImage.png" to "圣眼玫瑰手窗",
        "CerimWhispersMapIcon.png" to "圣徒低语旋涡",
        "uiPathOfTormentIcon.png" to "苦痛之路徽记",
        "uiHardcoreEmblemDeath.png" to "硬核赤印骷髅",
        "uiBountyHourGlass.png" to "赏金时之沙漏"
    )

    val FONT_CHOICES = listOf(
        "FrizQuadrataStd-Bold.otf" to "Friz Quadrata Bold（暗黑粗衬线）",
        "FrizQuadrataStd-Medium.otf" to "Friz Quadrata Medium（优雅细衬线）",
        "MarcellusSC-Regular.otf" to "Marcellus SC（石刻铭文衬线）",
        "NotoSerifSC-Bold.otf" to "Noto Serif SC Bold（中文衬线数字）",
        "Arcon-Regular.otf" to "Arcon Regular（游戏面板数值）",
        "Inconsolata-Regular.ttf" to "Inconsolata（等宽机械数字）"
    )

    fun fontDisplayLabel(file: String, lang: AppLang): String {
        if (lang == AppLang.ZH) {
            return FONT_CHOICES.firstOrNull { it.first == file }?.second ?: file
        }
        return when (file) {
            "FrizQuadrataStd-Bold.otf" -> "Friz Quadrata Bold (Dark Serif)"
            "FrizQuadrataStd-Medium.otf" -> "Friz Quadrata Medium (Fine Serif)"
            "MarcellusSC-Regular.otf" -> "Marcellus SC (Engraved Serif)"
            "NotoSerifSC-Bold.otf" -> "Noto Serif SC Bold (CJK Serif)"
            "Arcon-Regular.otf" -> "Arcon Regular (HUD Numeric)"
            "Inconsolata-Regular.ttf" -> "Inconsolata (Tabular Mono)"
            else -> file
        }
    }

    fun iconShortLabel(file: String, lang: AppLang): String = if (lang == AppLang.ZH) {
        when (file) {
            "app_icon_many_hands.png" -> "千千之手"
            "uiLoadingImage.png" -> "圣眼手窗"
            "CerimWhispersMapIcon.png" -> "低语旋涡"
            "uiPathOfTormentIcon.png" -> "苦痛徽记"
            "uiHardcoreEmblemDeath.png" -> "硬核骷髅"
            "uiBountyHourGlass.png" -> "时之沙漏"
            else -> file
        }
    } else {
        when (file) {
            "app_icon_many_hands.png" -> "Hands"
            "uiLoadingImage.png" -> "Rose Eye"
            "CerimWhispersMapIcon.png" -> "Whispers"
            "uiPathOfTormentIcon.png" -> "Torment"
            "uiHardcoreEmblemDeath.png" -> "Hardcore"
            "uiBountyHourGlass.png" -> "Hourglass"
            else -> file
        }
    }

    private fun defaultDateMs(year: Int, monthZeroBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, monthZeroBased, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun defaultUtcDateTimeMs(
        year: Int,
        monthZeroBased: Int,
        day: Int,
        hourOfDay: Int,
        minute: Int = 0
    ): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, hourOfDay, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun legacyEv1DefaultMs(): Long = defaultDateMs(2026, Calendar.DECEMBER, 17)

    private fun legacyEv2DefaultMs(): Long = defaultDateMs(2027, Calendar.JUNE, 1)

    fun defaultEv1Ms(): Long = defaultUtcDateTimeMs(2026, Calendar.DECEMBER, 17, 17, 0)

    fun defaultEv1EndMs(): Long = defaultUtcDateTimeMs(2027, Calendar.JANUARY, 4, 0, 0)

    fun defaultEv2Ms(): Long = defaultUtcDateTimeMs(2027, Calendar.MARCH, 11, 0, 0)

    private fun detectSystemLang(context: Context): AppLang {
        val locales = context.resources.configuration.locales
        val primary = if (!locales.isEmpty) locales[0] else java.util.Locale.getDefault()
        return if (primary.language.lowercase().startsWith("zh")) AppLang.ZH else AppLang.EN
    }

    fun loadRemoteState(context: Context): RemoteScheduleState {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val builtInEv1 = defaultEv1Ms()
        val builtInEv1End = defaultEv1EndMs()
        val builtInEv2 = defaultEv2Ms()
        return RemoteScheduleState(
            revision = sp.getInt(KEY_REMOTE_REVISION, 0),
            updatedAt = sp.getString(KEY_REMOTE_UPDATED_AT, "") ?: "",
            lastSyncMs = sp.getLong(KEY_REMOTE_LAST_SYNC_MS, 0L),
            lastCheckMs = sp.getLong(KEY_REMOTE_LAST_CHECK_MS, 0L),
            etag = sp.getString(KEY_REMOTE_ETAG, "") ?: "",
            ev1LabelZh = sp.getString(KEY_REMOTE_EV1_LABEL_ZH, BUILTIN_EV1_LABEL_ZH) ?: BUILTIN_EV1_LABEL_ZH,
            ev1LabelEn = sp.getString(KEY_REMOTE_EV1_LABEL_EN, BUILTIN_EV1_LABEL_EN) ?: BUILTIN_EV1_LABEL_EN,
            ev1Sub = sp.getString(KEY_REMOTE_EV1_SUB, BUILTIN_EV1_SUB) ?: BUILTIN_EV1_SUB,
            ev1EpochMs = sp.getLong(KEY_REMOTE_EV1_EPOCH_MS, builtInEv1).let { if (it > 0L) it else builtInEv1 },
            ev1EndLabelZh = sp.getString(KEY_REMOTE_EV1_END_LABEL_ZH, BUILTIN_EV1_END_LABEL_ZH)
                ?: BUILTIN_EV1_END_LABEL_ZH,
            ev1EndLabelEn = sp.getString(KEY_REMOTE_EV1_END_LABEL_EN, BUILTIN_EV1_END_LABEL_EN)
                ?: BUILTIN_EV1_END_LABEL_EN,
            ev1EndSub = sp.getString(KEY_REMOTE_EV1_END_SUB, BUILTIN_EV1_END_SUB) ?: BUILTIN_EV1_END_SUB,
            ev1EndEpochMs = sp.getLong(KEY_REMOTE_EV1_END_EPOCH_MS, builtInEv1End)
                .let { if (it > 0L) it else builtInEv1End },
            ev2LabelZh = sp.getString(KEY_REMOTE_EV2_LABEL_ZH, BUILTIN_EV2_LABEL_ZH) ?: BUILTIN_EV2_LABEL_ZH,
            ev2LabelEn = sp.getString(KEY_REMOTE_EV2_LABEL_EN, BUILTIN_EV2_LABEL_EN) ?: BUILTIN_EV2_LABEL_EN,
            ev2Sub = sp.getString(KEY_REMOTE_EV2_SUB, BUILTIN_EV2_SUB) ?: BUILTIN_EV2_SUB,
            ev2EpochMs = sp.getLong(KEY_REMOTE_EV2_EPOCH_MS, builtInEv2).let { if (it > 0L) it else builtInEv2 }
        )
    }

    fun defaultEventLabel(context: Context, eventIndex: Int, lang: AppLang): String {
        val remote = loadRemoteState(context)
        return when (eventIndex) {
            1 -> if (remote.revision > 0) {
                if (lang == AppLang.ZH) remote.ev1LabelZh else remote.ev1LabelEn
            } else {
                if (lang == AppLang.ZH) BUILTIN_EV1_LABEL_ZH else BUILTIN_EV1_LABEL_EN
            }
            2 -> if (remote.revision > 0) {
                if (lang == AppLang.ZH) remote.ev2LabelZh else remote.ev2LabelEn
            } else {
                if (lang == AppLang.ZH) BUILTIN_EV2_LABEL_ZH else BUILTIN_EV2_LABEL_EN
            }
            else -> ""
        }
    }

    fun defaultEventSub(context: Context, eventIndex: Int): String {
        val remote = loadRemoteState(context)
        return when (eventIndex) {
            1 -> if (remote.revision > 0) remote.ev1Sub else BUILTIN_EV1_SUB
            2 -> if (remote.revision > 0) remote.ev2Sub else BUILTIN_EV2_SUB
            else -> ""
        }
    }

    fun defaultEventEndLabel(context: Context, lang: AppLang): String {
        val remote = loadRemoteState(context)
        return if (remote.revision > 0) {
            if (lang == AppLang.ZH) remote.ev1EndLabelZh else remote.ev1EndLabelEn
        } else {
            if (lang == AppLang.ZH) BUILTIN_EV1_END_LABEL_ZH else BUILTIN_EV1_END_LABEL_EN
        }
    }

    fun defaultEventEndSub(context: Context): String {
        val remote = loadRemoteState(context)
        return if (remote.revision > 0) remote.ev1EndSub else BUILTIN_EV1_END_SUB
    }

    fun markRemoteChecked(context: Context, nowMs: Long = System.currentTimeMillis()) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_REMOTE_LAST_CHECK_MS, nowMs)
            .apply()
    }

    fun load(context: Context): WidgetConfig {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val hasSavedLang = sp.contains("appLang")
        val savedLang = AppLang.fromTag(sp.getString("appLang", null))
        val appLocales = AppCompatDelegate.getApplicationLocales()
        val delegateLang = if (!appLocales.isEmpty) {
            AppLang.fromTag(appLocales.toLanguageTags())
        } else {
            null
        }
        val appLang = savedLang ?: delegateLang ?: detectSystemLang(context)

        val remoteRevision = sp.getInt(KEY_REMOTE_REVISION, 0)
        val defaultEv1Target = if (remoteRevision > 0) {
            sp.getLong(KEY_REMOTE_EV1_EPOCH_MS, defaultEv1Ms()).let { if (it > 0L) it else defaultEv1Ms() }
        } else {
            defaultEv1Ms()
        }
        val defaultEv1EndTarget = if (remoteRevision > 0) {
            sp.getLong(KEY_REMOTE_EV1_END_EPOCH_MS, defaultEv1EndMs()).let { if (it > 0L) it else defaultEv1EndMs() }
        } else {
            defaultEv1EndMs()
        }
        val defaultEv2Target = if (remoteRevision > 0) {
            sp.getLong(KEY_REMOTE_EV2_EPOCH_MS, defaultEv2Ms()).let { if (it > 0L) it else defaultEv2Ms() }
        } else {
            defaultEv2Ms()
        }

        val hasEv1Epoch = sp.contains("ev1EpochMs")
        var ev1EpochMs = sp.getLong("ev1EpochMs", defaultEv1Target)
        var ev1TimeCustomized = if (sp.contains(KEY_EV1_TIME_CUSTOMIZED)) {
            sp.getBoolean(KEY_EV1_TIME_CUSTOMIZED, false)
        } else {
            hasEv1Epoch && ev1EpochMs != defaultEv1Target && ev1EpochMs != legacyEv1DefaultMs()
        }
        if (!sp.getBoolean(KEY_EV1_MIGRATED_UTC_17, false)) {
            val legacyDefault = legacyEv1DefaultMs()
            val edit = sp.edit().putBoolean(KEY_EV1_MIGRATED_UTC_17, true)
            if (!hasEv1Epoch || ev1EpochMs == legacyDefault) {
                ev1EpochMs = defaultEv1Target
                ev1TimeCustomized = false
                edit.putLong("ev1EpochMs", defaultEv1Target)
            } else if (!sp.contains(KEY_EV1_TIME_CUSTOMIZED) && ev1EpochMs != defaultEv1Target) {
                ev1TimeCustomized = true
            }
            edit.putBoolean(KEY_EV1_TIME_CUSTOMIZED, ev1TimeCustomized).apply()
        } else if (!sp.contains(KEY_EV1_TIME_CUSTOMIZED)) {
            sp.edit().putBoolean(KEY_EV1_TIME_CUSTOMIZED, ev1TimeCustomized).apply()
        }

        val hasEv2Epoch = sp.contains("ev2EpochMs")
        var ev2EpochMs = sp.getLong("ev2EpochMs", defaultEv2Target)
        var ev2TimeCustomized = if (sp.contains(KEY_EV2_TIME_CUSTOMIZED)) {
            sp.getBoolean(KEY_EV2_TIME_CUSTOMIZED, false)
        } else {
            hasEv2Epoch && ev2EpochMs != defaultEv2Target && ev2EpochMs != legacyEv2DefaultMs()
        }
        if (!sp.getBoolean(KEY_EV2_MIGRATED_UTC_20270311, false)) {
            val legacyEv2 = legacyEv2DefaultMs()
            val edit = sp.edit().putBoolean(KEY_EV2_MIGRATED_UTC_20270311, true)
            if (!hasEv2Epoch || ev2EpochMs == legacyEv2) {
                ev2EpochMs = defaultEv2Target
                ev2TimeCustomized = false
                edit.putLong("ev2EpochMs", defaultEv2Target)
            } else {
                ev2TimeCustomized = true
            }
            edit.putBoolean(KEY_EV2_TIME_CUSTOMIZED, ev2TimeCustomized).apply()
        } else if (!sp.contains(KEY_EV2_TIME_CUSTOMIZED)) {
            sp.edit().putBoolean(KEY_EV2_TIME_CUSTOMIZED, ev2TimeCustomized).apply()
        }

        val defaultEv1 = defaultEventLabel(context, 1, appLang)
        val defaultEv2 = defaultEventLabel(context, 2, appLang)
        val defaultEv1Sub = defaultEventSub(context, 1)
        val defaultEv2Sub = defaultEventSub(context, 2)
        val defaultEv1EndLabel = defaultEventEndLabel(context, appLang)
        val defaultEv1EndSub = defaultEventEndSub(context)
        val rawEv1 = sp.getString("ev1Label", null)
        val rawEv2 = sp.getString("ev2Label", null)
        val rawEv1End = sp.getString("ev1EndLabel", null)
        val ev1Label = if (!hasSavedLang && appLang == AppLang.EN && (rawEv1 == null || rawEv1 == BUILTIN_EV1_LABEL_ZH)) {
            defaultEv1
        } else {
            rawEv1 ?: defaultEv1
        }
        val ev2Label = if (!hasSavedLang && appLang == AppLang.EN && (rawEv2 == null || rawEv2 == BUILTIN_EV2_LABEL_ZH)) {
            defaultEv2
        } else {
            rawEv2 ?: defaultEv2
        }
        val ev1TextCustomized = sp.getBoolean(KEY_EV1_TEXT_CUSTOMIZED, false)
        val ev1EndLabel = if (!ev1TextCustomized) {
            defaultEv1EndLabel
        } else {
            rawEv1End ?: defaultEv1EndLabel
        }
        val ev1EndEpochMs = sp.getLong("ev1EndEpochMs", defaultEv1EndTarget).let {
            if (it > 0L) it else defaultEv1EndTarget
        }

        return WidgetConfig(
            appLang = appLang,
            artStyle = ArtStyle.fromId(sp.getString("artStyle", ArtStyle.SCULPTED.id)),
            headerStyle = HeaderStyle.fromId(sp.getString("headerStyle", HeaderStyle.EN_FORGED.id)),
            compact2x2Minimal = sp.getBoolean("compact2x2Minimal", true),
            iconFile = sp.getString("iconFile", "app_icon_many_hands.png") ?: "app_icon_many_hands.png",
            numFont = sp.getString("numFont", "FrizQuadrataStd-Bold.otf") ?: "FrizQuadrataStd-Bold.otf",
            colonStyle = ColonStyle.fromId(sp.getString("colonStyle", ColonStyle.COLON.id)),
            goldTexture = sp.getBoolean("goldTexture", true),
            ev1Label = ev1Label,
            ev1Sub = sp.getString("ev1Sub", defaultEv1Sub) ?: defaultEv1Sub,
            ev1EpochMs = ev1EpochMs,
            ev2Label = ev2Label,
            ev2Sub = sp.getString("ev2Sub", defaultEv2Sub) ?: defaultEv2Sub,
            ev2EpochMs = ev2EpochMs,
            ev1TimeCustomized = ev1TimeCustomized,
            ev2TimeCustomized = ev2TimeCustomized,
            ev1TextCustomized = ev1TextCustomized,
            ev2TextCustomized = sp.getBoolean(KEY_EV2_TEXT_CUSTOMIZED, false),
            ev1EndLabel = ev1EndLabel,
            ev1EndSub = if (!ev1TextCustomized) defaultEv1EndSub else (sp.getString("ev1EndSub", defaultEv1EndSub) ?: defaultEv1EndSub),
            ev1EndEpochMs = ev1EndEpochMs,
            ev1EndTimeCustomized = sp.getBoolean(KEY_EV1_END_TIME_CUSTOMIZED, false)
        )
    }

    fun save(context: Context, cfg: WidgetConfig) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("appLang", cfg.appLang.tag)
            .putString("artStyle", cfg.artStyle.id)
            .putString("headerStyle", cfg.headerStyle.id)
            .putBoolean("compact2x2Minimal", cfg.compact2x2Minimal)
            .putString("iconFile", cfg.iconFile)
            .putString("numFont", cfg.numFont)
            .putString("colonStyle", cfg.colonStyle.id)
            .putBoolean("goldTexture", cfg.goldTexture)
            .putString("ev1Label", cfg.ev1Label)
            .putString("ev1Sub", cfg.ev1Sub)
            .putLong("ev1EpochMs", cfg.ev1EpochMs)
            .putString("ev1EndLabel", cfg.ev1EndLabel)
            .putString("ev1EndSub", cfg.ev1EndSub)
            .putLong("ev1EndEpochMs", cfg.ev1EndEpochMs)
            .putString("ev2Label", cfg.ev2Label)
            .putString("ev2Sub", cfg.ev2Sub)
            .putLong("ev2EpochMs", cfg.ev2EpochMs)
            .putBoolean(KEY_EV1_TIME_CUSTOMIZED, cfg.ev1TimeCustomized)
            .putBoolean(KEY_EV1_END_TIME_CUSTOMIZED, cfg.ev1EndTimeCustomized)
            .putBoolean(KEY_EV2_TIME_CUSTOMIZED, cfg.ev2TimeCustomized)
            .putBoolean(KEY_EV1_TEXT_CUSTOMIZED, cfg.ev1TextCustomized)
            .putBoolean(KEY_EV2_TEXT_CUSTOMIZED, cfg.ev2TextCustomized)
            .putBoolean(KEY_EV1_MIGRATED_UTC_17, true)
            .putBoolean(KEY_EV2_MIGRATED_UTC_20270311, true)
            .apply()
    }

    fun applyRemoteSchedule(
        context: Context,
        remote: RemoteScheduleData,
        etag: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val edit = sp.edit()
            .putInt(KEY_REMOTE_REVISION, remote.revision)
            .putString(KEY_REMOTE_UPDATED_AT, remote.updatedAt)
            .putLong(KEY_REMOTE_LAST_SYNC_MS, nowMs)
            .putLong(KEY_REMOTE_LAST_CHECK_MS, nowMs)
            .putString(KEY_REMOTE_EV1_LABEL_ZH, remote.ev1LabelZh)
            .putString(KEY_REMOTE_EV1_LABEL_EN, remote.ev1LabelEn)
            .putString(KEY_REMOTE_EV1_SUB, remote.ev1Sub)
            .putLong(KEY_REMOTE_EV1_EPOCH_MS, remote.ev1EpochMs)
            .putString(KEY_REMOTE_EV1_END_LABEL_ZH, remote.ev1EndLabelZh)
            .putString(KEY_REMOTE_EV1_END_LABEL_EN, remote.ev1EndLabelEn)
            .putString(KEY_REMOTE_EV1_END_SUB, remote.ev1EndSub)
            .putLong(KEY_REMOTE_EV1_END_EPOCH_MS, remote.ev1EndEpochMs)
            .putString(KEY_REMOTE_EV2_LABEL_ZH, remote.ev2LabelZh)
            .putString(KEY_REMOTE_EV2_LABEL_EN, remote.ev2LabelEn)
            .putString(KEY_REMOTE_EV2_SUB, remote.ev2Sub)
            .putLong(KEY_REMOTE_EV2_EPOCH_MS, remote.ev2EpochMs)
        if (!etag.isNullOrBlank()) {
            edit.putString(KEY_REMOTE_ETAG, etag)
        }
        edit.apply()

        val cfg = load(context)
        val nextEv1Epoch = if (!cfg.ev1TimeCustomized) remote.ev1EpochMs else cfg.ev1EpochMs
        val nextEv1Label = if (!cfg.ev1TextCustomized) {
            if (cfg.appLang == AppLang.ZH) remote.ev1LabelZh else remote.ev1LabelEn
        } else {
            cfg.ev1Label
        }
        val nextEv1Sub = if (!cfg.ev1TextCustomized) remote.ev1Sub else cfg.ev1Sub

        val nextEv1EndEpoch = if (!cfg.ev1EndTimeCustomized) remote.ev1EndEpochMs else cfg.ev1EndEpochMs
        val nextEv1EndLabel = if (!cfg.ev1TextCustomized) {
            if (cfg.appLang == AppLang.ZH) remote.ev1EndLabelZh else remote.ev1EndLabelEn
        } else {
            cfg.ev1EndLabel
        }
        val nextEv1EndSub = if (!cfg.ev1TextCustomized) remote.ev1EndSub else cfg.ev1EndSub

        val nextEv2Epoch = if (!cfg.ev2TimeCustomized) remote.ev2EpochMs else cfg.ev2EpochMs
        val nextEv2Label = if (!cfg.ev2TextCustomized) {
            if (cfg.appLang == AppLang.ZH) remote.ev2LabelZh else remote.ev2LabelEn
        } else {
            cfg.ev2Label
        }
        val nextEv2Sub = if (!cfg.ev2TextCustomized) remote.ev2Sub else cfg.ev2Sub

        val updated = cfg.copy(
            ev1Label = nextEv1Label,
            ev1Sub = nextEv1Sub,
            ev1EpochMs = nextEv1Epoch,
            ev1EndLabel = nextEv1EndLabel,
            ev1EndSub = nextEv1EndSub,
            ev1EndEpochMs = nextEv1EndEpoch,
            ev2Label = nextEv2Label,
            ev2Sub = nextEv2Sub,
            ev2EpochMs = nextEv2Epoch
        )
        return if (updated != cfg) {
            save(context, updated)
            true
        } else {
            false
        }
    }

    fun resetScheduleToDefaults(context: Context): WidgetConfig {
        val cfg = load(context)
        val remote = loadRemoteState(context)
        val useRemote = remote.revision > 0
        val next = cfg.copy(
            ev1Label = if (useRemote) {
                if (cfg.appLang == AppLang.ZH) remote.ev1LabelZh else remote.ev1LabelEn
            } else {
                if (cfg.appLang == AppLang.ZH) BUILTIN_EV1_LABEL_ZH else BUILTIN_EV1_LABEL_EN
            },
            ev1Sub = if (useRemote) remote.ev1Sub else BUILTIN_EV1_SUB,
            ev1EpochMs = if (useRemote) remote.ev1EpochMs else defaultEv1Ms(),
            ev1EndLabel = if (useRemote) {
                if (cfg.appLang == AppLang.ZH) remote.ev1EndLabelZh else remote.ev1EndLabelEn
            } else {
                if (cfg.appLang == AppLang.ZH) BUILTIN_EV1_END_LABEL_ZH else BUILTIN_EV1_END_LABEL_EN
            },
            ev1EndSub = if (useRemote) remote.ev1EndSub else BUILTIN_EV1_END_SUB,
            ev1EndEpochMs = if (useRemote) remote.ev1EndEpochMs else defaultEv1EndMs(),
            ev2Label = if (useRemote) {
                if (cfg.appLang == AppLang.ZH) remote.ev2LabelZh else remote.ev2LabelEn
            } else {
                if (cfg.appLang == AppLang.ZH) BUILTIN_EV2_LABEL_ZH else BUILTIN_EV2_LABEL_EN
            },
            ev2Sub = if (useRemote) remote.ev2Sub else BUILTIN_EV2_SUB,
            ev2EpochMs = if (useRemote) remote.ev2EpochMs else defaultEv2Ms(),
            ev1TimeCustomized = false,
            ev1EndTimeCustomized = false,
            ev2TimeCustomized = false,
            ev1TextCustomized = false,
            ev2TextCustomized = false
        )
        save(context, next)
        return next
    }
}
