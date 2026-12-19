package com.example.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.NumeralScript
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders tactile, 3D mechanical page-flipping digital clock cards where the seconds page
 * physically folds down over a center hinge with dynamic lighting, paper-edge stacking,
 * and binding pins.
 */
internal object ClockFaceFlipPageRenderer {

    private const val FLIP_START_MS = 560f
    private const val FLIP_DURATION_MS = 420f

    private fun flipProgress(millisInSecond: Int): Float {
        val m = millisInSecond.coerceIn(0, 999).toFloat()
        if (m < FLIP_START_MS) return 0f
        val raw = ((m - FLIP_START_MS) / FLIP_DURATION_MS).coerceIn(0f, 1f)
        // Smooth physical gravity ease-in-out curve
        return if (raw < 0.5f) {
            2f * raw * raw
        } else {
            1f - ((-2f * raw + 2f) * (-2f * raw + 2f)) / 2f
        }
    }

    private fun formatTwo(value: Int, script: NumeralScript): String {
        val s = String.format(Locale.US, "%02d", value)
        return when (script) {
            NumeralScript.GUJARATI -> s.toGujaratiDigits()
            NumeralScript.SANSKRIT -> s.toSanskritDigits()
            NumeralScript.DEFAULT -> s
        }
    }

    /**
     * Draws a single 3D flipping page card showing `currentText` flipping smoothly to `nextText`.
     */
    private fun drawFlipPageCard(
        c: Canvas,
        rect: RectF,
        cornerR: Float,
        currentText: String,
        nextText: String,
        progress: Float, // 0f = resting, 0..1 = actively flipping page
        bgColor: Int,
        textColor: Int,
        accentColor: Int,
        alpha: Int,
        typeface: Typeface,
        drawShadow: Boolean,
        showPaperStack: Boolean = true,
        labelText: String? = null
    ) {
        val midY = rect.centerY()
        val halfH = rect.height() / 2f
        val halfW = rect.width() / 2f

        // Stacked paper sheets underneath for real desk-calendar thickness
        if (showPaperStack) {
            val edge1 = RectF(rect.left + halfW * 0.03f, rect.top + halfH * 0.06f, rect.right - halfW * 0.03f, rect.bottom + halfH * 0.075f)
            val edge2 = RectF(rect.left + halfW * 0.06f, rect.top + halfH * 0.12f, rect.right - halfW * 0.06f, rect.bottom + halfH * 0.14f)
            val paperShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintAlpha(darken(bgColor, 0.72f), (alpha * 0.85f).toInt())
            }
            c.drawRoundRect(edge2, cornerR * 0.85f, cornerR * 0.85f, paperShade)
            paperShade.color = tintAlpha(darken(bgColor, 0.84f), (alpha * 0.90f).toInt())
            c.drawRoundRect(edge1, cornerR * 0.92f, cornerR * 0.92f, paperShade)
        }

        // Card drop shadow
        if (drawShadow) {
            c.drawRoundRect(
                rect, cornerR, cornerR,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tintAlpha(bgColor, alpha)
                    setShadowLayer(rect.height() * 0.10f, 0f, rect.height() * 0.04f, Color.argb(165, 0, 0, 0))
                }
            )
        }

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = rect.height() * 0.62f
            color = tintAlpha(textColor, alpha)
        }
        val b = Rect()
        val measureSample = if (currentText.isNotEmpty()) currentText else "00"
        numPaint.getTextBounds(measureSample, 0, measureSample.length, b)
        val textBaselineY = midY + b.height() * 0.48f

        val topBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, rect.top, 0f, midY,
                lighten(bgColor, 1.12f), bgColor, Shader.TileMode.CLAMP
            )
            this.alpha = alpha
        }
        val botBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, midY, 0f, rect.bottom,
                darken(bgColor, 0.94f), darken(bgColor, 0.80f), Shader.TileMode.CLAMP
            )
            this.alpha = alpha
        }

        val topHalfRect = RectF(rect.left, rect.top, rect.right, midY)
        val botHalfRect = RectF(rect.left, midY, rect.right, rect.bottom)

        // Subtle rim border
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (rect.height() * 0.012f).coerceAtLeast(1.4f)
            color = Color.argb((alpha * 0.28f).toInt(), 255, 255, 255)
        }

        // Helper to draw a clipped half of the card with full centered glyph
        val drawHalf: (Boolean, String, Paint, Int) -> Unit = { isTop, txt, bgP, shadeAlpha ->
            c.save()
            val clipPath = Path().apply {
                addRoundRect(rect, cornerR, cornerR, Path.Direction.CW)
            }
            c.clipPath(clipPath)
            if (isTop) {
                c.clipRect(topHalfRect)
            } else {
                c.clipRect(botHalfRect)
            }
            c.drawRect(rect, bgP)
            c.drawText(txt, rect.centerX(), textBaselineY, numPaint)
            if (shadeAlpha > 0) {
                c.drawRect(rect, Paint().apply { color = Color.argb(shadeAlpha.coerceIn(0, 190), 0, 0, 0) })
            }
            c.restore()
        }

        // 1. Resting or revealed TOP half (shows nextText once flip starts!)
        val topStaticText = if (progress > 0f) nextText else currentText
        drawHalf(true, topStaticText, topBgPaint, 0)

        // 2. Resting BOTTOM half (shows currentText until new bottom page lands)
        val castShadowOnBottom = if (progress > 0.5f) {
            ((1f - (progress - 0.5f) * 2f) * 110f).toInt()
        } else {
            (progress * 95f).toInt()
        }
        drawHalf(false, currentText, botBgPaint, castShadowOnBottom)

        // 3. Physically flipping 3D page leaf
        if (progress > 0f && progress < 1f) {
            val isFirstHalf = progress < 0.5f
            val localT = if (isFirstHalf) progress * 2f else (progress - 0.5f) * 2f
            val angleRad = localT * (PI / 2.0)
            val sy = if (isFirstHalf) cos(angleRad).toFloat().coerceAtLeast(0.01f) else sin(angleRad).toFloat().coerceAtLeast(0.01f)
            // Subtle perspective flare at mid-turn like a real page swinging closest to your eye
            val flareX = 1f + 0.055f * sin(progress * PI).toFloat()

            c.save()
            c.translate(rect.centerX(), midY)
            c.scale(flareX, sy)
            c.translate(-rect.centerX(), -midY)

            if (isFirstHalf) {
                // Old top half folding downward toward center hinge
                val shade = (localT * 135f).toInt()
                drawHalf(true, currentText, topBgPaint, shade)
                // Bright crisp leading edge of the turning sheet
                c.drawLine(
                    rect.left, rect.top + 1f, rect.right, rect.top + 1f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(((1f - localT) * 110f).toInt(), 255, 255, 255)
                        strokeWidth = 2.5f
                    }
                )
            } else {
                // New bottom half unfolding downward from center hinge onto bottom stack
                val shade = ((1f - localT) * 120f).toInt()
                drawHalf(false, nextText, botBgPaint, shade)
                // Bright leading page edge highlight
                c.drawLine(
                    rect.left, rect.bottom - 1f, rect.right, rect.bottom - 1f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(((1f - localT) * 125f).toInt(), 255, 255, 255)
                        strokeWidth = 2.5f
                    }
                )
            }
            c.restore()
        }

        // Subtle outer border
        c.drawRoundRect(rect, cornerR, cornerR, rimPaint)

        // Center mechanical hinge seam
        val hingePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 0, 0, 0)
            strokeWidth = (rect.height() * 0.018f).coerceAtLeast(2f)
        }
        c.drawLine(rect.left, midY, rect.right, midY, hingePaint)

        // Tiny metallic binding tabs on left & right edges
        val pinW = (rect.width() * 0.045f).coerceAtLeast(4f)
        val pinH = (rect.height() * 0.14f).coerceAtLeast(10f)
        val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(accentColor, alpha)
        }
        c.drawRoundRect(RectF(rect.left - pinW * 0.4f, midY - pinH / 2f, rect.left + pinW * 0.6f, midY + pinH / 2f), pinW / 2f, pinW / 2f, pinPaint)
        c.drawRoundRect(RectF(rect.right - pinW * 0.6f, midY - pinH / 2f, rect.right + pinW * 0.4f, midY + pinH / 2f), pinW / 2f, pinW / 2f, pinPaint)

        if (!labelText.isNullOrEmpty()) {
            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = Typeface.create(typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = (rect.height() * 0.11f).coerceAtLeast(11f)
                color = tintAlpha(textColor, (alpha * 0.62f).toInt())
            }
            c.drawText(labelText, rect.centerX(), rect.bottom - rect.height() * 0.06f, lp)
        }
    }

    /**
     * 1. Flip Page Sec — Clean bold HH:MM stacked above a hero 3D flipping SECONDS page deck.
     * Supports independent Hour/Min up-down offset & Split 3D depth!
     */
    fun drawFlipSecondsHero(ctx: FaceRenderContext, millisInSecond: Int, script: NumeralScript) {
        val c = ctx.canvas
        val currentSec = ctx.secondFloat.toInt().coerceIn(0, 59)
        val nextSec = (currentSec + 1) % 60
        val flipT = flipProgress(millisInSecond)

        val secCurStr = formatTwo(currentSec, script)
        val secNextStr = formatTwo(nextSec, script)
        val topTimeText = "${ctx.hourStr}:${ctx.minStr}"

        val hmBaseline = ctx.cy - ctx.size * 0.12f * ctx.spacingY + ctx.hourDeltaY
        val cardCenterY = ctx.cy + ctx.size * 0.22f * ctx.spacingY + ctx.minuteDeltaY

        // Top Hours:Minutes display
        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.34f
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.055f, 0f, ctx.size * 0.02f, Color.argb(150, 0, 0, 0))
            }
            val sy = ctx.stretchY.coerceIn(0.8f, 1.55f)
            c.save(); c.translate(ctx.cx, hmBaseline); c.scale(1f, sy)
            c.drawText(topTimeText, 0f, 0f, hmPaint)
            c.restore()

            if (ctx.config.showDate || ctx.amPm.isNotEmpty()) {
                val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    textSize = (ctx.size * 0.066f).coerceAtLeast(14f)
                    color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.90f).toInt())
                    if (ctx.config.showShadow) setShadowLayer(6f, 0f, 2f, Color.argb(120, 0, 0, 0))
                }
                val meta = listOfNotNull(
                    ctx.dateText.takeIf { ctx.config.showDate },
                    ctx.amPm.takeIf { it.isNotEmpty() }
                ).joinToString("  ·  ")
                c.drawText(meta, ctx.cx, hmBaseline - ctx.size * 0.30f * sy.coerceAtLeast(1f), metaP)
            }
        }

        // Hero flipping seconds desk-calendar page card
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val cardW = ctx.size * 0.44f
            val cardH = ctx.size * 0.42f * ctx.stretchY.coerceIn(0.85f, 1.25f)
            val cardRect = RectF(ctx.cx - cardW / 2f, cardCenterY - cardH / 2f, ctx.cx + cardW / 2f, cardCenterY + cardH / 2f)
            val cr = cardW * ctx.config.cornerRadiusRatio.coerceIn(0.10f, 0.30f)

            drawFlipPageCard(
                c = c,
                rect = cardRect,
                cornerR = cr,
                currentText = secCurStr,
                nextText = secNextStr,
                progress = flipT,
                bgColor = ctx.config.palette.surfaceHex,
                textColor = ctx.config.palette.accentHex,
                accentColor = ctx.config.palette.accentHex,
                alpha = (ctx.alpha * 0.96f).toInt().coerceIn(100, 255),
                typeface = ctx.typeface,
                drawShadow = ctx.config.showShadow,
                showPaperStack = true,
                labelText = when (script) {
                    NumeralScript.GUJARATI -> "સેકન્ડ"
                    NumeralScript.SANSKRIT -> "क्षणः"
                    NumeralScript.DEFAULT -> "SEC"
                }
            )
        }
    }

    /**
     * 2. Page Flip Pro — Full 3-card mechanical flip deck (HH | MM | SS) where seconds flip
     * smoothly like paper pages every second (and minutes/hours flip at rollover!).
     */
    fun drawFullFlipDeck(ctx: FaceRenderContext, millisInSecond: Int, script: NumeralScript, is24Hour: Boolean) {
        val c = ctx.canvas
        val currentSec = ctx.secondFloat.toInt().coerceIn(0, 59)
        val nextSec = (currentSec + 1) % 60
        val flipT = flipProgress(millisInSecond)

        val minFlipT = if (currentSec == 59) flipT else 0f
        val nextMin = (ctx.minute + 1) % 60
        val minNextStr = formatTwo(nextMin, script)

        val hourFlipT = if (currentSec == 59 && ctx.minute == 59) flipT else 0f
        val nextHour24 = (ctx.hour24 + 1) % 24
        val nextDisplayHour = if (is24Hour) {
            nextHour24
        } else {
            if (nextHour24 == 0) 12 else if (nextHour24 > 12) nextHour24 - 12 else nextHour24
        }
        val hourNextStr = formatTwo(nextDisplayHour, script)

        val cardW = ctx.size * 0.295f
        val cardH = ctx.size * 0.37f * ctx.stretchY.coerceIn(0.85f, 1.30f)
        val gap = ctx.size * 0.038f
        val totalW = cardW * 3 + gap * 2
        val startX = ctx.cx - totalW / 2f
        val cardCy = ctx.cy + ctx.hourDeltaY * 0.4f
        val cr = cardW * ctx.config.cornerRadiusRatio.coerceIn(0.10f, 0.28f)
        val cardAlpha = (ctx.alpha * 0.96f).toInt().coerceIn(100, 255)

        val hRect = RectF(startX, cardCy - cardH / 2f, startX + cardW, cardCy + cardH / 2f)
        val mRect = RectF(startX + cardW + gap, cardCy - cardH / 2f, startX + cardW * 2 + gap, cardCy + cardH / 2f)
        val sRect = RectF(startX + (cardW + gap) * 2, cardCy - cardH / 2f, startX + totalW, cardCy + cardH / 2f)

        drawFlipPageCard(
            c = c, rect = hRect, cornerR = cr,
            currentText = ctx.hourStr, nextText = hourNextStr, progress = hourFlipT,
            bgColor = ctx.config.palette.surfaceHex,
            textColor = ctx.config.palette.primaryHex,
            accentColor = ctx.config.palette.primaryHex,
            alpha = cardAlpha, typeface = ctx.typeface,
            drawShadow = ctx.config.showShadow, showPaperStack = false
        )
        drawFlipPageCard(
            c = c, rect = mRect, cornerR = cr,
            currentText = ctx.minStr, nextText = minNextStr, progress = minFlipT,
            bgColor = ctx.config.palette.surfaceHex,
            textColor = ctx.config.palette.primaryHex,
            accentColor = ctx.config.palette.primaryHex,
            alpha = cardAlpha, typeface = ctx.typeface,
            drawShadow = ctx.config.showShadow, showPaperStack = false
        )
        drawFlipPageCard(
            c = c, rect = sRect, cornerR = cr,
            currentText = formatTwo(currentSec, script),
            nextText = formatTwo(nextSec, script),
            progress = flipT,
            bgColor = ctx.config.palette.surfaceHex,
            textColor = ctx.config.palette.accentHex,
            accentColor = ctx.config.palette.accentHex,
            alpha = cardAlpha, typeface = ctx.typeface,
            drawShadow = ctx.config.showShadow, showPaperStack = true
        )

        if (ctx.config.showDate || ctx.amPm.isNotEmpty()) {
            val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = (ctx.size * 0.064f).coerceAtLeast(14f)
                color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.92f).toInt())
                if (ctx.config.showShadow) setShadowLayer(6f, 0f, 2f, Color.argb(120, 0, 0, 0))
            }
            val meta = listOfNotNull(
                ctx.dateText.takeIf { ctx.config.showDate },
                ctx.amPm.takeIf { it.isNotEmpty() }
            ).joinToString("  ·  ")
            c.drawText(meta, ctx.cx, hRect.top - ctx.size * 0.065f, mp)
        }
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )

    private fun lighten(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )
}
