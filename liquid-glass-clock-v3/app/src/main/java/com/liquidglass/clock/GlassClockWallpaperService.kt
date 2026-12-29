package com.liquidglass.clock

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.util.concurrent.Executors

/**
 * Live wallpaper dong ho kinh mo. Khong can root, khong can quyen dac biet.
 *
 * Tiet kiem pin cho may pho thong:
 * - Chi ve ~30fps trong luc doi so (~340ms moi phut), con lai ve 1 khung/phut.
 * - Anh nen + anh blur duoc tinh san tren thread rieng, cache lai.
 * - Khong ve gi khi wallpaper bi che (visible = false).
 */
class GlassClockWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ClockEngine()

    inner class ClockEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {

        private val handler = Handler(Looper.getMainLooper())
        private val executor = Executors.newSingleThreadExecutor()
        private val renderer = ClockRenderer()
        private val prefs: SharedPreferences by lazy {
            getSharedPreferences(Prefs.FILE, MODE_PRIVATE)
        }

        private var config = ClockConfig(null, Prefs.DEFAULT_ACCENT, 0, 60, true, true)
        private var bg: Bitmap? = null
        private var blurred: Bitmap? = null
        private var visible = false
        private var surfaceW = 0
        private var surfaceH = 0
        private var xOffset = 0.5f
        @Volatile private var destroyed = false

        private val frame = Runnable { drawFrame() }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            config = Prefs.load(prefs)
            prefs.registerOnSharedPreferenceChangeListener(this)
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceW = width
            surfaceH = height
            rebuildBitmaps()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            drawFrame()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(frame)
            if (visible) handler.post(frame)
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
                handler.removeCallbacks(frame)
                handler.post(frame)
            }
        }

        override fun onDestroy() {
            destroyed = true
            handler.removeCallbacks(frame)
            prefs.unregisterOnSharedPreferenceChangeListener(this)
            executor.shutdown()
            bg = null
            blurred = null
            super.onDestroy()
        }

        override fun onSharedPreferenceChanged(p: SharedPreferences, key: String?) {
            val old = config
            config = Prefs.load(p)
            if (config.imageUri != old.imageUri || config.blur != old.blur ||
                (config.imageUri == null && config.accent != old.accent)) {
                rebuildBitmaps()
            }
            if (visible) {
                handler.removeCallbacks(frame)
                handler.post(frame)
            }
        }

        private fun rebuildBitmaps() {
            val w = surfaceW
            val h = surfaceH
            if (w <= 0 || h <= 0 || destroyed) return
            val cfg = config
            executor.execute {
                try {
                    val source = Backgrounds.load(this@GlassClockWallpaperService, w, h, cfg)
                    val sw = maxOf(1, source.width / 8)
                    val sh = maxOf(1, source.height / 8)
                    val small = Bitmap.createScaledBitmap(source, sw, sh, true)
                    StackBlur.blur(small, cfg.blur * 25 / 100)
                    val full = Bitmap.createScaledBitmap(small, source.width, source.height, true)
                    if (small != source) small.recycle()
                    handler.post {
                        if (destroyed) {
                            source.recycle()
                            full.recycle()
                            return@post
                        }
                        val oldBg = bg
                        val oldBlurred = blurred
                        bg = source
                        blurred = full
                        oldBg?.recycle()
                        oldBlurred?.recycle()
                        if (visible) {
                            handler.removeCallbacks(frame)
                            handler.post(frame)
                        }
                    }
                } catch (e: Throwable) {
                    // Giu nguyen bo anh cu neu nap that bai (URI bi thu hoi, thieu bo nho...)
                }
            }
        }

        private fun drawFrame() {
            if (!visible || surfaceW <= 0 || surfaceH <= 0) return
            val holder = surfaceHolder
            var canvas: Canvas? = null
            var animating = false
            try {
                canvas = holder.surface.lockHardwareCanvas()
                if (canvas != null) {
                    val b = bg
                    val bl = blurred
                    if (b != null && bl != null && !b.isRecycled && !bl.isRecycled) {
                        animating = renderer.draw(
                            canvas, surfaceW, surfaceH, b, bl, config, xOffset,
                            SystemClock.elapsedRealtime()
                        )
                    } else {
                        canvas.drawColor(0xFF0A0F1E.toInt())
                    }
                }
            } catch (e: Exception) {
                // Surface co the bi huy giua luc ve; bo qua khung nay
            } finally {
                if (canvas != null) {
                    try {
                        holder.surface.unlockCanvasAndPost(canvas)
                    } catch (e: Exception) {
                    }
                }
            }
            handler.removeCallbacks(frame)
            if (visible && !destroyed) {
                val delay = if (animating) 33L else msToNextMinute()
                handler.postDelayed(frame, delay)
            }
        }

        private fun msToNextMinute(): Long {
            return 60000L - System.currentTimeMillis() % 60000L + 20L
        }
    }
}
