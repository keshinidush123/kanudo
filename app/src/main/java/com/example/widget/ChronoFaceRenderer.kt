package com.example.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.ClockFaceConfig
import com.example.data.ClockFaceId
import com.example.data.ClockFontStyle
import com.example.data.ClockShape
import com.example.data.DepthBackdrop
import com.example.data.DigitDepthLayer
import com.example.data.NumeralScript
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object ChronoFaceRenderer {

    // Small memory cache keyed by backdrop name / custom URI to avoid decoding on every frame
    private var cachedBgKey: String? = null
    private var cachedBgBitmap: Bitmap? = null
    private var cachedFgKey: String? = null
    private var cachedFgBitmap: Bitmap? = null

    private fun typefaceFor(
        context: Context,
        style: ClockFontStyle,
        script: NumeralScript = NumeralScript.DEFAULT
    ): Typeface {
        when (script) {
            NumeralScript.GUJARATI -> {
                val resId = if (style == ClockFontStyle.SERIF) R.font.noto_serif_gujarati else R.font.noto_sans_gujarati
                val base = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT
                return Typeface.create(base, Typeface.BOLD)
            }
            NumeralScript.SANSKRIT -> {
                val resId = if (style == ClockFontStyle.SERIF) R.font.noto_serif_devanagari else R.font.noto_sans_devanagari
                val base = runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT
                return Typeface.create(base, Typeface.BOLD)
            }
            NumeralScript.DEFAULT -> {
                val resId = when (style) {
                    ClockFontStyle.POSTER -> R.font.bebas_neue
                    ClockFontStyle.GEOMETRIC -> R.font.outfit
                    ClockFontStyle.MONO -> R.font.jetbrains_mono
                    ClockFontStyle.SERIF -> R.font.playfair_display
                }
                return runCatching { ResourcesCompat.getFont(context, resId) }.getOrNull() ?: Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun loadBackdropBitmap(context: Context, config: ClockFaceConfig): Bitmap? {
        val key = if (config.backdrop == DepthBackdrop.CUSTOM) {
            "custom:${config.customPhotoUri.orEmpty()}"
        } else {
            config.backdrop.name
        }
        if (key == cachedBgKey && cachedBgBitmap?.isRecycled == false) {
            return cachedBgBitmap
        }
        val decoded: Bitmap? = when (config.backdrop) {
            DepthBackdrop.ALPINE -> decodeScaledResource(context, R.drawable.img_depth_alpine_1797692763388)
            DepthBackdrop.DESERT -> decodeScaledResource(context, R.drawable.img_depth_desert_1797692765327)
            DepthBackdrop.RIDGE -> decodeScaledResource(context, R.drawable.img_depth_ridge_1797692765431)
            DepthBackdrop.OBSIDIAN -> null
            DepthBackdrop.CUSTOM -> config.customPhotoUri?.let { uriStr ->
                decodeScaledUri(context, Uri.parse(uriStr))
            }
        }
        cachedBgKey = key
        cachedBgBitmap = decoded
        return decoded
    }

    private fun loadForegroundBitmap(context: Context, config: ClockFaceConfig, bg: Bitmap?): Bitmap? {
        if (!config.depthEnabled || config.depthStrength <= 0.02f) return null
        val key = if (config.backdrop == DepthBackdrop.CUSTOM) {
            "fg_custom:${config.customPhotoUri.orEmpty()}"
        } else {
            "fg_${config.backdrop.name}"
        }
        if (key == cachedFgKey && cachedFgBitmap?.isRecycled == false) {
            return cachedFgBitmap
        }
        val decoded: Bitmap? = when (config.backdrop) {
            DepthBackdrop.ALPINE -> decodeScaledResource(context, R.drawable.img_depth_alpine_fg)
            DepthBackdrop.DESERT -> decodeScaledResource(context, R.drawable.img_depth_desert_fg)
            DepthBackdrop.RIDGE -> decodeScaledResource(context, R.drawable.img_depth_ridge_fg)
            DepthBackdrop.OBSIDIAN -> null
            DepthBackdrop.CUSTOM -> bg?.let { buildAutoSkyCutoutMask(it) }
        }
        cachedFgKey = key
        cachedFgBitmap = decoded
        return decoded
    }

    private fun decodeScaledResource(context: Context, resId: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            BitmapFactory.decodeResource(context.resources, resId, opts)
        }.getOrNull()
    }

    private fun decodeScaledUri(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxDim = 1080
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }.getOrNull()
    }

    /**
     * Generates a soft foreground occlusion cutout for arbitrary user gallery photos
     * by detecting the dominant upper sky color and preserving contrasting lower subjects.
     */
    private fun buildAutoSkyCutoutMask(source: Bitmap): Bitmap {
        val w = 240
        val h = (source.height.toFloat() / source.width.coerceAtLeast(1) * w).toInt().coerceIn(160, 480)
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        // Average sky color from top 12%
        var sr = 0L; var sg = 0L; var sb = 0L; var cnt = 0L
        val sampleRows = (h * 0.12f).toInt().coerceAtLeast(4)
        for (y in 0 until sampleRows) {
            for (x in 0 until w step 2) {
                val p = pixels[y * w + x]
                sr += Color.red(p); sg += Color.green(p); sb += Color.blue(p); cnt++
            }
        }
        val avgR = (sr / cnt.coerceAtLeast(1)).toInt()
        val avgG = (sg / cnt.coerceAtLeast(1)).toInt()
        val avgB = (sb / cnt.coerceAtLeast(1)).toInt()

        val outPixels = IntArray(w * h)
        for (x in 0 until w) {
            var horizonY = (h * 0.68f).toInt()
            for (y in (h * 0.36f).toInt() until (h * 0.85f).toInt()) {
                val p = pixels[y * w + x]
                val dist = abs(Color.red(p) - avgR) + abs(Color.green(p) - avgG) + abs(Color.blue(p) - avgB)
                if (dist > 95) {
                    horizonY = y
                    break
                }
            }
            for (y in horizonY until h) {
                val p = pixels[y * w + x]
                val edgeAlpha = when {
                    y - horizonY < 3 -> ((y - horizonY + 1) * 70).coerceAtMost(255)
                    else -> 255
                }
                outPixels[y * w + x] = Color.argb(edgeAlpha, Color.red(p), Color.green(p), Color.blue(p))
            }
        }
        scaled.recycle()
        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    fun render(
        canvas: Canvas,
        width: Int,
        height: Int,
        context: Context,
        config: ClockFaceConfig,
        nowMillis: Long,
        is24Hour: Boolean,
        parallaxX: Float = 0f, // -1f .. 1f
        parallaxY: Float = 0f, // -1f .. 1f
        drawBackdrop: Boolean = true,
        isWidgetCompact: Boolean = false
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val depthAmt = if (config.depthEnabled) config.depthStrength else 0f

        val bgBitmap = if (drawBackdrop) loadBackdropBitmap(context, config) else null
        val fgBitmap = if (drawBackdrop && bgBitmap != null) loadForegroundBitmap(context, config, bgBitmap) else null

        // 1. Background layer (moves opposite slightly for subtle 3D depth parallax)
        if (drawBackdrop) {
            if (bgBitmap != null) {
                val maxShiftX = w * 0.025f * depthAmt
                val maxShiftY = h * 0.018f * depthAmt
                drawCenterCrop(
                    canvas = canvas,
                    bitmap = bgBitmap,
                    targetW = w,
                    targetH = h,
                    shiftX = -parallaxX * maxShiftX,
                    shiftY = -parallaxY * maxShiftY,
                    overscan = 1f + (0.06f * depthAmt)
                )
                // Subtle top scrim for crisp clock legibility
                val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, h * 0.55f,
                        Color.argb(85, 8, 10, 14),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h * 0.55f, scrimPaint)
            } else {
                // Pure obsidian atmospheric gradient
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, h,
                        Color.parseColor("#181B24"),
                        Color.parseColor("#0A0B0E"),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w, h, bgPaint)
            }
        }

        // 2. Clock layer (mid-ground depth plane)
        val clockShiftX = parallaxX * w * 0.015f * depthAmt
        val clockShiftY = parallaxY * h * 0.012f * depthAmt
        val centerX = w / 2f + clockShiftX
        val baseCenterY = if (isWidgetCompact) {
            h / 2f + config.verticalOffset * h * 0.25f + clockShiftY
        } else {
            h * (0.48f + config.verticalOffset) + clockShiftY
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        val millis = cal.get(Calendar.MILLISECOND)
        val displayHour = if (is24Hour) hour24 else when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val asciiOnlyFace = config.faceId == ClockFaceId.DOT_MATRIX || config.faceId == ClockFaceId.SEVEN_SEGMENT
        val activeScript = if (asciiOnlyFace) NumeralScript.DEFAULT else config.effectiveNumeralScript

        val rawHourStr = if (is24Hour || config.faceId in setOf(
                ClockFaceId.EDITORIAL_STACK,
                ClockFaceId.SPLIT_FLIP,
                ClockFaceId.HOLLOW_OUTLINE,
                ClockFaceId.GRADIENT_HERO,
                ClockFaceId.SIDE_BY_SIDE,
                ClockFaceId.CAPSULE_PILL,
                ClockFaceId.STENCIL_CUT,
                ClockFaceId.DOT_MATRIX,
                ClockFaceId.SEVEN_SEGMENT,
                ClockFaceId.TALL_STRETCH,
                ClockFaceId.DOUBLE_DECK,
                ClockFaceId.SPLIT_DEPTH,
                ClockFaceId.GLASS_STACK,
                ClockFaceId.SOFT_ROUND,
                ClockFaceId.BIG_MINUTES,
                ClockFaceId.GUJARATI_STACK,
                ClockFaceId.GUJARATI_OUTLINE,
                ClockFaceId.GUJARATI_TALL,
                ClockFaceId.GUJARATI_GLASS,
                ClockFaceId.GUJARATI_DIGITAL,
                ClockFaceId.FLIP_SECONDS,
                ClockFaceId.FLIP_FULL_DECK,
                ClockFaceId.FLIP_GUJARATI,
                ClockFaceId.SANSKRIT_STACK,
                ClockFaceId.SANSKRIT_OUTLINE,
                ClockFaceId.SANSKRIT_TALL,
                ClockFaceId.SANSKRIT_GLASS,
                ClockFaceId.SANSKRIT_FLIP
            )
        ) {
            String.format(Locale.US, "%02d", displayHour)
        } else displayHour.toString()
        val rawMinStr = String.format(Locale.US, "%02d", minute)
        val rawSecStr = String.format(Locale.US, "%02d", second)

        val formatDigits: (String) -> String = { s ->
            when (activeScript) {
                NumeralScript.GUJARATI -> s.toGujaratiDigits()
                NumeralScript.SANSKRIT -> s.toSanskritDigits()
                NumeralScript.DEFAULT -> s
            }
        }
        val hourStr = formatDigits(rawHourStr)
        val minStr = formatDigits(rawMinStr)
        val secStr = formatDigits(rawSecStr)
        val amPm = if (is24Hour) "" else when (activeScript) {
            NumeralScript.GUJARATI -> gujaratiPeriod(hour24)
            NumeralScript.SANSKRIT -> sanskritPeriod(hour24)
            NumeralScript.DEFAULT -> if (hour24 < 12) "AM" else "PM"
        }
        val dateText = when (activeScript) {
            NumeralScript.GUJARATI -> gujaratiDateText(nowMillis)
            NumeralScript.SANSKRIT -> sanskritDateText(nowMillis)
            NumeralScript.DEFAULT -> SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
        }

        val minDim = min(w, h)
        val clockBoxSize = minDim * (if (isWidgetCompact) 0.72f else 0.76f) * config.clockScale
        val containerAlpha = (config.clockOpacity * 255).toInt().coerceIn(80, 255)

        val typeface = typefaceFor(context, config.fontStyle, script = activeScript)

        canvas.save()
        // Optional shaped container behind the clock face
        if (config.shape != ClockShape.FLOATING) {
            drawShapeContainer(
                canvas = canvas,
                cx = centerX,
                cy = baseCenterY,
                boxSize = clockBoxSize,
                shape = config.shape,
                cornerRatio = config.cornerRadiusRatio,
                surfaceColor = config.palette.surfaceHex,
                accentColor = config.palette.accentHex,
                alpha = (containerAlpha * 0.72f).toInt().coerceIn(60, 235),
                drawShadow = config.showShadow
            )
        }

        // Date pill above digital faces (inside floating space)
        val clockDrawSize = if (config.shape == ClockShape.FLOATING) clockBoxSize else clockBoxSize * 0.84f

        val serifTf = if (activeScript != NumeralScript.DEFAULT) {
            typefaceFor(context, ClockFontStyle.SERIF, script = activeScript)
        } else {
            runCatching { ResourcesCompat.getFont(context, R.font.playfair_display) }.getOrNull() ?: typeface
        }
        val monoTf = if (activeScript != NumeralScript.DEFAULT) {
            typeface
        } else {
            runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull() ?: typeface
        }
        val hourDeltaPx = config.hourOffsetY * h
        val minDeltaPx = config.minuteOffsetY * h
        val baseCtx = FaceRenderContext(
            canvas = canvas,
            cx = centerX,
            cy = baseCenterY,
            size = clockDrawSize,
            hour24 = hour24,
            minute = minute,
            secondFloat = second + millis / 1000f,
            hourStr = hourStr,
            minStr = minStr,
            secStr = secStr,
            amPm = amPm,
            dateText = dateText,
            typeface = typeface,
            serifTypeface = serifTf,
            monoTypeface = monoTf,
            config = config,
            alpha = containerAlpha,
            hourDeltaY = hourDeltaPx,
            minuteDeltaY = minDeltaPx,
            spacingY = config.digitSpacingY,
            stretchY = config.digitStretchY,
            drawPass = DigitDrawPass.ALL
        )

        val drawForegroundCutout: () -> Unit = {
            if (drawBackdrop && fgBitmap != null && depthAmt > 0.02f) {
                val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (depthAmt.coerceIn(0f, 1f) * 255).toInt()
                }
                val fgShiftX = parallaxX * w * 0.042f * depthAmt
                val fgShiftY = parallaxY * h * 0.028f * depthAmt
                drawCenterCrop(
                    canvas = canvas,
                    bitmap = fgBitmap,
                    targetW = w,
                    targetH = h,
                    shiftX = fgShiftX,
                    shiftY = fgShiftY,
                    overscan = 1f + (0.06f * depthAmt),
                    paint = fgPaint
                )
            }
        }

        val renderFacePass: (DigitDrawPass) -> Unit = { pass ->
            val ctx = baseCtx.copy(drawPass = pass)
            when (config.faceId) {
                // Original 6
                ClockFaceId.EDITORIAL_STACK -> drawEditorialStackFace(
                    canvas, centerX, baseCenterY, clockDrawSize, hourStr, minStr, secStr, amPm, dateText,
                    typeface, config, containerAlpha, hourDeltaPx, minDeltaPx, config.digitSpacingY, config.digitStretchY, pass
                )
                ClockFaceId.OBSIDIAN_ANALOG -> drawAnalogFace(
                    canvas, centerX, baseCenterY, clockDrawSize, hour24, minute, second + millis / 1000f,
                    dateText, config, containerAlpha, isRoman = false, typeface = typeface
                )
                ClockFaceId.ROMAN_CLASSIC -> drawAnalogFace(
                    canvas, centerX, baseCenterY, clockDrawSize, hour24, minute, second + millis / 1000f,
                    dateText, config, containerAlpha, isRoman = true, typeface = serifTf
                )
                ClockFaceId.MINIMAL_GLASS -> drawMinimalGlassFace(
                    canvas, centerX, baseCenterY, clockDrawSize, hourStr, minStr, secStr, amPm, dateText,
                    typeface, config, containerAlpha
                )
                ClockFaceId.CHRONO_RING -> drawChronoRingFace(
                    canvas, centerX, baseCenterY, clockDrawSize, hour24, minute, second + millis / 1000f,
                    hourStr, minStr, dateText, typeface, config, containerAlpha
                )
                ClockFaceId.SPLIT_FLIP -> drawSplitFlipFace(
                    canvas, centerX, baseCenterY, clockDrawSize, hourStr, minStr, secStr, amPm, dateText,
                    typeface, config, containerAlpha
                )
                // +10 Digital & Depth
                ClockFaceId.HOLLOW_OUTLINE -> ClockFaceDigitalRenderers.drawHollowOutline(ctx)
                ClockFaceId.DOT_MATRIX -> ClockFaceDigitalRenderers.drawDotMatrix(ctx)
                ClockFaceId.SEVEN_SEGMENT -> ClockFaceDigitalRenderers.drawSevenSegment(ctx)
                ClockFaceId.DUAL_WEIGHT -> ClockFaceDigitalRenderers.drawDualWeight(ctx)
                ClockFaceId.SIDE_BY_SIDE -> ClockFaceDigitalRenderers.drawSideBySidePoster(ctx)
                ClockFaceId.CAPSULE_PILL -> ClockFaceDigitalRenderers.drawCapsulePills(ctx)
                ClockFaceId.BRUTAL_BOX -> ClockFaceDigitalRenderers.drawBrutalBox(ctx)
                ClockFaceId.ITALIC_RACING -> ClockFaceDigitalRenderers.drawItalicRacing(ctx)
                ClockFaceId.NEON_GLOW -> ClockFaceDigitalRenderers.drawNeonGlow(ctx)
                ClockFaceId.GRADIENT_HERO -> ClockFaceDigitalRenderers.drawGradientHero(ctx)
                // +10 Analog
                ClockFaceId.BAUHAUS_MINIMAL -> ClockFaceAnalogRenderers.drawBauhaus(ctx)
                ClockFaceId.DIVER_BEZEL -> ClockFaceAnalogRenderers.drawDiverBezel(ctx)
                ClockFaceId.AVIATOR_PILOT -> ClockFaceAnalogRenderers.drawAviatorPilot(ctx)
                ClockFaceId.SUNBURST_LUXE -> ClockFaceAnalogRenderers.drawSunburstLuxe(ctx)
                ClockFaceId.SKELETON_GEAR -> ClockFaceAnalogRenderers.drawSkeletonGear(ctx)
                ClockFaceId.QUARTER_DOTS -> ClockFaceAnalogRenderers.drawQuarterDots(ctx)
                ClockFaceId.RAILROAD_CLASSIC -> ClockFaceAnalogRenderers.drawRailroadClassic(ctx)
                ClockFaceId.CALIFORNIA_DIAL -> ClockFaceAnalogRenderers.drawCaliforniaDial(ctx)
                ClockFaceId.SQUARE_TANK -> ClockFaceAnalogRenderers.drawSquareTank(ctx)
                ClockFaceId.RETRO_COMPASS -> ClockFaceAnalogRenderers.drawRetroCompass(ctx)
                // +10 Art & Creative
                ClockFaceId.ORBIT_PLANETS -> ClockFaceArtRenderers.drawOrbitPlanets(ctx)
                ClockFaceId.SECTOR_RADAR -> ClockFaceArtRenderers.drawSectorRadar(ctx)
                ClockFaceId.WORD_CLOCK -> ClockFaceArtRenderers.drawWordClock(ctx)
                ClockFaceId.BINARY_LED -> ClockFaceArtRenderers.drawBinaryLed(ctx)
                ClockFaceId.SOLAR_HORIZON -> ClockFaceArtRenderers.drawSolarHorizon(ctx)
                ClockFaceId.PROGRESS_BARS -> ClockFaceArtRenderers.drawProgressBars(ctx)
                ClockFaceId.STENCIL_CUT -> ClockFaceArtRenderers.drawStencilCut(ctx)
                ClockFaceId.WAVE_DIGITAL -> ClockFaceArtRenderers.drawWaveDigital(ctx)
                ClockFaceId.TYPEWRITER_STRIP -> ClockFaceArtRenderers.drawTypewriterStrip(ctx)
                ClockFaceId.CONCENTRIC_DIAL -> ClockFaceArtRenderers.drawConcentricDial(ctx)
                // +6 New Lock-Screen Digital Depth Faces
                ClockFaceId.TALL_STRETCH -> ClockFaceDepthDigitalRenderers.drawTallStretch(ctx)
                ClockFaceId.DOUBLE_DECK -> ClockFaceDepthDigitalRenderers.drawDoubleDeck(ctx)
                ClockFaceId.SPLIT_DEPTH -> ClockFaceDepthDigitalRenderers.drawHorizonSplit(ctx)
                ClockFaceId.GLASS_STACK -> ClockFaceDepthDigitalRenderers.drawGlassStack(ctx)
                ClockFaceId.SOFT_ROUND -> ClockFaceDepthDigitalRenderers.drawSoftRound(ctx)
                ClockFaceId.BIG_MINUTES -> ClockFaceDepthDigitalRenderers.drawBigMinutes(ctx)
                // +6 Dedicated Gujarati Numeral Clock Faces
                ClockFaceId.GUJARATI_STACK -> ClockFaceGujaratiRenderers.drawGujaratiStack(ctx)
                ClockFaceId.GUJARATI_OUTLINE -> ClockFaceGujaratiRenderers.drawGujaratiOutline(ctx)
                ClockFaceId.GUJARATI_TALL -> ClockFaceGujaratiRenderers.drawGujaratiTall(ctx)
                ClockFaceId.GUJARATI_GLASS -> ClockFaceGujaratiRenderers.drawGujaratiGlass(ctx)
                ClockFaceId.GUJARATI_DIGITAL -> ClockFaceGujaratiRenderers.drawGujaratiDigital(ctx)
                ClockFaceId.GUJARATI_ANALOG -> ClockFaceGujaratiRenderers.drawGujaratiAnalog(ctx)
                // +3 3D Page-Flip Seconds Digital Clock Faces
                ClockFaceId.FLIP_SECONDS -> ClockFaceFlipPageRenderer.drawFlipSecondsHero(ctx, millis, activeScript)
                ClockFaceId.FLIP_FULL_DECK -> ClockFaceFlipPageRenderer.drawFullFlipDeck(ctx, millis, activeScript, is24Hour)
                ClockFaceId.FLIP_GUJARATI -> ClockFaceFlipPageRenderer.drawFlipSecondsHero(ctx, millis, NumeralScript.GUJARATI)
                // +6 Dedicated Classical Sanskrit Numeral Clock Faces
                ClockFaceId.SANSKRIT_STACK -> ClockFaceSanskritRenderers.drawSanskritStack(ctx)
                ClockFaceId.SANSKRIT_OUTLINE -> ClockFaceSanskritRenderers.drawSanskritOutline(ctx)
                ClockFaceId.SANSKRIT_TALL -> ClockFaceSanskritRenderers.drawSanskritTall(ctx)
                ClockFaceId.SANSKRIT_GLASS -> ClockFaceSanskritRenderers.drawSanskritGlass(ctx)
                ClockFaceId.SANSKRIT_ANALOG -> ClockFaceSanskritRenderers.drawSanskritAnalog(ctx)
                ClockFaceId.SANSKRIT_FLIP -> ClockFaceFlipPageRenderer.drawFlipSecondsHero(ctx, millis, NumeralScript.SANSKRIT)
            }
        }

        val supportsSplitDepth = config.faceId in setOf(
            ClockFaceId.EDITORIAL_STACK,
            ClockFaceId.HOLLOW_OUTLINE,
            ClockFaceId.GRADIENT_HERO,
            ClockFaceId.TALL_STRETCH,
            ClockFaceId.DOUBLE_DECK,
            ClockFaceId.SPLIT_DEPTH,
            ClockFaceId.GLASS_STACK,
            ClockFaceId.SOFT_ROUND,
            ClockFaceId.BIG_MINUTES,
            ClockFaceId.GUJARATI_STACK,
            ClockFaceId.GUJARATI_OUTLINE,
            ClockFaceId.GUJARATI_TALL,
            ClockFaceId.GUJARATI_GLASS,
            ClockFaceId.FLIP_SECONDS,
            ClockFaceId.FLIP_GUJARATI,
            ClockFaceId.SANSKRIT_STACK,
            ClockFaceId.SANSKRIT_OUTLINE,
            ClockFaceId.SANSKRIT_TALL,
            ClockFaceId.SANSKRIT_GLASS,
            ClockFaceId.SANSKRIT_FLIP
        )

        when {
            config.digitDepthLayer == DigitDepthLayer.FRONT -> {
                canvas.restore()
                drawForegroundCutout()
                canvas.save()
                renderFacePass(DigitDrawPass.ALL)
                canvas.restore()
            }
            config.digitDepthLayer == DigitDepthLayer.SPLIT && supportsSplitDepth && drawBackdrop && fgBitmap != null && depthAmt > 0.02f -> {
                // Cinema 3D Sandwich: Hours behind peak -> Mountain peak in middle -> Minutes in front!
                renderFacePass(DigitDrawPass.HOURS_ONLY)
                canvas.restore()
                drawForegroundCutout()
                canvas.save()
                renderFacePass(DigitDrawPass.MINUTES_ONLY)
                canvas.restore()
            }
            else -> {
                renderFacePass(DigitDrawPass.ALL)
                canvas.restore()
                drawForegroundCutout()
            }
        }
    }

    private fun drawCenterCrop(
        canvas: Canvas,
        bitmap: Bitmap,
        targetW: Float,
        targetH: Float,
        shiftX: Float,
        shiftY: Float,
        overscan: Float,
        paint: Paint? = null
    ) {
        val bw = bitmap.width.toFloat()
        val bh = bitmap.height.toFloat()
        val scale = maxOf(targetW / bw, targetH / bh) * overscan
        val dw = bw * scale
        val dh = bh * scale
        val left = (targetW - dw) / 2f + shiftX
        val top = (targetH - dh) / 2f + shiftY
        val dest = RectF(left, top, left + dw, top + dh)
        canvas.drawBitmap(bitmap, null, dest, paint ?: Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawShapeContainer(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        boxSize: Float,
        shape: ClockShape,
        cornerRatio: Float,
        surfaceColor: Int,
        accentColor: Int,
        alpha: Int,
        drawShadow: Boolean
    ) {
        val halfW = when (shape) {
            ClockShape.CAPSULE -> boxSize * 0.62f
            ClockShape.ARCH -> boxSize * 0.48f
            else -> boxSize * 0.50f
        }
        val halfH = when (shape) {
            ClockShape.CAPSULE -> boxSize * 0.36f
            ClockShape.ARCH -> boxSize * 0.56f
            else -> boxSize * 0.50f
        }
        val rect = RectF(cx - halfW, cy - halfH, cx + halfW, cy + halfH)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(alpha, Color.red(surfaceColor), Color.green(surfaceColor), Color.blue(surfaceColor))
            style = Paint.Style.FILL
            if (drawShadow) {
                setShadowLayer(boxSize * 0.08f, 0f, boxSize * 0.03f, Color.argb(140, 0, 0, 0))
            }
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alpha * 0.55f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            style = Paint.Style.STROKE
            strokeWidth = (boxSize * 0.012f).coerceAtLeast(2f)
        }

        when (shape) {
            ClockShape.CIRCLE -> {
                val r = min(halfW, halfH)
                canvas.drawCircle(cx, cy, r, fillPaint)
                canvas.drawCircle(cx, cy, r, strokePaint)
            }
            ClockShape.SQUIRCLE -> {
                val cr = min(halfW, halfH) * cornerRatio.coerceIn(0.08f, 0.72f) * 1.4f
                canvas.drawRoundRect(rect, cr, cr, fillPaint)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
            }
            ClockShape.CAPSULE -> {
                val cr = halfH
                canvas.drawRoundRect(rect, cr, cr, fillPaint)
                canvas.drawRoundRect(rect, cr, cr, strokePaint)
            }
            ClockShape.ARCH -> {
                val path = Path().apply {
                    val archR = halfW
                    addArc(RectF(rect.left, rect.top, rect.right, rect.top + archR * 2f), 180f, 180f)
                    lineTo(rect.right, rect.bottom - boxSize * 0.08f)
                    quadTo(rect.right, rect.bottom, rect.right - boxSize * 0.08f, rect.bottom)
                    lineTo(rect.left + boxSize * 0.08f, rect.bottom)
                    quadTo(rect.left, rect.bottom, rect.left, rect.bottom - boxSize * 0.08f)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
            ClockShape.FLOATING -> Unit
        }
    }

    private fun drawEditorialStackFace(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        hourStr: String,
        minStr: String,
        secStr: String,
        amPm: String,
        dateText: String,
        typeface: Typeface,
        config: ClockFaceConfig,
        alpha: Int,
        hourDeltaY: Float = 0f,
        minuteDeltaY: Float = 0f,
        spacingY: Float = 1.0f,
        stretchY: Float = 1.0f,
        drawPass: DigitDrawPass = DigitDrawPass.ALL
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = size * 0.56f
            color = withAlpha(config.palette.primaryHex, alpha)
            if (config.showShadow) {
                setShadowLayer(size * 0.06f, 0f, size * 0.025f, Color.argb(150, 0, 0, 0))
            }
        }
        val minPaint = Paint(textPaint).apply {
            color = withAlpha(config.palette.accentHex, alpha)
        }

        val lineGap = size * 0.42f * spacingY
        val hourBaseline = cy - size * 0.04f + hourDeltaY
        val minBaseline = hourBaseline + lineGap + minuteDeltaY
        val sy = stretchY.coerceIn(0.8f, 1.75f)

        if (drawPass != DigitDrawPass.MINUTES_ONLY) {
            canvas.save(); canvas.translate(cx, hourBaseline); canvas.scale(1f, sy)
            canvas.drawText(hourStr, 0f, 0f, textPaint)
            canvas.restore()

            if (config.showDate) {
                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    textSize = (size * 0.072f).coerceAtLeast(18f)
                    letterSpacing = 0.16f
                    color = withAlpha(config.palette.secondaryHex, (alpha * 0.9f).toInt())
                    if (config.showShadow) setShadowLayer(8f, 0f, 3f, Color.argb(130, 0, 0, 0))
                }
                val meta = buildString {
                    append(dateText)
                    if (config.showSeconds) append("  ·  :$secStr")
                    if (amPm.isNotEmpty()) append("  $amPm")
                }
                canvas.drawText(meta, cx, hourBaseline - size * 0.46f * sy.coerceAtLeast(1f), datePaint)
            }
        }

        if (drawPass != DigitDrawPass.HOURS_ONLY) {
            canvas.save(); canvas.translate(cx, minBaseline); canvas.scale(1f, sy)
            canvas.drawText(minStr, 0f, 0f, minPaint)
            canvas.restore()
        }
    }

    private fun drawMinimalGlassFace(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        hourStr: String,
        minStr: String,
        secStr: String,
        amPm: String,
        dateText: String,
        typeface: Typeface,
        config: ClockFaceConfig,
        alpha: Int
    ) {
        val text = "$hourStr:$minStr"
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = size * 0.36f
            color = withAlpha(config.palette.primaryHex, alpha)
            if (config.showShadow) {
                setShadowLayer(size * 0.055f, 0f, size * 0.02f, Color.argb(145, 0, 0, 0))
            }
        }
        val bounds = Rect()
        timePaint.getTextBounds(text, 0, text.length, bounds)
        canvas.drawText(text, cx, cy + bounds.height() / 2f, timePaint)

        if (config.showDate) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = (size * 0.068f).coerceAtLeast(16f)
                letterSpacing = 0.14f
                color = withAlpha(config.palette.accentHex, alpha)
                if (config.showShadow) setShadowLayer(6f, 0f, 2f, Color.argb(120, 0, 0, 0))
            }
            canvas.drawText(dateText, cx, cy - bounds.height() * 0.72f, datePaint)
        }
        if (config.showSeconds || amPm.isNotEmpty()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = (size * 0.072f).coerceAtLeast(16f)
                letterSpacing = 0.12f
                color = withAlpha(config.palette.secondaryHex, alpha)
            }
            val sub = listOfNotNull(
                if (config.showSeconds) "${secStr}s" else null,
                amPm.takeIf { it.isNotEmpty() }
            ).joinToString("  ·  ")
            canvas.drawText(sub, cx, cy + bounds.height() * 0.92f, subPaint)
        }
    }

    private fun drawAnalogFace(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        hour24: Int,
        minute: Int,
        seconds: Float,
        dateText: String,
        config: ClockFaceConfig,
        alpha: Int,
        isRoman: Boolean,
        typeface: Typeface
    ) {
        val r = size * 0.44f
        val primary = withAlpha(config.palette.primaryHex, alpha)
        val secondary = withAlpha(config.palette.secondaryHex, (alpha * 0.65f).toInt())
        val accent = withAlpha(config.palette.accentHex, alpha)

        // Dial outline ring when floating
        if (config.shape == ClockShape.FLOATING) {
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(config.palette.surfaceHex, (alpha * 0.55f).toInt())
                style = Paint.Style.FILL
                if (config.showShadow) setShadowLayer(size * 0.06f, 0f, size * 0.02f, Color.argb(135, 0, 0, 0))
            }
            canvas.drawCircle(cx, cy, r, ringPaint)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondary
                style = Paint.Style.STROKE
                strokeWidth = size * 0.012f
            }
            canvas.drawCircle(cx, cy, r, borderPaint)
        }

        // Precision ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
        }
        val totalTicks = if (isRoman) 12 else 60
        for (i in 0 until totalTicks) {
            val idx = if (isRoman) i * 5 else i
            val isHour = idx % 5 == 0
            val angle = (idx * 6.0 - 90.0) * PI / 180.0
            val outer = r * 0.90f
            val inner = if (isHour) r * 0.78f else r * 0.85f
            tickPaint.color = if (isHour) primary else secondary
            tickPaint.strokeWidth = if (isHour) size * 0.016f else size * 0.006f
            canvas.drawLine(
                cx + (inner * cos(angle)).toFloat(),
                cy + (inner * sin(angle)).toFloat(),
                cx + (outer * cos(angle)).toFloat(),
                cy + (outer * sin(angle)).toFloat(),
                tickPaint
            )
        }

        if (isRoman) {
            val romanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
                textSize = size * 0.11f
                color = primary
            }
            val map = listOf(0 to "XII", 3 to "III", 6 to "VI", 9 to "IX")
            map.forEach { (hIdx, label) ->
                val ang = (hIdx * 30.0 - 90.0) * PI / 180.0
                val tr = r * 0.61f
                val b = Rect()
                romanPaint.getTextBounds(label, 0, label.length, b)
                canvas.drawText(
                    label,
                    cx + (tr * cos(ang)).toFloat(),
                    cy + (tr * sin(ang)).toFloat() + b.height() / 2f,
                    romanPaint
                )
            }
        }

        if (config.showDate) {
            val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = size * 0.055f
                letterSpacing = 0.08f
                color = secondary
            }
            canvas.drawText(dateText, cx, cy + r * 0.36f, datePaint)
        }

        val minVal = minute + seconds / 60f
        val hourVal = (hour24 % 12) + minVal / 60f

        val hourAngle = (hourVal * 30.0 - 90.0) * PI / 180.0
        val minAngle = (minVal * 6.0 - 90.0) * PI / 180.0

        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primary
            strokeCap = Paint.Cap.ROUND
            strokeWidth = size * 0.032f
            if (config.showShadow) setShadowLayer(8f, 0f, 4f, Color.argb(120, 0, 0, 0))
        }
        canvas.drawLine(
            cx - (r * 0.12f * cos(hourAngle)).toFloat(),
            cy - (r * 0.12f * sin(hourAngle)).toFloat(),
            cx + (r * 0.48f * cos(hourAngle)).toFloat(),
            cy + (r * 0.48f * sin(hourAngle)).toFloat(),
            handPaint
        )

        handPaint.strokeWidth = size * 0.020f
        canvas.drawLine(
            cx - (r * 0.15f * cos(minAngle)).toFloat(),
            cy - (r * 0.15f * sin(minAngle)).toFloat(),
            cx + (r * 0.72f * cos(minAngle)).toFloat(),
            cy + (r * 0.72f * sin(minAngle)).toFloat(),
            handPaint
        )

        if (config.showSeconds) {
            val secAngle = (seconds * 6.0 - 90.0) * PI / 180.0
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                strokeCap = Paint.Cap.ROUND
                strokeWidth = size * 0.009f
            }
            canvas.drawLine(
                cx - (r * 0.20f * cos(secAngle)).toFloat(),
                cy - (r * 0.20f * sin(secAngle)).toFloat(),
                cx + (r * 0.78f * cos(secAngle)).toFloat(),
                cy + (r * 0.78f * sin(secAngle)).toFloat(),
                secPaint
            )
        }

        canvas.drawCircle(cx, cy, size * 0.032f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
        canvas.drawCircle(cx, cy, size * 0.013f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = config.palette.surfaceHex })
    }

    private fun drawChronoRingFace(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        hour24: Int,
        minute: Int,
        seconds: Float,
        hourStr: String,
        minStr: String,
        dateText: String,
        typeface: Typeface,
        config: ClockFaceConfig,
        alpha: Int
    ) {
        val outerR = size * 0.44f
        val midR = size * 0.36f
        val innerR = size * 0.29f
        val strokeW = size * 0.036f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            color = withAlpha(config.palette.surfaceHex, (alpha * 0.55f).toInt())
        }
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
        }

        val hSweep = (((hour24 % 12) + minute / 60f) / 12f) * 360f
        val mSweep = ((minute + seconds / 60f) / 60f) * 360f
        val sSweep = (seconds / 60f) * 360f

        canvas.drawCircle(cx, cy, outerR, trackPaint)
        arcPaint.color = withAlpha(config.palette.primaryHex, alpha)
        canvas.drawArc(RectF(cx - outerR, cy - outerR, cx + outerR, cy + outerR), -90f, hSweep, false, arcPaint)

        canvas.drawCircle(cx, cy, midR, trackPaint)
        arcPaint.color = withAlpha(config.palette.accentHex, alpha)
        canvas.drawArc(RectF(cx - midR, cy - midR, cx + midR, cy + midR), -90f, mSweep, false, arcPaint)

        if (config.showSeconds) {
            canvas.drawCircle(cx, cy, innerR, trackPaint)
            arcPaint.color = withAlpha(config.palette.secondaryHex, alpha)
            canvas.drawArc(RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR), -90f, sSweep, false, arcPaint)
        }

        val timeText = "$hourStr:$minStr"
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = size * 0.19f
            color = withAlpha(config.palette.primaryHex, alpha)
        }
        val b = Rect()
        timePaint.getTextBounds(timeText, 0, timeText.length, b)
        canvas.drawText(timeText, cx, cy + b.height() / 2f - (if (config.showDate) size * 0.03f else 0f), timePaint)

        if (config.showDate) {
            val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = size * 0.052f
                letterSpacing = 0.08f
                color = withAlpha(config.palette.secondaryHex, alpha)
            }
            canvas.drawText(dateText, cx, cy + b.height() / 2f + size * 0.075f, dp)
        }
    }

    private fun drawSplitFlipFace(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        hourStr: String,
        minStr: String,
        secStr: String,
        amPm: String,
        dateText: String,
        typeface: Typeface,
        config: ClockFaceConfig,
        alpha: Int
    ) {
        val cardW = size * 0.44f
        val cardH = size * 0.50f
        val gap = size * 0.05f
        val cr = cardW * config.cornerRadiusRatio.coerceIn(0.06f, 0.35f)

        val leftRect = RectF(cx - gap / 2f - cardW, cy - cardH / 2f, cx - gap / 2f, cy + cardH / 2f)
        val rightRect = RectF(cx + gap / 2f, cy - cardH / 2f, cx + gap / 2f + cardW, cy + cardH / 2f)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(config.palette.surfaceHex, (alpha * 0.92f).toInt())
            if (config.showShadow) setShadowLayer(size * 0.05f, 0f, size * 0.025f, Color.argb(150, 0, 0, 0))
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
            textSize = cardH * 0.66f
            color = withAlpha(config.palette.primaryHex, alpha)
        }
        val minNumPaint = Paint(numPaint).apply {
            color = withAlpha(config.palette.accentHex, alpha)
        }
        val hingePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 0, 0, 0)
            strokeWidth = (size * 0.014f).coerceAtLeast(2f)
        }

        val b = Rect()
        numPaint.getTextBounds(hourStr, 0, hourStr.length, b)

        canvas.drawRoundRect(leftRect, cr, cr, cardPaint)
        canvas.drawText(hourStr, leftRect.centerX(), leftRect.centerY() + b.height() / 2f, numPaint)
        canvas.drawLine(leftRect.left, leftRect.centerY(), leftRect.right, leftRect.centerY(), hingePaint)

        canvas.drawRoundRect(rightRect, cr, cr, cardPaint)
        canvas.drawText(minStr, rightRect.centerX(), rightRect.centerY() + b.height() / 2f, minNumPaint)
        canvas.drawLine(rightRect.left, rightRect.centerY(), rightRect.right, rightRect.centerY(), hingePaint)

        if (config.showDate || amPm.isNotEmpty() || config.showSeconds) {
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = (size * 0.062f).coerceAtLeast(15f)
                letterSpacing = 0.14f
                color = withAlpha(config.palette.secondaryHex, alpha)
                if (config.showShadow) setShadowLayer(6f, 0f, 2f, Color.argb(120, 0, 0, 0))
            }
            val meta = listOfNotNull(
                dateText.takeIf { config.showDate },
                if (config.showSeconds) ":$secStr" else null,
                amPm.takeIf { it.isNotEmpty() }
            ).joinToString("  ·  ")
            canvas.drawText(meta, cx, leftRect.top - size * 0.06f, metaPaint)
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}
