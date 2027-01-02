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
import android.widget.LinearLayout
import android.widget.TextView

/**
 * "Learn to Draw" — pick one of the five categories:
 * Animals, Birds, Furniture, Flowers, Objects.
 */
class CategoryPickerActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TemplateLibrary.load(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FDF6E3"))
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(makeBackButton(), LinearLayout.LayoutParams(dp(52), dp(48)))
        topBar.addView(TextView(this).apply {
            text = "✏️ Learn to Draw"
            textSize = 24f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val scroll = android.widget.ScrollView(this)
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        TemplateLibrary.categories().forEach { cat ->
            val count = TemplateLibrary.templates(cat.id).size
            val card = Button(this).apply {
                text = "${cat.emoji}  ${cat.name}   ($count)"
                textSize = 24f
                isAllCaps = false
                setTypeface(Typeface.DEFAULT_BOLD)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    cornerRadius = dp(28).toFloat()
                    setColor(Color.parseColor(cat.color))
                }
                stateListAnimator = null
                setOnClickListener {
                    val intent = Intent(this@CategoryPickerActivity, TemplateGridActivity::class.java)
                    intent.putExtra(TemplateGridActivity.EXTRA_CATEGORY, cat.id)
                    startActivity(intent)
                }
            }
            column.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(76)).also {
                    it.topMargin = dp(10)
                    it.bottomMargin = dp(10)
                })
        }
        scroll.addView(column, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    private fun makeBackButton(): Button {
        return Button(this).apply {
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
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}