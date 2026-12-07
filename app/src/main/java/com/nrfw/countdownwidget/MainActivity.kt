package com.nrfw.countdownwidget

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class MainActivity : AppCompatActivity() {

    private lateinit var cfg: WidgetConfig
    private var previewSize: WidgetSize = WidgetSize.SIZE_4X2

    private lateinit var imgMastheadIcon: ImageView
    private lateinit var tvMastheadTitle: TextView
    private lateinit var imgPreview: ImageView
    private lateinit var artGroup: MaterialButtonToggleGroup
    private lateinit var sizeGroup: MaterialButtonToggleGroup
    private lateinit var actvHeader: MaterialAutoCompleteTextView
    private lateinit var sw2x2Minimal: MaterialSwitch
    private lateinit var actvIcon: MaterialAutoCompleteTextView
    private lateinit var actvFont: MaterialAutoCompleteTextView
    private lateinit var colonGroup: MaterialButtonToggleGroup
    private lateinit var swGold: MaterialSwitch
    private lateinit var etEv1Title: EditText
    private lateinit var etEv1Sub: EditText
    private lateinit var btnEv1Time: Button
    private lateinit var etEv2Title: EditText
    private lateinit var etEv2Sub: EditText
    private lateinit var btnEv2Time: Button

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val utcFmt = SimpleDateFormat("MM-dd HH:mm 'UTC'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun formatButtonTime(epochMs: Long): String {
        val date = Date(epochMs)
        return "${dateFmt.format(date)} · ${utcFmt.format(date)}"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        val scrollRoot = findViewById<View>(R.id.scroll_root)
        ViewCompat.setOnApplyWindowInsetsListener(scrollRoot) { v, windowInsets ->
            val safeInsets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(
                safeInsets.left,
                safeInsets.top,
                safeInsets.right,
                maxOf(safeInsets.bottom, imeInsets.bottom)
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(scrollRoot)

        cfg = WidgetPrefs.load(this)
        bindViews()
        bindMasthead()
        populateControls()
        refreshPreviewAndWidgets(saveFirst = false)
    }

    private fun bindViews() {
        imgMastheadIcon = findViewById(R.id.img_masthead_icon)
        tvMastheadTitle = findViewById(R.id.tv_masthead_title)
        imgPreview = findViewById(R.id.img_preview)
        artGroup = findViewById(R.id.toggle_art)
        sizeGroup = findViewById(R.id.toggle_size)
        actvHeader = findViewById(R.id.actv_header)
        sw2x2Minimal = findViewById(R.id.sw_2x2_minimal)
        actvIcon = findViewById(R.id.actv_icon)
        actvFont = findViewById(R.id.actv_font)
        colonGroup = findViewById(R.id.toggle_colon)
        swGold = findViewById(R.id.sw_gold)
        etEv1Title = findViewById(R.id.et_ev1_title)
        etEv1Sub = findViewById(R.id.et_ev1_sub)
        btnEv1Time = findViewById(R.id.btn_ev1_time)
        etEv2Title = findViewById(R.id.et_ev2_title)
        etEv2Sub = findViewById(R.id.et_ev2_sub)
        btnEv2Time = findViewById(R.id.btn_ev2_time)

        findViewById<Button>(R.id.btn_apply).setOnClickListener {
            refreshPreviewAndWidgets(saveFirst = true)
            Toast.makeText(this, "已保存并刷新全部桌面小组件", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btn_pin).setOnClickListener {
            refreshPreviewAndWidgets(saveFirst = true)
            pinCurrentWidgetToLauncher()
        }
    }

    private fun bindMasthead() {
        runCatching {
            assets.open("art/app_icon_many_hands.png").use { stream ->
                imgMastheadIcon.setImageBitmap(BitmapFactory.decodeStream(stream))
            }
        }
        runCatching {
            tvMastheadTitle.typeface = Typeface.createFromAsset(assets, "fonts/NotoSerifSC-Bold.otf")
        }
    }

    private fun populateControls() {
        // Art direction toggle
        val artBtnId = when (cfg.artStyle) {
            ArtStyle.SCULPTED -> R.id.btn_art_sculpted
            ArtStyle.CRIMSON -> R.id.btn_art_crimson
            ArtStyle.CATHEDRAL -> R.id.btn_art_cathedral
            ArtStyle.MANUSCRIPT -> R.id.btn_art_manuscript
        }
        artGroup.check(artBtnId)
        artGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val next = when (checkedId) {
                R.id.btn_art_crimson -> ArtStyle.CRIMSON
                R.id.btn_art_cathedral -> ArtStyle.CATHEDRAL
                R.id.btn_art_manuscript -> ArtStyle.MANUSCRIPT
                else -> ArtStyle.SCULPTED
            }
            cfg = cfg.copy(artStyle = next)
            refreshPreviewAndWidgets(saveFirst = true)
        }

        // Size preview toggle
        sizeGroup.check(R.id.btn_sz_4x2)
        sizeGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            previewSize = when (checkedId) {
                R.id.btn_sz_4x3 -> WidgetSize.SIZE_4X3
                R.id.btn_sz_4x1 -> WidgetSize.SIZE_4X1
                R.id.btn_sz_2x2 -> WidgetSize.SIZE_2X2
                else -> WidgetSize.SIZE_4X2
            }
            refreshPreviewAndWidgets(saveFirst = false)
        }

        setupDropdown(
            actvHeader,
            HeaderStyle.entries.map { it.label },
            HeaderStyle.entries.indexOf(cfg.headerStyle).coerceAtLeast(0)
        ) { pos ->
            cfg = cfg.copy(headerStyle = HeaderStyle.entries[pos])
            refreshPreviewAndWidgets(saveFirst = true)
        }

        sw2x2Minimal.isChecked = cfg.compact2x2Minimal
        sw2x2Minimal.setOnCheckedChangeListener { _, checked ->
            cfg = cfg.copy(compact2x2Minimal = checked)
            refreshPreviewAndWidgets(saveFirst = true)
        }

        val iconIdx = WidgetPrefs.ICON_CHOICES.indexOfFirst { it.first == cfg.iconFile }.coerceAtLeast(0)
        setupDropdown(actvIcon, WidgetPrefs.ICON_CHOICES.map { it.second }, iconIdx) { pos ->
            cfg = cfg.copy(iconFile = WidgetPrefs.ICON_CHOICES[pos].first)
            refreshPreviewAndWidgets(saveFirst = true)
        }

        val fontIdx = WidgetPrefs.FONT_CHOICES.indexOfFirst { it.first == cfg.numFont }.coerceAtLeast(0)
        setupDropdown(actvFont, WidgetPrefs.FONT_CHOICES.map { it.second }, fontIdx) { pos ->
            cfg = cfg.copy(numFont = WidgetPrefs.FONT_CHOICES[pos].first)
            refreshPreviewAndWidgets(saveFirst = true)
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
            refreshPreviewAndWidgets(saveFirst = true)
        }

        swGold.isChecked = cfg.goldTexture
        swGold.setOnCheckedChangeListener { _, checked ->
            cfg = cfg.copy(goldTexture = checked)
            refreshPreviewAndWidgets(saveFirst = true)
        }

        etEv1Title.setText(cfg.ev1Label)
        etEv1Sub.setText(cfg.ev1Sub)
        btnEv1Time.text = formatButtonTime(cfg.ev1EpochMs)
        btnEv1Time.setOnClickListener {
            pickDateTime(cfg.ev1EpochMs) { chosen ->
                cfg = cfg.copy(ev1EpochMs = chosen)
                btnEv1Time.text = formatButtonTime(chosen)
                refreshPreviewAndWidgets(saveFirst = true)
            }
        }

        etEv2Title.setText(cfg.ev2Label)
        etEv2Sub.setText(cfg.ev2Sub)
        btnEv2Time.text = formatButtonTime(cfg.ev2EpochMs)
        btnEv2Time.setOnClickListener {
            pickDateTime(cfg.ev2EpochMs) { chosen ->
                cfg = cfg.copy(ev2EpochMs = chosen)
                btnEv2Time.text = formatButtonTime(chosen)
                refreshPreviewAndWidgets(saveFirst = true)
            }
        }

        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                cfg = cfg.copy(
                    ev1Label = etEv1Title.text.toString().ifBlank { "公测更新" },
                    ev1Sub = etEv1Sub.text.toString(),
                    ev2Label = etEv2Title.text.toString().ifBlank { "正式版 1.0" },
                    ev2Sub = etEv2Sub.text.toString()
                )
                WidgetPrefs.save(this@MainActivity, cfg)
                imgPreview.setImageBitmap(WidgetArtworkRenderer.render(this@MainActivity, cfg, previewSize))
            }
        }
        etEv1Title.addTextChangedListener(watcher)
        etEv1Sub.addTextChangedListener(watcher)
        etEv2Title.addTextChangedListener(watcher)
        etEv2Sub.addTextChangedListener(watcher)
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

    private fun refreshPreviewAndWidgets(saveFirst: Boolean) {
        if (saveFirst) {
            WidgetPrefs.save(this, cfg)
        }
        imgPreview.setImageBitmap(WidgetArtworkRenderer.render(this, cfg, previewSize))
        BaseNrfwWidgetProvider.updateAllWidgets(this)
        WidgetUpdateScheduler.ensureScheduled(this)
    }

    private fun pinCurrentWidgetToLauncher() {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            Toast.makeText(this, "当前桌面不支持一键钉选，请长按桌面手动添加「恶意不息」小组件", Toast.LENGTH_LONG).show()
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
