package com.colorkids.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * The picture picker for one category: every drawable template as a card
 * with a live line-art thumbnail of the finished drawing.
 */
class TemplateGridActivity : Activity() {

    companion object {
        const val EXTRA_CATEGORY = "category"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TemplateLibrary.load(this)
        val categoryId = intent.getStringExtra(EXTRA_CATEGORY) ?: ""
        val category = TemplateLibrary.categories().firstOrNull { it.id == categoryId }
        val templates = TemplateLibrary.templates(categoryId)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FDF6E3"))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(8))
        }
        topBar.addView(Button(this).apply {
            text = "←"
            textSize = 22f
            isAllCaps = false
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), Color.parseColor("#E0D5C0"))
            }
            stateListAnimator = null
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(52), dp(48)))
        topBar.addView(TextView(this).apply {
            text = "${category?.emoji ?: ""} ${category?.name ?: ""}"
            textSize = 24f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val scroll = ScrollView(this)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(24))
        }
        var row: LinearLayout? = null
        templates.forEachIndexed { index, tpl ->
            if (index % 3 == 0) {
                row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                grid.addView(row!!, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(150)).also {
                        it.bottomMargin = dp(12)
                    })
            }
            row!!.addView(makeCard(tpl), LinearLayout.LayoutParams(0, dp(150), 1f).also {
                it.marginStart = dp(6)
                it.marginEnd = dp(6)
            })
        }
        scroll.addView(grid, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    private fun makeCard(tpl: TemplateLibrary.Template): FrameLayout {
        val card = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), Color.parseColor("#E8DCC8"))
            }
            setPadding(dp(8), dp(8), dp(8), dp(8))
            isClickable = true
            setOnClickListener {
                val intent = Intent(this@TemplateGridActivity, TutorialActivity::class.java)
                intent.putExtra(TutorialActivity.EXTRA_TEMPLATE, tpl.id)
                startActivity(intent)
            }
        }
        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val preview = TemplateView(this).apply {
            setSteps(tpl, tpl.steps.size, animate = false)
        }
        inner.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        inner.addView(TextView(this).apply {
            text = "${tpl.emoji} ${tpl.name}"
            textSize = 14f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
                it.topMargin = dp(2)
            })
        card.addView(inner, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return card
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}