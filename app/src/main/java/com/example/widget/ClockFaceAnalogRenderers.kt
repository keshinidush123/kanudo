package com.example.widget

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Typeface
import com.example.data.ClockShape
import com.example.data.NumeralScript
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object ClockFaceAnalogRenderers {

    private fun drawHands(
        ctx: FaceRenderContext,
        r: Float,
        hourW: Float = ctx.size * 0.030f,
        minW: Float = ctx.size * 0.018f,
        secColor: Int = ctx.config.palette.accentHex,
        handColor: Int = ctx.config.palette.primaryHex,
        showTail: Boolean = true,
        gmtStyle: Boolean = false
    ) {
        val c = ctx.canvas
        val minVal = ctx.minute + ctx.secondFloat / 60f
        val hourVal = (ctx.hour24 % 12) + minVal / 60f
        val hAng = (hourVal * 30.0 - 90.0) * PI / 180.0
        val mAng = (minVal * 6.0 - 90.0) * PI / 180.0

        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(handColor, ctx.alpha)
            strokeCap = Paint.Cap.ROUND
            strokeWidth = hourW
            if (ctx.config.showShadow) setShadowLayer(8f, 0f, 3f, Color.argb(120, 0, 0, 0))
        }
        val tailH = if (showTail) r * 0.12f else 0f
        c.drawLine(
            ctx.cx - (tailH * cos(hAng)).toFloat(), ctx.cy - (tailH * sin(hAng)).toFloat(),
            ctx.cx + (r * 0.48f * cos(hAng)).toFloat(), ctx.cy + (r * 0.48f * sin(hAng)).toFloat(),
            hp
        )

        hp.strokeWidth = minW
        val tailM = if (showTail) r * 0.14f else 0f
        c.drawLine(
            ctx.cx - (tailM * cos(mAng)).toFloat(), ctx.cy - (tailM * sin(mAng)).toFloat(),
            ctx.cx + (r * 0.72f * cos(mAng)).toFloat(), ctx.cy + (r * 0.72f * sin(mAng)).toFloat(),
            hp
        )

        if (gmtStyle) {
            val gAng = ((ctx.hour24 / 24.0) * 360.0 - 90.0) * PI / 180.0
            val tipX = ctx.cx + (r * 0.78f * cos(gAng)).toFloat()
            val tipY = ctx.cy + (r * 0.78f * sin(gAng)).toFloat()
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintAlpha(secColor, ctx.alpha)
                strokeWidth = (ctx.size * 0.012f).coerceAtLeast(2f)
            }
            c.drawLine(ctx.cx, ctx.cy, tipX, tipY, gp)
            c.drawCircle(tipX, tipY, ctx.size * 0.032f, gp)
        } else if (ctx.config.showSeconds) {
            val sAng = (ctx.secondFloat * 6.0 - 90.0) * PI / 180.0
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintAlpha(secColor, ctx.alpha)
                strokeCap = Paint.Cap.ROUND
                strokeWidth = (ctx.size * 0.009f).coerceAtLeast(1.5f)
            }
            c.drawLine(
                ctx.cx - (r * 0.18f * cos(sAng)).toFloat(), ctx.cy - (r * 0.18f * sin(sAng)).toFloat(),
                ctx.cx + (r * 0.80f * cos(sAng)).toFloat(), ctx.cy + (r * 0.80f * sin(sAng)).toFloat(),
                sp
            )
        }

        c.drawCircle(ctx.cx, ctx.cy, ctx.size * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(secColor, ctx.alpha) })
        c.drawCircle(ctx.cx, ctx.cy, ctx.size * 0.013f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.surfaceHex, ctx.alpha) })
    }

    private fun drawDialBase(ctx: FaceRenderContext, r: Float, borderWidth: Float = ctx.size * 0.012f) {
        if (ctx.config.shape == ClockShape.FLOATING) {
            ctx.canvas.drawCircle(
                ctx.cx, ctx.cy, r,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.72f).toInt())
                    if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.02f, Color.argb(140, 0, 0, 0))
                }
            )
            ctx.canvas.drawCircle(
                ctx.cx, ctx.cy, r,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = borderWidth
                    color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.55f).toInt())
                }
            )
        }
    }

    fun drawBauhaus(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        drawDialBase(ctx, r, ctx.size * 0.018f)
        // Minimal 12 bold radial batons + signature geometric circle accents
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.BUTT }
        for (i in 0 until 12) {
            val ang = (i * 30.0 - 90.0) * PI / 180.0
            val isCard = i % 3 == 0
            p.color = tintAlpha(if (i == 0) ctx.config.palette.accentHex else ctx.config.palette.primaryHex, ctx.alpha)
            p.strokeWidth = if (isCard) ctx.size * 0.024f else ctx.size * 0.010f
            val inner = if (isCard) r * 0.74f else r * 0.80f
            ctx.canvas.drawLine(
                ctx.cx + (inner * cos(ang)).toFloat(), ctx.cy + (inner * sin(ang)).toFloat(),
                ctx.cx + (r * 0.90f * cos(ang)).toFloat(), ctx.cy + (r * 0.90f * sin(ang)).toFloat(),
                p
            )
        }
        drawHands(ctx, r, hourW = ctx.size * 0.036f, minW = ctx.size * 0.022f, showTail = false)
    }

    fun drawDiverBezel(ctx: FaceRenderContext) {
        val r = ctx.size * 0.45f
        drawDialBase(ctx, r, ctx.size * 0.045f)
        // Triangle 12 o'clock lume pip
        val tri = Path().apply {
            moveTo(ctx.cx, ctx.cy - r * 0.70f)
            lineTo(ctx.cx - r * 0.09f, ctx.cy - r * 0.87f)
            lineTo(ctx.cx + r * 0.09f, ctx.cy - r * 0.87f)
            close()
        }
        ctx.canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha) })
        // Bold lume circle markers for hours
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha) }
        for (i in 1 until 12) {
            val ang = (i * 30.0 - 90.0) * PI / 180.0
            val px = ctx.cx + (r * 0.79f * cos(ang)).toFloat()
            val py = ctx.cy + (r * 0.79f * sin(ang)).toFloat()
            if (i % 3 == 0) {
                ctx.canvas.drawCircle(px, py, r * 0.068f, dotP)
            } else {
                ctx.canvas.drawCircle(px, py, r * 0.042f, dotP)
            }
        }
        drawHands(ctx, r, hourW = ctx.size * 0.042f, minW = ctx.size * 0.026f)
    }

    fun drawAviatorPilot(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        drawDialBase(ctx, r)
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.09f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        val b = Rect()
        val tri = Path().apply {
            moveTo(ctx.cx, ctx.cy - r * 0.68f)
            lineTo(ctx.cx - r * 0.075f, ctx.cy - r * 0.82f)
            lineTo(ctx.cx + r * 0.075f, ctx.cy - r * 0.82f)
            close()
        }
        ctx.canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha) })
        val script = ctx.config.effectiveNumeralScript
        for (i in 1..11) {
            val ang = (i * 30.0 - 90.0) * PI / 180.0
            val label = when (script) {
                NumeralScript.GUJARATI -> i.toString().toGujaratiDigits()
                NumeralScript.SANSKRIT -> i.toString().toSanskritDigits()
                NumeralScript.DEFAULT -> i.toString()
            }
            numP.getTextBounds(label, 0, label.length, b)
            ctx.canvas.drawText(
                label,
                ctx.cx + (r * 0.73f * cos(ang)).toFloat(),
                ctx.cy + (r * 0.73f * sin(ang)).toFloat() + b.height() / 2f,
                numP
            )
        }
        drawHands(ctx, r, hourW = ctx.size * 0.036f, minW = ctx.size * 0.022f)
    }

    fun drawSunburstLuxe(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        val sweep = SweepGradient(
            ctx.cx, ctx.cy,
            intArrayOf(
                tintAlpha(ctx.config.palette.surfaceHex, ctx.alpha),
                tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.42f).toInt()),
                tintAlpha(ctx.config.palette.surfaceHex, ctx.alpha),
                tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.30f).toInt()),
                tintAlpha(ctx.config.palette.surfaceHex, ctx.alpha)
            ),
            null
        )
        ctx.canvas.drawCircle(ctx.cx, ctx.cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = sweep })
        ctx.canvas.drawCircle(
            ctx.cx, ctx.cy, r,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = ctx.size * 0.015f
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
            }
        )
        val batonP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            strokeCap = Paint.Cap.ROUND
            strokeWidth = (ctx.size * 0.010f).coerceAtLeast(1.8f)
        }
        for (i in 0 until 12) {
            val ang = (i * 30.0 - 90.0) * PI / 180.0
            ctx.canvas.drawLine(
                ctx.cx + (r * 0.78f * cos(ang)).toFloat(), ctx.cy + (r * 0.78f * sin(ang)).toFloat(),
                ctx.cx + (r * 0.90f * cos(ang)).toFloat(), ctx.cy + (r * 0.90f * sin(ang)).toFloat(),
                batonP
            )
        }
        drawHands(ctx, r, hourW = ctx.size * 0.020f, minW = ctx.size * 0.013f)
    }

    fun drawSkeletonGear(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        drawDialBase(ctx, r)
        val gearP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ctx.size * 0.010f
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.48f).toInt())
        }
        val accentGearP = Paint(gearP).apply {
            color = tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.55f).toInt())
        }
        // Decorative rotating escapement & main gear rings
        val rot = ctx.secondFloat * 6f
        val gears = listOf(
            Triple(ctx.cx, ctx.cy - r * 0.34f, r * 0.24f),
            Triple(ctx.cx + r * 0.30f, ctx.cy + r * 0.22f, r * 0.20f),
            Triple(ctx.cx - r * 0.28f, ctx.cy + r * 0.24f, r * 0.17f)
        )
        gears.forEachIndexed { idx, (gx, gy, gr) ->
            val gp = if (idx == 1) accentGearP else gearP
            ctx.canvas.drawCircle(gx, gy, gr, gp)
            ctx.canvas.drawCircle(gx, gy, gr * 0.40f, gp)
            val teeth = 10
            val dir = if (idx % 2 == 0) 1f else -1f
            for (t in 0 until teeth) {
                val a = (t * (360.0 / teeth) + rot * dir) * PI / 180.0
                ctx.canvas.drawLine(
                    gx + (gr * 0.40f * cos(a)).toFloat(), gy + (gr * 0.40f * sin(a)).toFloat(),
                    gx + (gr * 1.12f * cos(a)).toFloat(), gy + (gr * 1.12f * sin(a)).toFloat(),
                    gp
                )
            }
        }
        drawHands(ctx, r, hourW = ctx.size * 0.028f, minW = ctx.size * 0.017f)
    }

    fun drawQuarterDots(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        drawDialBase(ctx, r, ctx.size * 0.008f)
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 4) {
            val ang = (i * 90.0 - 90.0) * PI / 180.0
            dotP.color = tintAlpha(
                if (i == 0) ctx.config.palette.accentHex else ctx.config.palette.primaryHex,
                ctx.alpha
            )
            ctx.canvas.drawCircle(
                ctx.cx + (r * 0.80f * cos(ang)).toFloat(),
                ctx.cy + (r * 0.80f * sin(ang)).toFloat(),
                r * (if (i == 0) 0.072f else 0.044f),
                dotP
            )
        }
        drawHands(ctx, r, hourW = ctx.size * 0.020f, minW = ctx.size * 0.012f, showTail = false)
    }

    fun drawRailroadClassic(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        drawDialBase(ctx, r)
        val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.007f).coerceAtLeast(1.4f)
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.72f).toInt())
        }
        ctx.canvas.drawCircle(ctx.cx, ctx.cy, r * 0.88f, trackP)
        ctx.canvas.drawCircle(ctx.cx, ctx.cy, r * 0.76f, trackP)
        for (i in 0 until 60) {
            val ang = (i * 6.0 - 90.0) * PI / 180.0
            trackP.strokeWidth = if (i % 5 == 0) ctx.size * 0.016f else ctx.size * 0.005f
            trackP.color = tintAlpha(
                if (i % 5 == 0) ctx.config.palette.primaryHex else ctx.config.palette.secondaryHex,
                ctx.alpha
            )
            ctx.canvas.drawLine(
                ctx.cx + (r * 0.76f * cos(ang)).toFloat(), ctx.cy + (r * 0.76f * sin(ang)).toFloat(),
                ctx.cx + (r * 0.88f * cos(ang)).toFloat(), ctx.cy + (r * 0.88f * sin(ang)).toFloat(),
                trackP
            )
        }
        drawHands(ctx, r, hourW = ctx.size * 0.026f, minW = ctx.size * 0.015f)
    }

    fun drawCaliforniaDial(ctx: FaceRenderContext) {
        val r = ctx.size * 0.44f
        drawDialBase(ctx, r)
        val script = ctx.config.effectiveNumeralScript
        val fmt: (String) -> String = { s ->
            when (script) {
                NumeralScript.GUJARATI -> s.toGujaratiDigits()
                NumeralScript.SANSKRIT -> s.toSanskritDigits()
                NumeralScript.DEFAULT -> s
            }
        }
        val labels = listOf(
            0 to "▲", 1 to "I", 2 to "II", 3 to "—",
            4 to fmt("4"),
            5 to fmt("5"),
            6 to "—",
            7 to fmt("7"),
            8 to fmt("8"),
            9 to "—", 10 to "X", 11 to "XI"
        )
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.serifTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.088f
        }
        val b = Rect()
        labels.forEach { (idx, txt) ->
            val ang = (idx * 30.0 - 90.0) * PI / 180.0
            tp.color = tintAlpha(
                if (idx == 0) ctx.config.palette.accentHex else ctx.config.palette.primaryHex,
                ctx.alpha
            )
            tp.getTextBounds(txt, 0, txt.length, b)
            ctx.canvas.drawText(
                txt,
                ctx.cx + (r * 0.74f * cos(ang)).toFloat(),
                ctx.cy + (r * 0.74f * sin(ang)).toFloat() + b.height() / 2f,
                tp
            )
        }
        drawHands(ctx, r, hourW = ctx.size * 0.030f, minW = ctx.size * 0.018f)
    }

    fun drawSquareTank(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val hw = ctx.size * 0.34f
        val hh = ctx.size * 0.43f
        val outer = RectF(ctx.cx - hw, ctx.cy - hh, ctx.cx + hw, ctx.cy + hh)
        val inner = RectF(outer.left + ctx.size * 0.055f, outer.top + ctx.size * 0.06f, outer.right - ctx.size * 0.055f, outer.bottom - ctx.size * 0.06f)

        c.drawRoundRect(outer, ctx.size * 0.06f, ctx.size * 0.06f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.9f).toInt())
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(145, 0, 0, 0))
        })
        c.drawRoundRect(outer, ctx.size * 0.06f, ctx.size * 0.06f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ctx.size * 0.016f
            color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
        })
        c.drawRect(inner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.007f).coerceAtLeast(1.5f)
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.6f).toInt())
        })
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.serifTypeface
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.088f
            color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
        }
        val b = Rect()
        listOf(
            "XII" to (ctx.cx to inner.top + ctx.size * 0.09f),
            "VI" to (ctx.cx to inner.bottom - ctx.size * 0.04f),
            "IX" to (inner.left + ctx.size * 0.07f to ctx.cy + ctx.size * 0.03f),
            "III" to (inner.right - ctx.size * 0.07f to ctx.cy + ctx.size * 0.03f)
        ).forEach { (txt, pos) ->
            tp.getTextBounds(txt, 0, txt.length, b)
            c.drawText(txt, pos.first, pos.second, tp)
        }
        drawHands(ctx, ctx.size * 0.34f, hourW = ctx.size * 0.024f, minW = ctx.size * 0.015f)
    }

    fun drawRetroCompass(ctx: FaceRenderContext) {
        val r = ctx.size * 0.45f
        drawDialBase(ctx, r, ctx.size * 0.02f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(ctx.monoTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = ctx.size * 0.075f
        }
        val b = Rect()
        listOf(0 to "N", 3 to "E", 6 to "S", 9 to "W").forEach { (idx, label) ->
            val ang = (idx * 30.0 - 90.0) * PI / 180.0
            p.color = tintAlpha(if (idx == 0) ctx.config.palette.accentHex else ctx.config.palette.primaryHex, ctx.alpha)
            p.getTextBounds(label, 0, label.length, b)
            ctx.canvas.drawText(
                label,
                ctx.cx + (r * 0.78f * cos(ang)).toFloat(),
                ctx.cy + (r * 0.78f * sin(ang)).toFloat() + b.height() / 2f,
                p
            )
        }
        for (i in 0 until 24) {
            if (i % 6 == 0) continue
            val ang = (i * 15.0 - 90.0) * PI / 180.0
            ctx.canvas.drawLine(
                ctx.cx + (r * 0.80f * cos(ang)).toFloat(), ctx.cy + (r * 0.80f * sin(ang)).toFloat(),
                ctx.cx + (r * 0.90f * cos(ang)).toFloat(), ctx.cy + (r * 0.90f * sin(ang)).toFloat(),
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.7f).toInt())
                    strokeWidth = (ctx.size * 0.008f).coerceAtLeast(1.4f)
                }
            )
        }
        drawHands(ctx, r, gmtStyle = true)
    }
}
