package com.nrfw.countdownwidget

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.shape.ShapeAppearanceModel
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var cfg: WidgetConfig
    private var previewSize: WidgetSize = WidgetSize.SIZE_4X1

    private var isMorphingLanguage = false
    private var suppressTextWatcher = false
    private var isSyncingSchedule = false
    private var isCheckingAppUpdate = false
    private var isDownloadingUpdate = false
    private var availableRelease: AppReleaseInfo? = null
    private var pendingInstallApk: File? = null
    private var downloadDialog: AlertDialog? = null
    private var downloadProgressText: TextView? = null
    private var langAnimator: ValueAnimator? = null
    private var previewAnimator: ValueAnimator? = null
    private val syncExecutor = Executors.newSingleThreadExecutor()
    private val updateExecutor = Executors.newSingleThreadExecutor()

    private val easeOutCubic = PathInterpolator(0.22f, 1f, 0.36f, 1f)
    private val blurOutInterpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
    private val blurInInterpolator = PathInterpolator(0.16f, 1f, 0.3f, 1f)
    private val springOvershoot = OvershootInterpolator(1.35f)

    private lateinit var contentContainer: View
    private lateinit var stagePreview: View
    private lateinit var panelVisual: View
    private lateinit var panelTypo: View
    private lateinit var panelTargets: View
    private lateinit var bottomDock: View

    private lateinit var imgBackdropWheel: ImageView
    private lateinit var imgMastheadLogo: ImageView
    private lateinit var tvMastheadSub: TextView
    private lateinit var btnLang: TextView
    private lateinit var btnPin: TextView
    private lateinit var cardUpdateBanner: View
    private lateinit var tvUpdateTitle: TextView
    private lateinit var tvUpdateSub: TextView
    private lateinit var btnUpdateNow: TextView
    private lateinit var btnUpdateDismiss: TextView
    private lateinit var imgStageDividerTop: ImageView
    private lateinit var imgStageDividerBot: ImageView
    private lateinit var imgTargetsDivider: ImageView
    private lateinit var imgPreview: ImageView
    private lateinit var sizeGroup: MaterialButtonToggleGroup

    private lateinit var tvSecVisual: TextView
    private lateinit var cardArtSculpted: View
    private lateinit var cardArtCrimson: View
    private lateinit var cardArtCathedral: View
    private lateinit var cardArtManuscript: View
    private lateinit var tvArtSculptedTitle: TextView
    private lateinit var tvArtSculptedSub: TextView
    private lateinit var tvArtCrimsonTitle: TextView
    private lateinit var tvArtCrimsonSub: TextView
    private lateinit var tvArtCathedralTitle: TextView
    private lateinit var tvArtCathedralSub: TextView
    private lateinit var tvArtManuscriptTitle: TextView
    private lateinit var tvArtManuscriptSub: TextView
    private lateinit var tvLabelCoreEmblem: TextView
    private lateinit var containerEmblems: LinearLayout
    private val emblemTiles = mutableMapOf<String, Pair<ShapeableImageView, TextView>>()

    private lateinit var tilHeader: TextInputLayout
    private lateinit var actvHeader: MaterialAutoCompleteTextView
    private lateinit var sw2x2Minimal: MaterialSwitch
    private lateinit var tvSecTypo: TextView
    private lateinit var tilFont: TextInputLayout
    private lateinit var actvFont: MaterialAutoCompleteTextView
    private lateinit var colonGroup: MaterialButtonToggleGroup
    private lateinit var btnColonColon: TextView
    private lateinit var btnColonRuby: TextView
    private lateinit var btnColonHan: TextView
    private lateinit var swGold: MaterialSwitch

    private lateinit var tvSecTargets: TextView
    private lateinit var tvMilestoneBeta: TextView
    private lateinit var tilEv1Title: TextInputLayout
    private lateinit var etEv1Title: EditText
    private lateinit var tilEv1Sub: TextInputLayout
    private lateinit var etEv1Sub: EditText
    private lateinit var btnEv1Time: View
    private lateinit var tvEv1Time: TextView
    private lateinit var tvEv1Remaining: TextView
    private lateinit var tvMilestoneBetaEnd: TextView
    private lateinit var tvEv1EndRemaining: TextView
    private lateinit var btnEv1EndTime: View
    private lateinit var tvEv1EndTime: TextView
    private lateinit var tvMilestoneRelease: TextView
    private lateinit var tilEv2Title: TextInputLayout
    private lateinit var etEv2Title: EditText
    private lateinit var tilEv2Sub: TextInputLayout
    private lateinit var etEv2Sub: EditText
    private lateinit var btnEv2Time: View
    private lateinit var tvEv2Time: TextView
    private lateinit var tvEv2Remaining: TextView
    private lateinit var tvScheduleSyncStatus: TextView
    private lateinit var btnScheduleReset: TextView
    private lateinit var btnScheduleSync: TextView
    private lateinit var tvAppVersion: TextView
    private lateinit var btnCheckAppUpdate: TextView
    private lateinit var btnApply: Button

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val utcFmt = SimpleDateFormat("MM-dd HH:mm 'UTC'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun formatButtonTime(epochMs: Long): String {
        val date = Date(epochMs)
        return "${dateFmt.format(date)} · ${utcFmt.format(date)}"
    }

    private fun formatRemainingSummary(epochMs: Long, lang: AppLang = cfg.appLang): String {
        val diff = epochMs - System.currentTimeMillis()
        if (diff <= 0L) return if (lang == AppLang.ZH) "已到来" else "Live"
        val totalMin = diff / 60_000L
        val days = totalMin / (24 * 60)
        val hours = (totalMin % (24 * 60)) / 60
        return if (lang == AppLang.ZH) {
            if (days > 0) "剩余 ${days} 天 ${hours} 小时" else "剩余 ${hours} 小时"
        } else {
            if (days > 0) "${days}d ${hours}h left" else "${hours}h left"
        }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun localizedContext(lang: AppLang): Context {
        val conf = Configuration(resources.configuration).apply {
            setLocale(Locale.forLanguageTag(lang.tag))
        }
        return createConfigurationContext(conf)
    }

    private fun applyBlur(view: View, radiusPx: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (radiusPx > 0.25f) {
                view.setRenderEffect(
                    RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
                )
            } else {
                view.setRenderEffect(null)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val root = findViewById<View>(R.id.root_container)
        val topScrim = findViewById<View>(R.id.top_scrim)
        val scrollRoot = findViewById<View>(R.id.scroll_root)
        bottomDock = findViewById(R.id.bottom_dock)
        val scrollInitLeft = scrollRoot.paddingLeft
        val scrollInitTop = scrollRoot.paddingTop
        val scrollInitRight = scrollRoot.paddingRight
        val scrollInitBottom = scrollRoot.paddingBottom
        val dockInitLeft = bottomDock.paddingLeft
        val dockInitTop = bottomDock.paddingTop
        val dockInitRight = bottomDock.paddingRight
        val dockInitBottom = bottomDock.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, windowInsets ->
            val safeInsets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            topScrim.layoutParams = topScrim.layoutParams.apply {
                height = safeInsets.top + dp(18)
            }
            scrollRoot.setPadding(
                scrollInitLeft + safeInsets.left,
                scrollInitTop + safeInsets.top,
                scrollInitRight + safeInsets.right,
                scrollInitBottom
            )
            bottomDock.setPadding(
                dockInitLeft + safeInsets.left,
                dockInitTop,
                dockInitRight + safeInsets.right,
                dockInitBottom + maxOf(safeInsets.bottom, imeInsets.bottom)
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(root)

        cfg = WidgetPrefs.load(this)
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            val delegateLang = AppLang.fromTag(appLocales.toLanguageTags())
            if (delegateLang != null && delegateLang != cfg.appLang) {
                cfg = cfg.copy(appLang = delegateLang)
                WidgetPrefs.save(this, cfg)
            }
        }

        previewSize = detectDefaultPreviewSize()
        bindViews()
        bindNrfwAtmosphere()
        populateControls()
        applyLanguageInPlace(cfg.appLang)
        refreshPreviewAndWidgets(saveFirst = false, animatePreview = false)
        if (savedInstanceState == null) {
            playEntranceMotion()
        }
        WidgetUpdateScheduler.ensureScheduleSyncScheduled(this)
        val hasAutoFollowTarget = !(
            cfg.ev1TimeCustomized &&
                cfg.ev1EndTimeCustomized &&
                cfg.ev2TimeCustomized &&
                cfg.ev1TextCustomized &&
                cfg.ev2TextCustomized
            )
        if (hasAutoFollowTarget) {
            val lastCheck = WidgetPrefs.loadRemoteState(this).lastCheckMs
            if (System.currentTimeMillis() - lastCheck >= RemoteScheduleSync.FOREGROUND_THROTTLE_MS) {
                triggerRemoteScheduleSync(force = false, showToast = false)
            }
        }

        val cached = AppUpdateChecker.loadCachedRelease(this)
        if (cached != null &&
            AppUpdateChecker.isNewerVersion(cached.versionName, AppUpdateChecker.currentVersionName(this)) &&
            !AppUpdateChecker.isUpdateDismissed(this, cached.tagName)
        ) {
            availableRelease = cached
        }
        updateAppUpdateUi(cfg.appLang)
        if (AppUpdateChecker.shouldAutoCheck(this)) {
            triggerAppUpdateCheck(force = false, showDialogOnAvailable = false, showToastIfUpToDate = false)
        }
    }

    override fun onResume() {
        super.onResume()
        val apk = pendingInstallApk ?: return
        if (packageManager.canRequestPackageInstalls()) {
            pendingInstallApk = null
            if (apk.exists()) {
                launchApkInstaller(apk)
            }
        }
    }

    override fun onDestroy() {
        langAnimator?.cancel()
        previewAnimator?.cancel()
        downloadDialog?.dismiss()
        downloadDialog = null
        downloadProgressText = null
        syncExecutor.shutdownNow()
        updateExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun detectDefaultPreviewSize(): WidgetSize {
        val mgr = AppWidgetManager.getInstance(this)
        val has4x2 = mgr.getAppWidgetIds(ComponentName(this, NrfwWidget4x2Provider::class.java)).isNotEmpty()
        val has4x3 = mgr.getAppWidgetIds(ComponentName(this, NrfwWidget4x3Provider::class.java)).isNotEmpty()
        val has4x1 = mgr.getAppWidgetIds(ComponentName(this, NrfwWidget4x1Provider::class.java)).isNotEmpty()
        val has2x2 = mgr.getAppWidgetIds(ComponentName(this, NrfwWidget2x2Provider::class.java)).isNotEmpty()
        return when {
            has4x1 -> WidgetSize.SIZE_4X1
            has4x2 -> WidgetSize.SIZE_4X2
            has2x2 -> WidgetSize.SIZE_2X2
            has4x3 -> WidgetSize.SIZE_4X3
            else -> WidgetSize.SIZE_4X1
        }
    }

    private fun bindViews() {
        contentContainer = findViewById(R.id.content_container)
        stagePreview = findViewById(R.id.stage_preview)
        panelVisual = findViewById(R.id.panel_visual)
        panelTypo = findViewById(R.id.panel_typo)
        panelTargets = findViewById(R.id.panel_targets)

        imgBackdropWheel = findViewById(R.id.img_backdrop_wheel)
        imgMastheadLogo = findViewById(R.id.img_masthead_logo)
        tvMastheadSub = findViewById(R.id.tv_masthead_sub)
        btnLang = findViewById(R.id.btn_lang)
        btnPin = findViewById(R.id.btn_pin)
        cardUpdateBanner = findViewById(R.id.card_update_banner)
        tvUpdateTitle = findViewById(R.id.tv_update_title)
        tvUpdateSub = findViewById(R.id.tv_update_sub)
        btnUpdateNow = findViewById(R.id.btn_update_now)
        btnUpdateDismiss = findViewById(R.id.btn_update_dismiss)
        imgStageDividerTop = findViewById(R.id.img_stage_divider_top)
        imgStageDividerBot = findViewById(R.id.img_stage_divider_bot)
        imgTargetsDivider = findViewById(R.id.img_targets_divider)
        imgPreview = findViewById(R.id.img_preview)
        sizeGroup = findViewById(R.id.toggle_size)

        tvSecVisual = findViewById(R.id.tv_sec_visual)
        cardArtSculpted = findViewById(R.id.card_art_sculpted)
        cardArtCrimson = findViewById(R.id.card_art_crimson)
        cardArtCathedral = findViewById(R.id.card_art_cathedral)
        cardArtManuscript = findViewById(R.id.card_art_manuscript)
        tvArtSculptedTitle = findViewById(R.id.tv_art_sculpted_title)
        tvArtSculptedSub = findViewById(R.id.tv_art_sculpted_sub)
        tvArtCrimsonTitle = findViewById(R.id.tv_art_crimson_title)
        tvArtCrimsonSub = findViewById(R.id.tv_art_crimson_sub)
        tvArtCathedralTitle = findViewById(R.id.tv_art_cathedral_title)
        tvArtCathedralSub = findViewById(R.id.tv_art_cathedral_sub)
        tvArtManuscriptTitle = findViewById(R.id.tv_art_manuscript_title)
        tvArtManuscriptSub = findViewById(R.id.tv_art_manuscript_sub)
        tvLabelCoreEmblem = findViewById(R.id.tv_label_core_emblem)
        containerEmblems = findViewById(R.id.container_emblems)

        tilHeader = findViewById(R.id.til_header)
        actvHeader = findViewById(R.id.actv_header)
        sw2x2Minimal = findViewById(R.id.sw_2x2_minimal)
        tvSecTypo = findViewById(R.id.tv_sec_typo)
        tilFont = findViewById(R.id.til_font)
        actvFont = findViewById(R.id.actv_font)
        colonGroup = findViewById(R.id.toggle_colon)
        btnColonColon = findViewById(R.id.btn_colon_colon)
        btnColonRuby = findViewById(R.id.btn_colon_ruby)
        btnColonHan = findViewById(R.id.btn_colon_han)
        swGold = findViewById(R.id.sw_gold)

        tvSecTargets = findViewById(R.id.tv_sec_targets)
        tvMilestoneBeta = findViewById(R.id.tv_milestone_beta)
        tilEv1Title = findViewById(R.id.til_ev1_title)
        etEv1Title = findViewById(R.id.et_ev1_title)
        tilEv1Sub = findViewById(R.id.til_ev1_sub)
        etEv1Sub = findViewById(R.id.et_ev1_sub)
        btnEv1Time = findViewById(R.id.btn_ev1_time)
        tvEv1Time = findViewById(R.id.tv_ev1_time)
        tvEv1Remaining = findViewById(R.id.tv_ev1_remaining)
        tvMilestoneBetaEnd = findViewById(R.id.tv_milestone_beta_end)
        tvEv1EndRemaining = findViewById(R.id.tv_ev1_end_remaining)
        btnEv1EndTime = findViewById(R.id.btn_ev1_end_time)
        tvEv1EndTime = findViewById(R.id.tv_ev1_end_time)
        tvMilestoneRelease = findViewById(R.id.tv_milestone_release)
        tilEv2Title = findViewById(R.id.til_ev2_title)
        etEv2Title = findViewById(R.id.et_ev2_title)
        tilEv2Sub = findViewById(R.id.til_ev2_sub)
        etEv2Sub = findViewById(R.id.et_ev2_sub)
        btnEv2Time = findViewById(R.id.btn_ev2_time)
        tvEv2Time = findViewById(R.id.tv_ev2_time)
        tvEv2Remaining = findViewById(R.id.tv_ev2_remaining)
        tvScheduleSyncStatus = findViewById(R.id.tv_schedule_sync_status)
        btnScheduleReset = findViewById(R.id.btn_schedule_reset)
        btnScheduleSync = findViewById(R.id.btn_schedule_sync)
        tvAppVersion = findViewById(R.id.tv_app_version)
        btnCheckAppUpdate = findViewById(R.id.btn_check_app_update)
        btnApply = findViewById(R.id.btn_apply)

        btnApply.setOnClickListener {
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = false)
            if (ValueAnimator.areAnimatorsEnabled()) {
                stagePreview.animate().cancel()
                stagePreview.animate()
                    .scaleX(0.985f)
                    .scaleY(0.985f)
                    .setDuration(100L)
                    .setInterpolator(blurOutInterpolator)
                    .withEndAction {
                        stagePreview.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(140L)
                            .setInterpolator(springOvershoot)
                            .start()
                    }
                    .start()
            }
            Toast.makeText(this, localizedContext(cfg.appLang).getString(R.string.toast_saved), Toast.LENGTH_SHORT).show()
        }

        btnLang.setOnClickListener {
            toggleAppLanguage()
        }

        btnPin.setOnClickListener {
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = false)
            pinCurrentWidgetToLauncher()
        }

        btnScheduleSync.setOnClickListener {
            triggerRemoteScheduleSync(force = true, showToast = true)
        }

        btnScheduleReset.setOnClickListener {
            cfg = WidgetPrefs.resetScheduleToDefaults(this)
            suppressTextWatcher = true
            etEv1Title.setText(cfg.ev1Label)
            etEv1Sub.setText(cfg.ev1Sub)
            etEv2Title.setText(cfg.ev2Label)
            etEv2Sub.setText(cfg.ev2Sub)
            suppressTextWatcher = false
            updateTimeReadouts()
            updateScheduleSyncUi()
            refreshPreviewAndWidgets(saveFirst = false, animatePreview = true)
            Toast.makeText(
                this,
                localizedContext(cfg.appLang).getString(R.string.toast_schedule_reset),
                Toast.LENGTH_SHORT
            ).show()
            triggerRemoteScheduleSync(force = true, showToast = false)
        }

        btnUpdateNow.setOnClickListener {
            availableRelease?.let { showUpdateDialog(it) }
        }

        btnUpdateDismiss.setOnClickListener {
            availableRelease?.let { AppUpdateChecker.dismissUpdate(this, it.tagName) }
            availableRelease = null
            updateAppUpdateUi()
        }

        btnCheckAppUpdate.setOnClickListener {
            triggerAppUpdateCheck(force = true, showDialogOnAvailable = true, showToastIfUpToDate = true)
        }

        listOf(
            btnApply,
            btnLang,
            btnPin,
            btnUpdateNow,
            btnEv1Time,
            btnEv1EndTime,
            btnEv2Time,
            btnScheduleReset,
            btnScheduleSync,
            btnCheckAppUpdate,
            cardArtSculpted,
            cardArtCrimson,
            cardArtCathedral,
            cardArtManuscript
        ).forEach { attachPressSpring(it) }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachPressSpring(view: View) {
        view.setOnTouchListener { v, event ->
            if (!ValueAnimator.areAnimatorsEnabled()) return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().cancel()
                    v.animate()
                        .scaleX(0.965f)
                        .scaleY(0.965f)
                        .setDuration(90L)
                        .setInterpolator(blurOutInterpolator)
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().cancel()
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(180L)
                        .setInterpolator(springOvershoot)
                        .start()
                }
            }
            false
        }
    }

    private fun playEntranceMotion() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val targets = listOf(stagePreview, panelVisual, panelTypo, panelTargets, bottomDock)
        val offsetPx = dp(14).toFloat()
        targets.forEachIndexed { idx, v ->
            v.alpha = 0f
            v.translationY = offsetPx
            v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(idx * 45L)
                .setDuration(280L)
                .setInterpolator(easeOutCubic)
                .start()
        }
    }

    private fun toggleAppLanguage() {
        if (isMorphingLanguage) return

        val nextLang = if (cfg.appLang == AppLang.ZH) AppLang.EN else AppLang.ZH
        val nextEv1 = if (!cfg.ev1TextCustomized) {
            WidgetPrefs.defaultEventLabel(this, 1, nextLang)
        } else {
            cfg.ev1Label
        }
        val nextEv1End = if (!cfg.ev1TextCustomized) {
            WidgetPrefs.defaultEventEndLabel(this, nextLang)
        } else {
            cfg.ev1EndLabel
        }
        val nextEv2 = if (!cfg.ev2TextCustomized) {
            WidgetPrefs.defaultEventLabel(this, 2, nextLang)
        } else {
            cfg.ev2Label
        }

        if (!ValueAnimator.areAnimatorsEnabled()) {
            cfg = cfg.copy(
                appLang = nextLang,
                ev1Label = nextEv1,
                ev1EndLabel = nextEv1End,
                ev2Label = nextEv2
            )
            WidgetPrefs.save(this, cfg)
            applyLanguageInPlace(nextLang)
            BaseNrfwWidgetProvider.updateAllWidgets(this)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(nextLang.tag))
            return
        }

        isMorphingLanguage = true
        langAnimator?.cancel()

        imgBackdropWheel.animate()
            .rotationBy(18f)
            .setDuration(420L)
            .setInterpolator(easeOutCubic)
            .start()

        var phase1Cancelled = false
        val phase1 = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 170L
            interpolator = blurOutInterpolator
            addUpdateListener { anim ->
                val t = anim.animatedValue as Float
                applyBlur(contentContainer, 20f * t)
                contentContainer.alpha = 1f - 0.72f * t
                val s = 1f - 0.018f * t
                contentContainer.scaleX = s
                contentContainer.scaleY = s
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    phase1Cancelled = true
                    resetMorphState()
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (phase1Cancelled || isDestroyed) return

                    cfg = cfg.copy(
                        appLang = nextLang,
                        ev1Label = nextEv1,
                        ev1EndLabel = nextEv1End,
                        ev2Label = nextEv2
                    )
                    WidgetPrefs.save(this@MainActivity, cfg)
                    applyLanguageInPlace(nextLang)
                    BaseNrfwWidgetProvider.updateAllWidgets(this@MainActivity)
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(nextLang.tag))

                    val phase2 = ValueAnimator.ofFloat(1f, 0f).apply {
                        duration = 250L
                        interpolator = blurInInterpolator
                        addUpdateListener { anim ->
                            val t = anim.animatedValue as Float
                            applyBlur(contentContainer, 20f * t)
                            contentContainer.alpha = 1f - 0.72f * t
                            val s = 1f - 0.018f * t
                            contentContainer.scaleX = s
                            contentContainer.scaleY = s
                        }
                        addListener(object : AnimatorListenerAdapter() {
                            override fun onAnimationCancel(animation: Animator) {
                                resetMorphState()
                            }

                            override fun onAnimationEnd(animation: Animator) {
                                resetMorphState()
                            }
                        })
                    }
                    langAnimator = phase2
                    phase2.start()
                }
            })
        }
        langAnimator = phase1
        phase1.start()
    }

    private fun resetMorphState() {
        applyBlur(contentContainer, 0f)
        contentContainer.alpha = 1f
        contentContainer.scaleX = 1f
        contentContainer.scaleY = 1f
        isMorphingLanguage = false
    }

    private fun applyLanguageInPlace(lang: AppLang) {
        val ctx = localizedContext(lang)

        tvMastheadSub.text = ctx.getString(R.string.masthead_sub)
        btnLang.text = ctx.getString(R.string.btn_lang_switch)
        btnPin.text = ctx.getString(R.string.btn_pin)

        tvSecVisual.text = ctx.getString(R.string.sec_visual)
        tvArtSculptedTitle.text = ctx.getString(R.string.art_sculpted_title)
        tvArtSculptedSub.text = ctx.getString(R.string.art_sculpted_sub)
        tvArtCrimsonTitle.text = ctx.getString(R.string.art_crimson_title)
        tvArtCrimsonSub.text = ctx.getString(R.string.art_crimson_sub)
        tvArtCathedralTitle.text = ctx.getString(R.string.art_cathedral_title)
        tvArtCathedralSub.text = ctx.getString(R.string.art_cathedral_sub)
        tvArtManuscriptTitle.text = ctx.getString(R.string.art_manuscript_title)
        tvArtManuscriptSub.text = ctx.getString(R.string.art_manuscript_sub)
        tvLabelCoreEmblem.text = ctx.getString(R.string.label_core_emblem)

        tilHeader.hint = ctx.getString(R.string.hint_header_style)
        sw2x2Minimal.text = ctx.getString(R.string.sw_2x2_minimal)

        tvSecTypo.text = ctx.getString(R.string.sec_typo)
        tilFont.hint = ctx.getString(R.string.hint_num_font)
        btnColonColon.text = ctx.getString(R.string.colon_colon)
        btnColonRuby.text = ctx.getString(R.string.colon_ruby)
        btnColonHan.text = ctx.getString(R.string.colon_han)
        swGold.text = ctx.getString(R.string.sw_gold_foil)

        tvSecTargets.text = ctx.getString(R.string.sec_targets)
        tvMilestoneBeta.text = ctx.getString(R.string.milestone_beta)
        tvMilestoneBetaEnd.text = ctx.getString(R.string.milestone_beta_end)
        tilEv1Title.hint = ctx.getString(R.string.hint_title_primary)
        tilEv1Sub.hint = ctx.getString(R.string.hint_title_sub)
        tvMilestoneRelease.text = ctx.getString(R.string.milestone_release)
        tilEv2Title.hint = ctx.getString(R.string.hint_title_primary)
        tilEv2Sub.hint = ctx.getString(R.string.hint_title_sub)

        btnApply.text = ctx.getString(R.string.btn_apply)

        bindMastheadBranding(lang)

        for ((file, pair) in emblemTiles) {
            pair.second.text = WidgetPrefs.iconShortLabel(file, lang)
        }

        setupDropdown(
            actvHeader,
            HeaderStyle.entries.map { it.displayLabel(lang) },
            HeaderStyle.entries.indexOf(cfg.headerStyle).coerceAtLeast(0)
        ) { pos ->
            cfg = cfg.copy(headerStyle = HeaderStyle.entries[pos])
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
        }

        val fontIdx = WidgetPrefs.FONT_CHOICES.indexOfFirst { it.first == cfg.numFont }.coerceAtLeast(0)
        setupDropdown(
            actvFont,
            WidgetPrefs.FONT_CHOICES.map { WidgetPrefs.fontDisplayLabel(it.first, lang) },
            fontIdx
        ) { pos ->
            cfg = cfg.copy(numFont = WidgetPrefs.FONT_CHOICES[pos].first)
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
        }

        suppressTextWatcher = true
        etEv1Title.setText(cfg.ev1Label)
        etEv1Sub.setText(cfg.ev1Sub)
        etEv2Title.setText(cfg.ev2Label)
        etEv2Sub.setText(cfg.ev2Sub)
        suppressTextWatcher = false

        updateTimeReadouts(lang)
        updateScheduleSyncUi(lang)
        updateAppUpdateUi(lang)
        imgPreview.setImageBitmap(WidgetArtworkRenderer.render(this, cfg, previewSize))
    }

    private fun loadArtAsset(target: ImageView, filename: String, tintHex: String? = null) {
        runCatching {
            assets.open("art/$filename").use { stream ->
                target.setImageBitmap(BitmapFactory.decodeStream(stream))
            }
            if (tintHex != null) {
                target.colorFilter = PorterDuffColorFilter(Color.parseColor(tintHex), PorterDuff.Mode.SRC_IN)
            } else {
                target.clearColorFilter()
            }
        }
    }

    private fun bindMastheadBranding(lang: AppLang) {
        if (lang == AppLang.ZH) {
            loadArtAsset(imgMastheadLogo, "logo_cn_wide.png")
            imgMastheadLogo.layoutParams = imgMastheadLogo.layoutParams.apply { height = dp(32) }
        } else {
            loadArtAsset(imgMastheadLogo, "logo_en_compact.png")
            imgMastheadLogo.layoutParams = imgMastheadLogo.layoutParams.apply { height = dp(38) }
        }

        runCatching {
            val headingTf = Typeface.createFromAsset(
                assets,
                if (lang == AppLang.ZH) "fonts/NotoSerifSC-Bold.otf" else "fonts/MarcellusSC-Regular.otf"
            )
            tvSecVisual.typeface = headingTf
            tvSecTypo.typeface = headingTf
            tvSecTargets.typeface = headingTf
            btnApply.typeface = headingTf
        }
    }

    private fun bindNrfwAtmosphere() {
        loadArtAsset(imgBackdropWheel, "uiMainMenuWheel.png", "#D9B26A")
        loadArtAsset(imgStageDividerTop, "uiWickedDivider.png", "#D9B26A")
        loadArtAsset(imgStageDividerBot, "uiWickedDivider.png", "#D9B26A")
        loadArtAsset(imgTargetsDivider, "uiWickedDivider.png", "#D9B26A")
        bindMastheadBranding(cfg.appLang)

        runCatching {
            val marcellus = Typeface.createFromAsset(assets, "fonts/MarcellusSC-Regular.otf")
            tvEv1Remaining.typeface = marcellus
            tvEv1EndRemaining.typeface = marcellus
            tvEv2Remaining.typeface = marcellus
        }
    }

    private fun populateControls() {
        updateArtCardSelection(cfg.artStyle)
        cardArtSculpted.setOnClickListener { selectArtStyle(ArtStyle.SCULPTED) }
        cardArtCrimson.setOnClickListener { selectArtStyle(ArtStyle.CRIMSON) }
        cardArtCathedral.setOnClickListener { selectArtStyle(ArtStyle.CATHEDRAL) }
        cardArtManuscript.setOnClickListener { selectArtStyle(ArtStyle.MANUSCRIPT) }

        buildEmblemTray()

        val sizeBtnId = when (previewSize) {
            WidgetSize.SIZE_4X1 -> R.id.btn_sz_4x1
            WidgetSize.SIZE_4X3 -> R.id.btn_sz_4x3
            WidgetSize.SIZE_2X2 -> R.id.btn_sz_2x2
            WidgetSize.SIZE_4X2 -> R.id.btn_sz_4x2
        }
        sizeGroup.check(sizeBtnId)
        sizeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            previewSize = when (checkedId) {
                R.id.btn_sz_4x3 -> WidgetSize.SIZE_4X3
                R.id.btn_sz_4x1 -> WidgetSize.SIZE_4X1
                R.id.btn_sz_2x2 -> WidgetSize.SIZE_2X2
                else -> WidgetSize.SIZE_4X2
            }
            refreshPreviewAndWidgets(saveFirst = false, animatePreview = true)
        }

        sw2x2Minimal.isChecked = cfg.compact2x2Minimal
        sw2x2Minimal.setOnCheckedChangeListener { _, checked ->
            cfg = cfg.copy(compact2x2Minimal = checked)
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
        }

        val colonBtnId = when (cfg.colonStyle) {
            ColonStyle.COLON -> R.id.btn_colon_colon
            ColonStyle.RUBY -> R.id.btn_colon_ruby
            ColonStyle.HAN -> R.id.btn_colon_han
        }
        colonGroup.check(colonBtnId)
        colonGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val next = when (checkedId) {
                R.id.btn_colon_ruby -> ColonStyle.RUBY
                R.id.btn_colon_han -> ColonStyle.HAN
                else -> ColonStyle.COLON
            }
            cfg = cfg.copy(colonStyle = next)
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
        }

        swGold.isChecked = cfg.goldTexture
        swGold.setOnCheckedChangeListener { _, checked ->
            cfg = cfg.copy(goldTexture = checked)
            refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
        }

        btnEv1Time.setOnClickListener {
            pickDateTime(cfg.ev1EpochMs) { chosen ->
                cfg = cfg.copy(ev1EpochMs = chosen, ev1TimeCustomized = true)
                updateTimeReadouts()
                updateScheduleSyncUi()
                refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
            }
        }

        btnEv1EndTime.setOnClickListener {
            pickDateTime(cfg.ev1EndEpochMs) { chosen ->
                cfg = cfg.copy(ev1EndEpochMs = chosen, ev1EndTimeCustomized = true)
                updateTimeReadouts()
                updateScheduleSyncUi()
                refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
            }
        }

        btnEv2Time.setOnClickListener {
            pickDateTime(cfg.ev2EpochMs) { chosen ->
                cfg = cfg.copy(ev2EpochMs = chosen, ev2TimeCustomized = true)
                updateTimeReadouts()
                updateScheduleSyncUi()
                refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
            }
        }

        val ev1Watcher = makeEventWatcher(eventIndex = 1)
        val ev2Watcher = makeEventWatcher(eventIndex = 2)
        etEv1Title.addTextChangedListener(ev1Watcher)
        etEv1Sub.addTextChangedListener(ev1Watcher)
        etEv2Title.addTextChangedListener(ev2Watcher)
        etEv2Sub.addTextChangedListener(ev2Watcher)
    }

    private fun makeEventWatcher(eventIndex: Int): TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
        override fun afterTextChanged(s: Editable?) {
            if (suppressTextWatcher) return
            if (eventIndex == 1) {
                val defEv1 = WidgetPrefs.defaultEventLabel(this@MainActivity, 1, cfg.appLang)
                cfg = cfg.copy(
                    ev1Label = etEv1Title.text.toString().ifBlank { defEv1 },
                    ev1Sub = etEv1Sub.text.toString(),
                    ev1TextCustomized = true
                )
            } else {
                val defEv2 = WidgetPrefs.defaultEventLabel(this@MainActivity, 2, cfg.appLang)
                cfg = cfg.copy(
                    ev2Label = etEv2Title.text.toString().ifBlank { defEv2 },
                    ev2Sub = etEv2Sub.text.toString(),
                    ev2TextCustomized = true
                )
            }
            WidgetPrefs.save(this@MainActivity, cfg)
            updateScheduleSyncUi()
            imgPreview.setImageBitmap(WidgetArtworkRenderer.render(this@MainActivity, cfg, previewSize))
        }
    }

    private fun updateScheduleSyncUi(lang: AppLang = cfg.appLang) {
        val ctx = localizedContext(lang)
        val remote = WidgetPrefs.loadRemoteState(this)
        val allCustomized = cfg.ev1TimeCustomized &&
            cfg.ev1EndTimeCustomized &&
            cfg.ev2TimeCustomized &&
            cfg.ev1TextCustomized &&
            cfg.ev2TextCustomized
        val anyCustomized = cfg.ev1TimeCustomized ||
            cfg.ev1EndTimeCustomized ||
            cfg.ev2TimeCustomized ||
            cfg.ev1TextCustomized ||
            cfg.ev2TextCustomized

        tvScheduleSyncStatus.text = when {
            allCustomized -> ctx.getString(R.string.schedule_sync_custom_all)
            anyCustomized -> ctx.getString(R.string.schedule_sync_custom_partial)
            remote.revision > 0 -> ctx.getString(R.string.schedule_sync_auto_synced, remote.revision)
            else -> ctx.getString(R.string.schedule_sync_auto_builtin)
        }

        btnScheduleReset.visibility = if (anyCustomized) View.VISIBLE else View.GONE
        btnScheduleReset.text = ctx.getString(R.string.btn_schedule_reset)
        btnScheduleSync.text = ctx.getString(
            if (isSyncingSchedule) R.string.btn_schedule_syncing else R.string.btn_schedule_sync
        )
        btnScheduleSync.isEnabled = !isSyncingSchedule
        btnScheduleSync.alpha = if (isSyncingSchedule) 0.6f else 1f
    }

    private fun triggerRemoteScheduleSync(force: Boolean, showToast: Boolean) {
        if (isSyncingSchedule || isDestroyed || isFinishing || syncExecutor.isShutdown) return
        isSyncingSchedule = true
        updateScheduleSyncUi()

        syncExecutor.execute {
            val result = RemoteScheduleSync.syncNow(applicationContext, force = force)
            runOnUiThread {
                if (isDestroyed || isFinishing) return@runOnUiThread
                isSyncingSchedule = false
                val ctx = localizedContext(cfg.appLang)
                when (result) {
                    is ScheduleSyncResult.Updated -> {
                        cfg = WidgetPrefs.load(this@MainActivity)
                        suppressTextWatcher = true
                        etEv1Title.setText(cfg.ev1Label)
                        etEv1Sub.setText(cfg.ev1Sub)
                        etEv2Title.setText(cfg.ev2Label)
                        etEv2Sub.setText(cfg.ev2Sub)
                        suppressTextWatcher = false
                        updateTimeReadouts()
                        refreshPreviewAndWidgets(saveFirst = false, animatePreview = true)
                        if (showToast) {
                            Toast.makeText(
                                this@MainActivity,
                                ctx.getString(R.string.toast_schedule_updated, result.revision),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    is ScheduleSyncResult.UpToDate,
                    is ScheduleSyncResult.SkippedCustomized -> {
                        if (showToast) {
                            Toast.makeText(
                                this@MainActivity,
                                ctx.getString(R.string.toast_schedule_uptodate),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    is ScheduleSyncResult.Failed -> {
                        if (showToast) {
                            Toast.makeText(
                                this@MainActivity,
                                ctx.getString(R.string.toast_schedule_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                updateScheduleSyncUi()
            }
        }
    }

    private fun selectArtStyle(next: ArtStyle) {
        if (cfg.artStyle == next) return
        cfg = cfg.copy(artStyle = next)
        updateArtCardSelection(next)

        val selectedCard = when (next) {
            ArtStyle.SCULPTED -> cardArtSculpted
            ArtStyle.CRIMSON -> cardArtCrimson
            ArtStyle.CATHEDRAL -> cardArtCathedral
            ArtStyle.MANUSCRIPT -> cardArtManuscript
        }
        if (ValueAnimator.areAnimatorsEnabled()) {
            selectedCard.animate().cancel()
            selectedCard.scaleX = 0.96f
            selectedCard.scaleY = 0.96f
            selectedCard.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .setInterpolator(OvershootInterpolator(1.4f))
                .start()

            imgBackdropWheel.animate()
                .rotationBy(10f)
                .setDuration(360L)
                .setInterpolator(easeOutCubic)
                .start()
        }

        refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
    }

    private fun updateArtCardSelection(selected: ArtStyle) {
        val pairs = listOf(
            ArtStyle.SCULPTED to cardArtSculpted,
            ArtStyle.CRIMSON to cardArtCrimson,
            ArtStyle.CATHEDRAL to cardArtCathedral,
            ArtStyle.MANUSCRIPT to cardArtManuscript
        )
        for ((style, view) in pairs) {
            view.setBackgroundResource(
                if (style == selected) R.drawable.bg_nrfw_art_card_selected
                else R.drawable.bg_nrfw_art_card_unselected
            )
        }
    }

    private fun buildEmblemTray() {
        containerEmblems.clipChildren = false
        containerEmblems.clipToPadding = false
        (containerEmblems.parent as? android.view.ViewGroup)?.clipChildren = false
        containerEmblems.removeAllViews()
        emblemTiles.clear()

        val goldTintEmblems = setOf(
            "uiLoadingImage.png",
            "CerimWhispersMapIcon.png",
            "uiPathOfTormentIcon.png"
        )
        val circleShape = ShapeAppearanceModel.builder()
            .setAllCornerSizes(ShapeAppearanceModel.PILL)
            .build()

        WidgetPrefs.ICON_CHOICES.forEachIndexed { index, (file, fullLabel) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                isFocusable = true
                setPadding(dp(2), dp(2), dp(2), dp(2))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = if (index < WidgetPrefs.ICON_CHOICES.lastIndex) dp(6) else 0
                }
            }

            val isTorment = file == "uiPathOfTormentIcon.png"
            val medallion = ShapeableImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
                shapeAppearanceModel = circleShape
                setBackgroundColor(Color.parseColor("#0A090C"))
                val pad = if (isTorment) dp(3) else dp(5)
                setPadding(pad, pad, pad, pad)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = fullLabel
                runCatching {
                    assets.open("art/$file").use { setImageBitmap(BitmapFactory.decodeStream(it)) }
                    if (isTorment) {
                        val cm = ColorMatrix(
                            floatArrayOf(
                                2.15f, 0f, 0f, 0f, 0f,
                                0f, 1.85f, 0f, 0f, 0f,
                                0f, 0f, 1.25f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                        colorFilter = ColorMatrixColorFilter(cm)
                    } else if (goldTintEmblems.contains(file)) {
                        colorFilter = PorterDuffColorFilter(Color.parseColor("#ECC882"), PorterDuff.Mode.MULTIPLY)
                    }
                }
            }

            val label = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(6)
                }
                text = WidgetPrefs.iconShortLabel(file, cfg.appLang)
                textSize = 12f
                maxLines = 1
            }

            item.addView(medallion)
            item.addView(label)
            item.setOnClickListener {
                if (cfg.iconFile != file) {
                    cfg = cfg.copy(iconFile = file)
                    updateEmblemSelection(file, animate = true)
                    refreshPreviewAndWidgets(saveFirst = true, animatePreview = true)
                }
            }

            containerEmblems.addView(item)
            emblemTiles[file] = medallion to label
        }

        updateEmblemSelection(cfg.iconFile, animate = false)
    }

    private fun updateEmblemSelection(selectedFile: String, animate: Boolean) {
        val selectedStroke = android.content.res.ColorStateList.valueOf(Color.parseColor("#E5C075"))
        val defaultStroke = android.content.res.ColorStateList.valueOf(Color.parseColor("#352B20"))
        val selectedText = Color.parseColor("#FCE3A8")
        val defaultText = Color.parseColor("#9E9282")
        val animEnabled = animate && ValueAnimator.areAnimatorsEnabled()

        for ((file, pair) in emblemTiles) {
            val (img, tv) = pair
            val active = file == selectedFile
            img.strokeColor = if (active) selectedStroke else defaultStroke
            img.strokeWidth = dp(if (active) 2 else 1).toFloat()
            tv.setTextColor(if (active) selectedText else defaultText)

            val targetScale = if (active) 1.07f else 0.94f
            val targetAlpha = if (active) 1.0f else 0.78f
            img.animate().cancel()
            if (animEnabled) {
                img.animate()
                    .scaleX(targetScale)
                    .scaleY(targetScale)
                    .alpha(targetAlpha)
                    .setDuration(190L)
                    .setInterpolator(easeOutCubic)
                    .start()
            } else {
                img.scaleX = targetScale
                img.scaleY = targetScale
                img.alpha = targetAlpha
            }
        }
    }

    private fun updateTimeReadouts(lang: AppLang = cfg.appLang) {
        val ctx = localizedContext(lang)
        tvEv1Time.text = formatButtonTime(cfg.ev1EpochMs)
        tvEv1EndTime.text = formatButtonTime(cfg.ev1EndEpochMs)
        tvEv2Time.text = formatButtonTime(cfg.ev2EpochMs)

        val now = System.currentTimeMillis()
        tvEv1Remaining.text = if (cfg.ev1EndEpochMs > cfg.ev1EpochMs && now >= cfg.ev1EpochMs) {
            ctx.getString(R.string.remaining_beta_live_to_end)
        } else {
            formatRemainingSummary(cfg.ev1EpochMs, lang)
        }
        tvEv1EndRemaining.text = if (cfg.ev1EndEpochMs - now <= 0L) {
            ctx.getString(R.string.remaining_ended)
        } else {
            formatRemainingSummary(cfg.ev1EndEpochMs, lang)
        }
        tvEv2Remaining.text = formatRemainingSummary(cfg.ev2EpochMs, lang)
    }

    private fun updateAppUpdateUi(lang: AppLang = cfg.appLang) {
        val ctx = localizedContext(lang)
        val currentVer = AppUpdateChecker.currentVersionName(this)
        tvAppVersion.text = ctx.getString(R.string.app_version_label, currentVer)
        btnCheckAppUpdate.text = ctx.getString(
            if (isCheckingAppUpdate) R.string.btn_checking_app_update else R.string.btn_check_app_update
        )
        btnCheckAppUpdate.isEnabled = !isCheckingAppUpdate && !isDownloadingUpdate
        btnCheckAppUpdate.alpha = if (btnCheckAppUpdate.isEnabled) 1f else 0.6f

        val rel = availableRelease
        if (rel != null && AppUpdateChecker.isNewerVersion(rel.versionName, currentVer)) {
            cardUpdateBanner.visibility = View.VISIBLE
            tvUpdateTitle.text = ctx.getString(R.string.update_banner_title, rel.versionName)
            tvUpdateSub.text = ctx.getString(R.string.update_banner_sub)
            btnUpdateNow.text = ctx.getString(R.string.btn_update_now)
        } else {
            cardUpdateBanner.visibility = View.GONE
        }
    }

    private fun triggerAppUpdateCheck(
        force: Boolean,
        showDialogOnAvailable: Boolean,
        showToastIfUpToDate: Boolean
    ) {
        if (isCheckingAppUpdate || isDestroyed || isFinishing || updateExecutor.isShutdown) return
        isCheckingAppUpdate = true
        updateAppUpdateUi()

        updateExecutor.execute {
            val res = AppUpdateChecker.checkForUpdate(applicationContext, force = force)
            runOnUiThread {
                if (isDestroyed || isFinishing) return@runOnUiThread
                isCheckingAppUpdate = false
                val ctx = localizedContext(cfg.appLang)
                when (res) {
                    is UpdateCheckResult.Available -> {
                        if (force || !AppUpdateChecker.isUpdateDismissed(this@MainActivity, res.release.tagName)) {
                            availableRelease = res.release
                        }
                        if (showDialogOnAvailable) {
                            showUpdateDialog(res.release)
                        }
                    }
                    is UpdateCheckResult.UpToDate -> {
                        availableRelease = null
                        if (showToastIfUpToDate) {
                            Toast.makeText(
                                this@MainActivity,
                                ctx.getString(R.string.toast_update_uptodate, res.currentVersion),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    is UpdateCheckResult.Failed -> {
                        if (showToastIfUpToDate) {
                            Toast.makeText(
                                this@MainActivity,
                                ctx.getString(R.string.toast_update_failed),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                updateAppUpdateUi()
            }
        }
    }

    private fun showUpdateDialog(release: AppReleaseInfo) {
        val ctx = localizedContext(cfg.appLang)
        val currentVer = AppUpdateChecker.currentVersionName(this)
        val notes = release.releaseNotes.ifBlank { ctx.getString(R.string.dialog_update_no_notes) }
        val summary = ctx.getString(R.string.dialog_update_summary, currentVer, release.versionName, notes)

        val builder = MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NRFW_PickerDialog)
            .setTitle(ctx.getString(R.string.dialog_update_title, release.versionName))
            .setMessage(summary)
            .setNegativeButton(ctx.getString(R.string.dialog_update_btn_later), null)
            .setNeutralButton(ctx.getString(R.string.dialog_update_btn_browser)) { _, _ ->
                openBrowserUrl(release.htmlUrl)
            }
        if (release.apkUrl.isNotBlank()) {
            builder.setPositiveButton(ctx.getString(R.string.dialog_update_btn_install)) { _, _ ->
                startApkDownload(release)
            }
        }
        builder.show()
    }

    private fun openBrowserUrl(url: String) {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun startApkDownload(release: AppReleaseInfo) {
        if (isDownloadingUpdate || isDestroyed || isFinishing || updateExecutor.isShutdown) return
        isDownloadingUpdate = true
        updateAppUpdateUi()

        val ctx = localizedContext(cfg.appLang)
        val msgTv = TextView(this).apply {
            setPadding(dp(24), dp(18), dp(24), dp(18))
            setTextColor(Color.parseColor("#EFE4CE"))
            textSize = 14f
            text = ctx.getString(R.string.dialog_downloading_progress, release.versionName, 0)
        }
        downloadProgressText = msgTv
        downloadDialog = MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_NRFW_PickerDialog)
            .setTitle(ctx.getString(R.string.dialog_downloading_title))
            .setView(msgTv)
            .setCancelable(false)
            .show()

        updateExecutor.execute {
            val dlResult = AppUpdateChecker.downloadApk(applicationContext, release) { pct ->
                runOnUiThread {
                    if (!isDestroyed && !isFinishing) {
                        downloadProgressText?.text = localizedContext(cfg.appLang)
                            .getString(R.string.dialog_downloading_progress, release.versionName, pct)
                    }
                }
            }
            runOnUiThread {
                downloadDialog?.dismiss()
                downloadDialog = null
                downloadProgressText = null
                isDownloadingUpdate = false
                updateAppUpdateUi()
                if (isDestroyed || isFinishing) return@runOnUiThread

                dlResult.onSuccess { file ->
                    launchApkInstaller(file)
                }.onFailure { err ->
                    val errText = err.message ?: "error"
                    Toast.makeText(
                        this@MainActivity,
                        localizedContext(cfg.appLang).getString(R.string.toast_update_download_failed, errText),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun launchApkInstaller(apkFile: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            pendingInstallApk = apkFile
            Toast.makeText(
                this,
                localizedContext(cfg.appLang).getString(R.string.toast_install_permission),
                Toast.LENGTH_LONG
            ).show()
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName")
                    )
                )
            }
            return
        }
        runCatching {
            startActivity(AppUpdateChecker.buildInstallIntent(this, apkFile))
        }.onFailure {
            availableRelease?.let { openBrowserUrl(it.htmlUrl) }
        }
    }

    private fun setupDropdown(
        dropdown: MaterialAutoCompleteTextView,
        items: List<String>,
        initial: Int,
        onPick: (Int) -> Unit
    ) {
        dropdown.setSimpleItems(items.toTypedArray())
        val safeIdx = initial.coerceIn(0, items.lastIndex)
        dropdown.setText(items[safeIdx], false)
        dropdown.setOnItemClickListener { _, _, position, _ ->
            onPick(position)
        }
    }

    private fun pickDateTime(currentMs: Long, onDone: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = currentMs }
        DatePickerDialog(
            this,
            { _, y, m, d ->
                TimePickerDialog(
                    this,
                    { _, hh, mm ->
                        val next = Calendar.getInstance().apply {
                            set(y, m, d, hh, mm, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        onDone(next)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun refreshPreviewAndWidgets(saveFirst: Boolean, animatePreview: Boolean) {
        if (saveFirst) {
            WidgetPrefs.save(this, cfg)
        }
        val bmp = WidgetArtworkRenderer.render(this, cfg, previewSize)
        previewAnimator?.cancel()
        imgPreview.setImageBitmap(bmp)

        if (animatePreview && ValueAnimator.areAnimatorsEnabled()) {
            val anim = ValueAnimator.ofFloat(1f, 0f).apply {
                duration = 230L
                interpolator = easeOutCubic
                addUpdateListener { va ->
                    val t = va.animatedValue as Float
                    applyBlur(imgPreview, 10f * t)
                    imgPreview.alpha = 1f - 0.62f * t
                    val s = 1f - 0.035f * t
                    imgPreview.scaleX = s
                    imgPreview.scaleY = s
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationCancel(animation: Animator) {
                        applyBlur(imgPreview, 0f)
                        imgPreview.alpha = 1f
                        imgPreview.scaleX = 1f
                        imgPreview.scaleY = 1f
                    }

                    override fun onAnimationEnd(animation: Animator) {
                        applyBlur(imgPreview, 0f)
                        imgPreview.alpha = 1f
                        imgPreview.scaleX = 1f
                        imgPreview.scaleY = 1f
                    }
                })
            }
            previewAnimator = anim
            anim.start()
        } else {
            applyBlur(imgPreview, 0f)
            imgPreview.alpha = 1f
            imgPreview.scaleX = 1f
            imgPreview.scaleY = 1f
        }

        BaseNrfwWidgetProvider.updateAllWidgets(this)
        WidgetUpdateScheduler.ensureScheduled(this)
    }

    private fun pinCurrentWidgetToLauncher() {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            Toast.makeText(
                this,
                localizedContext(cfg.appLang).getString(R.string.toast_pin_unsupported),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val cls = when (previewSize) {
            WidgetSize.SIZE_4X3 -> NrfwWidget4x3Provider::class.java
            WidgetSize.SIZE_4X1 -> NrfwWidget4x1Provider::class.java
            WidgetSize.SIZE_2X2 -> NrfwWidget2x2Provider::class.java
            WidgetSize.SIZE_4X2 -> NrfwWidget4x2Provider::class.java
        }
        manager.requestPinAppWidget(ComponentName(this, cls), null, null)
    }
}
