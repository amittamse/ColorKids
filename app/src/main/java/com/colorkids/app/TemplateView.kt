package com.colorkids.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuffXfermode
import android.graphics.PorterDuff
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Draws a [TemplateLibrary.Template] line-art drawing, step by step.
 *
 * The 1000x1000 template space is fit (centered, uniform scale) into the view.
 * Steps below [shownSteps] are drawn complete; the newest step animates in
 * (strokes grow) whenever [shownSteps] increases.
 */
class TemplateView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context) {

    var template: TemplateLibrary.Template? = null
        private set
    var shownSteps: Int = 0
        private set

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#3E2723")
    }
    private var animT = 1f
    private var animator: ValueAnimator? = null

    init {
        setBackgroundColor(Color.TRANSPARENT)
    }

    /** Show [count] steps of [t]; the last visible step animates in when animate is true. */
    fun setSteps(t: TemplateLibrary.Template?, count: Int, animate: Boolean) {
        template = t
        val clamped = t?.steps?.size?.let { count.coerceIn(0, it) } ?: 0
        val grew = clamped > shownSteps
        shownSteps = clamped
        if (animate && grew && clamped > 0) {
            animator?.cancel()
            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 550
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener {
                    animT = it.animatedValue as Float
                    invalidate()
                }
            }
            animator?.start()
        } else {
            animator?.cancel()
            animT = 1f
            invalidate()
        }
    }

    fun stepCount(): Int = template?.steps?.size ?: 0

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val t = template ?: return
        if (shownSteps <= 0 || width <= 0 || height <= 0) return
        val scale = (minOf(width, height) * 0.94f) / 1000f
        val offX = (width - 1000f * scale) / 2f
        val offY = (height - 1000f * scale) / 2f
        canvas.save()
        canvas.translate(offX, offY)
        canvas.scale(scale, scale)
        // keep the on-screen stroke ~14px thick regardless of scale
        linePaint.strokeWidth = maxOf(14f, 3f / scale)
        for (i in 0 until shownSteps) {
            val prog = if (i == shownSteps - 1) animT else 1f
            if (prog <= 0f) continue
            for (shape in t.steps[i]) shape.drawPartial(canvas, linePaint, prog)
        }
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }
}