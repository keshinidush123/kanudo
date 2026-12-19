package com.example.widget

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/**
 * 6 brand-new Lock-Screen Digital Depth clock faces engineered for dramatic
 * independent Hour/Minute up-down positioning, height stretch, and Split 3D depth layering.
 */
internal object ClockFaceDepthDigitalRenderers {

    private fun drawStretchedText(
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

    private fun drawTopDate(ctx: FaceRenderContext, y: Float) {
        if (ctx.drawPass == DigitDrawPass.MINUTES_ONLY) return
        if (!ctx.config.showDate && !ctx.config.showSeconds && ctx.amPm.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = (ctx.size * 0.064f).coerceAtLeast(14f)
            letterSpacing = 0.14f
            color = tintAlpha(ctx.config.palette.secondaryHex, (ctx.alpha * 0.92f).toInt())
            if (ctx.config.showShadow) setShadowLayer(6f, 0f, 2f, Color.argb(130, 0, 0, 0))
        }
        val meta = listOfNotNull(
            ctx.dateText.takeIf { ctx.config.showDate },
            if (ctx.config.showSeconds) ":${ctx.secStr}" else null,
            ctx.amPm.takeIf { it.isNotEmpty() }
        ).joinToString("  ·  ")
        ctx.canvas.drawText(meta, ctx.cx, y, p)
    }

    /** 1. Tall Stretch — Flagship vertically elongated numerals perfect behind mountain peaks */
    fun drawTallStretch(ctx: FaceRenderContext) {
        val gap = ctx.size * 0.44f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.02f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY
        val extraStretch = 1.28f

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.48f
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.055f, 0f, ctx.size * 0.025f, Color.argb(150, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.hourStr, ctx.cx, hb, hPaint, extraStretch)
            drawTopDate(ctx, hb - ctx.size * 0.44f * extraStretch.coerceAtLeast(1f))
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.48f
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.055f, 0f, ctx.size * 0.025f, Color.argb(150, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.minStr, ctx.cx, mb, mPaint, extraStretch)
        }
    }

    /** 2. Double Deck — Giant solid hours with translucent overlapping offset minutes */
    fun drawDoubleDeck(ctx: FaceRenderContext) {
        val gap = ctx.size * 0.34f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.03f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.58f
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.03f, Color.argb(155, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.hourStr, ctx.cx - ctx.size * 0.06f, hb, hPaint)
            drawTopDate(ctx, hb - ctx.size * 0.45f)
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.54f
                color = tintAlpha(ctx.config.palette.accentHex, (ctx.alpha * 0.86f).toInt())
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.025f, Color.argb(165, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.minStr, ctx.cx + ctx.size * 0.08f, mb, mPaint)
        }
    }

    /** 3. Horizon Split — Hours hover cleanly above a crisp luminous bar, minutes tuck below */
    fun drawHorizonSplit(ctx: FaceRenderContext) {
        val halfGap = ctx.size * 0.16f * ctx.spacingY
        val hb = ctx.cy - halfGap + ctx.hourDeltaY
        val mb = ctx.cy + halfGap + ctx.size * 0.24f + ctx.minuteDeltaY

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.46f
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(150, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.hourStr, ctx.cx, hb, hPaint)
            drawTopDate(ctx, hb - ctx.size * 0.37f)
        }

        if (ctx.drawPass == DigitDrawPass.ALL || ctx.drawPass == DigitDrawPass.MINUTES_ONLY) {
            val lineY = (hb + (mb - ctx.size * 0.32f)) / 2f
            ctx.canvas.drawLine(
                ctx.cx - ctx.size * 0.26f, lineY,
                ctx.cx + ctx.size * 0.26f, lineY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                    strokeWidth = (ctx.size * 0.015f).coerceAtLeast(2.5f)
                    strokeCap = Paint.Cap.ROUND
                }
            )
        }

        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.monoTypeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.38f
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.05f, 0f, ctx.size * 0.02f, Color.argb(150, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.minStr, ctx.cx, mb, mPaint)
        }
    }

    /** 4. Frosted Stack — Translucent glass cards with razor-thin rim lighting */
    fun drawGlassStack(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val cardW = ctx.size * 0.50f
        val cardH = ctx.size * 0.30f * ctx.stretchY.coerceIn(0.85f, 1.35f)
        val gap = ctx.size * 0.05f * ctx.spacingY
        val cr = cardH * 0.26f

        val hCy = ctx.cy - cardH * 0.5f - gap * 0.5f + ctx.hourDeltaY
        val mCy = ctx.cy + cardH * 0.5f + gap * 0.5f + ctx.minuteDeltaY

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintAlpha(ctx.config.palette.surfaceHex, (ctx.alpha * 0.58f).toInt())
            if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.04f, 0f, ctx.size * 0.02f, Color.argb(120, 0, 0, 0))
        }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (ctx.size * 0.009f).coerceAtLeast(1.8f)
            color = Color.argb((ctx.alpha * 0.55f).toInt(), 255, 255, 255)
        }
        val numP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ctx.typeface
            textAlign = Paint.Align.CENTER
            textSize = cardH * 0.68f
        }
        val b = Rect()

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hRect = RectF(ctx.cx - cardW / 2f, hCy - cardH / 2f, ctx.cx + cardW / 2f, hCy + cardH / 2f)
            c.drawRoundRect(hRect, cr, cr, bgPaint)
            c.drawRoundRect(hRect, cr, cr, rimPaint)
            numP.color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
            numP.getTextBounds(ctx.hourStr, 0, ctx.hourStr.length, b)
            c.drawText(ctx.hourStr, ctx.cx, hCy + b.height() / 2f, numP)
            drawTopDate(ctx, hRect.top - ctx.size * 0.055f)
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

    /** 5. Soft Puffy — Bold rounded embossed soft-gradient lock-screen digits */
    fun drawSoftRound(ctx: FaceRenderContext) {
        val gap = ctx.size * 0.40f * ctx.spacingY
        val hb = ctx.cy - ctx.size * 0.04f + ctx.hourDeltaY
        val mb = hb + gap + ctx.minuteDeltaY

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.50f
                letterSpacing = 0.04f
                shader = LinearGradient(
                    ctx.cx, hb - ctx.size * 0.36f, ctx.cx, hb,
                    Color.WHITE, ctx.config.palette.primaryHex, Shader.TileMode.CLAMP
                )
                alpha = ctx.alpha
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.08f, 0f, ctx.size * 0.03f, Color.argb(145, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.hourStr, ctx.cx, hb, hPaint)
            drawTopDate(ctx, hb - ctx.size * 0.42f)
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(ctx.typeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.50f
                letterSpacing = 0.04f
                shader = LinearGradient(
                    ctx.cx, mb - ctx.size * 0.36f, ctx.cx, mb,
                    ctx.config.palette.accentHex, ctx.config.palette.secondaryHex, Shader.TileMode.CLAMP
                )
                alpha = ctx.alpha
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.08f, 0f, ctx.size * 0.03f, Color.argb(145, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.minStr, ctx.cx, mb, mPaint)
        }
    }

    /** 6. Focus Min — Compact crisp hour pill floating above colossal minute digits */
    fun drawBigMinutes(ctx: FaceRenderContext) {
        val c = ctx.canvas
        val hCy = ctx.cy - ctx.size * 0.22f * ctx.spacingY + ctx.hourDeltaY
        val mb = ctx.cy + ctx.size * 0.25f + ctx.minuteDeltaY

        if (ctx.drawPass != DigitDrawPass.MINUTES_ONLY) {
            val pillW = ctx.size * 0.30f
            val pillH = ctx.size * 0.14f
            val r = RectF(ctx.cx - pillW / 2f, hCy - pillH / 2f, ctx.cx + pillW / 2f, hCy + pillH / 2f)
            c.drawRoundRect(r, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintAlpha(ctx.config.palette.accentHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.04f, 0f, ctx.size * 0.02f, Color.argb(135, 0, 0, 0))
            })
            val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.monoTypeface
                textAlign = Paint.Align.CENTER
                textSize = pillH * 0.62f
                color = ctx.config.palette.surfaceHex
            }
            val b = Rect()
            hp.getTextBounds(ctx.hourStr, 0, ctx.hourStr.length, b)
            c.drawText(ctx.hourStr, ctx.cx, hCy + b.height() / 2f, hp)
            drawTopDate(ctx, r.top - ctx.size * 0.055f)
        }
        if (ctx.drawPass != DigitDrawPass.HOURS_ONLY) {
            val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ctx.typeface
                textAlign = Paint.Align.CENTER
                textSize = ctx.size * 0.64f
                color = tintAlpha(ctx.config.palette.primaryHex, ctx.alpha)
                if (ctx.config.showShadow) setShadowLayer(ctx.size * 0.06f, 0f, ctx.size * 0.03f, Color.argb(160, 0, 0, 0))
            }
            drawStretchedText(ctx, ctx.minStr, ctx.cx, mb, mp)
        }
    }
}
