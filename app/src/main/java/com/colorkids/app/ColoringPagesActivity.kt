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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes

/**
 * The Coloring Pages gallery: a grid of pre-drawn line-art pages.
 * Tapping a page opens it in the canvas — kids can only color, not redraw.
 */
class ColoringPagesActivity : Activity() {

    private data class Page(val name: String, @DrawableRes val drawableRes: Int)

    private val pages = listOf(
        Page("Butterfly", R.drawable.page_butterfly),
        Page("Fish", R.drawable.page_fish),
        Page("House", R.drawable.page_house),
        Page("Flower", R.drawable.page_flower),
        Page("Sun", R.drawable.page_sun),
        Page("Cat", R.drawable.page_cat),
        Page("Bird", R.drawable.page_bird),
        Page("Car", R.drawable.page_car),
        Page("Boat", R.drawable.page_boat),
        Page("Star", R.drawable.page_star),
        Page("Tree", R.drawable.page_tree),
        Page("Balloon", R.drawable.page_balloon),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FDF6E3"))
        }

        // Top bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(8))
        }
        val backBtn = Button(this).apply {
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
        topBar.addView(backBtn, LinearLayout.LayoutParams(dp(52), dp(48)))
        topBar.addView(TextView(this).apply {
            text = "🖍️ Coloring Pages"
            textSize = 22f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // Grid of pages, 3 per row, built manually (no extra dependencies).
        val scroll = ScrollView(this)
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(24))
        }
        var row: LinearLayout? = null
        pages.forEachIndexed { index, page ->
            if (index % 3 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                }
                grid.addView(row!!, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
                        it.bottomMargin = dp(12)
                    })
            }
            row!!.addView(makePageCard(page), LinearLayout.LayoutParams(0, dp(130), 1f).also {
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

    private fun makePageCard(page: Page): FrameLayout {
        val card = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), Color.parseColor("#E8DCC8"))
            }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            isClickable = true
            setOnClickListener {
                val intent = Intent(this@ColoringPagesActivity, CanvasActivity::class.java)
                intent.putExtra(CanvasActivity.EXTRA_PAGE_RES, page.drawableRes)
                intent.putExtra(CanvasActivity.EXTRA_PAGE_NAME, page.name)
                startActivity(intent)
            }
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        inner.addView(ImageView(this).apply {
            setImageResource(page.drawableRes)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        inner.addView(TextView(this).apply {
            text = page.name
            textSize = 14f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).also {
                it.topMargin = dp(4)
            })
        card.addView(inner, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        return card
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}