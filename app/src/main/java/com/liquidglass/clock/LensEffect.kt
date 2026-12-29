package com.liquidglass.clock

import android.annotation.TargetApi
import android.graphics.*

/** Khuc xa mep kinh that (AGSL, Android 13+): be cong nen theo duong vien, tach mau nhe. */
@TargetApi(33)
class LensEffect {
    private val shader = RuntimeShader(
        """
        uniform shader bg;
        uniform float2 c;
        uniform float2 hs;
        uniform float r;
        uniform float band;
        half4 main(float2 p) {
            float2 q = abs(p - c) - hs + r;
            float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
            float e = 1.0 - clamp(-d / band, 0.0, 1.0);
            float2 n = (q.x > 0.0 && q.y > 0.0) ? normalize(q) : (q.x > q.y ? float2(1.0, 0.0) : float2(0.0, 1.0));
            float2 off = -n * sign(p - c) * band * 1.4 * e * e;
            half4 col = bg.eval(p + off);
            col.r = bg.eval(p + off * 1.12).r;
            col.b = bg.eval(p + off * 0.88).b;
            col.rgb += half3(0.18 * e * e * e);
            return col * smoothstep(0.0, 0.35, e);
        }
        """
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val matrix = Matrix()

    fun draw(canvas: Canvas, bg: Bitmap, bgRect: RectF, panel: RectF, radius: Float, band: Float) {
        val src = BitmapShader(bg, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        matrix.setRectToRect(RectF(0f, 0f, bg.width.toFloat(), bg.height.toFloat()), bgRect, Matrix.ScaleToFit.FILL)
        src.setLocalMatrix(matrix)
        shader.setInputShader("bg", src)
        shader.setFloatUniform("c", panel.centerX(), panel.centerY())
        shader.setFloatUniform("hs", panel.width() / 2f, panel.height() / 2f)
        shader.setFloatUniform("r", radius)
        shader.setFloatUniform("band", band)
        paint.shader = shader
        canvas.drawRoundRect(panel, radius, radius, paint)
    }
}
