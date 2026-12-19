package com.example.wallpaper

import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.example.data.ClockFaceConfigStore
import com.example.widget.ChronoFaceRenderer

/**
 * Live Wallpaper service rendering the user's customized Depth-Effect Clock
 * directly onto the Lock Screen and Home Screen with swipe parallax support.
 */
class ChronoWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = DepthClockEngine()

    private inner class DepthClockEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var xOffset = 0.5f

        private val drawRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                drawFrame()
                val config = ClockFaceConfigStore.load(applicationContext)
                val interval = if (config.faceId.isFlipPageFace) {
                    val ms = System.currentTimeMillis() % 1000L
                    if (ms >= 540L || ms <= 40L) 32L else (550L - ms).coerceIn(32L, 550L)
                } else if (config.showSeconds) {
                    1000L
                } else {
                    15_000L
                }
                handler.postDelayed(this, interval)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(drawRunnable)
            if (visible) {
                handler.post(drawRunnable)
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            this.xOffset = xOffset
            if (visible) {
                drawFrame()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        override fun onDestroy() {
            super.onDestroy()
            handler.removeCallbacks(drawRunnable)
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas = null as android.graphics.Canvas?
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val config = ClockFaceConfigStore.load(applicationContext)
                    val is24h = ClockFaceConfigStore.loadIs24Hour(applicationContext)
                    val parallaxX = (xOffset - 0.5f) * 2f
                    ChronoFaceRenderer.render(
                        canvas = canvas,
                        width = canvas.width,
                        height = canvas.height,
                        context = applicationContext,
                        config = config,
                        nowMillis = System.currentTimeMillis(),
                        is24Hour = is24h,
                        parallaxX = parallaxX,
                        parallaxY = 0f,
                        drawBackdrop = true,
                        isWidgetCompact = false
                    )
                }
            } catch (_: Exception) {
                // Ignore transient surface states during screen transitions
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }
    }
}
