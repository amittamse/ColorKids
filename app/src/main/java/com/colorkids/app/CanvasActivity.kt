package com.colorkids.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The drawing / coloring screen.
 *
 * Opens in three modes:
 *  - no extras               -> blank canvas (Free Drawing)
 *  - "pageRes" extra != 0    -> pre-drawn line art shown underneath the paint
 *    layer (Coloring Pages). Kids can only paint over it, not redraw the lines.
 *  - "templateId" extra set  -> the finished "Learn to Draw" template line art
 *    is rendered underneath the paint layer, so the child colors what they drew.
 */
class CanvasActivity : Activity() {

    companion object {
        const val EXTRA_PAGE_RES = "pageRes"
        const val EXTRA_PAGE_NAME = "pageName"
        const val EXTRA_TEMPLATE_ID = "templateId"
    }

    private lateinit var canvasView: CanvasView
    private lateinit var undoBtn: Button
    private lateinit var eraserBtn: Button
    private val colorButtons = ArrayList<Button>()
    private var brushButtons = ArrayList<Button>()

    // A bright kid-friendly palette.
    private val palette = listOf(
        "#FF1B1B1B", "#FF8D6E63", "#FFF44336", "#FFE91E63", "#FFFF9800",
        "#FFFFEB3B", "#FF8BC34A", "#FF4CAF50", "#FF009688", "#FF00BCD4",
        "#FF2196F3", "#FF3F51B5", "#FF9C27B0", "#FFE1BEE9", "#FFFFCCBC",
        "#FFFFFFFF", "#FF795548", "#FFCDDC39", "#FF00E5FF", "#FFFF6E40",
        "#FFB2FF59", "#FF69F0AE", "#FF40C4FF", "#FFEA80FC"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pageRes = intent.getIntExtra(EXTRA_PAGE_RES, 0)
        val templateId = intent.getStringExtra(EXTRA_TEMPLATE_ID)
        val pageName = intent.getStringExtra(EXTRA_PAGE_NAME) ?: "Free Drawing"

        // Load the template library once, up front, for template mode.
        val template = templateId?.let { TemplateLibrary.load(this); TemplateLibrary.template(it) }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FDF6E3"))
        }

        // ---- Top bar --------------------------------------------------
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setBackgroundColor(Color.parseColor("#FFF3E1"))
        }
        val backBtn = iconButton("←") { finish() }
        val titleView = TextView(this).apply {
            text = if (pageRes == 0 && template == null) "🎨 Free Drawing" else "🖍️ $pageName"
            textSize = 20f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }
        undoBtn = iconButton("↩️") {
            if (canvasView.canUndo()) canvasView.undo()
            updateUndoEnabled()
        }
        val clearBtn = iconButton("🗑") { canvasView.clearCanvas(); updateUndoEnabled() }
        val saveBtn = iconButton("💾") { saveArtwork() }

        topBar.addView(backBtn, barLp())
        topBar.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(undoBtn, barLp())
        topBar.addView(clearBtn, barLp())
        topBar.addView(saveBtn, barLp())
        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // ---- Canvas ----------------------------------------------------
        canvasView = CanvasView(this).apply {
            setPageDrawable(pageRes)
            template?.let { setTemplateSteps(it.steps) }
            color = Color.parseColor("#FF1B1B1B")
            brushWidthPx = dp(14).toFloat()
        }
        root.addView(canvasView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // ---- Tool panel --------------------------------------------------
        root.addView(buildToolPanel())
        setContentView(root)
        updateUndoEnabled()
    }

    private fun updateUndoEnabled() {
        undoBtn.alpha = if (canvasView.canUndo()) 1f else 0.35f
    }

    // ------------------------------------------------------------------
    // Tools: brush sizes + color palette + eraser
    // ------------------------------------------------------------------
    private fun buildToolPanel(): View {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(12))
            setBackgroundColor(Color.parseColor("#FFF3E1"))
        }

        // Row 1: brush sizes + eraser
        val toolRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val sizes = listOf("·" to dp(8), "•" to dp(16), "⬤" to dp(30))
        val sizeButtons = ArrayList<Button>()
        sizes.forEachIndexed { index, (label, widthPx) ->
            val b = Button(this).apply {
                text = label
                textSize = 16f
                isAllCaps = false
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.WHITE)
                    setStroke(dp(3), Color.parseColor("#DDDDDD"))
                }
                stateListAnimator = null
            }
            b.setOnClickListener {
                canvasView.brushWidthPx = widthPx.toFloat()
                canvasView.eraser = false
                syncEraser()
                sizeButtons.forEach { it.alpha = 0.45f }
                b.alpha = 1f
            }
            sizeButtons.add(b)
            toolRow.addView(b, LinearLayout.LayoutParams(dp(52), dp(52)).also {
                it.marginEnd = dp(10)
            })
        }
        brushButtons = sizeButtons
        brushButtons[1].alpha = 1f // default: medium brush

        val spacer = View(this)
        toolRow.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))

        eraserBtn = Button(this).apply {
            text = "🧽 Eraser"
            textSize = 15f
            isAllCaps = false
            background = GradientDrawable().apply {
                cornerRadius = dp(24).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(3), Color.parseColor("#DDDDDD"))
            }
            stateListAnimator = null
            setOnClickListener {
                canvasView.eraser = !canvasView.eraser
                syncEraser()
            }
        }
        toolRow.addView(eraserBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(52)).also { it.marginStart = dp(8) })
        panel.addView(toolRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Row 2: color palette (scrollable)
        val scroll = HorizontalScrollView(this)
        val paletteRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(4))
        }
        palette.forEach { hex ->
            val c = Color.parseColor(hex)
            val b = Button(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(c)
                    setStroke(dp(3), if (c == Color.WHITE) Color.parseColor("#CCCCCC") else Color.parseColor("#00000022"))
                }
                stateListAnimator = null
            }
            b.setOnClickListener {
                canvasView.color = c
                canvasView.eraser = false
                syncEraser()
                colorButtons.forEach { it.scaleX = 1f; it.scaleY = 1f }
                b.scaleX = 1.25f; b.scaleY = 1.25f
            }
            colorButtons.add(b)
            paletteRow.addView(b, LinearLayout.LayoutParams(dp(48), dp(48)).also {
                it.marginEnd = dp(10)
            })
        }
        scroll.addView(paletteRow)
        panel.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        return panel
    }

    private fun syncEraser() {
        eraserBtn.background = GradientDrawable().apply {
            cornerRadius = dp(24).toFloat()
            setColor(if (canvasView.eraser) Color.parseColor("#FFCDD2") else Color.WHITE)
            setStroke(dp(3), if (canvasView.eraser) Color.parseColor("#EF5350") else Color.parseColor("#DDDDDD"))
        }
    }

    // ------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------
    private fun saveArtwork() {
        val bmp = canvasView.exportBitmap() ?: return
        val dir = getDir("artworks", MODE_PRIVATE).apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "art_$stamp.png")
        try {
            FileOutputStream(file).use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(this, "Saved! Find it under ⭐ My Art", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Could not save: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun iconButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 20f
            isAllCaps = false
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), Color.parseColor("#E0D5C0"))
            }
            stateListAnimator = null
            setOnClickListener { onClick() }
        }
    }

    private fun barLp(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(dp(52), dp(48)).also { it.marginStart = dp(6) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}