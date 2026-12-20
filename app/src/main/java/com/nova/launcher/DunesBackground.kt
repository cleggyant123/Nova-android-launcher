package com.nova.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.sin

/**
 * Layered alien-desert landscape.
 *
 * The ridgelines are deliberately broken and asymmetrical: many overlapping
 * dune fields, sharp windward crests and steep slip faces rather than a few
 * broad, evenly spaced wave shapes.
 */
class DunesBackground : Drawable() {
    private val landPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return

        val save = canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(b.width() / 432f, b.height() / 960f)

        // Smoky, otherworldly atmosphere with a subtle dusty glow near the horizon.
        skyPaint.shader = LinearGradient(
            0f, 0f, 0f, 700f,
            intArrayOf(
                Color.rgb(43, 45, 48),
                Color.rgb(69, 70, 72),
                Color.rgb(105, 101, 94),
                Color.rgb(66, 66, 65)
            ),
            floatArrayOf(0f, 0.48f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, 432f, 960f, skyPaint)
        skyPaint.shader = null

        // Three quiet midnight-purple stars: two larger lights and one smaller one.
        drawStar(canvas, 92f, 142f, 3.4f)
        drawStar(canvas, 326f, 108f, 3.4f)
        drawStar(canvas, 224f, 75f, 2.2f)

        // Distant dune field: lots of small, separated crests softened by distance.
        drawLand(canvas, Color.rgb(104, 101, 95), 0.46f) {
            moveTo(0f, 585f)
            cubicTo(17f, 576f, 19f, 557f, 37f, 555f)
            cubicTo(51f, 553f, 55f, 570f, 70f, 568f)
            cubicTo(87f, 566f, 91f, 538f, 111f, 539f)
            cubicTo(130f, 540f, 133f, 563f, 149f, 561f)
            cubicTo(166f, 559f, 174f, 532f, 193f, 530f)
            cubicTo(210f, 529f, 216f, 550f, 232f, 548f)
            cubicTo(251f, 546f, 256f, 520f, 277f, 523f)
            cubicTo(295f, 526f, 300f, 548f, 317f, 546f)
            cubicTo(335f, 544f, 343f, 526f, 361f, 531f)
            cubicTo(380f, 536f, 383f, 558f, 400f, 556f)
            cubicTo(414f, 554f, 419f, 542f, 432f, 540f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Far-middle field: overlapping ridges with uneven saddles and broken crests.
        drawLand(canvas, Color.rgb(77, 75, 71), 0.72f) {
            moveTo(0f, 665f)
            cubicTo(15f, 651f, 23f, 624f, 42f, 626f)
            cubicTo(58f, 628f, 63f, 650f, 78f, 647f)
            cubicTo(96f, 644f, 99f, 609f, 121f, 607f)
            cubicTo(141f, 605f, 147f, 635f, 165f, 632f)
            cubicTo(183f, 629f, 190f, 592f, 212f, 591f)
            cubicTo(230f, 590f, 236f, 618f, 253f, 616f)
            cubicTo(273f, 614f, 280f, 581f, 303f, 585f)
            cubicTo(323f, 588f, 328f, 616f, 347f, 612f)
            cubicTo(367f, 608f, 372f, 586f, 393f, 591f)
            cubicTo(412f, 596f, 416f, 621f, 432f, 625f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Middle field: stronger alien-scale dunes, with steep lee-side drops.
        drawLand(canvas, Color.rgb(52, 52, 51), 0.91f) {
            moveTo(0f, 752f)
            cubicTo(22f, 741f, 31f, 698f, 54f, 696f)
            cubicTo(73f, 694f, 79f, 727f, 96f, 724f)
            cubicTo(116f, 721f, 120f, 672f, 147f, 668f)
            cubicTo(168f, 665f, 175f, 704f, 194f, 701f)
            cubicTo(214f, 698f, 222f, 650f, 248f, 648f)
            cubicTo(270f, 646f, 276f, 685f, 295f, 682f)
            cubicTo(316f, 679f, 321f, 641f, 346f, 647f)
            cubicTo(368f, 652f, 371f, 690f, 390f, 692f)
            cubicTo(407f, 694f, 418f, 675f, 432f, 670f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Near field: several distinct dune masses, not one continuous rolling crest.
        drawLand(canvas, Color.rgb(34, 35, 35), 1f) {
            moveTo(0f, 846f)
            cubicTo(19f, 831f, 27f, 786f, 51f, 780f)
            cubicTo(73f, 775f, 82f, 815f, 101f, 811f)
            cubicTo(121f, 807f, 126f, 755f, 153f, 750f)
            cubicTo(176f, 746f, 184f, 790f, 204f, 789f)
            cubicTo(226f, 788f, 231f, 735f, 260f, 730f)
            cubicTo(283f, 726f, 291f, 770f, 311f, 768f)
            cubicTo(333f, 766f, 341f, 720f, 367f, 727f)
            cubicTo(392f, 733f, 396f, 779f, 414f, 779f)
            cubicTo(421f, 779f, 427f, 771f, 432f, 767f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Foreground dune shoulder creates scale and a dark, close sandy basin.
        drawLand(canvas, Color.rgb(22, 23, 24), 1f) {
            moveTo(0f, 912f)
            cubicTo(28f, 900f, 43f, 862f, 69f, 856f)
            cubicTo(93f, 850f, 105f, 884f, 126f, 880f)
            cubicTo(148f, 876f, 159f, 836f, 185f, 831f)
            cubicTo(209f, 826f, 219f, 865f, 241f, 863f)
            cubicTo(265f, 861f, 277f, 817f, 304f, 813f)
            cubicTo(328f, 809f, 339f, 849f, 360f, 847f)
            cubicTo(385f, 845f, 402f, 817f, 432f, 820f)
            lineTo(432f, 960f); lineTo(0f, 960f); close()
        }

        // Fine light on selected wind-cut ridges: broken rather than continuous outlines.
        detailPaint.style = Paint.Style.STROKE
        detailPaint.strokeCap = Paint.Cap.ROUND
        detailPaint.strokeJoin = Paint.Join.ROUND
        detailPaint.strokeWidth = 1.15f
        detailPaint.color = Color.argb(42, 202, 190, 166)
        ridge(8f, 665f, 42f, 626f, 59f, 637f, 73f, 647f, canvas)
        ridge(91f, 664f, 121f, 607f, 139f, 613f, 151f, 630f, canvas)
        ridge(183f, 657f, 212f, 591f, 231f, 598f, 244f, 614f, canvas)
        ridge(268f, 685f, 303f, 585f, 322f, 594f, 337f, 611f, canvas)
        ridge(23f, 833f, 51f, 780f, 70f, 785f, 84f, 808f, canvas)
        ridge(125f, 799f, 153f, 750f, 172f, 758f, 185f, 786f, canvas)
        ridge(230f, 779f, 260f, 730f, 280f, 739f, 293f, 766f, canvas)
        ridge(337f, 766f, 367f, 727f, 385f, 740f, 396f, 775f, canvas)
        ridge(38f, 896f, 69f, 856f, 91f, 860f, 105f, 880f, canvas)
        ridge(271f, 852f, 304f, 813f, 326f, 820f, 340f, 847f, canvas)

        // Dense but subtle grain, clustered into natural-looking bands and scattered flecks.
        detailPaint.style = Paint.Style.FILL
        for (i in 0 until 1900) {
            val x = ((i * 73) % 431).toFloat()
            val y = 610f + ((i * 47) % 345).toFloat()
            val band = 0.5f + 0.5f * sin(x * 0.031f + y * 0.017f)
            val radius = if (i % 11 == 0) 1.15f else if (i % 3 == 0) 0.72f else 0.42f
            val alpha = (5f + band * 13f + (i % 4)).toInt()
            detailPaint.color = if (i % 4 == 0) {
                Color.argb(alpha, 211, 198, 173)
            } else {
                Color.argb(alpha, 0, 0, 0)
            }
            canvas.drawCircle(x, y, radius, detailPaint)
        }

        // Short wind-ripple marks follow the slope without forming regular stripes.
        detailPaint.style = Paint.Style.STROKE
        detailPaint.strokeWidth = 0.65f
        for (i in 0 until 170) {
            val x = ((i * 59) % 425).toFloat()
            val y = 835f + ((i * 31) % 118).toFloat()
            val length = 2f + (i % 8) * 1.15f
            detailPaint.color = Color.argb(13 + (i % 5) * 4, 203, 192, 171)
            canvas.drawLine(x, y, x + length, y - (i % 4) * 0.55f, detailPaint)
        }

        canvas.restoreToCount(save)
    }

    private fun drawStar(canvas: Canvas, x: Float, y: Float, size: Float) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                x, y, size * 5.2f,
                intArrayOf(
                    Color.argb(30, 105, 72, 139),
                    Color.argb(12, 105, 72, 139),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(x, y, size * 5.2f, glow)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 132, 101, 162)
            style = Paint.Style.FILL
        }
        val star = Path().apply {
            moveTo(x, y - size)
            quadTo(x + size * 0.22f, y - size * 0.22f, x + size, y)
            quadTo(x + size * 0.22f, y + size * 0.22f, x, y + size)
            quadTo(x - size * 0.22f, y + size * 0.22f, x - size, y)
            quadTo(x - size * 0.22f, y - size * 0.22f, x, y - size)
            close()
        }
        canvas.drawPath(star, starPaint)
        canvas.drawCircle(x, y, size * 0.38f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 160, 132, 184)
        })
    }

    private fun ridge(
        startX: Float, startY: Float,
        crestX: Float, crestY: Float,
        shoulderX: Float, shoulderY: Float,
        endX: Float, endY: Float,
        canvas: Canvas
    ) {
        path.reset()
        path.moveTo(startX, startY)
        path.cubicTo(
            startX + (crestX - startX) * 0.55f, startY - 7f,
            crestX - 8f, crestY - 5f,
            crestX, crestY
        )
        path.cubicTo(shoulderX, shoulderY, endX - 8f, endY - 2f, endX, endY)
        canvas.drawPath(path, detailPaint)
    }

    private inline fun drawLand(
        canvas: Canvas,
        color: Int,
        alpha: Float,
        shape: Path.() -> Unit
    ) {
        path.reset()
        path.shape()
        landPaint.color = color
        landPaint.alpha = (255f * alpha).toInt()
        landPaint.shader = null
        canvas.drawPath(path, landPaint)
        landPaint.alpha = 255
    }

    override fun setAlpha(alpha: Int) {
        landPaint.alpha = alpha
        skyPaint.alpha = alpha
        detailPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        landPaint.colorFilter = colorFilter
        skyPaint.colorFilter = colorFilter
        detailPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = android.graphics.PixelFormat.OPAQUE
}
