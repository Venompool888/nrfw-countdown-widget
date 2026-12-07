package com.nrfw.countdownwidget

import android.content.Context
import java.util.Calendar
import java.util.TimeZone

enum class ArtStyle(val id: String, val label: String) {
    SCULPTED("sculpted", "圣涡 · 千手浮雕"),
    CRIMSON("crimson", "血幕 · 油画长卷"),
    CATHEDRAL("cathedral", "圣堂 · 无框悬浮"),
    MANUSCRIPT("manuscript", "古卷 · 双生圣谕");

    companion object {
        fun fromId(id: String?): ArtStyle = entries.firstOrNull { it.id == id } ?: SCULPTED
    }
}

enum class HeaderStyle(val id: String, val label: String) {
    EN_FORGED("en-forged", "锻金英文 · 自适应尺寸"),
    CN_FORGED("cn-forged", "锻金中文「恶意不息」· 自适应"),
    BILINGUAL_FORGED("bilingual-forged", "双语合璧「恶意不息 · NRFTW」"),
    EN_COMPACT("en-compact", "双行锻金英文 · 紧凑徽标"),
    BREACH_LOGO("breach-logo", "官方金剑原标"),
    TOGETHER_LOGO("together-logo", "Steam 双人版烟雾徽标"),
    MINIMAL("minimal", "极简无标题（最大倒计时）");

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

data class WidgetConfig(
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
    val ev2EpochMs: Long
)

object WidgetPrefs {
    private const val PREF_NAME = "nrfw_widget_prefs"
    private const val KEY_EV1_MIGRATED_UTC_17 = "ev1MigratedUtc20261217T17Z"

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

    private fun defaultEv1Ms(): Long = defaultUtcDateTimeMs(2026, Calendar.DECEMBER, 17, 17, 0)

    fun load(context: Context): WidgetConfig {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val newEv1Default = defaultEv1Ms()
        var ev1EpochMs = sp.getLong("ev1EpochMs", newEv1Default)
        if (!sp.getBoolean(KEY_EV1_MIGRATED_UTC_17, false)) {
            val legacyDefault = legacyEv1DefaultMs()
            if (!sp.contains("ev1EpochMs") || ev1EpochMs == legacyDefault) {
                ev1EpochMs = newEv1Default
                sp.edit()
                    .putLong("ev1EpochMs", newEv1Default)
                    .putBoolean(KEY_EV1_MIGRATED_UTC_17, true)
                    .apply()
            } else {
                sp.edit()
                    .putBoolean(KEY_EV1_MIGRATED_UTC_17, true)
                    .apply()
            }
        }
        return WidgetConfig(
            artStyle = ArtStyle.fromId(sp.getString("artStyle", ArtStyle.SCULPTED.id)),
            headerStyle = HeaderStyle.fromId(sp.getString("headerStyle", HeaderStyle.EN_FORGED.id)),
            compact2x2Minimal = sp.getBoolean("compact2x2Minimal", true),
            iconFile = sp.getString("iconFile", "app_icon_many_hands.png") ?: "app_icon_many_hands.png",
            numFont = sp.getString("numFont", "FrizQuadrataStd-Bold.otf") ?: "FrizQuadrataStd-Bold.otf",
            colonStyle = ColonStyle.fromId(sp.getString("colonStyle", ColonStyle.COLON.id)),
            goldTexture = sp.getBoolean("goldTexture", true),
            ev1Label = sp.getString("ev1Label", "公测更新") ?: "公测更新",
            ev1Sub = sp.getString("ev1Sub", "OPEN BETA") ?: "OPEN BETA",
            ev1EpochMs = ev1EpochMs,
            ev2Label = sp.getString("ev2Label", "正式版 1.0") ?: "正式版 1.0",
            ev2Sub = sp.getString("ev2Sub", "FULL RELEASE") ?: "FULL RELEASE",
            ev2EpochMs = sp.getLong("ev2EpochMs", defaultDateMs(2027, Calendar.JUNE, 1))
        )
    }

    fun save(context: Context, cfg: WidgetConfig) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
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
            .putString("ev2Label", cfg.ev2Label)
            .putString("ev2Sub", cfg.ev2Sub)
            .putLong("ev2EpochMs", cfg.ev2EpochMs)
            .putBoolean(KEY_EV1_MIGRATED_UTC_17, true)
            .apply()
    }
}
