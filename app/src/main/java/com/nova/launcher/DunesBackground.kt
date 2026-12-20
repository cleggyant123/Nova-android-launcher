package com.nova.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Rect
import android.graphics.drawable.Drawable

class DunesBackground : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sky = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ridge = Path()
    private val foreground = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val save = canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(b.width() / 432f, b.height() / 960f)

        sky.shader = LinearGradient(
            0f, 0f, 0f, 960f,
            intArrayOf(Color.rgb(74, 75, 78), Color.rgb(119, 120, 122), Color.rgb(83, 84, 87)),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, 432f, 960f, sky)
        sky.shader = null

        // Distant, low-contrast ridge.
        ridge.reset()
        ridge.moveTo(0f, 650f)
        ridge.cubicTo(70f, 625f, 120f, 605f, 176f, 628f)
        ridge.cubicTo(240f, 652f, 300f, 620f, 360f, 635f)
        ridge.cubicTo(390f, 640f, 414f, 654f, 432f, 660f)
        ridge.lineTo(432f, 960f)
        ridge.lineTo(0f, 960f)
        ridge.close()
        paint.color = Color.rgb(42, 43, 45)
        canvas.drawPath(ridge, paint)

        // Main sweeping dune.
        foreground.reset()
        foreground.moveTo(0f, 720f)
        foreground.cubicTo(78f, 675f, 145f, 700f, 214f, 740f)
        foreground.cubicTo(285f, 782f, 355f, 760f, 432f, 720f)
        foreground.lineTo(432f, 960f)
        foreground.lineTo(0f, 960f)
        foreground.close()
        paint.color = Color.rgb(22, 23, 25)
        canvas.drawPath(foreground, paint)

        // Foreground shadow gives the lower edge a soft, layered finish.
        foreground.reset()
        foreground.moveTo(0f, 830f)
        foreground.cubicTo(95f, 790f, 160f, 825f, 235f, 855f)
        foreground.cubicTo(305f, 880f, 370f, 850f, 432f, 820f)
        foreground.lineTo(432f, 960f)
        foreground.lineTo(0f, 960f)
        foreground.close()
        paint.color = Color.rgb(10, 11, 13)
        canvas.drawPath(foreground, paint)

        canvas.restoreToCount(save)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha; sky.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { paint.colorFilter = colorFilter; sky.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
}
