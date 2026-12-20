package com.nova.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.abs

class DunesBackground : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sky = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val texture = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val save = canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(b.width() / 432f, b.height() / 960f)

        sky.shader = LinearGradient(
            0f, 0f, 0f, 960f,
            intArrayOf(Color.rgb(69, 71, 74), Color.rgb(105, 107, 109), Color.rgb(72, 73, 75)),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, 432f, 960f, sky)
        sky.shader = null

        // Far dunes: broken, asymmetrical ridgelines rather than repeating waves.
        drawLand(canvas, Color.rgb(57, 58, 60), 0.72f) {
            moveTo(0f, 654f)
            cubicTo(38f, 644f, 48f, 617f, 91f, 623f)
            cubicTo(119f, 627f, 132f, 650f, 164f, 642f)
            cubicTo(205f, 631f, 213f, 596f, 252f, 603f)
            cubicTo(285f, 608f, 301f, 632f, 330f, 625f)
            cubicTo(370f, 615f, 392f, 633f, 432f, 641f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Mid-ground dune with a long wind-cut crest and uneven slip face.
        drawLand(canvas, Color.rgb(35, 36, 38), 0.86f) {
            moveTo(0f, 747f)
            cubicTo(35f, 725f, 55f, 688f, 91f, 689f)
            cubicTo(124f, 690f, 139f, 716f, 170f, 728f)
            cubicTo(198f, 739f, 214f, 722f, 239f, 699f)
            cubicTo(268f, 672f, 291f, 665f, 316f, 679f)
            cubicTo(345f, 695f, 359f, 727f, 389f, 730f)
            cubicTo(407f, 732f, 420f, 723f, 432f, 716f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Near dune: one broad, irregular mass with a steeper leeward face.
        drawLand(canvas, Color.rgb(19, 20, 22), 1f) {
            moveTo(0f, 825f)
            cubicTo(42f, 810f, 70f, 779f, 112f, 782f)
            cubicTo(148f, 785f, 167f, 812f, 197f, 829f)
            cubicTo(224f, 844f, 243f, 836f, 264f, 815f)
            cubicTo(300f, 780f, 322f, 766f, 354f, 777f)
            cubicTo(385f, 788f, 402f, 817f, 432f, 822f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Fine, broken highlights catch the light along selected dune shoulders.
        texture.style = Paint.Style.STROKE
        texture.strokeCap = Paint.Cap.ROUND
        texture.strokeWidth = 1.1f
        texture.color = Color.argb(34, 190, 188, 178)
        path.reset()
        path.moveTo(12f, 740f)
        path.cubicTo(43f, 720f, 60f, 690f, 91f, 691f)
        path.cubicTo(119f, 692f, 136f, 715f, 157f, 723f)
        canvas.drawPath(path, texture)
        path.reset()
        path.moveTo(242f, 699f)
        path.cubicTo(267f, 674f, 291f, 666f, 315f, 680f)
        path.cubicTo(333f, 690f, 345f, 708f, 360f, 718f)
        canvas.drawPath(path, texture)
        path.reset()
        path.moveTo(20f, 821f)
        path.cubicTo(58f, 798f, 83f, 781f, 112f, 784f)
        canvas.drawPath(path, texture)

        // Sparse grain and wind-ripple flecks. Deterministic placement keeps redraws stable.
        texture.style = Paint.Style.FILL
        for (i in 0 until 520) {
            val x = ((i * 73) % 431).toFloat()
            val y = 690f + ((i * 47) % 265).toFloat()
            val wave = 0.5f + 0.5f * kotlin.math.sin((x * 0.018f) + (y * 0.009f))
            val size = if (i % 7 == 0) 1.35f else 0.65f
            val alpha = (8f + wave * 16f).toInt()
            texture.color = if (i % 3 == 0) Color.argb(alpha, 205, 198, 180)
                else Color.argb(alpha, 0, 0, 0)
            canvas.drawCircle(x, y, size, texture)
        }

        // Short, broken wind lines give the foreground a dry, granular surface.
        for (i in 0 until 95) {
            val x = ((i * 59) % 420).toFloat()
            val y = 850f + ((i * 31) % 95).toFloat()
            val len = 3f + (i % 9)
            texture.color = Color.argb(18 + (i % 4) * 5, 190, 184, 169)
            texture.strokeWidth = 0.7f
            canvas.drawLine(x, y, x + len, y - (i % 3), texture)
        }

        canvas.restoreToCount(save)
    }

    private inline fun drawLand(canvas: Canvas, color: Int, alpha: Float, shape: Path.() -> Unit) {
        path.reset()
        path.shape()
        paint.color = color
        paint.alpha = (255f * alpha).toInt()
        paint.shader = null
        canvas.drawPath(path, paint)
        paint.alpha = 255
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha; sky.alpha = alpha }
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        paint.colorFilter = colorFilter
        sky.colorFilter = colorFilter
    }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
}
