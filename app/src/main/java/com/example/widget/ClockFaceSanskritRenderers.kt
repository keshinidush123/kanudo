package com.example.widget

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.ClockShape
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun String.toSanskritDigits(): String = buildString(length) {
    for (ch in this@toSanskritDigits) {
        if (ch in '0'..'9') append(('०'.code + (ch - '0')).toChar())
        else append(ch)
    }
}

internal fun sanskritPeriod(hour24: Int): String = when (hour24) {
    in 4..11 -> "प्रातः"
    in 12..15 -> "मध्याह्नम्"
    in 16..19 -> "सायम्"
    else -> "रात्रिः"
}

internal fun sanskritDateText(nowMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val days = arrayOf("रविः", "सोमः", "मङ्गलः", "बुधः", "गुरुः", "शुक्रः", "शनिः")
    val months = arrayOf(
        "जन.", "फर.", "मार्च", "अप्रै.", "मई", "जून",
        "जुला.", "अग.", "सित.", "अक्टू.", "नव.", "दिस."
    )
    val dayName = days.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
    val monthName = months.getOrElse(cal.get(Calendar.MONTH)) { "" }
    val dom = cal.get(Calendar.DAY_OF_MONTH).toString().toSanskritDigits()
    return "$dayName, $dom $monthName"
}

/**
 * 6 dedicated classical Sanskrit (Devanagari ०–९) clock faces rendered with bundled
 * Noto Sans/Serif Devanagari fonts. Stacked faces support Hour/Minute up-down adjustment,
 * height stretch, and Split 3D depth.
 */
internal object ClockFaceSanskritRenderers {

    private fun drawStretched(
        ctx: FaceRenderContext,
        text: String,
        x: Float,
        baselineY: Float,
        paint: Paint,
        extraScaleY: Float = 1f
    ) {
        val sy = (ctx.stretchY * extraScaleY).coerceIn(0.75f, 1.85f)
        if (sy == 1f) {
            ctx.canvas.drawText(text, x, baselineY, paint)
        } else {
            ctx.canvas.save()
            ctx.canvas.translate(x, baselineY)
            ctx.canvas.scale(1f, sy)
            ctx.canvas.drawText(text, 0f, 0f, paint)
            ctx.canvas.restore()
        }
    }

    private fun drawSanskritMeta(ctx: FaceRenderContext, baselineY: Float) {
        if (ctx.drawPass == DigitDrawPass.MINUTES_ONLY) return
        if (!ctx.config.showDate && !ctx.config.showSeconds && ctx.amPm.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = (ctx.size * 0.068f).coerceAtLeast(15f)
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.94f).toInt())
            if (ctx.config.showShadow) setShadowLayer(7f, 0f, 2f, Color.argb(140, 0, 0, 0))
        }
        val meta = listOfNotNull(
            ctx.dateText.takeIf { ctx.config.showDate },
            if (ctx.config.showSeconds) ":${ctx.secStr}" else null,
            ctx.amPm.takeIf { it.isNotEmpty() }
        ).joinToString("  ·  ")
        ctx.canvas.drawText(meta, ctx.cx, baselineY, p)
    }

    /** 1. Sanskrit Stack — Bold stacked classical Devanagari depth clock (१० / ४५) */
    fun drawSanskritStack(ctx: FaceRenderContext) {
        val gap = ctx.size * 0.45f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.04f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY
        val sy = ctx.stretchY.coerceIn(0.8f, 1.75f)

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.47f
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(155, 0, 0, 0))
            }
            drawStretched(ctx, ctx.hourStr, ctx.cx, hb, hp)
            drawSanskritMeta(ctx, hb - ctx.size * 0.42f * sy.coerceAtLeast(1f))
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.47f
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(155, 0, 0, 0))
            }
            drawStretched(ctx, ctx.minStr, ctx.cx, mb, mp)
        }
    }

    /** 2. Sanskrit Hollow — Clean stroke-outline stacked Devanagari depth clock */
    fun drawSanskritOutline(ctx: FaceRenderContext) {
        val gap = ctx.size * 0.45f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.04f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY
        val sy = ctx.stretchY.coerceIn(0.8f, 1.75f)

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.48f
                style = Paint.Style.STROKE
                strokeWidth = (ctx.size * 0.017f).coerceAtLeast(2.4f)
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
            }
            drawStretched(ctx, ctx.hourStr, ctx.cx, hb, hp)
            drawSanskritMeta(ctx, hb - ctx.size * 0.43f * sy.coerceAtLeast(1f))
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.48f
                style = Paint.Style.STROKE
                strokeWidth = (ctx.size * 0.017f).coerceAtLeast(2.4f)
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
            }
            drawStretched(ctx, ctx.minStr, ctx.cx, mb, mp)
        }
    }

    /** 3. Sanskrit Tall — Elongated luminous gradient Devanagari digits behind mountain peaks */
    fun drawSanskritTall(ctx: FaceRenderContext) {
        val gap = ctx.size * 0.46f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.02f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY
        val extraStretch = 1.32f

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.43f
                shader = LinearGradient(
                    0f, -ctx.size * 0.36f, 0f, 0f,
                    Color.WHITE, ctx.config.palette.primaryHex, Shader.TileMode.CLAMP
                )
                alpha = ctx.alpha
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(155, 0, 0, 0))
            }
            drawStretched(ctx, ctx.hourStr, ctx.cx, hb, hp, extraStretch)
            drawSanskritMeta(ctx, hb - ctx.size * 0.44f * extraStretch)
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.43f
                shader = LinearGradient(
                    0f, -ctx.size * 0.36f, 0f, 0f,
                    ctx.config.palette.accentHex, ctx.config.palette.secondaryHex, Shader.TileMode.CLAMP
                )
                alpha = ctx.alpha
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(155, 0, 0, 0))
            }
            drawStretched(ctx, ctx.minStr, ctx.cx, mb, mp, extraStretch)
        }
    }

    /** 4. Sanskrit Glass — Translucent stacked frosted glass cards with rim highlights */
    fun drawSanskritGlass(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val cardW = ctx.size * 0.56f
        val cardH = ctx.size * 0.32f * ctx.stretchY.coerceIn(0.85f, 1.35f)
        val gap = ctx.size * 0.055f * ctx.spacingY
        val cr = cardH * 0.28f

        val hCy = ctx.cy - cardH * 0.5f - gap * 0.5f + ctx.hourDeltaY
        val mCy = ctx.cy + cardH * 0.5f + gap * 0.5f + ctx.minuteDeltaY

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.60f).toInt())
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.045f, 0f, ctx.size * 0.02f, Color.argb(125, 0, 0, 0))
        }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.010f).coerceAtLeast(1.8f)
            color = Color.argb((ctx.alpha * 0.58f).toInt(), 255, 255, 255)
        }
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = cardH * 0.62f
        }
        val b = Rect()

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hRect = RectF(ctx.cx - cardW / 2f, hCy - cardH / 2f, ctx.cx + cardW / 2f, hCy + cardH / 2f)
            c.drawRoundRect(hRect, cr, cr, bgPaint)
            c.drawRoundRect(hRect, cr, cr, rimPaint)
            numP.color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            numP.getTextBounds(ctx.hourStr, 0, ctx.hourStr.length, b)
            c.drawText(ctx.hourStr, ctx.cx, hCy + b.height() / 2f, numP)
            drawSanskritMeta(ctx, hRect.top - ctx.size * 0.055f)
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mRect = RectF(ctx.cx - cardW / 2f, mCy - cardH / 2f, ctx.cx + cardW / 2f, mCy + cardH / 2f)
            c.drawRoundRect(mRect, cr, cr, bgPaint)
            c.drawRoundRect(mRect, cr, cr, rimPaint)
            numP.color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
            numP.getTextBounds(ctx.minStr, 0, ctx.minStr.length, b)
            c.drawText(ctx.minStr, ctx.cx, mCy + b.height() / 2f, numP)
        }
    }

    /** 5. Sanskrit Analog — Royal classical serif dial with all 12 Sanskrit numerals (१–१२) */
    fun drawSanskritAnalog(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val r = ctx.size * 0.45f
        val primary = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        val secondary = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.65f).toInt())
        val accent = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)

        if (ctx.config.shape == ClockShape.FLOATING) {
            c.drawCircle(ctx.cx, ctx.cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.72f).toInt())
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
            })
            c.drawCircle(ctx.cx, ctx.cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                style = Paint.Style.STROKE
                strokeWidth = ctx.size * 0.015f
            })
            // Ornate subtle inner chapter ring
            c.drawCircle(ctx.cx, ctx.cy, r * 0.82f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondary
                style = Paint.Style.STROKE
                strokeWidth = (ctx.size * 0.005f).coerceAtLeast(1.2f)
            })
        }

        // Precision ticks
        val tickP = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            val ang = (i * 6.0 - 90.0) * PI / 180.0
            val outer = r * 0.93f
            val inner = if (isHour) r * 0.85f else r * 0.89f
            tickP.color = if (isHour) accent else secondary
            tickP.strokeWidth = if (isHour) ctx.size * 0.013f else ctx.size * 0.005f
            c.drawLine(
                ctx.cx + (inner * cos(ang)).toFloat(), ctx.cy + (inner * sin(ang)).toFloat(),
                ctx.cx + (outer * cos(ang)).toFloat(), ctx.cy + (outer * sin(ang)).toFloat(),
                tickP
            )
        }

        // 12 classical Devanagari / Sanskrit numerals
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(ctx.serifTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val b = Rect()
        val saNums = arrayOf("१२", "१", "२", "३", "४", "५", "६", "७", "८", "९", "१०", "११")
        for (i in 0 until 12) {
            val label = saNums[i]
            val ang = (i * 30.0 - 90.0) * PI / 180.0
            val isCard = i % 3 == 0
            numP.color = if (i == 0) accent else primary
            numP.textSize = if (isCard) ctx.size * 0.098f else ctx.size * 0.078f
            numP.getTextBounds(label, 0, label.length, b)
            val nr = r * 0.67f
            c.drawText(
                label,
                ctx.cx + (nr * cos(ang)).toFloat(),
                ctx.cy + (nr * sin(ang)).toFloat() + b.height() / 2f,
                numP
            )
        }

        if (ctx.config.showDate) {
            val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.serifTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = (ctx.size * 0.056f).coerceAtLeast(12f)
                color = secondary
            }
            c.drawText(ctx.dateText, ctx.cx, ctx.cy + r * 0.33f, dp)
        }

        val minVal = ctx.minute + ctx.secondFloat / 60f
        val hourVal = (ctx.hour24 % 12) + minVal / 60f
        val hAng = (hourVal * 30.0 - 90.0) * PI / 180.0
        val mAng = (minVal * 6.0 - 90.0) * PI / 180.0

        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            strokeCap = Paint.Cap.ROUND
            strokeWidth = ctx.size * 0.032f
            if (ctx.config.showShadow) setShadowLayer(8f, 0f, 3f, Color.argb(125, 0, 0, 0))
        }
        c.drawLine(
            ctx.cx - (r * 0.12f * cos(hAng)).toFloat(), ctx.cy - (r * 0.12f * sin(hAng)).toFloat(),
            ctx.cx + (r * 0.45f * cos(hAng)).toFloat(), ctx.cy + (r * 0.45f * sin(hAng)).toFloat(),
            hp
        )
        hp.strokeWidth = ctx.size * 0.020f
        c.drawLine(
            ctx.cx - (r * 0.14f * cos(mAng)).toFloat(), ctx.cy - (r * 0.14f * sin(mAng)).toFloat(),
            ctx.cx + (r * 0.68f * cos(mAng)).toFloat(), ctx.cy + (r * 0.68f * sin(mAng)).toFloat(),
            hp
        )
        if (ctx.config.showSeconds) {
            val sAng = (ctx.secondFloat * 6.0 - 90.0) * PI / 180.0
            c.drawLine(
                ctx.cx - (r * 0.18f * cos(sAng)).toFloat(), ctx.cy - (r * 0.18f * sin(sAng)).toFloat(),
                ctx.cx + (r * 0.78f * cos(sAng)).toFloat(), ctx.cy + (r * 0.78f * sin(sAng)).toFloat(),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accent
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = (ctx.size * 0.009f).coerceAtLeast(1.5f)
                }
            )
        }
        c.drawCircle(ctx.cx, ctx.cy, ctx.size * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        c.drawCircle(ctx.cx, ctx.cy, ctx.size * 0.013f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ctx.config.palette.surfaceHex })
    }
}
