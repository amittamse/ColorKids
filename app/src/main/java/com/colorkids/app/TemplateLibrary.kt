package com.colorkids.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import org.json.JSONArray
import org.json.JSONObject

/**
 * One drawable line-art shape, in a 1000x1000 coordinate space (y down).
 * Angles are in degrees, 0 = 3 o'clock, increasing clockwise (screen convention).
 *
 * Every shape knows how to draw itself partially, given t in [0,1] — that is how
 * the "Learn to Draw" steps animate on: a stroke grows as the kid taps Next.
 */
sealed class Shape {
    abstract fun drawPartial(canvas: Canvas, paint: Paint, t: Float)

    class Circle(val cx: Double, val cy: Double, val r: Double) : Shape() {
        override fun drawPartial(canvas: Canvas, paint: Paint, t: Float) {
            if (t >= 1f) {
                canvas.drawCircle(cx.toFloat(), cy.toFloat(), r.toFloat(), paint)
            } else {
                val rect = android.graphics.RectF(
                    (cx - r).toFloat(), (cy - r).toFloat(), (cx + r).toFloat(), (cy + r).toFloat())
                canvas.drawArc(rect, -90f, 360f * t, false, paint)
            }
        }
    }

    class Ellipse(val cx: Double, val cy: Double, val rx: Double, val ry: Double, val rot: Double) : Shape() {
        override fun drawPartial(canvas: Canvas, paint: Paint, t: Float) {
            canvas.save()
            canvas.rotate(rot.toFloat(), cx.toFloat(), cy.toFloat())
            val rect = android.graphics.RectF(
                (cx - rx).toFloat(), (cy - ry).toFloat(), (cx + rx).toFloat(), (cy + ry).toFloat())
            if (t >= 1f) canvas.drawOval(rect, paint)
            else canvas.drawArc(rect, 0f, 360f * t, false, paint)
            canvas.restore()
        }
    }

    class ArcShape(val cx: Double, val cy: Double, val rx: Double, val ry: Double,
                   val start: Double, val sweep: Double) : Shape() {
        override fun drawPartial(canvas: Canvas, paint: Paint, t: Float) {
            val rect = android.graphics.RectF(
                (cx - rx).toFloat(), (cy - ry).toFloat(), (cx + rx).toFloat(), (cy + ry).toFloat())
            canvas.drawArc(rect, start.toFloat(), (sweep * t).toFloat(), false, paint)
        }
    }

    class LineShape(val x1: Double, val y1: Double, val x2: Double, val y2: Double) : Shape() {
        override fun drawPartial(canvas: Canvas, paint: Paint, t: Float) {
            val ex = x1 + (x2 - x1) * t
            val ey = y1 + (y2 - y1) * t
            canvas.drawLine(x1.toFloat(), y1.toFloat(), ex.toFloat(), ey.toFloat(), paint)
        }
    }

    /** Straight polyline / polygon through explicit points. */
    class Polyline(val closed: Boolean, val pts: FloatArray) : Shape() {
        override fun drawPartial(canvas: Canvas, paint: Paint, t: Float) {
            if (pts.size < 4) return
            val segs = pts.size / 2 - 1
            val full = segs * t
            val complete = full.toInt()
            for (i in 0 until minOf(complete + 1, pts.size / 2)) {
                if (i == 0) continue
                canvas.drawLine(pts[(i - 1) * 2], pts[(i - 1) * 2 + 1],
                    pts[i * 2], pts[i * 2 + 1], paint)
            }
            // partial last segment
            val frac = full - complete
            if (frac > 0f && complete < segs) {
                val ax = pts[complete * 2]; val ay = pts[complete * 2 + 1]
                val bx = pts[(complete + 1) * 2]; val by = pts[(complete + 1) * 2 + 1]
                canvas.drawLine(ax, ay, ax + (bx - ax) * frac, ay + (by - ay) * frac, paint)
            }
            if (closed && t >= 1f) {
                canvas.drawLine(pts[(segs) * 2], pts[(segs) * 2 + 1], pts[0], pts[1], paint)
            }
        }
    }

    /** Smooth curve through points: quadratic Béziers via midpoints (same math as tools/gen_templates.py). */
    class Curve(closed: Boolean, pts: FloatArray) : Shape() {
        val sampled: FloatArray = sampleCurve(closed, pts)

        override fun drawPartial(canvas: Canvas, paint: Paint, t: Float) {
            val s = sampled
            if (s.size < 4) return
            val n = s.size / 2
            val full = (n - 1) * t
            val complete = full.toInt()
            for (i in 1..minOf(complete, n - 1)) {
                canvas.drawLine(s[(i - 1) * 2], s[(i - 1) * 2 + 1], s[i * 2], s[i * 2 + 1], paint)
            }
            val frac = full - complete
            if (frac > 0f && complete < n - 1) {
                val ax = s[complete * 2]; val ay = s[complete * 2 + 1]
                val bx = s[(complete + 1) * 2]; val by = s[(complete + 1) * 2 + 1]
                canvas.drawLine(ax, ay, ax + (bx - ax) * frac, ay + (by - ay) * frac, paint)
            }
        }

        companion object {
            /** Quadratic-through-midpoints smoothing; mirrors sample_cu() in the generator. */
            fun sampleCurve(closed: Boolean, pts: FloatArray): FloatArray {
                val n = pts.size / 2
                if (n < 2) return floatArrayOf()
                val perSeg = 20
                val out = ArrayList<Float>(n * (perSeg + 1))
                fun px(i: Int) = pts[i * 2]
                fun py(i: Int) = pts[i * 2 + 1]
                fun mid(i: Int, j: Int): FloatArray = floatArrayOf((px(i) + px(j)) / 2f, (py(i) + py(j)) / 2f)
                fun quad(x0: Float, y0: Float, cx: Float, cy: Float, x1: Float, y1: Float) {
                    for (k in 1..perSeg) {
                        val t = k / perSeg.toFloat()
                        val u = 1f - t
                        out.add(u * u * x0 + 2 * u * t * cx + t * t * x1)
                        out.add(u * u * y0 + 2 * u * t * cy + t * t * y1)
                    }
                }
                if (closed) {
                    val m = mid(n - 1, 0)
                    out.add(m[0]); out.add(m[1])
                    for (i in 0 until n) {
                        val e = mid(i, (i + 1) % n)
                        quad(out[out.size - 2], out[out.size - 1], px(i), py(i), e[0], e[1])
                    }
                } else {
                    out.add(px(0)); out.add(py(0))
                    for (i in 1 until n) {
                        val ex: Float; val ey: Float
                        if (i < n - 1) { val m = mid(i, i + 1); ex = m[0]; ey = m[1] }
                        else { ex = px(i); ey = py(i) }
                        quad(out[out.size - 2], out[out.size - 1], px(i), py(i), ex, ey)
                    }
                }
                val arr = FloatArray(out.size)
                for (i in out.indices) arr[i] = out[i]
                return arr
            }
        }
    }

    companion object {
        fun parse(a: JSONArray): Shape {
            return when (a.getString(0)) {
                "c" -> Circle(a.getDouble(1), a.getDouble(2), a.getDouble(3))
                "e" -> Ellipse(a.getDouble(1), a.getDouble(2), a.getDouble(3), a.getDouble(4),
                    if (a.length() > 5) a.getDouble(5) else 0.0)
                "a" -> ArcShape(a.getDouble(1), a.getDouble(2), a.getDouble(3), a.getDouble(4),
                    a.getDouble(5), a.getDouble(6))
                "l" -> LineShape(a.getDouble(1), a.getDouble(2), a.getDouble(3), a.getDouble(4))
                "pl" -> Polyline(a.getInt(1) == 1, flatPts(a))
                "cu" -> Curve(a.getInt(1) == 1, flatPts(a))
                else -> throw IllegalArgumentException("unknown shape " + a.optString(0))
            }
        }

        private fun flatPts(a: JSONArray): FloatArray {
            val out = FloatArray(a.length() - 2)
            for (i in 2 until a.length()) out[i - 2] = a.getDouble(i).toFloat()
            return out
        }
    }
}

/** Loads assets/templates.json (generated by tools/gen_templates.py). */
object TemplateLibrary {
    data class Category(val id: String, val name: String, val emoji: String, val color: String)
    data class Template(val id: String, val name: String, val emoji: String,
                        val category: String, val steps: List<List<Shape>>)

    private var loaded = false
    private var ctx: Context? = null
    private val categories = mutableListOf<Category>()
    private val byCategory = LinkedHashMap<String, List<Template>>()
    private val byId = LinkedHashMap<String, Template>()

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        ctx = context.applicationContext
        val json = context.assets.open("templates.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val cats = root.getJSONArray("categories")
        for (i in 0 until cats.length()) {
            val c = cats.getJSONObject(i)
            categories.add(Category(c.getString("id"), c.getString("name"),
                c.getString("emoji"), c.getString("color")))
        }
        val tpls = root.getJSONObject("templates")
        for (i in 0 until cats.length()) {
            val id = categories[i].id
            val arr = tpls.getJSONArray(id)
            val list = ArrayList<Template>(arr.length())
            for (j in 0 until arr.length()) {
                val t = arr.getJSONObject(j)
                val stepsArr = t.getJSONArray("steps")
                val steps = ArrayList<List<Shape>>(stepsArr.length())
                for (k in 0 until stepsArr.length()) {
                    val shapes = stepsArr.getJSONArray(k)
                    val row = ArrayList<Shape>(shapes.length())
                    for (m in 0 until shapes.length()) row.add(Shape.parse(shapes.getJSONArray(m)))
                    steps.add(row)
                }
                val tpl = Template(t.getString("id"), t.getString("name"), t.getString("emoji"),
                    id, steps)
                list.add(tpl)
                byId[tpl.id] = tpl
            }
            byCategory[id] = list
        }
    }

    fun categories(): List<Category> { ensure(); return categories }
    fun templates(categoryId: String): List<Template> { ensure(); return byCategory[categoryId] ?: emptyList() }
    fun template(id: String): Template? { ensure(); return byId[id] }

    private fun ensure() {
        if (!loaded) ctx?.let { load(it) }
    }
}