package com.headqlink.link

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.sin

/**
 * The heart of «support the project»: filled, drawn here, and beating (two soft thumps and a rest). It asks for its next
 * frame only from draw(), so it stops by itself when it is not on screen, and it stays still if the system has the
 * animations switched off.
 */
class BeatingHeart(color: Int, private val sizePx: Int) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val path = Path().apply {
        moveTo(12f, 21.2f)
        cubicTo(5.6f, 16.4f, 2f, 12.9f, 2f, 8.8f)
        cubicTo(2f, 5.7f, 4.4f, 3.4f, 7.3f, 3.4f)
        cubicTo(9.2f, 3.4f, 10.9f, 4.4f, 12f, 6f)
        cubicTo(13.1f, 4.4f, 14.8f, 3.4f, 16.7f, 3.4f)
        cubicTo(19.6f, 3.4f, 22f, 5.7f, 22f, 8.8f)
        cubicTo(22f, 12.9f, 18.4f, 16.4f, 12f, 21.2f)
        close()
    }
    private val nextFrame = Runnable { invalidateSelf() }

    override fun draw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val beats = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()
        val side = minOf(bounds.width(), bounds.height()) / 24f
        val scale = side * if (beats) beatScale(now) else 1f
        canvas.save()
        canvas.translate(bounds.exactCenterX(), bounds.exactCenterY())
        canvas.scale(scale, scale)
        canvas.translate(-12f, -12.3f)
        canvas.drawPath(path, paint)
        canvas.restore()
        if (beats) {
            unscheduleSelf(nextFrame)
            scheduleSelf(nextFrame, now + nextFrameDelay(now))
        }
    }

    override fun getIntrinsicWidth(): Int = sizePx
    override fun getIntrinsicHeight(): Int = sizePx
    override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter; invalidateSelf() }

    @Deprecated("Deprecated in Android")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        const val PERIOD_MS = 1700L
        private const val FIRST_END = .30
        private const val SECOND_END = .62

        /** 1 at rest, up to 1.2 in the first thump and 1.13 in the second. */
        fun beatScale(timeMs: Long): Float {
            val x = timeMs.mod(PERIOD_MS) / PERIOD_MS.toDouble()
            return when {
                x < FIRST_END -> 1f + .20f * sin(PI * x / FIRST_END).toFloat()
                x < SECOND_END -> 1f + .13f * sin(PI * (x - FIRST_END) / (SECOND_END - FIRST_END)).toFloat()
                else -> 1f
            }
        }

        /** About 30 frames a second while it thumps; nothing at all while it rests. */
        fun nextFrameDelay(timeMs: Long): Long {
            val t = timeMs.mod(PERIOD_MS)
            return if (t < PERIOD_MS * SECOND_END) 33L else PERIOD_MS - t
        }
    }
}
