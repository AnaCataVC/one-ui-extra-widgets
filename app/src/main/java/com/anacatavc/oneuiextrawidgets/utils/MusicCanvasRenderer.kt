package com.anacatavc.oneuiextrawidgets.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.anacatavc.oneuiextrawidgets.widgets.theme.OneUiCanvasPalette
import com.anacatavc.oneuiextrawidgets.widgets.theme.OneUiGlanceTokens
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic Canvas bitmap renderers for the iPod Classic Click Wheel, Discman body, and Cassette Walkman deck.
 */
object MusicCanvasRenderer {

    /**
     * Renders the iPod Classic Click Wheel ring with MENU text, geometric media icons, and center button.
     */
    fun renderIpodClickWheelBitmap(
        sizePx: Int = 220,
        isDarkTheme: Boolean = true,
        isPlaying: Boolean = false
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val outerR = sizePx * 0.46f
        val innerR = sizePx * 0.185f

        val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.IPOD_WHEEL_DARK else OneUiCanvasPalette.IPOD_WHEEL_LIGHT
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.IPOD_STROKE_DARK else OneUiCanvasPalette.IPOD_STROKE_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - innerR, cx, cy + innerR,
                if (isDarkTheme) OneUiCanvasPalette.IPOD_CENTER_TOP_DARK else OneUiCanvasPalette.IPOD_CENTER_TOP_LIGHT,
                if (isDarkTheme) OneUiCanvasPalette.IPOD_CENTER_BOTTOM_DARK else OneUiCanvasPalette.IPOD_CENTER_BOTTOM_LIGHT,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        val labelColor = if (isDarkTheme) OneUiCanvasPalette.IPOD_LABEL_DARK else OneUiCanvasPalette.IPOD_LABEL_LIGHT
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelColor
            textSize = sizePx * 0.085f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        canvas.drawCircle(cx, cy, outerR, wheelPaint)
        canvas.drawCircle(cx, cy, outerR, strokePaint)
        canvas.drawCircle(cx, cy, innerR, centerPaint)
        canvas.drawCircle(cx, cy, innerR, strokePaint)

        canvas.drawText("MENU", cx, cy - outerR * 0.65f, labelPaint)
        drawWheelMediaIcons(canvas, cx, cy, outerR, sizePx * 0.038f, labelColor)
        drawCenterPlayPauseIcon(canvas, cx, cy, innerR, isPlaying, labelColor)

        return bitmap
    }

    private fun drawCenterPlayPauseIcon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        innerR: Float,
        isPlaying: Boolean,
        color: Int
    ) {
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        if (isPlaying) {
            val barW = innerR * 0.22f
            val barH = innerR * 0.72f
            val gap = innerR * 0.16f
            canvas.drawRoundRect(
                RectF(cx - gap / 2f - barW, cy - barH / 2f, cx - gap / 2f, cy + barH / 2f),
                barW * 0.3f,
                barW * 0.3f,
                iconPaint
            )
            canvas.drawRoundRect(
                RectF(cx + gap / 2f, cy - barH / 2f, cx + gap / 2f + barW, cy + barH / 2f),
                barW * 0.3f,
                barW * 0.3f,
                iconPaint
            )
        } else {
            val halfH = innerR * 0.42f
            val halfW = innerR * 0.38f
            val shiftX = innerR * 0.06f
            val path = Path().apply {
                moveTo(cx - halfW + shiftX, cy - halfH)
                lineTo(cx + halfW + shiftX, cy)
                lineTo(cx - halfW + shiftX, cy + halfH)
                close()
            }
            canvas.drawPath(path, iconPaint)
        }
    }

    private fun drawWheelMediaIcons(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        iconR: Float,
        color: Int
    ) {
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        // Bottom: Pause double bar indicator
        val bottomY = cy + outerR * 0.71f
        val barW = iconR * 0.42f
        val barH = iconR * 1.45f
        val gap = iconR * 0.36f
        canvas.drawRect(cx - gap / 2f - barW, bottomY - barH / 2f, cx - gap / 2f, bottomY + barH / 2f, iconPaint)
        canvas.drawRect(cx + gap / 2f, bottomY - barH / 2f, cx + gap / 2f + barW, bottomY + barH / 2f, iconPaint)

        // Left: Previous track
        val prevX = cx - outerR * 0.68f
        canvas.drawRect(prevX - iconR * 1.15f, cy - iconR * 0.68f, prevX - iconR * 0.85f, cy + iconR * 0.68f, iconPaint)
        canvas.drawPath(horizontalTriangle(prevX - iconR * 0.8f, prevX + iconR * 0.15f, cy, iconR * 0.68f), iconPaint)
        canvas.drawPath(horizontalTriangle(prevX + iconR * 0.15f, prevX + iconR * 1.1f, cy, iconR * 0.68f), iconPaint)

        // Right: Next track
        val nextX = cx + outerR * 0.68f
        canvas.drawPath(horizontalTriangle(nextX - iconR * 0.15f, nextX - iconR * 1.1f, cy, iconR * 0.68f), iconPaint)
        canvas.drawPath(horizontalTriangle(nextX + iconR * 0.8f, nextX - iconR * 0.15f, cy, iconR * 0.68f), iconPaint)
        canvas.drawRect(nextX + iconR * 0.85f, cy - iconR * 0.68f, nextX + iconR * 1.15f, cy + iconR * 0.68f, iconPaint)
    }

    private fun horizontalTriangle(tipX: Float, baseX: Float, cy: Float, halfH: Float): Path =
        Path().apply {
            moveTo(tipX, cy)
            lineTo(baseX, cy - halfH)
            lineTo(baseX, cy + halfH)
            close()
        }

    /**
     * Renders a circular portable CD player (Discman) shell with metallic bevel rim,
     * COMPACT DISC / ESP ANTI-SHOCK branding, central pill module recess, and bottom speaker grille.
     */
    fun renderDiscmanBodyBitmap(
        sizePx: Int = 420,
        isDarkTheme: Boolean = true,
        opacityPct: Int = 100,
        progressFraction: Float = 0f,
        isPlaying: Boolean = false
    ): Bitmap {
        val alphaInt = OneUiGlanceTokens.bitmapAlphaFromOpacity(opacityPct)
        if (alphaInt == 0) {
            return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        }
        val progress = if (progressFraction.isNaN()) 0f else progressFraction.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val outerR = sizePx * 0.485f
        val bodyR = sizePx * 0.46f

        val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cy - outerR, 0f, cy + outerR,
                intArrayOf(
                    OneUiCanvasPalette.DISCMAN_BEVEL_TOP,
                    OneUiCanvasPalette.DISCMAN_BEVEL_MID,
                    OneUiCanvasPalette.DISCMAN_BEVEL_BOTTOM
                ),
                null,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, outerR, bevelPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cy - bodyR, 0f, cy + bodyR,
                if (isDarkTheme) OneUiCanvasPalette.DISCMAN_BODY_TOP_DARK else OneUiCanvasPalette.DISCMAN_BODY_TOP_LIGHT,
                if (isDarkTheme) OneUiCanvasPalette.DISCMAN_BODY_BOTTOM_DARK else OneUiCanvasPalette.DISCMAN_BODY_BOTTOM_LIGHT,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, bodyR, bodyPaint)

        val bodyRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_RIM_HIGHLIGHT
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.005f
        }
        canvas.drawCircle(cx, cy, bodyR, bodyRimPaint)

        // Outer bevel circular playback progress ring (track + active arc)
        val ringR = sizePx * 0.473f
        val ringRect = RectF(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
        val ringStroke = (sizePx * 0.017f).coerceAtLeast(3f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_PROGRESS_TRACK
            style = Paint.Style.STROKE
            strokeWidth = ringStroke
        }
        canvas.drawArc(ringRect, 0f, 360f, false, trackPaint)

        val sweepDeg = when {
            progress > 0f -> (progress * 360f).coerceIn(6f, 360f)
            isPlaying -> 10f
            else -> 0f
        }
        if (sweepDeg > 0f) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isPlaying) {
                    OneUiCanvasPalette.DISCMAN_PROGRESS_ACTIVE
                } else {
                    OneUiCanvasPalette.DISCMAN_LATCH_ACCENT
                }
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(ringRect, -90f, sweepDeg, false, progressPaint)
        }

        // Subtle top-right lid-release latch accent on the inner rim
        val latchR = bodyR * 0.96f
        val latchRect = RectF(cx - latchR, cy - latchR, cx + latchR, cy + latchR)
        val latchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_LATCH_ACCENT
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.014f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(latchRect, -64f, 22f, false, latchPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_TITLE_TEXT
            textSize = sizePx * 0.052f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_SUBTITLE_TEXT
            textSize = sizePx * 0.025f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("COMPACT DISC", cx, cy - bodyR * 0.62f, titlePaint)
        canvas.drawText("DIGITAL AUDIO  •  ESP ANTI-SHOCK", cx, cy - bodyR * 0.49f, subtitlePaint)

        val lcdW = bodyR * 1.48f
        val lcdH = bodyR * 0.54f
        val lcdCenterY = cy - bodyR * 0.12f
        val lcdRect = RectF(cx - lcdW / 2f, lcdCenterY - lcdH / 2f, cx + lcdW / 2f, lcdCenterY + lcdH / 2f)
        val lcdRadius = sizePx * 0.045f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_PILL_BG
            style = Paint.Style.FILL
        }
        val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_PILL_STROKE
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.006f
        }
        canvas.drawRoundRect(lcdRect, lcdRadius, lcdRadius, pillPaint)
        canvas.drawRoundRect(lcdRect, lcdRadius, lcdRadius, pillStrokePaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.DISCMAN_SPEAKER_DOT
            style = Paint.Style.FILL
        }
        val dotRadius = sizePx * 0.0085f
        val arcRadii = floatArrayOf(bodyR * 0.68f, bodyR * 0.78f, bodyR * 0.87f)
        val dotCounts = intArrayOf(9, 11, 13)
        for (row in arcRadii.indices) {
            val r = arcRadii[row]
            val count = dotCounts[row]
            val startAngle = 52.0
            val endAngle = 128.0
            for (i in 0 until count) {
                val t = if (count == 1) 0.5 else i.toDouble() / (count - 1)
                val angleRad = Math.toRadians(startAngle + t * (endAngle - startAngle))
                val dx = cx + (r * cos(angleRad)).toFloat()
                val dy = cy + (r * sin(angleRad)).toFloat()
                canvas.drawCircle(dx, dy, dotRadius, dotPaint)
            }
        }

        return applyBitmapOpacity(bitmap, alphaInt)
    }

    /**
     * Renders a retro Walkman compact cassette shell with corner micro-screws, creamy Type II label,
     * smoky center window with dynamically sized & rotating 6-tooth tape spools, guide rollers,
     * 100-50-0 ruler scale, 3-digit counter, LED VU peak bar, and bottom head bridge.
     */
    fun renderCassetteDeckBitmap(
        progressFraction: Float,
        sizePx: Int = 360,
        isDarkTheme: Boolean = true,
        isPlaying: Boolean = false,
        opacityPct: Int = 100,
        rotationPhaseDeg: Float = progressFraction * 280f
    ): Bitmap = CassetteDeckPainter.render(
        progressFraction = progressFraction,
        sizePx = sizePx,
        isDarkTheme = isDarkTheme,
        isPlaying = isPlaying,
        opacityPct = opacityPct,
        rotationPhaseDeg = rotationPhaseDeg
    )
}

private fun applyBitmapOpacity(bitmap: Bitmap, alphaInt: Int): Bitmap {
    if (alphaInt >= 255) return bitmap
    val fadedBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    val fadedCanvas = Canvas(fadedBitmap)
    val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = alphaInt }
    fadedCanvas.drawBitmap(bitmap, 0f, 0f, layerPaint)
    bitmap.recycle()
    return fadedBitmap
}

private object CassetteDeckPainter {

    fun render(
        progressFraction: Float,
        sizePx: Int,
        isDarkTheme: Boolean,
        isPlaying: Boolean,
        opacityPct: Int,
        rotationPhaseDeg: Float
    ): Bitmap {
        val safeSize = sizePx.coerceIn(120, 640)
        val widthPx = safeSize
        val heightPx = (safeSize * 7f / 12f).roundToInt().coerceAtLeast(70)
        val alphaInt = OneUiGlanceTokens.bitmapAlphaFromOpacity(opacityPct)
        if (alphaInt == 0) {
            return Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        }

        val progress = if (progressFraction.isNaN()) 0f else progressFraction.coerceIn(0f, 1f)
        val safePhase = if (rotationPhaseDeg.isNaN()) 0f else rotationPhaseDeg
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val pad = w * 0.018f
        val shellRect = RectF(pad, pad, w - pad, h - pad)
        val shellCorner = w * 0.048f

        val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, shellRect.top, 0f, shellRect.bottom,
                if (isDarkTheme) OneUiCanvasPalette.CASSETTE_BODY_TOP_DARK else OneUiCanvasPalette.CASSETTE_BODY_TOP_LIGHT,
                if (isDarkTheme) {
                    OneUiCanvasPalette.CASSETTE_BODY_BOTTOM_DARK
                } else {
                    OneUiCanvasPalette.CASSETTE_BODY_BOTTOM_LIGHT
                },
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(shellRect, shellCorner, shellCorner, shellPaint)

        val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.CASSETTE_BEVEL_DARK else OneUiCanvasPalette.CASSETTE_BEVEL_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.006f).coerceAtLeast(1.5f)
        }
        canvas.drawRoundRect(shellRect, shellCorner, shellCorner, bevelPaint)

        val recessInset = w * 0.032f
        val recessRect = RectF(
            shellRect.left + recessInset,
            shellRect.top + recessInset,
            shellRect.right - recessInset,
            shellRect.bottom - recessInset
        )
        val recessPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) {
                OneUiCanvasPalette.CASSETTE_RECESS_STROKE_DARK
            } else {
                OneUiCanvasPalette.CASSETTE_RECESS_STROKE_LIGHT
            }
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.003f).coerceAtLeast(1f)
        }
        canvas.drawRoundRect(recessRect, shellCorner * 0.65f, shellCorner * 0.65f, recessPaint)

        drawCassetteSideGrips(canvas, shellRect, w, h, isDarkTheme)
        drawCassetteScrews(canvas, shellRect, w, isDarkTheme)
        drawCassetteLabelAndWindow(canvas, w, h, progress, safePhase, isDarkTheme, isPlaying)
        drawCassetteBottomBridge(canvas, shellRect, w, h, safePhase, isDarkTheme, isPlaying)

        return applyBitmapOpacity(bitmap, alphaInt)
    }

    private fun drawCassetteSideGrips(
        canvas: Canvas,
        shellRect: RectF,
        w: Float,
        h: Float,
        isDarkTheme: Boolean
    ) {
        val gripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.CASSETTE_BEVEL_DARK else OneUiCanvasPalette.CASSETTE_BEVEL_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.004f).coerceAtLeast(1f)
            strokeCap = Paint.Cap.ROUND
        }
        val leftX1 = shellRect.left + w * 0.008f
        val leftX2 = shellRect.left + w * 0.024f
        val rightX1 = shellRect.right - w * 0.024f
        val rightX2 = shellRect.right - w * 0.008f
        for (i in 0 until 5) {
            val gy = h * (0.36f + i * 0.065f)
            canvas.drawLine(leftX1, gy, leftX2, gy, gripPaint)
            canvas.drawLine(rightX1, gy, rightX2, gy, gripPaint)
        }
    }

    private fun drawCassetteScrews(
        canvas: Canvas,
        shellRect: RectF,
        w: Float,
        isDarkTheme: Boolean
    ) {
        val screwR = (w * 0.014f).coerceAtLeast(2.2f)
        val inset = w * 0.048f
        val screwPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) {
                OneUiCanvasPalette.CASSETTE_SCREW_HEAD_DARK
            } else {
                OneUiCanvasPalette.CASSETTE_SCREW_HEAD_LIGHT
            }
            style = Paint.Style.FILL
        }
        val slotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_SCREW_SLOT
            style = Paint.Style.STROKE
            strokeWidth = (screwR * 0.36f).coerceAtLeast(1f)
            strokeCap = Paint.Cap.ROUND
        }
        val corners = arrayOf(
            shellRect.left + inset to shellRect.top + inset,
            shellRect.right - inset to shellRect.top + inset,
            shellRect.left + inset to shellRect.bottom - inset,
            shellRect.right - inset to shellRect.bottom - inset
        )
        for ((sx, sy) in corners) {
            canvas.drawCircle(sx, sy, screwR, screwPaint)
            val d = screwR * 0.56f
            canvas.drawLine(sx - d, sy - d, sx + d, sy + d, slotPaint)
            canvas.drawLine(sx - d, sy + d, sx + d, sy - d, slotPaint)
        }
    }

    private fun drawCassetteLabelAndWindow(
        canvas: Canvas,
        w: Float,
        h: Float,
        progress: Float,
        rotationPhaseDeg: Float,
        isDarkTheme: Boolean,
        isPlaying: Boolean
    ) {
        val labelRect = RectF(w * 0.088f, h * 0.095f, w * 0.912f, h * 0.725f)
        val labelRadius = w * 0.022f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.CASSETTE_LABEL_DARK else OneUiCanvasPalette.CASSETTE_LABEL_LIGHT
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(labelRect, labelRadius, labelRadius, labelPaint)

        // Classic horizontal Type II racing stripes clipped to label card
        val labelClip = Path().apply { addRoundRect(labelRect, labelRadius, labelRadius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(labelClip)

        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        stripePaint.color = OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_ORANGE
        canvas.drawRect(labelRect.left, labelRect.top + h * 0.128f, labelRect.right, labelRect.top + h * 0.156f, stripePaint)

        stripePaint.color = OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_RED
        canvas.drawRect(labelRect.left, labelRect.top + h * 0.164f, labelRect.right, labelRect.top + h * 0.184f, stripePaint)

        stripePaint.color = OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_AMBER
        canvas.drawRect(labelRect.left, labelRect.top + h * 0.190f, labelRect.right, labelRect.top + h * 0.204f, stripePaint)
        canvas.restore()

        val inkColor = if (isDarkTheme) {
            OneUiCanvasPalette.CASSETTE_LABEL_INK_DARK
        } else {
            OneUiCanvasPalette.CASSETTE_LABEL_INK_LIGHT
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = h * 0.068f
            textAlign = Paint.Align.LEFT
            isFakeBoldText = true
        }
        val badgeRect = RectF(
            labelRect.right - w * 0.082f,
            labelRect.top + h * 0.032f,
            labelRect.right - w * 0.026f,
            labelRect.top + h * 0.112f
        )
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_ORANGE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(badgeRect, h * 0.015f, h * 0.015f, badgePaint)
        val sidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_REEL_WHITE
            textSize = h * 0.064f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val headerY = labelRect.top + h * 0.095f
        canvas.drawText("TYPE II CrO2 • 90", labelRect.left + w * 0.032f, headerY, headerPaint)
        val sideTextY = badgeRect.centerY() - (sidePaint.descent() + sidePaint.ascent()) / 2f
        canvas.drawText("A", badgeRect.centerX(), sideTextY, sidePaint)

        // Dynamic LED VU Peak Meter on top-right of cassette label
        drawCassetteLedVuBar(
            canvas = canvas,
            rightX = badgeRect.left - w * 0.018f,
            centerY = badgeRect.centerY(),
            w = w,
            h = h,
            rotationPhaseDeg = rotationPhaseDeg,
            isPlaying = isPlaying
        )

        // Center dark smoky window revealing dynamic tape spools & 6-tooth hubs
        val winRect = RectF(w * 0.195f, h * 0.320f, w * 0.805f, h * 0.675f)
        val winRadius = winRect.height() * 0.24f
        val winPath = Path().apply { addRoundRect(winRect, winRadius, winRadius, Path.Direction.CW) }
        val winBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_WINDOW_BG
            style = Paint.Style.FILL
        }
        canvas.drawPath(winPath, winBgPaint)

        val leftSpoolX = w * 0.315f
        val rightSpoolX = w * 0.685f
        val spoolY = winRect.centerY()
        val hubR = h * 0.088f
        val minTapeR = hubR * 1.18f
        val maxTapeR = hubR * 2.42f
        val leftTapeR = interpolateTapeRadius(minTapeR, maxTapeR, 1f - progress)
        val rightTapeR = interpolateTapeRadius(minTapeR, maxTapeR, progress)

        canvas.save()
        canvas.clipPath(winPath)

        // Guide rollers and taut magnetic tape path connecting both reels
        drawWindowTapePathAndRollers(
            canvas = canvas,
            winRect = winRect,
            leftSpoolX = leftSpoolX,
            rightSpoolX = rightSpoolX,
            spoolY = spoolY,
            leftTapeR = leftTapeR,
            rightTapeR = rightTapeR,
            w = w,
            h = h,
            isPlaying = isPlaying
        )

        drawTapeSpool(canvas, leftSpoolX, spoolY, leftTapeR, hubR, rotationPhaseDeg)
        drawTapeSpool(canvas, rightSpoolX, spoolY, rightTapeR, hubR, -rotationPhaseDeg * 0.92f + 30f)
        drawWindowScaleTicks(canvas, cx = w * 0.5f, winRect = winRect, w = w, h = h)

        val glintPath = Path().apply {
            moveTo(winRect.left + w * 0.04f, winRect.top)
            lineTo(winRect.left + w * 0.18f, winRect.top)
            lineTo(winRect.left + w * 0.08f, winRect.bottom)
            lineTo(winRect.left - w * 0.04f, winRect.bottom)
            close()
        }
        val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_WINDOW_GLINT
            style = Paint.Style.FILL
        }
        canvas.drawPath(glintPath, glintPaint)
        canvas.restore()

        val winBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) {
                OneUiCanvasPalette.CASSETTE_WINDOW_BORDER_DARK
            } else {
                OneUiCanvasPalette.CASSETTE_WINDOW_BORDER_LIGHT
            }
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.005f).coerceAtLeast(1.4f)
        }
        canvas.drawPath(winPath, winBorderPaint)

        drawCassetteCounter(canvas, w * 0.5f, spoolY, w, h, progress, isPlaying)
    }

    private fun drawCassetteLedVuBar(
        canvas: Canvas,
        rightX: Float,
        centerY: Float,
        w: Float,
        h: Float,
        rotationPhaseDeg: Float,
        isPlaying: Boolean
    ) {
        val segCount = 6
        val segW = w * 0.017f
        val segH = h * 0.036f
        val segGap = w * 0.006f
        val totalW = segCount * segW + (segCount - 1) * segGap
        val startX = rightX - totalW
        val activeSegments = if (!isPlaying) {
            1
        } else {
            val wave = (sin(Math.toRadians(rotationPhaseDeg * 2.3)) + 1.0) * 0.5
            (2 + (wave * 4.0).roundToInt()).coerceIn(2, segCount)
        }
        val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for (i in 0 until segCount) {
            val left = startX + i * (segW + segGap)
            val rect = RectF(left, centerY - segH / 2f, left + segW, centerY + segH / 2f)
            segPaint.color = when {
                i >= activeSegments -> OneUiCanvasPalette.CASSETTE_VU_OFF
                i >= 5 -> OneUiCanvasPalette.CASSETTE_VU_RED
                i >= 3 -> OneUiCanvasPalette.CASSETTE_VU_AMBER
                else -> OneUiCanvasPalette.CASSETTE_VU_GREEN
            }
            canvas.drawRoundRect(rect, segH * 0.28f, segH * 0.28f, segPaint)
        }
    }

    private fun drawWindowTapePathAndRollers(
        canvas: Canvas,
        winRect: RectF,
        leftSpoolX: Float,
        rightSpoolX: Float,
        spoolY: Float,
        leftTapeR: Float,
        rightTapeR: Float,
        w: Float,
        h: Float,
        isPlaying: Boolean
    ) {
        val leftRollerX = winRect.left + w * 0.036f
        val rightRollerX = winRect.right - w * 0.036f
        val rollerY = winRect.bottom - h * 0.045f
        val rollerR = (h * 0.022f).coerceAtLeast(2f)

        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPlaying) {
                OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_AMBER
            } else {
                OneUiCanvasPalette.CASSETTE_TAPE_RIBBON
            }
            alpha = if (isPlaying) 185 else 150
            style = Paint.Style.STROKE
            strokeWidth = (h * 0.012f).coerceAtLeast(1.2f)
        }
        val tapePath = Path().apply {
            moveTo(leftSpoolX - leftTapeR * 0.65f, spoolY + leftTapeR * 0.65f)
            lineTo(leftRollerX, rollerY)
            lineTo(rightRollerX, rollerY)
            lineTo(rightSpoolX + rightTapeR * 0.65f, spoolY + rightTapeR * 0.65f)
        }
        canvas.drawPath(tapePath, ribbonPaint)

        val rollerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_GUIDE_ROLLER
            style = Paint.Style.FILL
        }
        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_HUB_CORE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(leftRollerX, rollerY, rollerR, rollerPaint)
        canvas.drawCircle(leftRollerX, rollerY, rollerR * 0.42f, pinPaint)
        canvas.drawCircle(rightRollerX, rollerY, rollerR, rollerPaint)
        canvas.drawCircle(rightRollerX, rollerY, rollerR * 0.42f, pinPaint)
    }

    private fun drawWindowScaleTicks(
        canvas: Canvas,
        cx: Float,
        winRect: RectF,
        w: Float,
        h: Float
    ) {
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_RULER_TICK
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.0032f).coerceAtLeast(1f)
        }
        val spanW = w * 0.16f
        val startX = cx - spanW / 2f
        val topTickY = winRect.top + h * 0.022f
        val botTickY = winRect.bottom - h * 0.022f
        val ticks = 9
        for (i in 0 until ticks) {
            val tx = startX + spanW * (i.toFloat() / (ticks - 1))
            val len = if (i % 4 == 0) h * 0.026f else h * 0.015f
            canvas.drawLine(tx, topTickY, tx, topTickY + len, tickPaint)
            canvas.drawLine(tx, botTickY - len, tx, botTickY, tickPaint)
        }
    }

    private fun interpolateTapeRadius(minR: Float, maxR: Float, fraction: Float): Float {
        val clamped = fraction.coerceIn(0f, 1f)
        val areaSq = minR * minR + (maxR * maxR - minR * minR) * clamped
        return sqrt(areaSq)
    }

    private fun drawTapeSpool(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        tapeR: Float,
        hubR: Float,
        rotationDeg: Float
    ) {
        val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_TAPE_SPOOL_BROWN
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, tapeR, tapePaint)

        // Rotating radial sheen across the magnetic tape pack for visual motion
        canvas.save()
        canvas.rotate(rotationDeg * 0.65f, cx, cy)
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_TAPE_SPOOL_SHADING
            style = Paint.Style.FILL
        }
        val packOval = RectF(cx - tapeR, cy - tapeR, cx + tapeR, cy + tapeR)
        canvas.drawArc(packOval, -25f, 50f, true, sheenPaint)
        canvas.drawArc(packOval, 155f, 50f, true, sheenPaint)
        canvas.restore()

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_TAPE_RING
            style = Paint.Style.STROKE
            strokeWidth = (hubR * 0.08f).coerceAtLeast(1f)
        }
        val midR = (hubR + tapeR) * 0.52f
        if (midR > hubR * 1.15f) {
            canvas.drawCircle(cx, cy, midR, ringPaint)
        }
        val outerMidR = (hubR + tapeR) * 0.76f
        if (outerMidR > hubR * 1.30f) {
            canvas.drawCircle(cx, cy, outerMidR, ringPaint)
        }
        canvas.drawCircle(cx, cy, tapeR * 0.94f, ringPaint)

        val reelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_REEL_WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, hubR, reelPaint)

        // 3 radial clamp windows on the white hub flange that rotate with playback
        val slotCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_HUB_TEETH
            style = Paint.Style.STROKE
            strokeWidth = (hubR * 0.14f).coerceAtLeast(1.2f)
            strokeCap = Paint.Cap.ROUND
        }
        val slotOval = RectF(cx - hubR * 0.78f, cy - hubR * 0.78f, cx + hubR * 0.78f, cy + hubR * 0.78f)
        for (k in 0 until 3) {
            canvas.drawArc(slotOval, rotationDeg + k * 120f, 42f, false, slotCutPaint)
        }

        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_HUB_CORE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, hubR * 0.58f, corePaint)

        // 6 drive teeth projecting inward from the reel hub
        val toothPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_REEL_WHITE
            style = Paint.Style.STROKE
            strokeWidth = (hubR * 0.18f).coerceAtLeast(1.5f)
            strokeCap = Paint.Cap.BUTT
        }
        val rimOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_HUB_TEETH
            style = Paint.Style.STROKE
            strokeWidth = (hubR * 0.08f).coerceAtLeast(1f)
        }
        canvas.drawCircle(cx, cy, hubR * 0.98f, rimOutlinePaint)

        for (i in 0 until 6) {
            val angleRad = Math.toRadians((rotationDeg + i * 60f).toDouble())
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            canvas.drawLine(
                cx + hubR * 0.66f * cosA,
                cy + hubR * 0.66f * sinA,
                cx + hubR * 0.36f * cosA,
                cy + hubR * 0.36f * sinA,
                toothPaint
            )
        }
    }

    private fun drawCassetteCounter(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        w: Float,
        h: Float,
        progress: Float,
        isPlaying: Boolean
    ) {
        val boxW = w * 0.150f
        val boxH = h * 0.138f
        val boxRect = RectF(cx - boxW / 2f, cy - boxH / 2f, cx + boxW / 2f, cy + boxH / 2f)
        val corner = boxH * 0.22f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_COUNTER_BG
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPlaying) {
                OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_AMBER
            } else {
                OneUiCanvasPalette.CASSETTE_COUNTER_BORDER
            }
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.0042f).coerceAtLeast(1f)
        }
        canvas.drawRoundRect(boxRect, corner, corner, bgPaint)
        canvas.drawRoundRect(boxRect, corner, corner, borderPaint)

        val counterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPlaying) {
                OneUiCanvasPalette.CASSETTE_LABEL_STRIPE_AMBER
            } else {
                OneUiCanvasPalette.CASSETTE_COUNTER_TEXT
            }
            textSize = boxH * 0.62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val digits = String.format(Locale.US, "%03d", (progress * 360f).roundToInt())
        val textY = boxRect.centerY() - (counterPaint.descent() + counterPaint.ascent()) / 2f
        canvas.drawText(digits, boxRect.centerX(), textY, counterPaint)
    }

    private fun drawCassetteBottomBridge(
        canvas: Canvas,
        shellRect: RectF,
        w: Float,
        h: Float,
        rotationPhaseDeg: Float,
        isDarkTheme: Boolean,
        isPlaying: Boolean
    ) {
        val botY = shellRect.bottom
        val topY = h * 0.775f
        val botHalfW = w * 0.31f
        val topHalfW = w * 0.265f
        val cx = w * 0.5f

        val bridgePath = Path().apply {
            moveTo(cx - botHalfW, botY)
            lineTo(cx - topHalfW, topY)
            lineTo(cx + topHalfW, topY)
            lineTo(cx + botHalfW, botY)
            close()
        }
        val bridgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.CASSETTE_BRIDGE_DARK else OneUiCanvasPalette.CASSETTE_BRIDGE_LIGHT
            style = Paint.Style.FILL
        }
        val bridgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkTheme) OneUiCanvasPalette.CASSETTE_BEVEL_DARK else OneUiCanvasPalette.CASSETTE_BEVEL_LIGHT
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.0045f).coerceAtLeast(1.2f)
        }
        canvas.drawPath(bridgePath, bridgePaint)
        canvas.drawPath(bridgePath, bridgeStroke)

        // Subtle magnetic tape ribbon exposed along bottom head opening
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_TAPE_RIBBON
            style = Paint.Style.STROKE
            strokeWidth = (h * 0.016f).coerceAtLeast(1.8f)
        }
        val ribbonY = botY - h * 0.025f
        canvas.drawLine(cx - topHalfW * 0.72f, ribbonY, cx + topHalfW * 0.72f, ribbonY, ribbonPaint)

        // Capstan & alignment pin holes + rotating pinch rollers
        val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = OneUiCanvasPalette.CASSETTE_HOLE_DARK
            style = Paint.Style.FILL
        }
        val rollerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPlaying) {
                OneUiCanvasPalette.CASSETTE_PINCH_ROLLER_ACTIVE
            } else {
                OneUiCanvasPalette.CASSETTE_PINCH_ROLLER_IDLE
            }
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.005f).coerceAtLeast(1.2f)
        }
        val holeY = (topY + botY) * 0.52f
        val holeR = (h * 0.032f).coerceAtLeast(3f)
        val leftCapX = cx - w * 0.165f
        val rightCapX = cx + w * 0.165f
        canvas.drawCircle(leftCapX, holeY, holeR, holePaint)
        canvas.drawCircle(rightCapX, holeY, holeR, holePaint)
        canvas.drawCircle(leftCapX, holeY, holeR * 1.15f, rollerRingPaint)
        canvas.drawCircle(rightCapX, holeY, holeR * 1.15f, rollerRingPaint)

        if (isPlaying) {
            val spokeRad = Math.toRadians(rotationPhaseDeg.toDouble())
            val dx = (holeR * 0.8f * cos(spokeRad)).toFloat()
            val dy = (holeR * 0.8f * sin(spokeRad)).toFloat()
            canvas.drawLine(leftCapX - dx, holeY - dy, leftCapX + dx, holeY + dy, rollerRingPaint)
            canvas.drawLine(rightCapX - dx, holeY - dy, rightCapX + dx, holeY + dy, rollerRingPaint)
        }

        canvas.drawCircle(cx - w * 0.088f, holeY + h * 0.014f, holeR * 0.72f, holePaint)
        canvas.drawCircle(cx + w * 0.088f, holeY + h * 0.014f, holeR * 0.72f, holePaint)

        val headW = w * 0.052f
        val headH = h * 0.026f
        val headRect = RectF(cx - headW / 2f, topY + h * 0.028f, cx + headW / 2f, topY + h * 0.028f + headH)
        if (isPlaying) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = OneUiCanvasPalette.CASSETTE_PLAYHEAD_GLOW
                style = Paint.Style.FILL
            }
            val glowInset = w * 0.010f
            canvas.drawRoundRect(
                RectF(
                    headRect.left - glowInset,
                    headRect.top - glowInset,
                    headRect.right + glowInset,
                    headRect.bottom + glowInset
                ),
                headH,
                headH,
                glowPaint
            )
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isPlaying) {
                OneUiCanvasPalette.CASSETTE_PLAYHEAD_ACTIVE
            } else {
                OneUiCanvasPalette.CASSETTE_PLAYHEAD_IDLE
            }
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(headRect, headH / 2f, headH / 2f, headPaint)
    }
}
