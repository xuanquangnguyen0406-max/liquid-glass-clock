package com.liquidglass.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri

object Backgrounds {

    fun load(context: Context, w: Int, h: Int, cfg: ClockConfig): Bitmap {
        if (cfg.imageUri != null) {
            val bmp = decode(context, Uri.parse(cfg.imageUri), w, h)
            if (bmp != null) return bmp
        }
        return gradient(w, h, cfg.accent)
    }

    private fun decode(context: Context, uri: Uri, w: Int, h: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= w && bounds.outHeight / (sample * 2) >= h) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Nen mac dinh tu ve: gradient toi voi cac dom mau, khong dung tai nguyen ngoai. */
    fun gradient(w: Int, h: Int, accent: Int): Bitmap {
        val bw = maxOf(2, w / 2)
        val bh = maxOf(2, h / 2)
        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF0A0F1E.toInt())

        val p = Paint()
        fun blob(cx: Float, cy: Float, radius: Float, color: Int) {
            p.shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(color, color and 0x00FFFFFF),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawRect(cx - radius, cy - radius, cx + radius, cy + radius, p)
        }

        blob(bw * 0.25f, bh * 0.20f, bw * 0.95f, (accent and 0x00FFFFFF) or 0xB4000000.toInt())
        blob(bw * 0.90f, bh * 0.55f, bw * 1.05f, 0xA05B21B9.toInt())
        blob(bw * 0.40f, bh * 0.95f, bw * 0.90f, 0x901D4ED8.toInt())
        p.shader = null
        return bmp
    }
}
