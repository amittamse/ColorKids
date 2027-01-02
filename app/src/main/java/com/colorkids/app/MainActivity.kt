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

/**
 * ColorKids — a coloring & drawing app for kids.
 *
 * Home screen offers four doors:
 *  1. Learn to Draw     — step-by-step "how to draw" tutorials, then color it.
 *  2. Free Drawing      — a blank canvas to draw on.
 *  3. Coloring Pages    — pre-drawn line art the child can only color.
 *  4. My Art            — saved creations, stored locally on the phone.
 */
class MainActivity : Activity() {

    private var countLabel: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#FDF6E3"))
            setPadding(dp(48), dp(96), dp(48), dp(48))
        }

        root.addView(TextView(this).apply {
            text = "🖍️ ColorKids"
            textSize = 40f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        })

        root.addView(TextView(this).apply {
            text = "Draw, color and keep your art!"
            textSize = 18f
            setTextColor(Color.parseColor("#8D6E63"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).also { it.bottomMargin = dp(56) })

        val learnBtn = makeBigButton("✏️  Learn to Draw", "#5C6BC0")
        learnBtn.setOnClickListener { startActivity(Intent(this, CategoryPickerActivity::class.java)) }
        root.addView(learnBtn, buttonLp())

        val drawBtn = makeBigButton("🎨  Free Drawing", "#FF7043")
        drawBtn.setOnClickListener { startActivity(Intent(this, CanvasActivity::class.java)) }
        root.addView(drawBtn, buttonLp())

        val pagesBtn = makeBigButton("🖼️  Coloring Pages", "#26A69A")
        pagesBtn.setOnClickListener { startActivity(Intent(this, ColoringPagesActivity::class.java)) }
        root.addView(pagesBtn, buttonLp())

        val artBtn = makeBigButton("⭐  My Art", "#7E57C2")
        artBtn.setOnClickListener { startActivity(Intent(this, GalleryActivity::class.java)) }
        root.addView(artBtn, buttonLp())

        countLabel = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#8D6E63"))
            gravity = Gravity.CENTER
        }
        root.addView(countLabel!!, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).also { it.topMargin = dp(40) })

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        // Refresh the saved-art count whenever we come back from the gallery.
        val savedCount = getDir("artworks", MODE_PRIVATE).listFiles()?.size ?: 0
        countLabel?.apply {
            text = if (savedCount > 0) "🎒 You have $savedCount saved drawing(s)" else ""
            visibility = if (savedCount > 0) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    private fun makeBigButton(text: String, bgColor: String): Button {
        return Button(this).apply {
            this.text = text
            textSize = 24f
            isAllCaps = false
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(48).toFloat()
                setColor(Color.parseColor(bgColor))
            }
            stateListAnimator = null
        }
    }

    private fun buttonLp(): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(72))
        lp.topMargin = dp(12)
        lp.bottomMargin = dp(12)
        return lp
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}