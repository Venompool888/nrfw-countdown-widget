package com.nrfw.countdownwidget

import android.content.Context
import android.graphics.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Renders pixel-accurate NRFW dark-fantasy countdown widgets across all 4 Android sizes
 * and all 4 art directions onto ARGB_8888 Bitmaps for AppWidget ImageView display.
 */
object WidgetArtworkRenderer {

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()
    @Volatile
    private var cachedLiftedFoil: Bitmap? = null

    private val SCREEN_BLEND_ICONS = setOf(
        "uiLoadingImage.png",
        "uiPathOfTormentIcon.png"
    )

    private fun typeface(context: Context, filename: String): Typeface {
        return typefaceCache.getOrPut(filename) {
            Typeface.createFromAsset(context.assets, "fonts/$filename")
        }
    }

    private fun artBitmap(context: Context, filename: String): Bitmap? {
        return bitmapCache.getOrPut(filename) {
            runCatching {
                context.assets.open("art/$filename").use { BitmapFactory.decodeStream(it) }
            }.getOrNull() ?: return null
        }
    }

    private fun liftedFoilBitmap(context: Context): Bitmap? {
        cachedLiftedFoil?.let { return it }
        val src = artBitmap(context, "uiGoldFontMaterial.png") ?: return null
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        // Compress dark charcoal spots in the raw game texture into a clean 90%..100% foil grain
        val cm = ColorMatrix(
            floatArrayOf(
                0.10f, 0f, 0f, 0f, 230f,
                0f, 0.10f, 0f, 0f, 229f,
                0f, 0f, 0.10f, 0f, 227f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        c.drawBitmap(src, 0f, 0f, p)
        cachedLiftedFoil = out
        return out
    }

    private fun makeGoldPaint(
        context: Context,
        tf: Typeface,
        textSizePx: Float,
        goldFoil: Boolean,
        topY: Float,
        bottomY: Float
    ): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = tf
            textSize = textSizePx
            setShadowLayer(textSizePx * 0.10f, 0f, textSizePx * 0.05f, Color.argb(235, 0, 0, 0))
            if (goldFoil) {
                val grad = LinearGradient(
                    0f, topY, 0f, bottomY,
                    intArrayOf(
                        Color.parseColor("#FFFDF5"),
                        Color.parseColor("#FCE3A1"),
                        Color.parseColor("#E8BC66"),
                        Color.parseColor("#C89342")
                    ),
                    floatArrayOf(0f, 0.38f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                val foil = liftedFoilBitmap(context)
                shader = if (foil != null) {
                    val texShader = BitmapShader(foil, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                    ComposeShader(grad, texShader, PorterDuff.Mode.MULTIPLY)
                } else {
                    grad
                }
            } else {
                color = Color.parseColor("#FAF0DA")
            }
        }
    }

    private fun drawGoldText(canvas: Canvas, text: String, x: Float, y: Float, fillPaint: Paint) {
        val strokePaint = Paint(fillPaint).apply {
            shader = null
            clearShadowLayer()
            style = Paint.Style.STROKE
            strokeWidth = max(2.2f, fillPaint.textSize * 0.045f)
            strokeJoin = Paint.Join.ROUND
            color = Color.argb(235, 8, 6, 8)
        }
        canvas.drawText(text, x, y, strokePaint)
        canvas.drawText(text, x, y, fillPaint)
    }

    fun render(context: Context, cfg: WidgetConfig, size: WidgetSize): Bitmap {
        val w = size.widthPx.toFloat()
        val h = size.heightPx.toFloat()
        val renderScale = if (size == WidgetSize.SIZE_4X3) 1.0f else 1.25f
        val out = Bitmap.createBitmap(
            (size.widthPx * renderScale).toInt(),
            (size.heightPx * renderScale).toInt(),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        canvas.scale(renderScale, renderScale)

        val cornerR = if (size == WidgetSize.SIZE_4X1) 46f else 64f
        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, w, h), cornerR, cornerR, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Atmospheric Background & Art Direction Layer
        drawArtBackdrop(context, canvas, cfg, size, w, h)

        // 2. Determine whether header shows
        val effectiveHeader = if (size == WidgetSize.SIZE_2X2 && cfg.compact2x2Minimal) {
            HeaderStyle.MINIMAL
        } else {
            cfg.headerStyle
        }

        // 3. Draw Content Layout
        when (size) {
            WidgetSize.SIZE_4X1 -> drawSlim4x1(context, canvas, cfg, effectiveHeader, w, h)
            WidgetSize.SIZE_2X2 -> drawSquare2x2(context, canvas, cfg, effectiveHeader, w, h)
            WidgetSize.SIZE_4X2 -> drawDual4x2(context, canvas, cfg, effectiveHeader, w, h)
            WidgetSize.SIZE_4X3 -> drawAltar4x3(context, canvas, cfg, effectiveHeader, w, h)
        }

        canvas.restore()

        // 4. Outer subtle antique-gold stroke
        val borderAlpha = if (cfg.artStyle == ArtStyle.CATHEDRAL) 52 else 96
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = Color.argb(borderAlpha, 214, 174, 102)
        }
        canvas.drawRoundRect(RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), cornerR, cornerR, borderPaint)

        return out
    }

    private fun drawArtBackdrop(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        size: WidgetSize,
        w: Float,
        h: Float
    ) {
        when (cfg.artStyle) {
            ArtStyle.SCULPTED -> {
                val base = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w, h,
                        intArrayOf(Color.parseColor("#161311"), Color.parseColor("#0B0A0C"), Color.parseColor("#1B0F0C")),
                        floatArrayOf(0f, 0.58f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, base)

                // Warm ember glow on right
                val ember = Paint().apply {
                    shader = RadialGradient(
                        w * 0.84f, h * 0.56f, w * 0.55f,
                        intArrayOf(Color.argb(78, 174, 46, 22), Color.TRANSPARENT),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, ember)

                // Faint arcane wheel
                artBitmap(context, "uiMainMenuWheel.png")?.let { wheel ->
                    val wd = w * 0.62f
                    val hd = wd * (wheel.height.toFloat() / wheel.width)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 36 }
                    canvas.save()
                    canvas.translate(w - wd * 0.72f, -hd * 0.18f)
                    canvas.rotate(-14f, wd / 2f, hd / 2f)
                    canvas.drawBitmap(wheel, null, RectF(0f, 0f, wd, hd), p)
                    canvas.restore()
                }

                // Fire sparks
                artBitmap(context, "uiNRFTWlogoFireSpark.png")?.let { sparks ->
                    val sw = w * 0.34f
                    val sh = sw * (sparks.height.toFloat() / sparks.width)
                    val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = 115
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    }
                    canvas.drawBitmap(sparks, null, RectF(w - sw - 24f, 18f, w - 24f, 18f + sh), p)
                }

                // Right bleeding sculpture (many hands or chosen emblem)
                artBitmap(context, cfg.iconFile)?.let { icon ->
                    val iconDim = when (size) {
                        WidgetSize.SIZE_4X1 -> h * 1.15f
                        WidgetSize.SIZE_2X2 -> w * 0.72f
                        WidgetSize.SIZE_4X3 -> w * 0.52f
                        WidgetSize.SIZE_4X2 -> w * 0.42f
                    }
                    val cx = when (size) {
                        WidgetSize.SIZE_2X2 -> w * 0.78f
                        WidgetSize.SIZE_4X1 -> w * 0.94f
                        else -> w * 0.85f
                    }
                    val cy = when (size) {
                        WidgetSize.SIZE_2X2 -> h * 0.54f
                        else -> h * 0.63f
                    }
                    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = when (size) {
                            WidgetSize.SIZE_2X2 -> 100
                            WidgetSize.SIZE_4X1 -> 125
                            else -> 235
                        }
                        if (SCREEN_BLEND_ICONS.contains(cfg.iconFile)) {
                            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                        }
                    }
                    val dst = RectF(cx - iconDim / 2f, cy - iconDim / 2f, cx + iconDim / 2f, cy + iconDim / 2f)
                    canvas.drawBitmap(icon, null, dst, p)
                }

                // Readability veil
                if (size == WidgetSize.SIZE_2X2) {
                    val radialVeil = Paint().apply {
                        shader = RadialGradient(
                            w * 0.42f, h * 0.50f, w * 0.68f,
                            intArrayOf(Color.argb(205, 10, 9, 12), Color.argb(115, 10, 9, 12)),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, radialVeil)
                } else if (size == WidgetSize.SIZE_4X1) {
                    val veil = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, w, 0f,
                            intArrayOf(Color.argb(238, 10, 9, 11), Color.argb(216, 10, 9, 11), Color.argb(72, 10, 9, 11)),
                            floatArrayOf(0f, 0.72f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, veil)
                } else {
                    val veil = Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, w, 0f,
                            intArrayOf(Color.argb(232, 10, 9, 11), Color.argb(200, 10, 9, 11), Color.argb(24, 10, 9, 11)),
                            floatArrayOf(0f, 0.56f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, veil)
                }
            }

            ArtStyle.CRIMSON -> {
                artBitmap(context, "steam_library_hero.jpg")?.let { hero ->
                    // Crop right half of hero (showing warriors + spiral of many hands) to fit widget aspect
                    val cropW = min(hero.width.toFloat(), hero.height * (w / h) * 1.15f)
                    val srcLeft = max(0f, hero.width - cropW)
                    val srcRect = Rect(srcLeft.toInt(), 0, hero.width, hero.height)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    canvas.drawBitmap(hero, srcRect, RectF(0f, 0f, w, h), p)
                } ?: canvas.drawColor(Color.parseColor("#180A0A"))

                val veil = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, w, 0f,
                        intArrayOf(Color.argb(242, 12, 7, 8), Color.argb(206, 16, 8, 9), Color.argb(64, 14, 7, 8)),
                        floatArrayOf(0f, 0.52f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, veil)
            }

            ArtStyle.CATHEDRAL -> {
                // Translucent dark-smoke radial veil so user wallpaper breathes through
                val mist = Paint().apply {
                    shader = RadialGradient(
                        w / 2f, h / 2f, max(w, h) * 0.72f,
                        intArrayOf(Color.argb(175, 11, 11, 15), Color.argb(95, 8, 8, 12)),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, mist)

                val emblemName = if (cfg.iconFile == "app_icon_many_hands.png") "uiLoadingImage.png" else cfg.iconFile
                artBitmap(context, emblemName)?.let { rose ->
                    val dim = min(w, h) * 0.92f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = 62
                        colorFilter = PorterDuffColorFilter(Color.parseColor("#E3B86A"), PorterDuff.Mode.MULTIPLY)
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    }
                    canvas.drawBitmap(rose, null, RectF((w - dim) / 2f, (h - dim) / 2f, (w + dim) / 2f, (h + dim) / 2f), p)
                }
                drawTopBottomOrnaments(context, canvas, "uiOrnamentTopCentre.png", "uiOrnamentBottomCentre.png", w, h)
            }

            ArtStyle.MANUSCRIPT -> {
                artBitmap(context, "uiPopupWindowBackground.png")?.let { bg ->
                    canvas.drawBitmap(bg, null, RectF(0f, 0f, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                } ?: canvas.drawColor(Color.parseColor("#101116"))

                artBitmap(context, "uiDeathScreenHandOrnaments.png")?.let { hands ->
                    val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = 38
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    }
                    canvas.drawBitmap(hands, null, RectF(0f, 0f, w, h), p)
                }

                // Inner gothic hairline border
                val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = Color.argb(48, 214, 174, 102)
                }
                canvas.drawRoundRect(RectF(14f, 14f, w - 14f, h - 14f), 48f, 48f, innerBorder)
                drawTopBottomOrnaments(context, canvas, "uiBoonScreenTitleOrnament.png", "uiOrnamentBottomCentre.png", w, h)
            }
        }
    }

    private fun drawTopBottomOrnaments(
        context: Context,
        canvas: Canvas,
        topName: String,
        botName: String,
        w: Float,
        h: Float
    ) {
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 155 }
        artBitmap(context, topName)?.let { top ->
            val oh = 24f
            val ow = oh * (top.width.toFloat() / top.height)
            canvas.drawBitmap(top, null, RectF((w - ow) / 2f, 10f, (w + ow) / 2f, 10f + oh), p)
        }
        artBitmap(context, botName)?.let { bot ->
            val oh = 20f
            val ow = oh * (bot.width.toFloat() / bot.height)
            canvas.drawBitmap(bot, null, RectF((w - ow) / 2f, h - oh - 10f, (w + ow) / 2f, h - 10f), p)
        }
    }

    private fun drawHeaderLogo(
        context: Context,
        canvas: Canvas,
        size: WidgetSize,
        style: HeaderStyle,
        left: Float,
        top: Float,
        maxW: Float,
        maxH: Float,
        centered: Boolean
    ): Float {
        if (style == HeaderStyle.MINIMAL) return 0f

        if (style == HeaderStyle.BILINGUAL_FORGED) {
            if (size == WidgetSize.SIZE_4X1) {
                val bmp = artBitmap(context, "logo_cn_seal.png") ?: return 0f
                val scale = min(maxW / bmp.width, maxH / bmp.height)
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                val dx = if (centered) left + (maxW - dw) / 2f else left
                val dy = top + (maxH - dh) / 2f
                canvas.drawBitmap(bmp, null, RectF(dx, dy, dx + dw, dy + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                return maxH
            }

            val bmp = artBitmap(context, "logo_cn_wide.png")
            val subTf = typeface(context, "MarcellusSC-Regular.otf")
            val subText = "NO REST FOR THE WICKED"
            val subSize = when (size) {
                WidgetSize.SIZE_2X2 -> 18f
                WidgetSize.SIZE_4X3 -> 22f
                else -> 20f
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = subTf
                textSize = subSize
                color = Color.argb(205, 229, 198, 138)
                letterSpacing = if (size == WidgetSize.SIZE_2X2) 0.16f else 0.20f
                textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
                setShadowLayer(4f, 0f, 2f, Color.BLACK)
            }
            val gap = if (size == WidgetSize.SIZE_2X2) 6f else 10f
            val cnMaxH = maxH - subSize - gap
            var cnBottom = top + cnMaxH
            var cnCenterX = left + maxW / 2f
            if (bmp != null && cnMaxH > 0f) {
                val scale = min(maxW / bmp.width, cnMaxH / bmp.height)
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                val dx = if (centered) left + (maxW - dw) / 2f else left
                val totalLockupH = dh + gap + subSize
                val dy = top + (maxH - totalLockupH) / 2f
                canvas.drawBitmap(bmp, null, RectF(dx, dy, dx + dw, dy + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                cnBottom = dy + dh
                cnCenterX = dx + dw / 2f
            }
            val subX = if (centered) left + maxW / 2f else cnCenterX
            if (!centered) {
                subPaint.textAlign = Paint.Align.CENTER
            }
            canvas.drawText(subText, subX, cnBottom + gap + subSize * 0.85f, subPaint)
            return maxH
        }

        val assetName = when (style) {
            HeaderStyle.EN_FORGED -> when (size) {
                WidgetSize.SIZE_4X1, WidgetSize.SIZE_2X2 -> "logo_en_compact.png"
                WidgetSize.SIZE_4X2, WidgetSize.SIZE_4X3 -> "logo_en_wide.png"
            }
            HeaderStyle.CN_FORGED -> when (size) {
                WidgetSize.SIZE_4X1 -> "logo_cn_seal.png"
                WidgetSize.SIZE_4X2, WidgetSize.SIZE_4X3, WidgetSize.SIZE_2X2 -> "logo_cn_wide.png"
            }
            HeaderStyle.EN_COMPACT -> "logo_en_compact.png"
            HeaderStyle.BREACH_LOGO -> "logo_breach_trimmed.png"
            HeaderStyle.TOGETHER_LOGO -> "steam_logo_together.png"
            else -> return 0f
        }
        val bmp = artBitmap(context, assetName) ?: return 0f
        val scale = min(maxW / bmp.width, maxH / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val dx = if (centered) left + (maxW - dw) / 2f else left
        val dy = top + (maxH - dh) / 2f
        canvas.drawBitmap(bmp, null, RectF(dx, dy, dx + dw, dy + dh), Paint(Paint.FILTER_BITMAP_FLAG))
        return maxH
    }

    private fun drawDivider(context: Context, canvas: Canvas, left: Float, y: Float, width: Float) {
        val div = artBitmap(context, "uiWickedDivider.png") ?: return
        val h = 16f
        val p = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = 185 }
        canvas.drawBitmap(div, null, RectF(left, y, left + width, y + h), p)
    }

    private fun formatShortDate(epochMs: Long): String =
        SimpleDateFormat("MM.dd", Locale.getDefault()).format(Date(epochMs))

    private data class TimeParts(val isLive: Boolean, val days: Long, val hours: Long, val mins: Long)

    private fun splitRemaining(epochMs: Long): TimeParts {
        val diff = epochMs - System.currentTimeMillis()
        if (diff <= 0L) return TimeParts(true, 0, 0, 0)
        val totalMin = diff / 60_000L
        return TimeParts(
            isLive = false,
            days = totalMin / (24 * 60),
            hours = (totalMin % (24 * 60)) / 60,
            mins = totalMin % 60
        )
    }

    private fun drawEventColumn(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        title: String,
        sub: String,
        epochMs: Long,
        left: Float,
        top: Float,
        colW: Float,
        centered: Boolean,
        daysSize: Float,
        hmSize: Float,
        isEndPhase: Boolean = false
    ) {
        val cnTf = typeface(context, "NotoSerifSC-Bold.otf")
        val subTf = typeface(context, "MarcellusSC-Regular.otf")
        val numTf = typeface(context, cfg.numFont)
        val parts = splitRemaining(epochMs)

        val align = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
        val anchorX = if (centered) left + colW / 2f else left

        // Title + Date Stamp
        val titleSize = daysSize * 0.34f
        val stampStr = formatShortDate(epochMs)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cnTf
            textSize = titleSize
            color = Color.parseColor("#F1E4CB")
            setShadowLayer(4f, 0f, 2f, Color.BLACK)
        }
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = subTf
            textSize = titleSize * 0.72f
            color = Color.argb(185, 214, 174, 102)
        }
        val titleW = titlePaint.measureText(title)
        val stampW = stampPaint.measureText(stampStr)
        val rowGap = 14f
        val totalHeadW = titleW + rowGap + stampW
        val headStartX = if (centered) anchorX - totalHeadW / 2f else left
        val yTitle = top + titleSize
        canvas.drawText(title, headStartX, yTitle, titlePaint)
        canvas.drawText(stampStr, headStartX + titleW + rowGap, yTitle, stampPaint)

        // English subtitle (skip when identical to title so EN doesn't repeat "Open Beta" twice)
        val subSize = daysSize * 0.21f
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = subTf
            textSize = subSize
            color = Color.argb(145, 214, 174, 102)
            letterSpacing = 0.11f
            textAlign = align
        }
        val ySub = yTitle + subSize * 1.35f
        if (sub.isNotBlank() && !sub.equals(title, ignoreCase = true)) {
            canvas.drawText(sub, anchorX, ySub, subPaint)
        }

        // Giant Days + unit
        val isZh = cfg.appLang == AppLang.ZH
        val unitStr = if (isZh) "天" else "D"
        val liveStr = if (isEndPhase) {
            if (isZh) "已结束" else "ENDED"
        } else {
            if (isZh) "已到来" else "LIVE"
        }
        val daysStr = if (parts.isLive) liveStr else parts.days.toString()
        val yDays = ySub + daysSize * 1.02f
        val daysPaint = makeGoldPaint(
            context,
            if (parts.isLive) (if (isZh) cnTf else subTf) else numTf,
            if (parts.isLive) daysSize * 0.65f else daysSize,
            cfg.goldTexture,
            yDays - daysSize,
            yDays
        )
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (isZh) cnTf else subTf
            textSize = daysSize * 0.32f
            color = Color.argb(235, 245, 224, 180)
            setShadowLayer(4f, 0f, 2f, Color.argb(220, 0, 0, 0))
        }
        val dW = daysPaint.measureText(daysStr)
        val uW = if (parts.isLive) 0f else unitPaint.measureText(unitStr) + 10f
        val daysStartX = if (centered) anchorX - (dW + uW) / 2f else left
        drawGoldText(canvas, daysStr, daysStartX, yDays, daysPaint)
        if (!parts.isLive) {
            canvas.drawText(unitStr, daysStartX + dW + 10f, yDays, unitPaint)
        }

        // HH : MM secondary row
        val yHm = yDays + hmSize * 1.32f
        drawHmRow(context, canvas, cfg, parts, anchorX, left, yHm, hmSize, centered, numTf, cnTf)
    }

    private fun drawHmRow(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        parts: TimeParts,
        anchorX: Float,
        left: Float,
        baselineY: Float,
        hmSize: Float,
        centered: Boolean,
        numTf: Typeface,
        cnTf: Typeface
    ) {
        val hStr = String.format(Locale.US, "%02d", parts.hours)
        val mStr = String.format(Locale.US, "%02d", parts.mins)
        val numPaint = makeGoldPaint(context, numTf, hmSize, cfg.goldTexture, baselineY - hmSize, baselineY)

        if (cfg.colonStyle == ColonStyle.HAN) {
            val isZh = cfg.appLang == AppLang.ZH
            val unitTf = if (isZh) cnTf else typeface(context, "MarcellusSC-Regular.otf")
            val hUnit = if (isZh) "时 " else "h "
            val mUnit = if (isZh) "分" else "m"
            val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = unitTf
                textSize = hmSize * (if (isZh) 0.66f else 0.70f)
                color = Color.argb(225, 240, 214, 162)
                setShadowLayer(3f, 0f, 1.5f, Color.argb(220, 0, 0, 0))
            }
            val totalW = numPaint.measureText(hStr) + unitPaint.measureText(hUnit) +
                numPaint.measureText(mStr) + unitPaint.measureText(mUnit)
            var x = if (centered) anchorX - totalW / 2f else left
            drawGoldText(canvas, hStr, x, baselineY, numPaint); x += numPaint.measureText(hStr)
            canvas.drawText(hUnit, x, baselineY, unitPaint); x += unitPaint.measureText(hUnit)
            drawGoldText(canvas, mStr, x, baselineY, numPaint); x += numPaint.measureText(mStr)
            canvas.drawText(mUnit, x, baselineY, unitPaint)
            return
        }

        val sep = if (cfg.colonStyle == ColonStyle.RUBY) " · " else " : "
        val sepPaint = if (cfg.colonStyle == ColonStyle.RUBY) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = numTf
                textSize = hmSize
                color = Color.parseColor("#CF4436")
                setShadowLayer(12f, 0f, 0f, Color.argb(180, 207, 68, 54))
            }
        } else {
            numPaint
        }

        val hw = numPaint.measureText(hStr)
        val sw = sepPaint.measureText(sep)
        val mw = numPaint.measureText(mStr)
        val totalW = hw + sw + mw
        var x = if (centered) anchorX - totalW / 2f else left
        drawGoldText(canvas, hStr, x, baselineY, numPaint); x += hw
        if (cfg.colonStyle == ColonStyle.RUBY) {
            canvas.drawText(sep, x, baselineY - hmSize * 0.05f, sepPaint)
        } else {
            drawGoldText(canvas, sep, x, baselineY - hmSize * 0.05f, sepPaint)
        }
        x += sw
        drawGoldText(canvas, mStr, x, baselineY, numPaint)
    }

    private fun drawAxisGem(canvas: Canvas, cx: Float, top: Float, bottom: Float, horizontal: Boolean, left: Float = 0f, right: Float = 0f) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.2f
            color = Color.argb(105, 214, 174, 102)
        }
        val gemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B83227")
            setShadowLayer(10f, 0f, 0f, Color.argb(210, 184, 50, 39))
        }
        val gemStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(150, 214, 174, 102)
        }
        val r = 7f
        val cy = (top + bottom) / 2f
        if (horizontal) {
            canvas.drawLine(left, cy, cx - 18f, cy, linePaint)
            canvas.drawLine(cx + 18f, cy, right, cy, linePaint)
        } else {
            canvas.drawLine(cx, top, cx, cy - 18f, linePaint)
            canvas.drawLine(cx, cy + 18f, cx, bottom, linePaint)
        }
        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        canvas.drawPath(diamond, gemPaint)
        canvas.drawPath(diamond, gemStroke)
    }

    private fun drawDual4x2(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        headerStyle: HeaderStyle,
        w: Float,
        h: Float
    ) {
        val centered = cfg.artStyle == ArtStyle.CATHEDRAL || cfg.artStyle == ArtStyle.MANUSCRIPT
        val padX = 48f
        val contentMaxW = when {
            centered -> w - padX * 2f
            cfg.artStyle == ArtStyle.CRIMSON -> w * 0.70f
            else -> w * 0.72f
        }
        val headerH = if (headerStyle == HeaderStyle.MINIMAL) 0f else 128f
        val blockH = 228f
        val totalH = if (headerH > 0f) headerH + 26f + blockH else blockH
        val startY = max(32f, (h - totalH) / 2f)

        if (headerH > 0f) {
            val logoMaxW = if (centered) contentMaxW else w - padX * 2f
            drawHeaderLogo(context, canvas, WidgetSize.SIZE_4X2, headerStyle, padX, startY, logoMaxW, headerH, centered)
            drawDivider(context, canvas, padX, startY + headerH + 6f, if (centered) contentMaxW else w - padX * 2f)
        }

        val evTop = startY + (if (headerH > 0f) headerH + 34f else 0f)
        val axisGap = 38f
        val colW = (contentMaxW - axisGap) / 2f
        val ev1 = cfg.activeEv1()
        drawEventColumn(
            context, canvas, cfg,
            ev1.label, ev1.sub, ev1.targetMs,
            padX, evTop, colW, centered, 108f, 40f,
            isEndPhase = ev1.isEndPhase
        )
        drawAxisGem(canvas, padX + colW + axisGap / 2f, evTop + 20f, evTop + 218f, horizontal = false)
        drawEventColumn(context, canvas, cfg, cfg.ev2Label, cfg.ev2Sub, cfg.ev2EpochMs, padX + colW + axisGap, evTop, colW, centered, 108f, 40f)
    }

    private fun drawAltar4x3(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        headerStyle: HeaderStyle,
        w: Float,
        h: Float
    ) {
        val centered = cfg.artStyle == ArtStyle.CATHEDRAL || cfg.artStyle == ArtStyle.MANUSCRIPT
        val padX = 56f
        val contentMaxW = if (centered) w - padX * 2f else w * 0.76f
        val headerH = if (headerStyle == HeaderStyle.MINIMAL) 0f else 148f
        val blockH = 256f
        val totalH = (if (headerH > 0f) headerH + 34f else 0f) + blockH * 2f + 36f
        val startY = max(36f, (h - totalH) / 2f)

        var y = startY
        if (headerH > 0f) {
            drawHeaderLogo(context, canvas, WidgetSize.SIZE_4X3, headerStyle, padX, y, w - padX * 2f, headerH, centered)
            drawDivider(context, canvas, padX, y + headerH + 8f, w - padX * 2f)
            y += headerH + 34f
        }

        val ev1 = cfg.activeEv1()
        drawEventColumn(
            context, canvas, cfg,
            ev1.label, ev1.sub, ev1.targetMs,
            padX, y, contentMaxW, centered, 114f, 42f,
            isEndPhase = ev1.isEndPhase
        )
        y += blockH
        drawAxisGem(canvas, padX + contentMaxW / 2f, y + 6f, y + 30f, horizontal = true, left = padX, right = padX + contentMaxW)
        y += 36f
        drawEventColumn(context, canvas, cfg, cfg.ev2Label, cfg.ev2Sub, cfg.ev2EpochMs, padX, y, contentMaxW, centered, 114f, 42f)
    }

    private fun drawSlim4x1(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        headerStyle: HeaderStyle,
        w: Float,
        h: Float
    ) {
        val padX = 36f
        var x = padX
        if (headerStyle != HeaderStyle.MINIMAL) {
            val lw = 248f
            val lh = 148f
            drawHeaderLogo(context, canvas, WidgetSize.SIZE_4X1, headerStyle, x, (h - lh) / 2f, lw, lh, centered = false)
            x += lw + 22f
        }
        val remW = w - x - padX
        val colW = (remW - 30f) / 2f
        val cnTf = typeface(context, "NotoSerifSC-Bold.otf")
        val subTf = typeface(context, "MarcellusSC-Regular.otf")
        val numTf = typeface(context, cfg.numFont)
        val isZh = cfg.appLang == AppLang.ZH
        val unitStr = if (isZh) "天" else "D"
        val liveStr = if (isZh) "已到来" else "LIVE"

        fun drawSlimEvent(title: String, epochMs: Long, ex: Float, isEndPhase: Boolean = false) {
            val parts = splitRemaining(epochMs)
            val eventLiveStr = if (isEndPhase) {
                if (isZh) "已结束" else "ENDED"
            } else {
                liveStr
            }
            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cnTf; textSize = 31f; color = Color.parseColor("#F1E4CB")
                setShadowLayer(4f, 0f, 2f, Color.BLACK)
            }
            canvas.drawText(title, ex, 66f, titleP)
            if (parts.isLive) {
                val liveP = makeGoldPaint(context, if (isZh) cnTf else subTf, 46f, cfg.goldTexture, 92f, 144f)
                drawGoldText(canvas, eventLiveStr, ex, 138f, liveP)
            } else {
                val dStr = parts.days.toString()
                val dPaint = makeGoldPaint(context, numTf, 74f, cfg.goldTexture, 78f, 148f)
                val unitP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = if (isZh) cnTf else subTf
                    textSize = 30f
                    color = Color.argb(235, 245, 224, 180)
                    setShadowLayer(4f, 0f, 2f, Color.argb(220, 0, 0, 0))
                }
                val dw = dPaint.measureText(dStr)
                drawGoldText(canvas, dStr, ex, 144f, dPaint)
                canvas.drawText(unitStr, ex + dw + 6f, 144f, unitP)
            }
            drawHmRow(context, canvas, cfg, parts, ex, ex, 192f, 36f, false, numTf, cnTf)
        }

        val ev1 = cfg.activeEv1()
        drawSlimEvent(ev1.label, ev1.targetMs, x, isEndPhase = ev1.isEndPhase)
        drawAxisGem(canvas, x + colW + 15f, 32f, h - 32f, horizontal = false)
        drawSlimEvent(cfg.ev2Label, cfg.ev2EpochMs, x + colW + 30f)
    }

    private fun drawSquare2x2(
        context: Context,
        canvas: Canvas,
        cfg: WidgetConfig,
        headerStyle: HeaderStyle,
        w: Float,
        h: Float
    ) {
        val cnTf = typeface(context, "NotoSerifSC-Bold.otf")
        val subTf = typeface(context, "MarcellusSC-Regular.otf")
        val numTf = typeface(context, cfg.numFont)
        val isZh = cfg.appLang == AppLang.ZH
        val unitStr = if (isZh) "天" else "D"
        val liveStr = if (isZh) "已到来" else "LIVE"
        val unitTf = if (isZh) cnTf else subTf
        val ev1 = cfg.activeEv1()
        val ev1LiveStr = if (ev1.isEndPhase) {
            if (isZh) "已结束" else "ENDED"
        } else {
            liveStr
        }
        val p1 = splitRemaining(ev1.targetMs)
        val p2 = splitRemaining(cfg.ev2EpochMs)
        val ev1Digits = if (p1.isLive) 3 else p1.days.toString().length

        if (headerStyle == HeaderStyle.MINIMAL) {
            val padX = 36f
            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cnTf; textSize = 46f; color = Color.parseColor("#F4EBDD")
                setShadowLayer(6f, 0f, 2f, Color.BLACK)
            }
            val stampP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = subTf; textSize = 32f; color = Color.argb(195, 224, 186, 114)
            }
            val s1 = formatShortDate(ev1.targetMs)
            val t1W = titleP.measureText(ev1.label)
            val d1W = stampP.measureText(s1)
            val headX = w / 2f - (t1W + 16f + d1W) / 2f
            val yT1 = 84f
            canvas.drawText(ev1.label, headX, yT1, titleP)
            canvas.drawText(s1, headX + t1W + 16f, yT1, stampP)

            if (ev1.sub.isNotBlank() && !ev1.sub.equals(ev1.label, ignoreCase = true)) {
                val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = subTf
                    textSize = 22f
                    color = Color.argb(165, 224, 186, 114)
                    letterSpacing = 0.14f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(ev1.sub, w / 2f, 118f, subP)
            }

            val daysSize1 = when {
                p1.isLive -> 96f
                ev1Digits >= 3 -> 168f
                else -> 210f
            }
            val yD1 = when {
                p1.isLive -> 252f
                ev1Digits >= 3 -> 284f
                else -> 300f
            }
            val dStr1 = if (p1.isLive) ev1LiveStr else p1.days.toString()
            val dPaint1 = makeGoldPaint(
                context, if (p1.isLive) unitTf else numTf,
                daysSize1, cfg.goldTexture, yD1 - daysSize1, yD1
            )
            val uPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = unitTf; textSize = 56f; color = Color.argb(225, 236, 211, 162)
            }
            val dw1 = dPaint1.measureText(dStr1)
            val uw1 = if (p1.isLive) 0f else uPaint1.measureText(unitStr) + 12f
            val dx1 = w / 2f - (dw1 + uw1) / 2f
            drawGoldText(canvas, dStr1, dx1, yD1, dPaint1)
            if (!p1.isLive) canvas.drawText(unitStr, dx1 + dw1 + 12f, yD1, uPaint1)

            val yHm1 = 382f
            drawHmRow(context, canvas, cfg, p1, w / 2f, padX, yHm1, 62f, true, numTf, cnTf)

            drawAxisGem(canvas, w / 2f, 424f, 448f, horizontal = true, left = padX + 16f, right = w - padX - 16f)

            val t2P = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = cnTf; textSize = 38f; color = Color.parseColor("#F4EBDD")
                setShadowLayer(4f, 0f, 2f, Color.BLACK)
            }
            val d2Str = if (p2.isLive) liveStr else p2.days.toString()
            val y2 = 516f
            val d2P = makeGoldPaint(context, if (p2.isLive) unitTf else numTf, 58f, cfg.goldTexture, y2 - 56f, y2)
            val u2P = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = unitTf; textSize = 32f; color = Color.argb(215, 233, 206, 154)
            }
            val w2Total = t2P.measureText(cfg.ev2Label) + 18f +
                d2P.measureText(d2Str) + (if (p2.isLive) 0f else 8f + u2P.measureText(unitStr))
            var x2 = w / 2f - w2Total / 2f
            canvas.drawText(cfg.ev2Label, x2, y2, t2P); x2 += t2P.measureText(cfg.ev2Label) + 18f
            drawGoldText(canvas, d2Str, x2, y2, d2P); x2 += d2P.measureText(d2Str) + 8f
            if (!p2.isLive) canvas.drawText(unitStr, x2, y2, u2P)
            return
        }

        // With Header (2x2)
        val padX = 34f
        val innerW = w - padX * 2f
        val headerH = 104f
        val headerTop = 26f
        drawHeaderLogo(context, canvas, WidgetSize.SIZE_2X2, headerStyle, padX, headerTop, innerW, headerH, centered = true)
        drawDivider(context, canvas, padX, headerTop + headerH + 4f, innerW)

        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cnTf; textSize = 40f; color = Color.parseColor("#F4EBDD")
            setShadowLayer(5f, 0f, 2f, Color.BLACK)
        }
        val stampP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = subTf; textSize = 28f; color = Color.argb(195, 224, 186, 114)
        }
        val s1 = formatShortDate(ev1.targetMs)
        val t1W = titleP.measureText(ev1.label)
        val d1W = stampP.measureText(s1)
        val headX = w / 2f - (t1W + 14f + d1W) / 2f
        val yT1 = 194f
        canvas.drawText(ev1.label, headX, yT1, titleP)
        canvas.drawText(s1, headX + t1W + 14f, yT1, stampP)

        val daysSize1 = when {
            p1.isLive -> 86f
            ev1Digits >= 3 -> 136f
            else -> 168f
        }
        val yD1 = when {
            p1.isLive -> 312f
            ev1Digits >= 3 -> 328f
            else -> 342f
        }
        val dStr1 = if (p1.isLive) ev1LiveStr else p1.days.toString()
        val dPaint1 = makeGoldPaint(
            context, if (p1.isLive) unitTf else numTf,
            daysSize1, cfg.goldTexture, yD1 - daysSize1, yD1
        )
        val uPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = unitTf; textSize = 46f; color = Color.argb(225, 236, 211, 162)
        }
        val dw1 = dPaint1.measureText(dStr1)
        val uw1 = if (p1.isLive) 0f else uPaint1.measureText(unitStr) + 10f
        val dx1 = w / 2f - (dw1 + uw1) / 2f
        drawGoldText(canvas, dStr1, dx1, yD1, dPaint1)
        if (!p1.isLive) canvas.drawText(unitStr, dx1 + dw1 + 10f, yD1, uPaint1)

        val yHm1 = 412f
        drawHmRow(context, canvas, cfg, p1, w / 2f, padX, yHm1, 52f, true, numTf, cnTf)

        drawAxisGem(canvas, w / 2f, 456f, 480f, horizontal = true, left = padX + 16f, right = w - padX - 16f)

        val t2P = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = cnTf; textSize = 34f; color = Color.parseColor("#F4EBDD")
            setShadowLayer(4f, 0f, 2f, Color.BLACK)
        }
        val d2Str = if (p2.isLive) liveStr else p2.days.toString()
        val y2 = 542f
        val d2P = makeGoldPaint(context, if (p2.isLive) unitTf else numTf, 52f, cfg.goldTexture, y2 - 50f, y2)
        val u2P = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = unitTf; textSize = 30f; color = Color.argb(215, 233, 206, 154)
        }
        val w2Total = t2P.measureText(cfg.ev2Label) + 16f +
            d2P.measureText(d2Str) + (if (p2.isLive) 0f else 8f + u2P.measureText(unitStr))
        var x2 = w / 2f - w2Total / 2f
        canvas.drawText(cfg.ev2Label, x2, y2, t2P); x2 += t2P.measureText(cfg.ev2Label) + 16f
        drawGoldText(canvas, d2Str, x2, y2, d2P); x2 += d2P.measureText(d2Str) + 8f
        if (!p2.isLive) canvas.drawText(unitStr, x2, y2, u2P)
    }
}
