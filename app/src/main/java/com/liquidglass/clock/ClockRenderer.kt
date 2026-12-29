package com.liquidglass.clock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Ve toan bo mot khung hinh: nen, tam kinh mo (frosted glass), chu so lon,
 * ngay thang, va animation truot/mo dan khi doi so.
 * Tra ve true khi con dang animation de engine len lich khung tiep theo.
 */
class ClockRenderer {

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.argb(60, 0, 0, 0)
    }
    private val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
        color = Color.WHITE
    }
    private val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = Color.argb(230, 255, 255, 255)
        textAlign = Paint.Align.CENTER
    }

    private val panelPath = Path()
    private val panelRect = RectF()
    private val bgRect = RectF()

    private var lens: Any? = null
    private var shownTime = ""
    private var prevTime = ""
    private var changeAt = 0L

    private var cachedDate = ""
    private var cachedDateDay = -1
    private val dateFormat = SimpleDateFormat("EEE, d MMM", Locale.getDefault())

    private val animDuration = 340f

    fun draw(
        canvas: Canvas,
        w: Int,
        h: Int,
        bg: Bitmap,
        blurred: Bitmap,
        cfg: ClockConfig,
        xOffset: Float,
        now: Long
    ): Boolean {
        val cal = Calendar.getInstance()
        var hour = cal.get(Calendar.HOUR_OF_DAY)
        if (!cfg.hour24) {
            hour %= 12
            if (hour == 0) hour = 12
        }
        val time = if (cfg.hour24) {
            String.format(Locale.US, "%02d:%02d", hour, cal.get(Calendar.MINUTE))
        } else {
            String.format(Locale.US, "%d:%02d", hour, cal.get(Calendar.MINUTE))
        }
        if (time != shownTime) {
            prevTime = shownTime
            shownTime = time
            changeAt = now
        }
        val rawT = ((now - changeAt) / animDuration).coerceIn(0f, 1f)
        val t = 1f - (1f - rawT) * (1f - rawT) * (1f - rawT)
        val animating = rawT < 1f && prevTime.isNotEmpty()

        // Nen: cover + overscan 6% de tru parallax giua cac man hinh chinh
        val scale = maxOf(w / bg.width.toFloat(), h / bg.height.toFloat()) * 1.06f
        val dw = bg.width * scale
        val dh = bg.height * scale
        val dx = (w - dw) / 2f + (0.5f - xOffset) * (dw - w)
        val dy = (h - dh) / 2f
        bgRect.set(dx, dy, dx + dw, dy + dh)
        canvas.drawBitmap(bg, null, bgRect, bitmapPaint)

        // Kich thuoc tam kinh
        val textSize = w * 0.20f
        digitPaint.textSize = textSize
        val digitFm = digitPaint.fontMetrics
        val digitH = digitFm.descent - digitFm.ascent

        val dateTextSize = textSize * 0.155f
        datePaint.textSize = dateTextSize
        val dateFm = datePaint.fontMetrics
        val dateH = dateFm.descent - dateFm.ascent

        val padH = textSize * 0.30f
        val padV = textSize * 0.24f
        val gap = textSize * 0.10f

        val digitCell = digitPaint.measureText("8")
        val colonCell = digitPaint.measureText(":") + textSize * 0.06f
        val contentW = timeWidth("88:88", digitCell, colonCell)

        val panelW = contentW + padH * 2f
        val panelH = padV * 2f + digitH + if (cfg.showDate) gap + dateH else 0f
        val panelX = (w - panelW) / 2f
        val panelY = when (cfg.position) {
            0 -> h * 0.10f
            2 -> h - panelH - h * 0.13f
            else -> (h - panelH) / 2f
        }
        panelRect.set(panelX, panelY, panelX + panelW, panelY + panelH)
        val radius = panelH * 0.30f
        panelPath.reset()
        panelPath.addRoundRect(panelRect, radius, radius, Path.Direction.CW)

        // Vien toi mo ben ngoai tao chieu sau nhe
        shadowPaint.strokeWidth = padV * 0.35f
        canvas.drawRoundRect(panelRect, radius, radius, shadowPaint)

        // Long kinh: nen blur + lop phu trang mo + nhuom mau chu dao + highlight
        canvas.save()
        canvas.clipPath(panelPath)
        canvas.drawBitmap(blurred, null, bgRect, bitmapPaint)
        canvas.drawColor(Color.argb(36, 255, 255, 255))
        canvas.drawColor((cfg.accent and 0x00FFFFFF) or (22 shl 24))
        // Android 13+: shader khuc xa; may cu hoac shader loi: phong to vien
        var lensDrawn = false
        if (android.os.Build.VERSION.SDK_INT >= 33 && canvas.isHardwareAccelerated) {
            try {
                val l = lens as? LensEffect ?: LensEffect().also { lens = it }
                l.draw(canvas, bg, bgRect, panelRect, radius, padV * 0.9f)
                lensDrawn = true
            } catch (e: Exception) {
                android.util.Log.w("GlassClock", "lens", e)
            }
        }
        if (!lensDrawn) for ((k, zoom) in listOf(0.55f to 1.16f, 0.25f to 1.32f)) {
            val inner = RectF(panelRect).apply { inset(padV * k, padV * k) }
            val hole = Path().apply { addRoundRect(inner, radius - padV * k, radius - padV * k, Path.Direction.CW) }
            canvas.save()
            canvas.clipOutPath(hole)
            canvas.scale(zoom, zoom, panelRect.centerX(), panelRect.centerY())
            canvas.drawBitmap(bg, null, bgRect, bitmapPaint)
            canvas.restore()
        }
        highlightPaint.shader = LinearGradient(
            panelRect.left, panelRect.top, panelRect.left, panelRect.bottom,
            Color.argb(64, 255, 255, 255), Color.argb(6, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(panelRect, radius, radius, highlightPaint)
        highlightPaint.shader = null

        // Chu so (cat theo tam kinh so truot khong tran ra ngoai)
        val baseline = panelRect.top + padV - digitFm.ascent
        val slide = digitH * 0.45f
        if (animating && prevTime.length == shownTime.length) {
            var cellX = panelRect.centerX() - timeWidth(shownTime, digitCell, colonCell) / 2f
            for (i in shownTime.indices) {
                val c = shownTime[i]
                val cellW = if (c == ':') colonCell else digitCell
                val old = prevTime[i]
                if (old != c) {
                    drawGlyph(canvas, old, cellX, cellW, baseline - slide * t, ((1f - t) * 255f).toInt(), cfg)
                    drawGlyph(canvas, c, cellX, cellW, baseline + slide * (1f - t), (t * 255f).toInt(), cfg)
                } else {
                    drawGlyph(canvas, c, cellX, cellW, baseline, 255, cfg)
                }
                cellX += cellW
            }
        } else if (animating) {
            drawTimeCentered(canvas, prevTime, baseline - slide * t, ((1f - t) * 255f).toInt(), cfg, digitCell, colonCell)
            drawTimeCentered(canvas, shownTime, baseline + slide * (1f - t), (t * 255f).toInt(), cfg, digitCell, colonCell)
        } else {
            drawTimeCentered(canvas, shownTime, baseline, 255, cfg, digitCell, colonCell)
        }

        // Ngay thang
        if (cfg.showDate) {
            val day = cal.get(Calendar.DAY_OF_YEAR)
            if (day != cachedDateDay || cachedDate.isEmpty()) {
                cachedDateDay = day
                cachedDate = dateFormat.format(cal.time)
            }
            val dateBaseline = panelRect.bottom - padV - dateFm.descent
            canvas.drawText(cachedDate, panelRect.centerX(), dateBaseline, datePaint)
        }
        canvas.restore()

        // Vien sang manh quanh tam kinh
        borderPaint.strokeWidth = maxOf(1.5f, w * 0.0015f)
        borderPaint.shader = LinearGradient(
            panelRect.left, panelRect.top, panelRect.right, panelRect.bottom,
            Color.argb(170, 255, 255, 255), Color.argb(30, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(panelRect, radius, radius, borderPaint)
        borderPaint.shader = null

        return animating
    }

    private fun timeWidth(s: String, digitCell: Float, colonCell: Float): Float {
        var sum = 0f
        for (c in s) sum += if (c == ':') colonCell else digitCell
        return sum
    }

    private fun drawGlyph(
        canvas: Canvas,
        c: Char,
        cellLeft: Float,
        cellW: Float,
        baseline: Float,
        alpha: Int,
        cfg: ClockConfig
    ) {
        val s = c.toString()
        digitPaint.color = if (c == ':') cfg.accent else Color.WHITE
        val x = cellLeft + (cellW - digitPaint.measureText(s)) / 2f
        // Than chu trong + vien sang
        digitPaint.style = Paint.Style.FILL
        digitPaint.alpha = alpha * 150 / 255
        canvas.drawText(s, x, baseline, digitPaint)
        digitPaint.style = Paint.Style.STROKE
        digitPaint.strokeWidth = digitPaint.textSize * 0.012f
        digitPaint.alpha = alpha
        canvas.drawText(s, x, baseline, digitPaint)
        digitPaint.style = Paint.Style.FILL
    }

    private fun drawTimeCentered(
        canvas: Canvas,
        s: String,
        baseline: Float,
        alpha: Int,
        cfg: ClockConfig,
        digitCell: Float,
        colonCell: Float
    ) {
        var cellX = panelRect.centerX() - timeWidth(s, digitCell, colonCell) / 2f
        for (c in s) {
            val cellW = if (c == ':') colonCell else digitCell
            drawGlyph(canvas, c, cellX, cellW, baseline, alpha, cfg)
            cellX += cellW
        }
    }
}
