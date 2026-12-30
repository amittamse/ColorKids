package com.colorkids.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * "My Art" — every drawing the child saved, stored locally in the app's
 * private files dir (no internet, no permissions needed).
 *
 *  - tap a picture      -> view it fullscreen
 *  - ↗ button on a card -> export a copy to the phone's photo gallery
 *  - 🗑 button on a card -> delete it (with confirmation)
 */
class GalleryActivity : Activity() {

    private lateinit var grid: LinearLayout
    private lateinit var emptyLabel: TextView
    private lateinit var countLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FDF6E3"))
        }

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
        countLabel = TextView(this).apply {
            textSize = 22f
            setTypeface(Typeface.DEFAULT_BOLD)
            setTextColor(Color.parseColor("#5D4037"))
            gravity = Gravity.CENTER
        }
        topBar.addView(countLabel, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(topBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val scroll = ScrollView(this)
        grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(4), dp(12), dp(24))
        }
        emptyLabel = TextView(this).apply {
            text = "Nothing saved yet!\n\nDraw something and tap 💾 to keep it here. 🌈"
            textSize = 18f
            setTextColor(Color.parseColor("#8D6E63"))
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(96), dp(24), dp(24))
            visibility = android.view.View.GONE
        }
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        wrapper.addView(emptyLabel)
        wrapper.addView(grid)
        scroll.addView(wrapper, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        rebuildGrid()
    }

    private fun artworksDir(): File = getDir("artworks", MODE_PRIVATE).apply { mkdirs() }

    private fun rebuildGrid() {
        grid.removeAllViews()
        val files = artworksDir().listFiles { f -> f.name.endsWith(".png") }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

        countLabel.text = if (files.isEmpty()) "⭐ My Art" else "⭐ My Art (${files.size})"
        emptyLabel.visibility = if (files.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE

        var row: LinearLayout? = null
        files.forEachIndexed { index, file ->
            if (index % 3 == 0) {
                row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                grid.addView(row!!, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(150)).also {
                        it.bottomMargin = dp(12)
                    })
            }
            row!!.addView(makeCard(file), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).also {
                it.marginStart = dp(6)
                it.marginEnd = dp(6)
            })
        }
    }

    private fun makeCard(file: File): FrameLayout {
        val card = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(2), Color.parseColor("#E8DCC8"))
            }
            setPadding(dp(6), dp(6), dp(6), dp(6))
            isClickable = true
        }
        val thumb = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(decodeSampled(file, 350))
            setOnClickListener { viewFullscreen(file) }
        }
        card.addView(thumb, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM or Gravity.END
        }
        val exportBtn = miniButton("↗") { exportToGallery(file) }
        val deleteBtn = miniButton("🗑") { confirmDelete(file) }
        actions.addView(exportBtn)
        actions.addView(deleteBtn)
        card.addView(actions, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END))
        return card
    }

    private fun miniButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 14f
            isAllCaps = false
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#CCFFFFFF"))
                setStroke(dp(1), Color.parseColor("#D5C9B1"))
            }
            stateListAnimator = null
            setOnClickListener { onClick() }
        }
    }

    private fun decodeSampled(file: File, reqPx: Int): android.graphics.Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / (sample * 2) >= reqPx) sample *= 2
            BitmapFactory.Options().apply { inSampleSize = sample }
                .let { BitmapFactory.decodeFile(file.absolutePath, it) }
        } catch (e: Exception) {
            null
        }
    }

    private fun viewFullscreen(file: File) {
        val bmp = decodeSampled(file, 1600) ?: return
        val view = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageBitmap(bmp)
            setBackgroundColor(Color.BLACK)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton("Close", null)
            .show()
    }

    private fun exportToGallery(file: File) {
        try {
            val bmp = decodeSampled(file, 2000) ?: throw IllegalStateException("could not read file")
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                }
                Toast.makeText(this, "Saved to your phone's photo gallery! 📸", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Could not save to gallery", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun confirmDelete(file: File) {
        AlertDialog.Builder(this)
            .setTitle("Delete this drawing?")
            .setMessage(file.name)
            .setPositiveButton("Delete") { _, _ ->
                if (file.delete()) {
                    Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                    rebuildGrid()
                }
            }
            .setNegativeButton("Keep", null)
            .show()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}