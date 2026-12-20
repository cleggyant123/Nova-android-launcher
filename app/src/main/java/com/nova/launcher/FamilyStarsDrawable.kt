package com.nova.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** Three subtle purple family stars over the original dune photograph. */
class FamilyStarsDrawable : Drawable() {
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val save = canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(b.width() / 432f, b.height() / 960f)

        // Two equal stars for the parents and one smaller star for their son.
        drawStar(canvas, 92f, 142f, 5.0f)
        drawStar(canvas, 326f, 108f, 5.0f)
        drawStar(canvas, 224f, 75f, 3.2f)

        canvas.restoreToCount(save)
    }

    private fun drawStar(canvas: Canvas, x: Float, y: Float, size: Float) {
        glowPaint.shader = RadialGradient(
            x, y, size * 5.5f,
            intArrayOf(Color.argb(75, 151, 91, 205), Color.argb(24, 151, 91, 205), Color.TRANSPARENT),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, size * 5.5f, glowPaint)
        glowPaint.shader = null

        val star = Path().apply {
            moveTo(x, y - size)
            quadTo(x + size * .22f, y - size * .22f, x + size, y)
            quadTo(x + size * .22f, y + size * .22f, x, y + size)
            quadTo(x - size * .22f, y + size * .22f, x - size, y)
            quadTo(x - size * .22f, y - size * .22f, x, y - size)
            close()
        }
        starPaint.color = Color.rgb(191, 151, 225)
        canvas.drawPath(star, starPaint)
        corePaint.color = Color.argb(235, 226, 202, 247)
        canvas.drawCircle(x, y, size * .28f, corePaint)
    }

    override fun setAlpha(alpha: Int) {
        glowPaint.alpha = alpha
        starPaint.alpha = alpha
        corePaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        glowPaint.colorFilter = colorFilter
        starPaint.colorFilter = colorFilter
        corePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
}
