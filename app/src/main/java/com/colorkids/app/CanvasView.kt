package com.colorkids.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.VectorDrawable
import android.os.Bundle
import android.view.MotionEvent
import android.view.View

/**
 * The drawing surface. Two layers:
 *  - background layer: optional pre-drawn line art (coloring pages mode)
 *  - paint layer: the child's strokes, kept in an off-screen ARGB bitmap so the
 *    eraser can use PorterDuff.CLEAR and reveal the line art underneath.
 */
class CanvasView(context: Context) : View(context) {

    var color: Int = Color.BLACK
    var brushWidthPx: Float = 36f
    var eraser: Boolean = false

    private val undoStack = ArrayList<Bitmap>()
    private val maxUndo = 6

    private var paintBitmap: Bitmap? = null
    private var paintCanvas: Canvas? = null
    private var bgBitmap: Bitmap? = null
    private var bgRes: Int = 0
    private var templateSteps: List<List<Shape>>? = null

    private var lastX = 0f
    private var lastY = 0f

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val eraserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val drawPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    init {
        setBackgroundColor(Color.WHITE)
    }

    /** 0 = blank canvas, otherwise a drawable resource with pre-drawn line art. */
    fun setPageDrawable(res: Int) {
        bgRes = res
        rebuildBackground()
        invalidate()
    }

    /** Locked line-art background built from a "Learn to Draw" template. */
    fun setTemplateSteps(steps: List<List<Shape>>) {
        templateSteps = steps
        rebuildBackground()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        val old = paintBitmap
        val fresh = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(fresh)
        if (old != null) {
            canvas.drawBitmap(old, null, android.graphics.Rect(0, 0, w, h), drawPaint)
        }
        paintBitmap = fresh
        paintCanvas = canvas
        rebuildBackground()
    }

    private fun rebuildBackground() {
        if ((bgRes == 0 && templateSteps == null) || width <= 0 || height <= 0) {
            bgBitmap = null
            return
        }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val steps = templateSteps
        if (steps != null) {
            val scale = (minOf(width, height) * 0.94f) / 1000f
            canvas.save()
            canvas.translate((width - 1000f * scale) / 2f, (height - 1000f * scale) / 2f)
            canvas.scale(scale, scale)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = Color.parseColor("#3E2723")
                strokeWidth = maxOf(14f, 3f / scale)
            }
            for (step in steps) for (shape in step) shape.drawPartial(canvas, p, 1f)
            canvas.restore()
        } else {
            val drawable = context.getDrawable(bgRes)
            if (drawable is VectorDrawable) {
                drawable.setBounds(0, 0, width, height)
                drawable.draw(canvas)
            }
        }
        bgBitmap = bmp
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        bgBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        paintBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val canvas = paintCanvas ?: return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pushUndo()
                lastX = event.x
                lastY = event.y
                // dot for a tap
                val p = updatePaints()
                canvas.drawCircle(event.x, event.y, brushWidthPx / 2f, p)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                val p = updatePaints()
                canvas.drawLine(lastX, lastY, event.x, event.y, p)
                lastX = event.x
                lastY = event.y
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                lastX = event.x
                lastY = event.y
            }
        }
        return true
    }

    /** Keep both paints in sync with the current color/brush settings. */
    private fun updatePaints(): Paint {
        strokePaint.color = color
        strokePaint.strokeWidth = brushWidthPx
        eraserPaint.strokeWidth = brushWidthPx
        return if (eraser) eraserPaint else strokePaint
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()

    fun undo() {
        val bmp = undoStack.removeAt(undoStack.lastIndex)
        paintBitmap = bmp
        paintCanvas = Canvas(bmp)
        invalidate()
    }

    fun clearCanvas() {
        val canvas = paintCanvas ?: return
        pushUndo()
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        invalidate()
    }

    private fun pushUndo() {
        paintBitmap?.let {
            undoStack.add(it.copy(Bitmap.Config.ARGB_8888, false))
            while (undoStack.size > maxUndo) undoStack.removeAt(0)
        }
    }

    /** Flatten background line art + paint layer into one exportable bitmap. */
    fun exportBitmap(): Bitmap? {
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return null
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        bgBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        paintBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        return out
    }
}