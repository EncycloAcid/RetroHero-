package com.retrohero.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Solid cartridge thickness. A cartridge is its outline pushed back through its depth, so it's
 * drawn as one: the outline is traced once from the cartridge picture, and the walls between
 * the near and far outline are filled as continuous molded plastic, lit by which way each wall
 * faces, with the shell's parting seam running round the middle. (Stamping the flat picture
 * several times a little apart made it look like a stack of paper.)
 */
internal object CartridgeShell {
    /** Outline as x,y pairs in 0..1 of the picture, positively wound (interior on the left). */
    class Outline(val pts: FloatArray) {
        val size: Int get() = pts.size / 2
    }

    private val cache = WeakHashMap<Bitmap, Outline>()
    private const val GRID = 160
    private const val MAX_POINTS = 120

    /** The outline of the opaque part of [bmp] (cached per picture). */
    fun outlineOf(bmp: Bitmap): Outline? = synchronized(cache) {
        cache[bmp] ?: trace(bmp)?.also { cache[bmp] = it }
    }

    /** The outline of [path], drawn in a [w] x [h] picture (UMD shells and other drawn outlines). */
    fun outlineOf(path: AndroidPath, w: Float, h: Float): Outline? {
        val pm = PathMeasure(path, true)
        val len = pm.length
        if (len <= 0f || w <= 0f || h <= 0f) return null
        val n = 96
        val out = FloatArray(n * 2)
        val p = FloatArray(2)
        for (i in 0 until n) {
            pm.getPosTan(len * i / n, p, null)
            out[i * 2] = p[0] / w
            out[i * 2 + 1] = p[1] / h
        }
        return Outline(oriented(out))
    }

    // ---- Tracing -----------------------------------------------------------------------------

    private fun trace(bmp: Bitmap): Outline? {
        if (bmp.width < 4 || bmp.height < 4) return null
        val gw = if (bmp.width >= bmp.height) GRID else max(8, (GRID * bmp.width / bmp.height.toFloat()).roundToInt())
        val gh = if (bmp.height >= bmp.width) GRID else max(8, (GRID * bmp.height / bmp.width.toFloat()).roundToInt())
        val small = runCatching { Bitmap.createScaledBitmap(bmp, gw, gh, true) }.getOrNull() ?: return null
        val px = IntArray(gw * gh)
        small.getPixels(px, 0, gw, 0, 0, gw, gh)
        if (small !== bmp) small.recycle()
        // Padded mask so the trace never runs off the edge.
        val w = gw + 2
        val h = gh + 2
        val mask = BooleanArray(w * h)
        var any = false
        for (y in 0 until gh) for (x in 0 until gw) {
            if (AndroidColor.alpha(px[y * gw + x]) >= 128) { mask[(y + 1) * w + x + 1] = true; any = true }
        }
        if (!any) return null
        val chain = mooreTrace(mask, w, h) ?: return null
        // Pixel centres back to 0..1 of the picture, with the pixel staircase smoothed out so a
        // curved edge reads as a curve rather than alternating flat and diagonal steps.
        var pts = FloatArray(chain.size)
        for (i in 0 until chain.size / 2) {
            pts[i * 2] = (chain[i * 2] - 1 + 0.5f) / gw
            pts[i * 2 + 1] = (chain[i * 2 + 1] - 1 + 0.5f) / gh
        }
        repeat(3) { pts = relax(pts) }
        var simplified = simplify(pts, 0.35f / GRID)
        var eps = 0.35f / GRID
        while (simplified.size / 2 > MAX_POINTS) { eps *= 1.5f; simplified = simplify(pts, eps) }
        if (simplified.size < 6) return null
        return Outline(oriented(simplified))
    }

    /** Moore-neighbour boundary trace of the first shape met scanning from the top left. */
    private fun mooreTrace(mask: BooleanArray, w: Int, h: Int): FloatArray? {
        var start = -1
        for (i in mask.indices) if (mask[i]) { start = i; break }
        if (start < 0) return null
        // Clockwise ring (y down): W, NW, N, NE, E, SE, S, SW.
        val dx = intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)
        val dy = intArrayOf(0, -1, -1, -1, 0, 1, 1, 1)
        fun dirOf(ddx: Int, ddy: Int): Int { for (k in 0..7) if (dx[k] == ddx && dy[k] == ddy) return k; return 0 }
        val sx = start % w
        val sy = start / w
        val out = ArrayList<Float>(1024)
        var cx = sx
        var cy = sy
        var back = 0 // the west neighbour of the first pixel is empty (scan order)
        var firstNext = -1
        val limit = w * h * 4
        var steps = 0
        while (steps++ < limit) {
            var found = -1
            for (k in 1..8) {
                val d = (back + k) % 8
                val nx = cx + dx[d]
                val ny = cy + dy[d]
                if (nx in 0 until w && ny in 0 until h && mask[ny * w + nx]) { found = d; break }
            }
            if (found < 0) { out += cx.toFloat(); out += cy.toFloat(); break } // a lone pixel
            val nx = cx + dx[found]
            val ny = cy + dy[found]
            val next = ny * w + nx
            if (cx == sx && cy == sy) {
                if (firstNext == next) break
                if (firstNext < 0) firstNext = next
            }
            out += cx.toFloat(); out += cy.toFloat()
            val prev = (found + 7) % 8
            back = dirOf(cx + dx[prev] - nx, cy + dy[prev] - ny)
            cx = nx
            cy = ny
        }
        if (out.size < 6) return null
        return FloatArray(out.size) { out[it] }
    }

    /** One pass of neighbour averaging on a closed chain (rounds pixel steps, keeps the shape). */
    private fun relax(p: FloatArray): FloatArray {
        val n = p.size / 2
        if (n < 5) return p
        return FloatArray(p.size) { k ->
            val i = k / 2
            val c = k % 2
            val a = p[((i - 1 + n) % n) * 2 + c]
            val b = p[((i + 1) % n) * 2 + c]
            p[k] * 0.5f + (a + b) * 0.25f
        }
    }

    /** Douglas-Peucker on a closed chain. */
    private fun simplify(pts: FloatArray, eps: Float): FloatArray {
        val n = pts.size / 2
        if (n <= 4) return pts
        // Split the loop at the point farthest from the first, then simplify both halves.
        var far = 0
        var best = -1f
        for (i in 1 until n) {
            val d = hypot(pts[i * 2] - pts[0], pts[i * 2 + 1] - pts[1])
            if (d > best) { best = d; far = i }
        }
        val keep = BooleanArray(n)
        keep[0] = true
        keep[far] = true
        dp(pts, 0, far, eps, keep)
        dp(pts, far, n, eps, keep)
        val out = ArrayList<Float>()
        for (i in 0 until n) if (keep[i]) { out += pts[i * 2]; out += pts[i * 2 + 1] }
        return FloatArray(out.size) { out[it] }
    }

    private fun dp(pts: FloatArray, a: Int, b: Int, eps: Float, keep: BooleanArray) {
        val n = pts.size / 2
        if (b - a < 2) return
        val ax = pts[a * 2]; val ay = pts[a * 2 + 1]
        val bi = b % n
        val bx = pts[bi * 2]; val by = pts[bi * 2 + 1]
        val len = hypot(bx - ax, by - ay).coerceAtLeast(1e-6f)
        var idx = -1
        var best = eps
        for (i in a + 1 until b) {
            val d = abs((bx - ax) * (ay - pts[i * 2 + 1]) - (ax - pts[i * 2]) * (by - ay)) / len
            if (d > best) { best = d; idx = i }
        }
        if (idx >= 0) {
            keep[idx] = true
            dp(pts, a, idx, eps, keep)
            dp(pts, idx, b, eps, keep)
        }
    }

    /** Shoelace area (positive = interior on the left of each edge). */
    internal fun area(p: FloatArray, n: Int = p.size / 2): Float {
        var s = 0f
        for (i in 0 until n) {
            val j = (i + 1) % n
            s += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1]
        }
        return s / 2f
    }

    private fun oriented(p: FloatArray): FloatArray {
        if (area(p) >= 0f) return p
        val n = p.size / 2
        return FloatArray(p.size) { k -> val i = n - 1 - k / 2; p[i * 2 + k % 2] }
    }

    // ---- Drawing -----------------------------------------------------------------------------

    /** Light from above and a little to the left, in screen terms. */
    private const val LX = -0.42f
    private const val LY = -0.91f

    /** Wall colour for a wall whose outward normal points along screen (nx, ny). */
    fun wallColor(shellArgb: Int, nx: Float, ny: Float, light: Float = 1f): Int {
        val len = sqrt(nx * nx + ny * ny).coerceAtLeast(1e-6f)
        val d = (nx * LX + ny * LY) / len
        val f = (0.70f + 0.22f * d.coerceAtLeast(0f) - 0.16f * (-d).coerceAtLeast(0f)) * light
        return shade(shellArgb, f.coerceIn(0.32f, 1.04f))
    }

    fun shade(argb: Int, f: Float): Int = AndroidColor.argb(
        AndroidColor.alpha(argb),
        (AndroidColor.red(argb) * f).roundToInt().coerceIn(0, 255),
        (AndroidColor.green(argb) * f).roundToInt().coerceIn(0, 255),
        (AndroidColor.blue(argb) * f).roundToInt().coerceIn(0, 255),
    )

    /**
     * Draws the visible walls of [outline] pushed from the near face to the far one, in screen
     * space. [near] maps outline points (0..1 of the picture) to the screen; the far face is the
     * near one moved by ([shiftX], [shiftY]). The near face itself is drawn afterwards by the caller.
     */
    fun drawWalls(
        canvas: AndroidCanvas,
        outline: Outline,
        near: android.graphics.Matrix,
        shiftX: Float,
        shiftY: Float,
        shellArgb: Int,
        light: Float,
        fill: Paint,
        stroke: Paint,
        seam: Boolean = true,
    ) {
        val n = outline.size
        if (n < 3 || hypot(shiftX, shiftY) < 0.35f) return
        val s = FloatArray(n * 2)
        near.mapPoints(s, outline.pts)
        val capSign = if (area(s) >= 0f) 1f else -1f
        // Walls toward the shift recede: draw the farthest first.
        val order = (0 until n).sortedByDescending { i ->
            val j = (i + 1) % n
            (s[i * 2] + s[j * 2]) * shiftX + (s[i * 2 + 1] + s[j * 2 + 1]) * shiftY
        }
        val normals = smoothNormals(s, capSign)
        val path = AndroidPath()
        val q = FloatArray(8)
        for (i in order) {
            val j = (i + 1) % n
            q[0] = s[i * 2]; q[1] = s[i * 2 + 1]
            q[2] = s[j * 2]; q[3] = s[j * 2 + 1]
            q[4] = q[2] + shiftX; q[5] = q[3] + shiftY
            q[6] = q[0] + shiftX; q[7] = q[1] + shiftY
            if (!facesCamera(q, capSign)) continue
            val color = wallColor(shellArgb, normals[i * 2], normals[i * 2 + 1], light)
            fillQuad(canvas, path, q, color, fill, stroke)
            if (seam) {
                stroke.color = shade(color, 0.72f)
                stroke.strokeWidth = 1.1f
                canvas.drawLine(q[0] + shiftX * 0.5f, q[1] + shiftY * 0.5f, q[2] + shiftX * 0.5f, q[3] + shiftY * 0.5f, stroke)
            }
        }
    }

    /**
     * Outward screen normal of each edge of the screen outline [s], blended with its neighbours
     * (weighted by length) so a curve shades smoothly instead of facet by facet.
     */
    fun smoothNormals(s: FloatArray, capSign: Float): FloatArray {
        val n = s.size / 2
        val raw = FloatArray(n * 2)
        for (i in 0 until n) {
            val j = (i + 1) % n
            val ex = s[j * 2] - s[i * 2]
            val ey = s[j * 2 + 1] - s[i * 2 + 1]
            // Perpendicular to the edge, away from the inside; length = edge length.
            raw[i * 2] = ey * capSign
            raw[i * 2 + 1] = -ex * capSign
        }
        val out = FloatArray(n * 2)
        for (i in 0 until n) {
            val a = (i - 1 + n) % n
            val b = (i + 1) % n
            val x = raw[i * 2] + 0.5f * (raw[a * 2] + raw[b * 2])
            val y = raw[i * 2 + 1] + 0.5f * (raw[a * 2 + 1] + raw[b * 2 + 1])
            val len = hypot(x, y)
            // Corners stay crisp: only blend when the neighbours bend gently.
            val own = hypot(raw[i * 2], raw[i * 2 + 1]).coerceAtLeast(1e-6f)
            val cosA = (raw[i * 2] * x + raw[i * 2 + 1] * y) / (own * len.coerceAtLeast(1e-6f))
            if (len > 1e-6f && cosA > 0.8f) { out[i * 2] = x / len; out[i * 2 + 1] = y / len }
            else { out[i * 2] = raw[i * 2] / own; out[i * 2 + 1] = raw[i * 2 + 1] / own }
        }
        return out
    }

    /** A wall faces the camera when it winds opposite to the near face (see the prism argument). */
    fun facesCamera(q: FloatArray, capSign: Float): Boolean = area(q, 4) * capSign < 0f

    fun fillQuad(canvas: AndroidCanvas, path: AndroidPath, q: FloatArray, color: Int, fill: Paint, stroke: Paint) {
        path.reset()
        path.moveTo(q[0], q[1])
        path.lineTo(q[2], q[3])
        path.lineTo(q[4], q[5])
        path.lineTo(q[6], q[7])
        path.close()
        fill.shader = null
        fill.color = color
        canvas.drawPath(path, fill)
        // Same colour round the edge closes the hairlines anti-aliasing leaves between walls.
        stroke.color = color
        stroke.strokeWidth = 1.2f
        canvas.drawPath(path, stroke)
    }

    fun fillPaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    fun strokePaint() = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
}
