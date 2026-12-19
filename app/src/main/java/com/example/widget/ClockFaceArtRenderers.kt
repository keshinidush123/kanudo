package com.example.widget

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object ClockFaceArtRenderers {

    fun drawOrbitPlanets(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val radii = listOf(ctx.size * 0.42f, ctx.size * 0.30f, ctx.size * 0.18f)
        val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.007f).coerceAtLeast(1.5f)
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.38f).toInt())
        }
        radii.forEach { r -> c.drawCircle(ctx.cx, ctx.cy, r, trackP) }
        // Sun center
        c.drawCircle(ctx.cx, ctx.cy, ctx.size * 0.055f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
            setShadowLayer(ctx.size * 0.06f, 0f, 0f, ctx.config.palette.accentHex)
        })
        val minVal = ctx.minute + ctx.secondFloat / 60f
        val hourVal = (ctx.hour24 % 12) + minVal / 60f
        val hAng = (hourVal * 30.0 - 90.0) * PI / 180.0
        val mAng = (minVal * 6.0 - 90.0) * PI / 180.0
        val sAng = (ctx.secondFloat * 6.0 - 90.0) * PI / 180.0

        c.drawCircle(
            ctx.cx + (radii[2] * cos(hAng)).toFloat(),
            ctx.cy + (radii[2] * sin(hAng)).toFloat(),
            ctx.size * 0.042f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha) }
        )
        c.drawCircle(
            ctx.cx + (radii[1] * cos(mAng)).toFloat(),
            ctx.cy + (radii[1] * sin(mAng)).toFloat(),
            ctx.size * 0.032f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha) }
        )
        if (ctx.config.showSeconds) {
            c.drawCircle(
                ctx.cx + (radii[0] * cos(sAng)).toFloat(),
                ctx.cy + (radii[0] * sin(sAng)).toFloat(),
                ctx.size * 0.020f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.secondaryHex, ctx.alpha) }
            )
        }
    }

    fun drawSectorRadar(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val r = ctx.size * 0.44f
        val sDeg = ctx.secondFloat * 6f - 90f
        val sweep = SweepGradient(
            ctx.cx, ctx.cy,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.55f).toInt())),
            floatArrayOf(0f, 0.72f, 1f)
        )
        c.save()
        c.rotate(sDeg, ctx.cx, ctx.cy)
        c.drawCircle(ctx.cx, ctx.cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = sweep })
        c.restore()

        val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.008f).coerceAtLeast(1.4f)
            color = tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.50f).toInt())
        }
        c.drawCircle(ctx.cx, ctx.cy, r, ringP)
        c.drawCircle(ctx.cx, ctx.cy, r * 0.66f, ringP)
        c.drawCircle(ctx.cx, ctx.cy, r * 0.33f, ringP)
        c.drawLine(ctx.cx - r, ctx.cy, ctx.cx + r, ctx.cy, ringP)
        c.drawLine(ctx.cx, ctx.cy - r, ctx.cx, ctx.cy + r, ringP)

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.21f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(12f, 0f, 0f, Color.argb(180, 0, 0, 0))
        }
        val txt = "${ctx.hourStr}:${ctx.minStr}"
        val b = Rect()
        tp.getTextBounds(txt, 0, txt.length, b)
        c.drawText(txt, ctx.cx, ctx.cy + b.height() / 2f, tp)
    }

    fun drawWordClock(ctx: FaceRenderContext) {
        val nums = listOf(
            "TWELVE", "ONE", "TWO", "THREE", "FOUR", "FIVE",
            "SIX", "SEVEN", "EIGHT", "NINE", "TEN", "ELEVEN"
        )
        val h12 = ctx.hour24 % 12
        val nextH12 = (ctx.hour24 + 1) % 12
        val lines = when {
            ctx.minute < 5 -> listOf("IT IS", nums[h12], "O'CLOCK")
            ctx.minute < 10 -> listOf("FIVE PAST", nums[h12])
            ctx.minute < 15 -> listOf("TEN PAST", nums[h12])
            ctx.minute < 20 -> listOf("QUARTER", "PAST", nums[h12])
            ctx.minute < 25 -> listOf("TWENTY", "PAST", nums[h12])
            ctx.minute < 30 -> listOf("TWENTY-FIVE", "PAST", nums[h12])
            ctx.minute < 35 -> listOf("HALF PAST", nums[h12])
            ctx.minute < 40 -> listOf("TWENTY-FIVE", "TO", nums[nextH12])
            ctx.minute < 45 -> listOf("TWENTY", "TO", nums[nextH12])
            ctx.minute < 50 -> listOf("QUARTER", "TO", nums[nextH12])
            ctx.minute < 55 -> listOf("TEN TO", nums[nextH12])
            else -> listOf("FIVE TO", nums[nextH12])
        }
        val lh = ctx.size * 0.145f
        val topY = ctx.cy - ((lines.size - 1) * lh) / 2f + ctx.size * 0.04f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.135f
            letterSpacing = 0.06f
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.04f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
        }
        lines.forEachIndexed { i, line ->
            p.color = tintAlpha(
                if (i == lines.lastIndex) ctx.config.palette.accentHex else ctx.config.palette.primaryHex,
                ctx.alpha
            )
            ctx.canvas.drawText(line, ctx.cx, topY + i * lh, p)
        }
    }

    fun drawBinaryLed(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val values = listOf(
            ctx.hour24 / 10, ctx.hour24 % 10,
            ctx.minute / 10, ctx.minute % 10
        )
        val dotR = ctx.size * 0.056f
        val stepX = ctx.size * 0.175f
        val stepY = ctx.size * 0.145f
        val startX = ctx.cx - stepX * 1.5f
        val startY = ctx.cy - stepY * 1.5f
        val onP = Paint(Paint.ANTI_ALIAS_FLAG)
        val offP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.18f).toInt())
        }
        for (col in 0 until 4) {
            val v = values[col]
            for (bit in 0 until 4) {
                val active = (v and (1 shl (3 - bit))) != 0
                val px = startX + col * stepX
                val py = startY + bit * stepY
                onP.color = tintAlpha(
                    if (col >= 2) ctx.config.palette.accentHex else ctx.config.palette.primaryHex,
                    ctx.alpha
                )
                c.drawCircle(px, py, dotR, if (active) onP else offP)
            }
        }
        val labelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = (ctx.size * 0.072f).coerceAtLeast(15f)
            color = tintAlpha(ctx.config.palette.secondaryHex, ctx.alpha)
        }
        c.drawText("${ctx.hourStr}:${ctx.minStr}", ctx.cx, startY + stepY * 4f, labelP)
    }

    fun drawSolarHorizon(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val r = ctx.size * 0.40f
        val horizonY = ctx.cy + ctx.size * 0.08f
        c.drawLine(
            ctx.cx - r * 1.1f, horizonY, ctx.cx + r * 1.1f, horizonY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.55f).toInt())
                strokeWidth = (ctx.size * 0.008f).coerceAtLeast(1.6f)
            }
        )
        c.drawArc(
            RectF(ctx.cx - r, horizonY - r, ctx.cx + r, horizonY + r),
            180f, 180f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (ctx.size * 0.012f).coerceAtLeast(2f)
                color = tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.6f).toInt())
            }
        )
        val dayProgress = (ctx.hour24 + ctx.minute / 60f) / 24f
        val ang = (180.0 + dayProgress * 180.0) * PI / 180.0
        val orbX = ctx.cx + (r * cos(ang)).toFloat()
        val orbY = horizonY + (r * sin(ang)).toFloat()
        c.drawCircle(orbX, orbY, ctx.size * 0.048f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
            setShadowLayer(ctx.size * 0.07f, 0f, 0f, ctx.config.palette.accentHex)
        })
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.25f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        c.drawText("${ctx.hourStr}:${ctx.minStr}", ctx.cx, horizonY - ctx.size * 0.05f, tp)
    }

    fun drawProgressBars(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val barW = ctx.size * 0.78f
        val barH = ctx.size * 0.068f
        val gap = ctx.size * 0.09f
        val startX = ctx.cx - barW / 2f
        val startY = ctx.cy - gap - barH / 2f
        val rows = listOf(
            Triple("H ${ctx.hourStr}", ctx.hour24 / 24f, ctx.config.palette.primaryHex),
            Triple("M ${ctx.minStr}", ctx.minute / 60f, ctx.config.palette.accentHex),
            Triple("S ${ctx.secStr}", ctx.secondFloat / 60f, ctx.config.palette.secondaryHex)
        )
        val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.75f).toInt())
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textSize = (ctx.size * 0.064f).coerceAtLeast(14f)
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        rows.forEachIndexed { idx, (label, frac, col) ->
            val y = startY + idx * (barH + gap * 0.75f)
            c.drawText(label, startX, y - ctx.size * 0.022f, lp)
            c.drawRoundRect(RectF(startX, y, startX + barW, y + barH), barH / 2f, barH / 2f, trackP)
            fillP.color = tintAlpha(col, ctx.alpha)
            val fw = (barW * frac.coerceIn(0.05f, 1f))
            c.drawRoundRect(RectF(startX, y, startX + fw, y + barH), barH / 2f, barH / 2f, fillP)
        }
    }

    fun drawStencilCut(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val boxW = ctx.size * 0.38f
        val boxH = ctx.size * 0.48f
        val gap = ctx.size * 0.06f
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.04f, 0f, ctx.size * 0.02f, Color.argb(130, 0, 0, 0))
        }
        val accentBoxP = Paint(fillP).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
        }
        val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = boxH * 0.70f
            color = tintAlpha(ctx.config.palette.surfaceHex, 255)
        }
        val r1 = RectF(ctx.cx - gap / 2f - boxW, ctx.cy - boxH / 2f, ctx.cx - gap / 2f, ctx.cy + boxH / 2f)
        val r2 = RectF(ctx.cx + gap / 2f, ctx.cy - boxH / 2f, ctx.cx + gap / 2f + boxW, ctx.cy + boxH / 2f)
        val b = Rect()
        textP.getTextBounds(ctx.hourStr, 0, ctx.hourStr.length, b)
        c.drawRoundRect(r1, ctx.size * 0.05f, ctx.size * 0.05f, fillP)
        c.drawText(ctx.hourStr, r1.centerX(), r1.centerY() + b.height() / 2f, textP)
        c.drawRoundRect(r2, ctx.size * 0.05f, ctx.size * 0.05f, accentBoxP)
        c.drawText(ctx.minStr, r2.centerX(), r2.centerY() + b.height() / 2f, textP)
        // Stencil horizontal cutouts
        val cutP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.85f).toInt())
            strokeWidth = (ctx.size * 0.018f).coerceAtLeast(3f)
        }
        c.drawLine(r1.left, r1.centerY(), r1.right, r1.centerY(), cutP)
        c.drawLine(r2.left, r2.centerY(), r2.right, r2.centerY(), cutP)
    }

    fun drawWaveDigital(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val w = ctx.size * 0.90f
        val left = ctx.cx - w / 2f
        val waveP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.014f).coerceAtLeast(2f)
            color = tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.65f).toInt())
        }
        val phase = ctx.secondFloat * 0.25f
        for (idx in 0 until 2) {
            val baseY = if (idx == 0) ctx.cy - ctx.size * 0.19f else ctx.cy + ctx.size * 0.19f
            val path = Path()
            val steps = 36
            for (s in 0..steps) {
                val frac = s / steps.toFloat()
                val x = left + w * frac
                val y = baseY + sin(frac * PI * 3.0 + phase + idx * 1.6).toFloat() * ctx.size * 0.036f
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            c.drawPath(path, waveP)
        }
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.30f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            if (ctx.config.showShadow) setShadowLayer(12f, 0f, 3f, Color.argb(140, 0, 0, 0))
        }
        val txt = "${ctx.hourStr}:${ctx.minStr}"
        val b = Rect()
        tp.getTextBounds(txt, 0, txt.length, b)
        c.drawText(txt, ctx.cx, ctx.cy + b.height() / 2f, tp)
    }

    fun drawTypewriterStrip(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val sw = ctx.size * 0.88f
        val sh = ctx.size * 0.24f
        val rect = RectF(ctx.cx - sw / 2f, ctx.cy - sh / 2f, ctx.cx + sw / 2f, ctx.cy + sh / 2f)
        c.drawRoundRect(rect, ctx.size * 0.03f, ctx.size * 0.03f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.88f).toInt())
        })
        c.drawLine(rect.left + 12f, rect.top, rect.right - 12f, rect.top, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha); strokeWidth = (ctx.size * 0.012f).coerceAtLeast(2f)
        })
        c.drawLine(rect.left + 12f, rect.bottom, rect.right - 12f, rect.bottom, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha); strokeWidth = (ctx.size * 0.012f).coerceAtLeast(2f)
        })
        val line = "${ctx.hourStr}:${ctx.minStr}"
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = sh * 0.56f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        val b = Rect()
        tp.getTextBounds(line, 0, line.length, b)
        c.drawText(line, ctx.cx, rect.centerY() + b.height() / 2f, tp)

        val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = (ctx.size * 0.052f).coerceAtLeast(12f)
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
        }
        c.drawText("// ${ctx.dateText} //", ctx.cx, rect.top - ctx.size * 0.045f, metaP)
    }

    fun drawConcentricDial(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val r = ctx.size * 0.44f
        c.drawCircle(ctx.cx, ctx.cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.72f).toInt())
        })
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.monoTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.072f
        }
        val b = Rect()
        val hourAngleOffset = -((ctx.hour24 % 12) + ctx.minute / 60f) * 30.0
        for (i in 1..12) {
            val ang = (i * 30.0 - 90.0 + hourAngleOffset) * PI / 180.0
            val label = i.toString()
            numP.color = tintAlpha(
                if (i == (if (ctx.hour24 % 12 == 0) 12 else ctx.hour24 % 12)) ctx.config.palette.accentHex else ctx.config.palette.primaryHex,
                ctx.alpha
            )
            numP.getTextBounds(label, 0, label.length, b)
            c.drawText(
                label,
                ctx.cx + (r * 0.74f * cos(ang)).toFloat(),
                ctx.cy + (r * 0.74f * sin(ang)).toFloat() + b.height() / 2f,
                numP
            )
        }
        // Fixed top pointer triangle
        val tri = Path().apply {
            moveTo(ctx.cx, ctx.cy - r * 0.90f)
            lineTo(ctx.cx - r * 0.07f, ctx.cy - r * 1.04f)
            lineTo(ctx.cx + r * 0.07f, ctx.cy - r * 1.04f)
            close()
        }
        c.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha) })
        // Center crisp minute readout
        val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.22f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        mp.getTextBounds(ctx.minStr, 0, ctx.minStr.length, b)
        c.drawText(ctx.minStr, ctx.cx, ctx.cy + b.height() / 2f, mp)
    }
}
