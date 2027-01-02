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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * "How to draw" — shows a template one step at a time.
 * Each tap on Next adds the next group of strokes (animated). On the final
 * step the Next button becomes "Color It!", which opens the coloring canvas
 * with the finished line art locked underneath.
 */
class TutorialActivity : Activity() {

    companion object {
        const val EXTRA_TEMPLATE = "template"
    }

    private lateinit var template: TemplateLibrary.Template
    private lateinit var preview: TemplateView
    private lateinit var stepLabel: TextView
    private lateinit var nextBtn: Button
    private lateinit var backBtn: Button
    private val dots = ArrayList<View>()
    private var step = 0  // number of steps shown (1-based after first tap)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TemplateLibrary.load(this)
        val tpl = TemplateLibrary.template(intent.getStringExtra(EXTRA_TEMPLATE) ?: "")
        if (tpl == null) { finish(); return }
        template = tpl
        step = 1

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FDF6E3"))
            setPadding(dp(16), dp(12), dp(16), dp(16))
        }

        // Top bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        backBtn = makeRoundButton("←") {
            if (step > 1) showStep(step - 1) else finish()
        }
        topBar.addView(backBtn, LinearLayout.LayoutParams(dp(52), dp(48)))
        topBar.addView(TextView(this).apply {
            text = "${template.emoji}  How to draw a ${template.name.lowercase()}?"
            textSize = 20f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Step label
        stepLabel = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#8D6E63"))
            gravity = Gravity.CENTER
        }
        root.addView(stepLabel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
                it.topMargin = dp(4)
            })

        // Drawing preview
        preview = TemplateView(this)
        root.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).also {
                it.topMargin = dp(8)
                it.bottomMargin = dp(8)
            })

        // Step dots
        val dotRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        repeat(template.steps.size) {
            val dot = View(this).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL }
            }
            dots.add(dot)
            dotRow.addView(dot, LinearLayout.LayoutParams(dp(14), dp(14)).also {
                it.marginStart = dp(5)
                it.marginEnd = dp(5)
            })
        }
        root.addView(dotRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Big buttons
        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        backBtnBig = makeBigButton("◀  Back", "#BCAAA4")
        backBtnBig.setOnClickListener {
            if (step > 1) showStep(step - 1) else finish()
        }
        buttonRow.addView(backBtnBig, LinearLayout.LayoutParams(0, dp(72), 1f).also {
            it.marginEnd = dp(8)
        })
        nextBtn = makeBigButton("Next  ➜", "#66BB6A")
        nextBtn.setOnClickListener {
            if (step < template.steps.size) showStep(step + 1)
            else openColoring()
        }
        buttonRow.addView(nextBtn, LinearLayout.LayoutParams(0, dp(72), 1f).also {
            it.marginStart = dp(8)
        })
        root.addView(buttonRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
                it.topMargin = dp(12)
            })

        setContentView(root)
        showStep(1, animateFirst = false)
    }

    private lateinit var backBtnBig: Button

    private fun showStep(n: Int, animateFirst: Boolean = true) {
        step = n
        preview.setSteps(template, step, animate = animateFirst)
        stepLabel.text = "Step $step of ${template.steps.size}" +
            if (step == template.steps.size) "  —  last one! 🎉" else ""
        dots.forEachIndexed { i, dot ->
            val on = i < step
            (dot.background as GradientDrawable).setColor(
                if (on) Color.parseColor("#FF8A65") else Color.parseColor("#E0D5C0"))
        }
        backBtnBig.isEnabled = true
        backBtnBig.alpha = if (step > 1) 1f else 0.45f
        nextBtn.text = if (step == template.steps.size) "🖍️  Color It!" else "Next  ➜"
        if (step == template.steps.size) {
            (nextBtn.background as GradientDrawable).setColor(Color.parseColor("#26A69A"))
        } else {
            (nextBtn.background as GradientDrawable).setColor(Color.parseColor("#66BB6A"))
        }
    }

    private fun openColoring() {
        Toast.makeText(this, "Now color your ${template.name.lowercase()}! 🌈",
            Toast.LENGTH_SHORT).show()
        val intent = Intent(this, CanvasActivity::class.java)
        intent.putExtra(CanvasActivity.EXTRA_TEMPLATE_ID, template.id)
        intent.putExtra(CanvasActivity.EXTRA_PAGE_NAME, template.name)
        startActivity(intent)
    }

    private fun makeRoundButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 22f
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

    private fun makeBigButton(label: String, color: String): Button {
        return Button(this).apply {
            text = label
            textSize = 22f
            isAllCaps = false
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(36).toFloat()
                setColor(Color.parseColor(color))
            }
            stateListAnimator = null
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}