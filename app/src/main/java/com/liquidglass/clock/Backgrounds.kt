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
            if (bmp != null) return fit(context, Uri.parse(cfg.imageUri), bmp, w, h)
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
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxOf(w, h)) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (e: Throwable) {
            null
        }
    }

    /** Xoay theo EXIF va cat dung co man hinh de tiet kiem RAM. */
    private fun fit(context: Context, uri: Uri, src: Bitmap, w: Int, h: Int): Bitmap {
        val deg = try {
            context.contentResolver.openInputStream(uri)?.use {
                when (android.media.ExifInterface(it).getAttributeInt("Orientation", 1)) {
                    6 -> 90f
                    3 -> 180f
                    8 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (e: Exception) { 0f }
        val turned = deg == 90f || deg == 270f
        val scale = maxOf(
            w / (if (turned) src.height else src.width).toFloat(),
            h / (if (turned) src.width else src.height).toFloat()
        )
        val m = android.graphics.Matrix()
        m.postTranslate(-src.width / 2f, -src.height / 2f)
        m.postRotate(deg)
        m.postScale(scale, scale)
        m.postTranslate(w / 2f, h / 2f)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG))
        src.recycle()
        return out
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
