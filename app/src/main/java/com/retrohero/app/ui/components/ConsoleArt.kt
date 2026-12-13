package com.retrohero.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.runtime.staticCompositionLocalOf
import com.retrohero.app.R
import com.retrohero.app.data.ConsoleEdition
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/** The console edition being shown; console pictures under it are repainted to match. */
val LocalConsoleEdition = staticCompositionLocalOf<ConsoleEdition?> { null }

/**
 * Console pictures, repainted for the edition being shown. Only the console's body changes
 * colour: buttons, logos and other brightly coloured details keep theirs, and the shading of the
 * photo or drawing is kept. Translucent editions show a circuit board through the shell.
 */
object ConsoleArt {
    private val cache = object : LruCache<String, Bitmap>(heapShareKb(1f / 24f)) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    fun clear() = cache.evictAll()

    /**
     * Hue (degrees) of each photo's stock body colour; photos not listed have a neutral body
     * (grey, black or white) and are repainted by brightness instead.
     */
    private fun stockHueFor(resId: Int): Float? = when (resId) {
        R.drawable.console_gc, R.drawable.console_gc_body, R.drawable.console_gc_lid -> 246f
        R.drawable.console_gc_closed -> 239f
        R.drawable.console_gbc -> 180f
        R.drawable.console_gba -> 226f
        R.drawable.console_3ds -> 199f
        else -> null
    }

    /** A bundled console photo, repainted for [edition] (or as shipped when that's stock). */
    fun photo(context: Context, resId: Int, edition: ConsoleEdition?): Bitmap? {
        val key = "res:$resId:${edition?.id ?: "stock"}"
        cache.get(key)?.let { return it }
        val base = cache.get("res:$resId:stock") ?: runCatching {
            BitmapFactory.decodeResource(context.resources, resId, BitmapFactory.Options().apply { inScaled = false })
        }.getOrNull()?.also { cache.put("res:$resId:stock", it) } ?: return null
        val shell = edition?.shell ?: return base
        val out = recolor(base, stockHueFor(resId), shell.toInt(), edition.translucent)
        cache.put(key, out)
        return out
    }

    /** A drawn console (see [ConsoleDrawings]), repainted for [edition]. */
    fun drawn(console: String, edition: ConsoleEdition?): Bitmap? {
        val key = "drawn:$console:${edition?.id ?: "stock"}"
        cache.get(key)?.let { return it }
        val base = cache.get("drawn:$console:stock")
            ?: ConsoleDrawings.render(console)?.also { cache.put("drawn:$console:stock", it) }
            ?: return null
        val shell = edition?.shell ?: return base
        val out = recolor(base, ConsoleDrawings.stockHue(console), shell.toInt(), edition.translucent)
        cache.put(key, out)
        return out
    }

    private fun smooth(e0: Float, e1: Float, x: Float): Float {
        val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /**
     * Repaints the body of [src] with [shell]. Body pixels are the low-saturation ones (neutral
     * consoles) or the ones near [stockHue] (coloured consoles). Each keeps its brightness
     * relative to the body's average, so shading and highlights survive.
     */
    fun recolor(src: Bitmap, stockHue: Float?, shell: Int, translucent: Boolean, mask: BooleanArray? = null): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val weight = FloatArray(px.size)
        val lum = FloatArray(px.size)
        val hsv = FloatArray(3)
        var sumW = 0.0
        var sumL = 0.0
        for (i in px.indices) {
            val c = px[i]
            val a = c ushr 24
            if (a < 16) continue
            if (mask != null && !mask[i]) continue
            val r = (c shr 16 and 255) / 255f
            val g = (c shr 8 and 255) / 255f
            val b = (c and 255) / 255f
            val l = 0.299f * r + 0.587f * g + 0.114f * b
            lum[i] = l
            android.graphics.Color.RGBToHSV((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt(), hsv)
            val sat = hsv[1]
            val wt = if (stockHue == null) {
                1f - smooth(0.10f, 0.28f, sat)
            } else if (stockHue < 0f) {
                // any strongly coloured plastic (e.g. neon Joy-Con, two hues at once)
                smooth(0.30f, 0.50f, sat) * smooth(0.12f, 0.22f, hsv[2])
            } else {
                val d = abs(((hsv[0] - stockHue + 540f) % 360f) - 180f)
                // (baked 3D atlases: screens and greys sit next to the shell, so ask for real colour)
                val satLo = if (mask != null) 0.20f else 0.06f
                (1f - smooth(18f, 42f, d)) * smooth(satLo, satLo + 0.12f, sat)
            }
            weight[i] = wt
            sumW += wt
            sumL += wt * l
        }
        val ref = if (sumW > 0) (sumL / sumW).toFloat().coerceIn(0.05f, 0.95f) else 0.5f
        val tr = (shell shr 16 and 255) / 255f
        val tg = (shell shr 8 and 255) / 255f
        val tb = (shell and 255) / 255f
        val tl = 0.299f * tr + 0.587f * tg + 0.114f * tb
        // Light shells on dark photos need gentler contrast, or the highlights blow out.
        val gamma = if (tl > ref) 0.65f else 0.9f
        val pcb = if (translucent) circuitBoard(w, h, shell) else null

        val out = IntArray(px.size)
        for (i in px.indices) {
            val c = px[i]
            val a = c ushr 24
            val wt = weight[i]
            if (a < 16 || wt <= 0.01f) { out[i] = c; continue }
            val ratio = (lum[i] / ref).pow(gamma)
            val spec = max(0f, lum[i] - ref * 1.35f) * 0.6f
            var nr = min(1f, tr * ratio + spec)
            var ng = min(1f, tg * ratio + spec)
            var nb = min(1f, tb * ratio + spec)
            var na = a.toFloat()
            if (pcb != null) {
                val p = pcb[i]
                val pa = (p ushr 24) / 255f * 0.55f * wt
                if (pa > 0f) {
                    nr = nr * (1 - pa) + (p shr 16 and 255) / 255f * pa
                    ng = ng * (1 - pa) + (p shr 8 and 255) / 255f * pa
                    nb = nb * (1 - pa) + (p and 255) / 255f * pa
                }
                // Lighter, slightly see-through plastic.
                nr = nr * 0.85f + tr * 0.15f
                ng = ng * 0.85f + tg * 0.15f
                nb = nb * 0.85f + tb * 0.15f
                na *= 1f - 0.16f * wt
            }
            val or = (c shr 16 and 255) / 255f
            val og = (c shr 8 and 255) / 255f
            val ob = (c and 255) / 255f
            val fr = or + (nr - or) * wt
            val fg = og + (ng - og) * wt
            val fb = ob + (nb - ob) * wt
            val fa = a + (na - a) * wt
            out[i] = (fa.toInt().coerceIn(0, 255) shl 24) or
                ((fr * 255).toInt().coerceIn(0, 255) shl 16) or
                ((fg * 255).toInt().coerceIn(0, 255) shl 8) or
                (fb * 255).toInt().coerceIn(0, 255)
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * A circuit board to show through translucent shells: a green board with chips and traces,
     * strongest in the middle where the real boards sit, fading out toward the edges.
     */
    private fun circuitBoard(w: Int, h: Int, shell: Int): IntArray {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val rnd = Random(w * 31 + h)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val board = RectF(w * 0.14f, h * 0.18f, w * 0.86f, h * 0.84f)
        p.color = 0xFF1E5A3A.toInt()
        c.drawRoundRect(board, w * 0.02f, w * 0.02f, p)
        // Copper traces.
        p.color = 0xFFC9A253.toInt()
        p.strokeWidth = max(1f, w / 360f)
        repeat(70) {
            val x = board.left + rnd.nextFloat() * board.width()
            val y = board.top + rnd.nextFloat() * board.height()
            val len = (0.04f + rnd.nextFloat() * 0.16f) * w
            if (rnd.nextBoolean()) c.drawLine(x, y, min(board.right, x + len), y, p) else c.drawLine(x, y, x, min(board.bottom, y + len * 0.6f), p)
        }
        // Chips, with a row of pins along their long sides.
        repeat(9) {
            val cw = (0.06f + rnd.nextFloat() * 0.12f) * w
            val ch = cw * (0.35f + rnd.nextFloat() * 0.5f)
            val x = board.left + rnd.nextFloat() * (board.width() - cw)
            val y = board.top + rnd.nextFloat() * (board.height() - ch)
            p.color = 0xFF16171B.toInt()
            c.drawRoundRect(RectF(x, y, x + cw, y + ch), 3f, 3f, p)
            p.color = 0xFFB9BCC4.toInt()
            var px = x + 4f
            while (px < x + cw - 4f) {
                c.drawRect(px, y - 3f, px + 2f, y, p)
                c.drawRect(px, y + ch, px + 2f, y + ch + 3f, p)
                px += 7f
            }
        }
        val out = IntArray(w * h)
        bmp.getPixels(out, 0, w, 0, 0, w, h)
        bmp.recycle()
        // Fade out toward the edges.
        val cx = w / 2f
        val cy = h / 2f
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            if (out[i] ushr 24 == 0) continue
            val dx = (x - cx) / (w * 0.42f)
            val dy = (y - cy) / (h * 0.40f)
            val f = (1f - smooth(0.55f, 1f, dx * dx + dy * dy)).coerceIn(0f, 1f)
            out[i] = ((255 * f).toInt() shl 24) or (out[i] and 0xFFFFFF)
        }
        return out
    }
}

/**
 * Repaints the colours of a console drawn in code for an edition: neutral body colours take the
 * edition's shell colour at the same relative brightness; coloured details (LEDs, logos) stay.
 */
class ShellTone(
    private val shell: androidx.compose.ui.graphics.Color?,
    private val refLum: Float,
    val translucent: Boolean,
) {
    operator fun invoke(c: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Color {
        val s = shell ?: return c
        val mx = max(c.red, max(c.green, c.blue))
        val mn = min(c.red, min(c.green, c.blue))
        if (mx - mn > 0.16f) return c
        val l = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
        val sl = 0.299f * s.red + 0.587f * s.green + 0.114f * s.blue
        val ratio = (l / refLum.coerceAtLeast(0.04f)).pow(if (sl > refLum) 0.65f else 0.9f)
        val spec = max(0f, l - refLum * 1.35f) * 0.6f
        val alpha = if (translucent) c.alpha * 0.86f else c.alpha
        return androidx.compose.ui.graphics.Color(
            min(1f, s.red * ratio + spec), min(1f, s.green * ratio + spec), min(1f, s.blue * ratio + spec), alpha,
        )
    }

    companion object {
        val None = ShellTone(null, 0.5f, false)
    }
}

/** A circuit board showing through a translucent shell, drawn over the area it should fill. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSeeThroughBoard(rect: androidx.compose.ui.geometry.Rect, alpha: Float = 0.42f) {
    val g = androidx.compose.ui.graphics.Color(0xFF1E5A3A)
    val copper = androidx.compose.ui.graphics.Color(0xFFC9A253)
    val chip = androidx.compose.ui.graphics.Color(0xFF16171B)
    drawRoundRect(g.copy(alpha = alpha), rect.topLeft, rect.size, androidx.compose.ui.geometry.CornerRadius(6f))
    val rnd = Random(7)
    repeat(26) {
        val x = rect.left + rnd.nextFloat() * rect.width
        val y = rect.top + rnd.nextFloat() * rect.height
        val len = (0.08f + rnd.nextFloat() * 0.25f) * rect.width
        val end = if (rnd.nextBoolean()) androidx.compose.ui.geometry.Offset(min(rect.right, x + len), y) else androidx.compose.ui.geometry.Offset(x, min(rect.bottom, y + len * 0.4f))
        drawLine(copper.copy(alpha = alpha * 0.9f), androidx.compose.ui.geometry.Offset(x, y), end, 1.2f)
    }
    repeat(5) {
        val cw = (0.1f + rnd.nextFloat() * 0.16f) * rect.width
        val ch = (0.2f + rnd.nextFloat() * 0.3f) * rect.height
        val x = rect.left + rnd.nextFloat() * (rect.width - cw)
        val y = rect.top + rnd.nextFloat() * (rect.height - ch)
        drawRect(chip.copy(alpha = alpha * 1.6f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(cw, ch))
    }
}

/** The edition picked for each console (console id -> edition id), provided at the app's root. */
val LocalEquippedEditions = androidx.compose.runtime.compositionLocalOf<Map<String, String>> { emptyMap() }
