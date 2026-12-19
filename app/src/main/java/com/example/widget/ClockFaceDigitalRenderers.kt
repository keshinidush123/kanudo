package com.example.widget

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.ClockFaceConfig

enum class DigitDrawPass {
    ALL,
    HOURS_ONLY,
    MINUTES_ONLY
}

data class FaceRenderContext(
    val canvas: Canvas,
    val cx: Float,
    val cy: Float,
    val size: Float,
    val hour24: Int,
    val minute: Int,
    val secondFloat: Float,
    val hourStr: String,
    val minStr: String,
    val secStr: String,
    val amPm: String,
    val dateText: String,
    val typeface: Typeface,
    val serifTypeface: Typeface,
    val monoTypeface: Typeface,
    val config: ClockFaceConfig,
    val alpha: Int,
    val hourDeltaY: Float = 0f,
    val minuteDeltaY: Float = 0f,
    val spacingY: Float = 1.0f,
    val stretchY: Float = 1.0f,
    val drawPass: DigitDrawPass = DigitDrawPass.ALL
)

internal fun tintAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

internal object ClockFaceDigitalRenderers {

    fun drawHollowOutline(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val gap = ctx.size * 0.42f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.04f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY
        val sy = ctx.stretchY.coerceIn(0.8f, 1.75f)
        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.56f
                style = Paint.Style.STROKE
                strokeWidth = (ctx.size * 0.015f).coerceAtLeast(2.2f)
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
            }
            c.save(); c.translate(ctx.cx, hb); c.scale(1f, sy); c.drawText(ctx.hourStr, 0f, 0f, strokePaint); c.restore()
            drawMetaTop(ctx, hb - ctx.size * 0.46f * sy.coerceAtLeast(1f))
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.56f
                style = Paint.Style.STROKE
                strokeWidth = (ctx.size * 0.015f).coerceAtLeast(2.2f)
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
            }
            c.save(); c.translate(ctx.cx, mb); c.scale(1f, sy); c.drawText(ctx.minStr, 0f, 0f, minPaint); c.restore()
        }
    }

    fun drawDotMatrix(ctx: FaceRenderContext) {
        val glyphs = mapOf(
            '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
            '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
            '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
            '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
            '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
            '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
            '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
            '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
            '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
            '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
            ':' to listOf("00000", "00100", "00100", "00000", "00100", "00100", "00000")
        )
        val hh = ctx.hourStr.padStart(2, '0')
        val text = "$hh:${ctx.minStr}"
        val colsPerChar = 5
        val gapCols = 1
        val totalCols = text.length * colsPerChar + (text.length - 1) * gapCols
        val dotPitch = (ctx.size * 0.90f) / totalCols
        val dotR = dotPitch * 0.37f
        val startX = ctx.cx - (totalCols * dotPitch) / 2f + dotPitch / 2f
        val startY = ctx.cy - (7 * dotPitch) / 2f + dotPitch / 2f

        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(dotR * 1.4f, 0f, 0f, tintAlpha(ctx.config.palette.accentHex, 110))
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
        }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.14f).toInt())
        }

        text.forEachIndexed { idx, ch ->
            val pattern = glyphs[ch] ?: return@forEachIndexed
            val isColon = ch == ':'
            val isMinute = idx >= 3
            val charX = startX + idx * (colsPerChar + gapCols) * dotPitch
            for (r in 0 until 7) {
                for (col in 0 until 5) {
                    val px = charX + col * dotPitch
                    val py = startY + r * dotPitch
                    val active = pattern[r][col] == '1'
                    val paint = if (active) {
                        if (isColon || isMinute) accentPaint else onPaint
                    } else offPaint
                    ctx.canvas.drawCircle(px, py, dotR, paint)
                }
            }
        }
        drawMetaTop(ctx, startY - ctx.size * 0.12f)
    }

    fun drawSevenSegment(ctx: FaceRenderContext) {
        // Classic LCD 7-segment: top, topL, topR, mid, botL, botR, bot
        val segMap = mapOf(
            '0' to intArrayOf(1, 1, 1, 0, 1, 1, 1),
            '1' to intArrayOf(0, 0, 1, 0, 0, 1, 0),
            '2' to intArrayOf(1, 0, 1, 1, 1, 0, 1),
            '3' to intArrayOf(1, 0, 1, 1, 0, 1, 1),
            '4' to intArrayOf(0, 1, 1, 1, 0, 1, 0),
            '5' to intArrayOf(1, 1, 0, 1, 0, 1, 1),
            '6' to intArrayOf(1, 1, 0, 1, 1, 1, 1),
            '7' to intArrayOf(1, 0, 1, 0, 0, 1, 0),
            '8' to intArrayOf(1, 1, 1, 1, 1, 1, 1),
            '9' to intArrayOf(1, 1, 1, 1, 0, 1, 1)
        )
        val digits = ctx.hourStr.padStart(2, '0') + ctx.minStr
        val dw = ctx.size * 0.175f
        val dh = ctx.size * 0.31f
        val gap = ctx.size * 0.045f
        val colonGap = ctx.size * 0.075f
        val totalW = dw * 4 + gap * 2 + colonGap
        val leftX = ctx.cx - totalW / 2f
        val topY = ctx.cy - dh / 2f
        val thick = dw * 0.17f

        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
        }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.12f).toInt())
        }

        val xs = listOf(
            leftX,
            leftX + dw + gap,
            leftX + dw * 2 + gap + colonGap,
            leftX + dw * 3 + gap * 2 + colonGap
        )
        digits.forEachIndexed { idx, ch ->
            val segs = segMap[ch] ?: return@forEachIndexed
            val x = xs[idx]
            val pOn = if (idx >= 2) minPaint else onPaint
            val rects = arrayOf(
                RectF(x + thick * 0.6f, topY, x + dw - thick * 0.6f, topY + thick),
                RectF(x, topY + thick * 0.6f, x + thick, ctx.cy - thick * 0.4f),
                RectF(x + dw - thick, topY + thick * 0.6f, x + dw, ctx.cy - thick * 0.4f),
                RectF(x + thick * 0.6f, ctx.cy - thick / 2f, x + dw - thick * 0.6f, ctx.cy + thick / 2f),
                RectF(x, ctx.cy + thick * 0.4f, x + thick, topY + dh - thick * 0.6f),
                RectF(x + dw - thick, ctx.cy + thick * 0.4f, x + dw, topY + dh - thick * 0.6f),
                RectF(x + thick * 0.6f, topY + dh - thick, x + dw - thick * 0.6f, topY + dh)
            )
            rects.forEachIndexed { sIdx, r ->
                ctx.canvas.drawRoundRect(r, thick / 2f, thick / 2f, if (segs[sIdx] == 1) pOn else offPaint)
            }
        }
        val colonX = leftX + dw * 2 + gap + colonGap / 2f
        val dotR = thick * 0.55f
        ctx.canvas.drawCircle(colonX, ctx.cy - dh * 0.18f, dotR, minPaint)
        ctx.canvas.drawCircle(colonX, ctx.cy + dh * 0.18f, dotR, minPaint)
        drawMetaTop(ctx, topY - ctx.size * 0.10f)
    }

    fun drawDualWeight(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.37f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
        }
        val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.35f
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.011f).coerceAtLeast(1.8f)
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
        }
        val colon = ":"
        val gap = ctx.size * 0.21f
        val baseY = ctx.cy + ctx.size * 0.12f
        c.drawText(ctx.hourStr, ctx.cx - gap, baseY, hPaint)
        c.drawText(colon, ctx.cx, baseY - ctx.size * 0.03f, Paint(hPaint).apply { textSize = ctx.size * 0.24f; color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha) })
        c.drawText(ctx.minStr, ctx.cx + gap, baseY, mPaint)
        drawMetaTop(ctx, baseY - ctx.size * 0.34f)
    }

    fun drawSideBySidePoster(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val bigHour = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.RIGHT
            textSize = ctx.size * 0.56f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(150, 0, 0, 0))
        }
        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.LEFT
            textSize = ctx.size * 0.23f
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(8f, 0f, 3f, Color.argb(130, 0, 0, 0))
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            textSize = (ctx.size * 0.068f).coerceAtLeast(14f)
            letterSpacing = 0.08f
            color = tintAlpha(ctx.config.palette.secondaryHex, ctx.alpha)
        }
        val splitX = ctx.cx + ctx.size * 0.04f
        c.drawText(ctx.hourStr, splitX - ctx.size * 0.04f, ctx.cy + ctx.size * 0.20f, bigHour)
        c.drawLine(
            splitX, ctx.cy - ctx.size * 0.20f, splitX, ctx.cy + ctx.size * 0.20f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha); strokeWidth = (ctx.size * 0.012f).coerceAtLeast(2f) }
        )
        c.drawText(ctx.minStr, splitX + ctx.size * 0.05f, ctx.cy + ctx.size * 0.01f, minPaint)
        if (ctx.config.showSeconds) {
            c.drawText(":${ctx.secStr}", splitX + ctx.size * 0.055f, ctx.cy + ctx.size * 0.12f, metaPaint)
        }
        if (ctx.config.showDate) {
            c.drawText(ctx.dateText.take(10), splitX + ctx.size * 0.055f, ctx.cy + ctx.size * 0.20f, metaPaint.apply { textSize = (ctx.size * 0.052f).coerceAtLeast(12f) })
        }
    }

    fun drawCapsulePills(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val pillW = ctx.size * 0.44f
        val pillH = ctx.size * 0.20f
        val gap = ctx.size * 0.035f
        val items = buildList {
            add(ctx.hourStr to ctx.config.palette.primaryHex)
            add(ctx.minStr to ctx.config.palette.accentHex)
            if (ctx.config.showSeconds) add(ctx.secStr to ctx.config.palette.secondaryHex)
        }
        val totalH = items.size * pillH + (items.size - 1) * gap
        var top = ctx.cy - totalH / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.85f).toInt())
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.04f, 0f, ctx.size * 0.02f, Color.argb(135, 0, 0, 0))
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.008f).coerceAtLeast(1.5f)
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.35f).toInt())
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = pillH * 0.62f
        }
        val b = Rect()
        items.forEach { (txt, col) ->
            val r = RectF(ctx.cx - pillW / 2f, top, ctx.cx + pillW / 2f, top + pillH)
            c.drawRoundRect(r, pillH / 2f, pillH / 2f, bgPaint)
            c.drawRoundRect(r, pillH / 2f, pillH / 2f, borderPaint)
            numPaint.color = tintAlpha(col, ctx.alpha)
            numPaint.getTextBounds(txt, 0, txt.length, b)
            c.drawText(txt, ctx.cx, r.centerY() + b.height() / 2f, numPaint)
            top += pillH + gap
        }
        drawMetaTop(ctx, ctx.cy - totalH / 2f - ctx.size * 0.07f)
    }

    fun drawBrutalBox(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val bw = ctx.size * 0.78f
        val bh = ctx.size * 0.42f
        val offset = ctx.size * 0.026f
        val rect = RectF(ctx.cx - bw / 2f, ctx.cy - bh / 2f, ctx.cx + bw / 2f, ctx.cy + bh / 2f)
        val shadowRect = RectF(rect.left + offset, rect.top + offset, rect.right + offset, rect.bottom + offset)

        c.drawRect(shadowRect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha) })
        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.surfaceHex, ctx.alpha) })
        c.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.015f).coerceAtLeast(2.5f)
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        })
        val text = "${ctx.hourStr}:${ctx.minStr}"
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = bh * 0.62f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        val b = Rect()
        tp.getTextBounds(text, 0, text.length, b)
        c.drawText(text, ctx.cx, ctx.cy + b.height() / 2f, tp)
        drawMetaTop(ctx, rect.top - ctx.size * 0.06f)
    }

    fun drawItalicRacing(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textSkewX = -0.26f
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.42f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
        }
        val text = "${ctx.hourStr}:${ctx.minStr}"
        val b = Rect()
        tp.getTextBounds(text, 0, text.length, b)
        c.drawText(text, ctx.cx + ctx.size * 0.02f, ctx.cy + b.height() / 2f, tp)

        // Speed underline accent stripes
        val stripeY = ctx.cy + b.height() * 0.72f
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
            strokeWidth = (ctx.size * 0.022f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(ctx.cx - ctx.size * 0.34f, stripeY, ctx.cx + ctx.size * 0.24f, stripeY, sp)
        c.drawLine(ctx.cx + ctx.size * 0.29f, stripeY, ctx.cx + ctx.size * 0.36f, stripeY, sp)
        drawMetaTop(ctx, ctx.cy - b.height() * 0.85f)
    }

    fun drawNeonGlow(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val text = "${ctx.hourStr}:${ctx.minStr}"
        val glowColor = ctx.config.palette.accentHex
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.34f
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.022f).coerceAtLeast(3f)
            color = tintAlpha(glowColor, (ctx.alpha * 0.72f).toInt())
            setShadowLayer(ctx.size * 0.10f, 0f, 0f, glowColor)
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.34f
            color = tintAlpha(Color.WHITE, ctx.alpha)
        }
        val b = Rect()
        corePaint.getTextBounds(text, 0, text.length, b)
        val y = ctx.cy + b.height() / 2f
        c.drawText(text, ctx.cx, y, outerPaint)
        c.drawText(text, ctx.cx, y, corePaint)
        drawMetaTop(ctx, ctx.cy - b.height() * 0.90f)
    }

    fun drawGradientHero(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val gap = ctx.size * 0.42f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.04f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY
        val sy = ctx.stretchY.coerceIn(0.8f, 1.75f)
        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val p1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.56f
                shader = LinearGradient(
                    0f, -ctx.size * 0.42f, 0f, 0f,
                    Color.WHITE, ctx.config.palette.secondaryHex, Shader.TileMode.CLAMP
                )
                alpha = ctx.alpha
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(150, 0, 0, 0))
            }
            c.save(); c.translate(ctx.cx, hb); c.scale(1f, sy); c.drawText(ctx.hourStr, 0f, 0f, p1); c.restore()
            drawMetaTop(ctx, hb - ctx.size * 0.46f * sy.coerceAtLeast(1f))
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val p2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.56f
                shader = LinearGradient(
                    0f, -ctx.size * 0.42f, 0f, 0f,
                    ctx.config.palette.accentHex, ctx.config.palette.primaryHex, Shader.TileMode.CLAMP
                )
                alpha = ctx.alpha
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(150, 0, 0, 0))
            }
            c.save(); c.translate(ctx.cx, mb); c.scale(1f, sy); c.drawText(ctx.minStr, 0f, 0f, p2); c.restore()
        }
    }

    private fun drawMetaTop(ctx: FaceRenderContext, baselineY: Float) {
        if (!ctx.config.showDate && !ctx.config.showSeconds && ctx.amPm.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = (ctx.size * 0.064f).coerceAtLeast(14f)
            letterSpacing = 0.14f
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.9f).toInt())
            if (ctx.config.showShadow) setShadowLayer(6f, 0f, 2f, Color.argb(120, 0, 0, 0))
        }
        val meta = listOfNotNull(
            ctx.dateText.takeIf { ctx.config.showDate },
            if (ctx.config.showSeconds) ":${ctx.secStr}" else null,
            ctx.amPm.takeIf { it.isNotEmpty() }
        ).joinToString("  ·  ")
        ctx.canvas.drawText(meta, ctx.cx, baselineY, p)
    }
}
