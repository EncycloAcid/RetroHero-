package com.retrohero.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.retrohero.app.R
import kotlin.math.sin

/**
 * Where the cartridge goes on a drawn console, as fractions of the picture: the slot's centre
 * across, the slot's lip (where the cartridge disappears) down, the power light, and how big the
 * cartridge is drawn (dp, for a console drawn 322 dp wide).
 */
data class DrawnConsoleLayout(
    val heightPx: Int,
    val slotCx: Float,
    val slotLip: Float,
    val ledX: Float,
    val ledY: Float,
    val cartW: Float,
    val cartH: Float,
)

/**
 * Consoles outside the original photo set: a real photo where RetroHero has one, otherwise drawn
 * to look like the real hardware: a three-quarter view from slightly above, 720 px wide, on a
 * transparent background. Each is drawn
 * in its stock colours; editions repaint it afterwards (see [ConsoleArt]).
 */
object ConsoleDrawings {
    const val W = 720

    /** Set once so the 32X can be drawn sitting on the Genesis photo. */
    @Volatile var appContext: Context? = null

    val consoles = setOf("sms", "gg", "32x", "vb", "lynx", "ngp", "ws", "pce", "neogeo", "atari2600", "atari7800", "coleco", "jaguar", "arcade")

    fun layout(console: String): DrawnConsoleLayout? = when (console) {
        // Photographed consoles: height of the 720 px wide photo, then the slot and power light.
        "sms" -> DrawnConsoleLayout(364, 0.68f, 0.20f, 0.115f, 0.465f, 150f, 120f)
        "gg" -> DrawnConsoleLayout(436, 0.524f, 0.10f, 0.288f, 0.277f, 112f, 100f)
        "32x" -> DrawnConsoleLayout(569, 0.58f, 0.134f, 0.186f, 0.61f, 150f, 134f)
        "vb" -> DrawnConsoleLayout(720, 0.49f, 0.05f, 0.092f, 0.303f, 120f, 120f)
        "lynx" -> DrawnConsoleLayout(447, 0.70f, 0.28f, 0.31f, 0.335f, 104f, 96f)
        "ngp" -> DrawnConsoleLayout(511, 0.61f, 0.135f, 0.314f, 0.094f, 100f, 90f)
        "ws" -> DrawnConsoleLayout(509, 0.608f, 0.139f, 0.75f, 0.62f, 104f, 92f)
        "pce" -> DrawnConsoleLayout(453, 0.54f, 0.31f, 0.086f, 0.655f, 96f, 92f)
        "neogeo" -> DrawnConsoleLayout(462, 0.55f, 0.29f, 0.18f, 0.32f, 184f, 150f)
        "atari2600" -> DrawnConsoleLayout(437, 0.55f, 0.30f, 0.31f, 0.165f, 120f, 132f)
        "atari7800" -> DrawnConsoleLayout(526, 0.53f, 0.36f, 0.088f, 0.477f, 120f, 132f)
        "coleco" -> DrawnConsoleLayout(376, 0.54f, 0.53f, 0.40f, 0.475f, 120f, 120f)
        "jaguar" -> DrawnConsoleLayout(424, 0.585f, 0.205f, 0.337f, 0.653f, 150f, 120f)
        "arcade" -> DrawnConsoleLayout(720, 0.50f, 52f / 720f, 0.50f, 0.14f, 140f, 110f)
        else -> null
    }

    /** Hue of each drawing's stock body colour, or null when the body is neutral. */
    fun stockHue(console: String): Float? = when (console) {
        "vb" -> 355f
        else -> null
    }

    /** Real photos (Evan-Amos, public domain, via Wikimedia Commons), cut out of their backdrops. */
    private fun photoRes(console: String): Int? = when (console) {
        "sms" -> R.drawable.console_sms
        "gg" -> R.drawable.console_gg
        "32x" -> R.drawable.console_32x
        "vb" -> R.drawable.console_vb
        "lynx" -> R.drawable.console_lynx
        "ngp" -> R.drawable.console_ngp
        "ws" -> R.drawable.console_ws
        "pce" -> R.drawable.console_pce
        "neogeo" -> R.drawable.console_neogeo
        "atari2600" -> R.drawable.console_atari2600
        "atari7800" -> R.drawable.console_atari7800
        "coleco" -> R.drawable.console_coleco
        "jaguar" -> R.drawable.console_jaguar
        else -> null
    }

    fun render(console: String): Bitmap? {
        val lay = layout(console) ?: return null
        val ctx = appContext
        val res = photoRes(console)
        if (ctx != null && res != null) {
            val photo = runCatching {
                BitmapFactory.decodeResource(ctx.resources, res, BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = Bitmap.Config.ARGB_8888 })
            }.getOrNull()
            if (photo != null) return if (photo.isMutable) photo else photo.copy(Bitmap.Config.ARGB_8888, true)
        }
        val bmp = Bitmap.createBitmap(W, lay.heightPx, Bitmap.Config.ARGB_8888)
        val d = Pen(Canvas(bmp))
        when (console) {
            "sms" -> masterSystem(d)
            "gg" -> gameGear(d)
            "32x" -> sega32x(d)
            "vb" -> virtualBoy(d)
            "lynx" -> lynx(d)
            "ngp" -> neoGeoPocket(d)
            "ws" -> wonderSwan(d)
            "pce" -> pcEngine(d)
            "neogeo" -> neoGeoAes(d)
            "atari2600" -> atari2600(d)
            "atari7800" -> atari7800(d)
            "coleco" -> colecoVision(d)
            "jaguar" -> jaguar(d)
            "arcade" -> arcadeCabinet(d)
        }
        return finish(bmp)
    }

    /**
     * Gives every drawing the same finish as the photos: light catching the top edges, the
     * underside falling into shade, a faint plastic grain, and a soft contact shadow.
     */
    private fun finish(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        var minX = w
        var maxX = -1
        var maxY = -1
        var seed = 0x2545F491
        for (y in 0 until h) {
            for (x in 0 until w) {
                val i = y * w + x
                val c = px[i]
                val a = c ushr 24
                if (a < 8) continue
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y > maxY) maxY = y
                var f = 1f
                val up2 = if (y >= 2) px[i - 2 * w] ushr 24 else 0
                val up5 = if (y >= 5) px[i - 5 * w] ushr 24 else 0
                val dn = if (y < h - 4) px[i + 4 * w] ushr 24 else 0
                if (up2 < 40) f += 0.30f else if (up5 < 40) f += 0.12f
                if (dn < 40) f -= 0.20f
                seed = seed xor (seed shl 13); seed = seed xor (seed ushr 17); seed = seed xor (seed shl 5)
                f += ((seed and 1023) / 1023f - 0.5f) * 0.04f
                val lift = if (up2 < 40) 10 else 0
                val r = ((c shr 16 and 255) * f + lift).toInt().coerceIn(0, 255)
                val g = ((c shr 8 and 255) * f + lift).toInt().coerceIn(0, 255)
                val b = ((c and 255) * f + lift).toInt().coerceIn(0, 255)
                out[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        val dst = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dst)
        if (maxX > minX) {
            val cx = (minX + maxX) / 2f
            val rw = (maxX - minX) * 0.50f
            val cy = (maxY - 4).toFloat().coerceAtMost(h - 14f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy, rw, intArrayOf(0x8C000000.toInt(), 0x40000000, 0x00000000), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
            }
            canvas.save()
            canvas.scale(1f, 0.06f, cx, cy)
            canvas.drawCircle(cx, cy, rw, paint)
            canvas.restore()
        }
        canvas.drawBitmap(out, 0, w, 0f, 0f, w, h, true, null)
        return dst
    }

    // ---------------------------------------------------------------------------------------
    // Drawing helpers
    // ---------------------------------------------------------------------------------------

    private class Pen(val c: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        /** Darkens (f < 1) or lights (f > 1) a colour; light is added too, so black plastic still shines. */
        fun shade(color: Int, f: Float): Int {
            val add = ((f - 1f) * 52f).coerceAtLeast(0f)
            val r = ((color shr 16 and 255) * f + add).toInt().coerceIn(0, 255)
            val g = ((color shr 8 and 255) * f + add).toInt().coerceIn(0, 255)
            val b = ((color and 255) * f + add).toInt().coerceIn(0, 255)
            return (color and -0x1000000) or (r shl 16) or (g shl 8) or b
        }

        fun fill(color: Int) { p.shader = null; p.style = Paint.Style.FILL; p.color = color }
        fun vgrad(top: Float, bottom: Float, a: Int, b: Int) {
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(0f, top, 0f, bottom, a, b, Shader.TileMode.CLAMP)
        }
        fun hgrad(left: Float, right: Float, a: Int, b: Int) {
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(left, 0f, right, 0f, a, b, Shader.TileMode.CLAMP)
        }
        fun stroke(color: Int, width: Float) { p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = width; p.color = color }

        fun poly(vararg pts: Float): Path = Path().apply {
            moveTo(pts[0], pts[1])
            var i = 2
            while (i < pts.size) { lineTo(pts[i], pts[i + 1]); i += 2 }
            close()
        }

        fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) = c.drawRoundRect(RectF(l, t, r, b), rad, rad, p)

        /** A box seen from slightly above: a lighter top face over a darker front face. */
        fun slab(backL: Float, backR: Float, frontL: Float, frontR: Float, topY: Float, frontY: Float, bottomY: Float, body: Int, radius: Float = 14f) {
            vgrad(topY, frontY, shade(body, 1.35f), shade(body, 1.05f))
            c.drawPath(roundedQuad(backL, topY, backR, topY, frontR, frontY, frontL, frontY, radius), p)
            vgrad(frontY, bottomY, shade(body, 0.92f), shade(body, 0.62f))
            c.drawPath(roundedQuad(frontL, frontY, frontR, frontY, frontR, bottomY, frontL, bottomY, radius), p)
            // Crisp highlight along the front edge of the top face.
            stroke(0x40FFFFFF, 2f)
            c.drawLine(frontL + radius, frontY, frontR - radius, frontY, p)
        }

        fun roundedQuad(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, r: Float): Path {
            val path = Path()
            val pts = arrayOf(floatArrayOf(x0, y0), floatArrayOf(x1, y1), floatArrayOf(x2, y2), floatArrayOf(x3, y3))
            fun lerp(a: FloatArray, b: FloatArray, t: Float) = floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
            fun len(a: FloatArray, b: FloatArray) = kotlin.math.hypot(b[0] - a[0], b[1] - a[1])
            for (i in 0 until 4) {
                val prev = pts[(i + 3) % 4]
                val cur = pts[i]
                val next = pts[(i + 1) % 4]
                val a = lerp(cur, prev, (r / len(cur, prev)).coerceAtMost(0.5f))
                val b = lerp(cur, next, (r / len(cur, next)).coerceAtMost(0.5f))
                if (i == 0) path.moveTo(a[0], a[1]) else path.lineTo(a[0], a[1])
                path.quadTo(cur[0], cur[1], b[0], b[1])
            }
            path.close()
            return path
        }

        /** A dark cartridge slot opening on a top face. */
        fun slot(cx: Float, lipY: Float, width: Float, depth: Float) {
            vgrad(lipY - depth, lipY, 0xFF050506.toInt(), 0xFF1A1B20.toInt())
            rr(cx - width / 2f, lipY - depth, cx + width / 2f, lipY + 4f, 6f)
            // A lit rim round the opening so it reads on dark shells too.
            stroke(0x2EFFFFFF, 2f)
            rr(cx - width / 2f - 3f, lipY - depth - 3f, cx + width / 2f + 3f, lipY + 7f, 8f)
            stroke(0x48FFFFFF, 1.5f)
            c.drawLine(cx - width / 2f + 6f, lipY + 3f, cx + width / 2f - 6f, lipY + 3f, p)
        }

        fun text(s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = true, italic: Boolean = false, align: Paint.Align = Paint.Align.CENTER, spacing: Float = 0.06f) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = size
                textAlign = align
                letterSpacing = spacing
                typeface = Typeface.create(Typeface.SANS_SERIF, when { bold && italic -> Typeface.BOLD_ITALIC; bold -> Typeface.BOLD; italic -> Typeface.ITALIC; else -> Typeface.NORMAL })
            }
            c.drawText(s, x, y, tp)
        }

        fun button(cx: Float, cy: Float, r: Float, color: Int) {
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(cx - r * 0.3f, cy - r * 0.35f, r * 1.3f, shade(color, 1.45f), shade(color, 0.7f), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, p)
            stroke(0x55000000, 2f)
            c.drawCircle(cx, cy, r, p)
        }

        fun dpad(cx: Float, cy: Float, s: Float, color: Int = 0xFF1A1B20.toInt()) {
            fill(0x33000000)
            rr(cx - s * 1.5f, cy - s * 0.5f + 3, cx + s * 1.5f, cy + s * 0.5f + 3, 4f)
            rr(cx - s * 0.5f, cy - s * 1.5f + 3, cx + s * 0.5f, cy + s * 1.5f + 3, 4f)
            vgrad(cy - s * 1.5f, cy + s * 1.5f, shade(color, 1.6f), color)
            rr(cx - s * 1.5f, cy - s * 0.5f, cx + s * 1.5f, cy + s * 0.5f, 4f)
            rr(cx - s * 0.5f, cy - s * 1.5f, cx + s * 0.5f, cy + s * 1.5f, 4f)
        }

        /** A handheld's screen: a dark bezel with a glass panel. */
        fun screen(l: Float, t: Float, r: Float, b: Float, bezel: Int, glass: Int, inset: Float = 18f) {
            fill(bezel)
            rr(l, t, r, b, 14f)
            vgrad(t + inset, b - inset, glass, shade(glass, 0.55f))
            rr(l + inset, t + inset, r - inset, b - inset, 4f)
            // Reflection across the glass.
            p.shader = LinearGradient(l, t, r, b, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
            c.drawPath(poly(l + inset, t + inset, l + (r - l) * 0.55f, t + inset, l + inset, b - inset), p)
        }

        fun vents(l: Float, r: Float, t: Float, rows: Int, gap: Float, color: Int = 0x66000000) {
            stroke(color, 3f)
            for (i in 0 until rows) c.drawLine(l, t + i * gap, r, t + i * gap, p)
        }

        fun handheldBody(l: Float, t: Float, r: Float, b: Float, rad: Float, body: Int) {
            // Thin top edge first, seen from slightly above.
            vgrad(t - 22f, t + 10f, shade(body, 1.4f), shade(body, 1.1f))
            rr(l + 8f, t - 22f, r - 8f, t + 30f, rad)
            vgrad(t, b, shade(body, 1.12f), shade(body, 0.78f))
            rr(l, t, r, b, rad)
            stroke(0x2AFFFFFF, 2f)
            rr(l + 2f, t + 2f, r - 2f, b - 2f, rad)
        }
    }

    // ---------------------------------------------------------------------------------------
    // The consoles
    // ---------------------------------------------------------------------------------------

    private fun masterSystem(d: Pen) {
        val body = 0xFF1D1E23.toInt()
        val red = 0xFFD3202A.toInt()
        d.slab(90f, 640f, 40f, 680f, 120f, 300f, 400f, body)
        // The raised wedge on the right half with its red stripe.
        d.vgrad(130f, 250f, d.shade(body, 1.6f), d.shade(body, 1.2f))
        d.c.drawPath(d.poly(300f, 130f, 630f, 130f, 660f, 250f, 270f, 250f), d.p)
        d.fill(red)
        d.c.drawPath(d.poly(268f, 252f, 662f, 252f, 666f, 268f, 262f, 268f), d.p)
        d.slot(432f, 182f, 290f, 26f)
        // Front: power and pause buttons, the card slot and the power light.
        d.fill(0xFF0E0F12.toInt()); d.rr(70f, 330f, 170f, 360f, 6f); d.rr(190f, 330f, 290f, 360f, 6f)
        d.text("POWER", 120f, 380f, 15f, 0xFFB9BCC4.toInt()); d.text("PAUSE", 240f, 380f, 15f, 0xFFB9BCC4.toInt())
        d.fill(0xFF050506.toInt()); d.rr(430f, 335f, 640f, 347f, 4f)
        d.text("MASTER SYSTEM", 535f, 380f, 20f, 0xFFF2F2F2.toInt(), italic = true)
    }

    private fun gameGear(d: Pen) {
        val body = 0xFF1E1F24.toInt()
        // The wide grips either side bulge past the middle section.
        d.vgrad(110f, 390f, d.shade(body, 1.05f), d.shade(body, 0.62f))
        d.c.drawOval(RectF(30f, 116f, 250f, 396f), d.p)
        d.c.drawOval(RectF(470f, 116f, 690f, 396f), d.p)
        d.handheldBody(70f, 96f, 650f, 386f, 64f, body)
        d.slot(360f, 92f, 210f, 14f)
        // The big screen surround with its bevel and the stripes under the logo.
        d.vgrad(118f, 360f, 0xFF34363E.toInt(), 0xFF1A1B20.toInt())
        d.rr(196f, 118f, 524f, 362f, 22f)
        d.stroke(0x40FFFFFF, 2f); d.rr(197f, 119f, 523f, 361f, 22f)
        d.screen(222f, 140f, 498f, 330f, 0xFF15161A.toInt(), 0xFF1F3327.toInt(), 16f)
        d.text("SEGA", 236f, 136f, 15f, 0xFF7FA3E6.toInt(), align = Paint.Align.LEFT, spacing = 0.2f)
        d.text("GAME GEAR", 360f, 352f, 16f, 0xFFE8E8EC.toInt(), italic = true, spacing = 0.12f)
        d.fill(0xFF2357C8.toInt()); d.rr(258f, 342f, 300f, 346f, 2f)
        d.fill(0xFFD3202A.toInt()); d.rr(420f, 342f, 462f, 346f, 2f)
        d.dpad(140f, 236f, 30f)
        d.button(566f, 262f, 30f, 0xFF333A52.toInt()); d.button(626f, 214f, 30f, 0xFF333A52.toInt())
        d.text("1", 566f, 312f, 16f, 0xFF9DA4B8.toInt()); d.text("2", 626f, 264f, 16f, 0xFF9DA4B8.toInt())
        d.fill(0xFF2357C8.toInt()); d.rr(560f, 134f, 612f, 152f, 9f)
        d.text("START", 586f, 172f, 13f, 0xFF9DA4B8.toInt())
        // Speaker holes, bottom left.
        d.fill(0xFF0A0A0C.toInt())
        for (r in 0 until 3) for (k in 0 until 4) d.c.drawCircle(104f + k * 15f + r * 7f, 312f + r * 15f, 4f, d.p)
        d.fill(0xFFE0242C.toInt()); d.c.drawCircle(200f, 140f, 4f, d.p)
    }

    private fun sega32x(d: Pen) {
        val ctx = appContext
        val genesis = ctx?.let { runCatching { BitmapFactory.decodeResource(it.resources, R.drawable.console_genesis, BitmapFactory.Options().apply { inScaled = false }) }.getOrNull() }
        if (genesis != null) {
            d.c.drawBitmap(genesis, null, RectF(0f, 120f, W.toFloat(), 120f + 514f), null)
        } else {
            d.slab(60f, 660f, 30f, 690f, 220f, 470f, 600f, 0xFF1B1D23.toInt())
        }
        // The 32X mushroom standing in the Genesis cartridge slot.
        val cx = W * 0.60f
        val body = 0xFF1C1D22.toInt()
        val slotY = 120f + 157f
        d.vgrad(160f, slotY + 6f, d.shade(body, 0.9f), d.shade(body, 0.6f))
        d.rr(cx - 78f, 150f, cx + 78f, slotY + 6f, 8f)
        d.slab(cx - 140f, cx + 140f, cx - 160f, cx + 160f, 40f, 118f, 186f, body, 18f)
        d.slot(cx, 74f, 230f, 22f)
        d.text("32X", cx - 110f, 164f, 34f, 0xFFE0242C.toInt(), italic = true, align = Paint.Align.LEFT)
        d.text("SUPER", cx + 120f, 162f, 15f, 0xFFB9BCC4.toInt(), align = Paint.Align.RIGHT)
    }

    private fun virtualBoy(d: Pen) {
        val red = 0xFFB3141E.toInt()
        val black = 0xFF17181C.toInt()
        // The bipod stand, with its shoulder clamp.
        d.vgrad(300f, 520f, 0xFF2E2F35.toInt(), 0xFF111216.toInt())
        d.c.drawPath(d.poly(296f, 300f, 332f, 300f, 252f, 520f, 206f, 520f), d.p)
        d.c.drawPath(d.poly(388f, 300f, 424f, 300f, 514f, 520f, 468f, 520f), d.p)
        d.fill(0xFF0B0C0F.toInt()); d.rr(186f, 508f, 272f, 530f, 9f); d.rr(448f, 508f, 534f, 530f, 9f)
        d.vgrad(290f, 330f, 0xFF2A2B30.toInt(), 0xFF101114.toInt()); d.rr(280f, 296f, 440f, 334f, 12f)
        // Rubber eye hood at the back.
        d.vgrad(64f, 150f, 0xFF2A2A2E.toInt(), 0xFF0A0A0C.toInt())
        d.rr(210f, 64f, 510f, 150f, 44f)
        // Visor: a domed red top shell over the black lower half, wider at the front.
        d.slab(130f, 590f, 92f, 628f, 110f, 214f, 318f, red, 30f)
        d.p.shader = RadialGradient(300f, 140f, 260f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        d.c.drawPath(d.roundedQuad(130f, 110f, 590f, 110f, 628f, 214f, 92f, 214f, 30f), d.p)
        d.vgrad(246f, 318f, d.shade(black, 1.4f), black)
        d.rr(92f, 250f, 628f, 318f, 28f)
        d.slot(360f, 112f, 230f, 14f)
        // Focus slider and eye-distance dial on top.
        d.fill(0xFF0E0E10.toInt()); d.rr(180f, 150f, 250f, 164f, 7f)
        d.vgrad(146f, 166f, 0xFF4A4B52.toInt(), 0xFF1A1B1F.toInt()); d.rr(206f, 146f, 226f, 168f, 5f)
        d.button(520f, 158f, 15f, 0xFF2A2B30.toInt())
        // The front grille (the dark lens window) and the badge.
        d.fill(0xFF0A0A0C.toInt()); d.rr(286f, 262f, 434f, 304f, 20f)
        d.stroke(0x30FFFFFF, 2f); d.rr(287f, 263f, 433f, 303f, 20f)
        d.text("VIRTUAL BOY", 140f, 240f, 26f, 0xFFF2F2F2.toInt(), italic = true, align = Paint.Align.LEFT)
        d.text("Nintendo", 580f, 240f, 18f, 0xFFF2D9DA.toInt(), align = Paint.Align.RIGHT, spacing = 0.02f)
    }

    private fun lynx(d: Pen) {
        val body = 0xFF1E1F24.toInt()
        d.handheldBody(30f, 92f, 690f, 340f, 80f, body)
        d.slot(526f, 86f, 120f, 12f)
        d.screen(218f, 118f, 486f, 312f, 0xFF2C2E35.toInt(), 0xFF1E2A33.toInt(), 22f)
        d.dpad(120f, 215f, 32f)
        d.button(590f, 196f, 28f, 0xFF41444D.toInt()); d.button(630f, 254f, 28f, 0xFF41444D.toInt())
        d.text("A", 590f, 242f, 14f, 0xFF9DA4B8.toInt()); d.text("B", 630f, 300f, 14f, 0xFF9DA4B8.toInt())
        d.fill(0xFF33363E.toInt()); d.rr(520f, 290f, 560f, 304f, 7f); d.rr(570f, 300f, 610f, 314f, 7f)
        d.text("LYNX", 352f, 334f, 18f, 0xFFF28C28.toInt())
    }

    private fun neoGeoPocket(d: Pen) {
        val body = 0xFFB9BDC5.toInt()
        d.handheldBody(110f, 96f, 610f, 380f, 90f, body)
        d.slot(360f, 92f, 190f, 14f)
        d.fill(0xFF26282E.toInt()); d.rr(220f, 118f, 500f, 300f, 26f)
        d.screen(244f, 130f, 476f, 280f, 0xFF26282E.toInt(), 0xFF2C3A30.toInt(), 14f)
        d.text("NEOGEO POCKET", 360f, 296f, 14f, 0xFFE3E4E8.toInt())
        // The clicky thumbstick and the A/B buttons.
        d.button(205f, 260f, 38f, 0xFF3A3D45.toInt())
        d.stroke(0x55000000, 2f)
        for (i in 0 until 8) {
            val a = i * Math.PI / 4
            d.c.drawLine(205f + (kotlin.math.cos(a) * 14).toFloat(), 260f + (kotlin.math.sin(a) * 14).toFloat(), 205f + (kotlin.math.cos(a) * 30).toFloat(), 260f + (kotlin.math.sin(a) * 30).toFloat(), d.p)
        }
        d.button(505f, 268f, 22f, 0xFF3A3D45.toInt()); d.button(548f, 234f, 22f, 0xFF3A3D45.toInt())
    }

    private fun wonderSwan(d: Pen) {
        val body = 0xFFE7E8EA.toInt()
        d.handheldBody(70f, 96f, 650f, 330f, 60f, body)
        d.slot(360f, 92f, 200f, 14f)
        d.screen(210f, 118f, 500f, 304f, 0xFF3A3D45.toInt(), 0xFF2E3A33.toInt(), 18f)
        // The X and Y button clusters on the left, A and B on the right.
        for ((x, y) in listOf(150f to 140f, 120f to 166f, 180f to 166f, 150f to 192f)) d.button(x, y, 12f, 0xFF7B7F88.toInt())
        for ((x, y) in listOf(150f to 236f, 120f to 262f, 180f to 262f, 150f to 288f)) d.button(x, y, 12f, 0xFF7B7F88.toInt())
        d.button(560f, 214f, 22f, 0xFF5D616B.toInt()); d.button(600f, 262f, 22f, 0xFF5D616B.toInt())
        d.text("WonderSwan", 355f, 322f, 15f, 0xFF4A4E58.toInt(), italic = true)
    }

    private fun pcEngine(d: Pen) {
        val body = 0xFFEDEDEA.toInt()
        d.slab(150f, 570f, 120f, 600f, 110f, 254f, 370f, body, 18f)
        // Vent grooves across the top and the expansion port at the back.
        d.vents(190f, 530f, 140f, 7, 14f, 0x33000000)
        d.fill(0xFF2A2B30.toInt()); d.rr(260f, 104f, 460f, 118f, 4f)
        // Front HuCard slot with its lock lever.
        d.slot(360f, 254f, 260f, 10f)
        d.fill(0xFF33363E.toInt()); d.rr(500f, 266f, 540f, 300f, 6f)
        d.text("PC Engine", 180f, 340f, 24f, 0xFFE2661D.toInt(), italic = true, align = Paint.Align.LEFT)
        d.fill(0xFF2A2B30.toInt()); d.rr(520f, 320f, 570f, 340f, 4f)
    }

    private fun neoGeoAes(d: Pen) {
        val body = 0xFF17181C.toInt()
        val gold = 0xFFD2AC52.toInt()
        d.slab(60f, 660f, 20f, 700f, 90f, 262f, 390f, body, 16f)
        // The raised plateau around the slot, and vents either side.
        d.vgrad(110f, 220f, d.shade(body, 1.7f), d.shade(body, 1.3f))
        d.c.drawPath(d.roundedQuad(190f, 112f, 530f, 112f, 560f, 214f, 160f, 214f, 12f), d.p)
        d.slot(360f, 172f, 360f, 32f)
        d.vents(80f, 160f, 130f, 6, 16f); d.vents(560f, 640f, 130f, 6, 16f)
        d.text("NEO·GEO", 60f, 250f, 30f, gold, italic = true, align = Paint.Align.LEFT)
        d.text("MAX 330 MEGA", 680f, 300f, 18f, gold, align = Paint.Align.RIGHT)
        d.fill(0xFF0B0C0E.toInt()); d.rr(70f, 300f, 160f, 340f, 6f); d.rr(180f, 300f, 270f, 340f, 6f)
        d.fill(0xFFB6BAC2.toInt()); d.rr(520f, 320f, 560f, 350f, 4f)
    }

    private fun atari2600(d: Pen) {
        val body = 0xFF1B1B1E.toInt()
        d.slab(100f, 620f, 60f, 660f, 110f, 290f, 400f, body, 12f)
        // Ribbed top, the cartridge slot and the row of silver switches.
        d.stroke(0x55000000, 4f)
        for (i in 0 until 9) {
            val y = 196f + i * 9f
            val inset = 40f * (1f - (y - 110f) / 180f)
            d.c.drawLine(80f + inset, y, 640f - inset, y, d.p)
        }
        d.slot(360f, 168f, 240f, 30f)
        for (i in 0 until 6) {
            val x = 140f + i * 88f
            d.fill(0xFF0D0D0F.toInt()); d.rr(x - 20f, 246f, x + 20f, 286f, 5f)
            d.vgrad(248f, 270f, 0xFFF0F1F4.toInt(), 0xFF8E939C.toInt()); d.rr(x - 8f, 244f, x + 8f, 272f, 4f)
        }
        // The woodgrain front panel.
        val wood = RectF(150f, 296f, 570f, 392f)
        d.vgrad(wood.top, wood.bottom, 0xFF8A5A2E.toInt(), 0xFF5E3A1C.toInt())
        d.c.drawRoundRect(wood, 6f, 6f, d.p)
        d.stroke(0x553B220C, 2.5f)
        for (i in 0 until 9) {
            val path = Path()
            val y0 = wood.top + 8f + i * 10f
            path.moveTo(wood.left, y0)
            var x = wood.left
            while (x <= wood.right) { path.lineTo(x, y0 + sin(x / 38f + i).toFloat() * 3f); x += 12f }
            d.c.drawPath(path, d.p)
        }
        d.text("ATARI", 360f, 360f, 24f, 0xFFF0E6D2.toInt(), spacing = 0.3f)
    }

    private fun atari7800(d: Pen) {
        val body = 0xFF1A1B1F.toInt()
        d.slab(110f, 610f, 50f, 670f, 110f, 300f, 390f, body, 16f)
        // Silver stripe across the wedge and the two buttons on the right.
        d.vgrad(300f, 336f, 0xFFDCDFE4.toInt(), 0xFF8F949C.toInt())
        d.rr(50f, 302f, 670f, 334f, 4f)
        d.slot(360f, 168f, 240f, 30f)
        d.vents(130f, 260f, 150f, 6, 16f)
        d.fill(0xFF0C0C0E.toInt()); d.rr(520f, 200f, 600f, 230f, 8f); d.rr(520f, 250f, 600f, 280f, 8f)
        d.text("ATARI 7800", 360f, 372f, 22f, 0xFFE8E8EC.toInt(), spacing = 0.2f)
    }

    private fun colecoVision(d: Pen) {
        val body = 0xFF1A1B1F.toInt()
        d.slab(80f, 640f, 40f, 680f, 100f, 310f, 400f, body, 14f)
        // Brushed-aluminium centre panel with grooves.
        d.vgrad(150f, 300f, 0xFFD5D8DE.toInt(), 0xFF8E939C.toInt())
        d.c.drawPath(d.roundedQuad(250f, 150f, 470f, 150f, 480f, 300f, 240f, 300f, 6f), d.p)
        d.stroke(0x44000000, 2f)
        for (i in 0 until 12) d.c.drawLine(256f, 160f + i * 12f, 474f, 160f + i * 12f, d.p)
        // The two controller bays.
        for (x in listOf(150f, 570f)) {
            d.fill(0xFF0B0C0E.toInt()); d.rr(x - 70f, 130f, x + 70f, 250f, 10f)
            d.fill(0xFF2B2D33.toInt()); d.rr(x - 50f, 150f, x + 50f, 230f, 8f)
            d.button(x, 190f, 18f, 0xFF18191D.toInt())
        }
        d.slot(360f, 140f, 190f, 20f)
        d.text("COLECOVISION", 150f, 370f, 20f, 0xFFE8E8EC.toInt(), align = Paint.Align.LEFT, spacing = 0.15f)
    }

    private fun jaguar(d: Pen) {
        val body = 0xFF141519.toInt()
        // A wide low base with curved sides...
        d.slab(80f, 640f, 30f, 690f, 210f, 330f, 404f, body, 48f)
        // ...a raised hump at the back holding the cartridge slot...
        val hump = Path().apply {
            moveTo(150f, 236f)
            cubicTo(170f, 150f, 250f, 104f, 360f, 104f)
            cubicTo(470f, 104f, 550f, 150f, 570f, 236f)
            close()
        }
        d.vgrad(104f, 236f, d.shade(body, 2.0f), d.shade(body, 1.15f))
        d.c.drawPath(hump, d.p)
        d.p.shader = RadialGradient(300f, 140f, 220f, 0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        d.c.drawPath(hump, d.p)
        d.slot(360f, 150f, 300f, 26f)
        // ...and the rounded nose sweeping down the front.
        d.vgrad(236f, 404f, d.shade(body, 1.5f), d.shade(body, 0.7f))
        d.c.drawPath(d.roundedQuad(250f, 236f, 470f, 236f, 520f, 404f, 200f, 404f, 40f), d.p)
        d.stroke(0x26FFFFFF, 2f)
        d.c.drawLine(268f, 240f, 452f, 240f, d.p)
        // Gloss sweep across the base.
        d.p.shader = LinearGradient(0f, 210f, 0f, 330f, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        d.c.drawPath(d.roundedQuad(80f, 210f, 640f, 210f, 690f, 330f, 30f, 330f, 48f), d.p)
        d.text("JAGUAR", 540f, 300f, 34f, 0xFFD2181F.toInt(), italic = true, align = Paint.Align.LEFT, spacing = 0.02f)
        d.text("64-BIT", 640f, 372f, 16f, 0xFFE8E8EC.toInt(), align = Paint.Align.RIGHT, spacing = 0.2f)
        d.button(120f, 300f, 14f, 0xFF2A2B30.toInt())
        d.fill(0xFFD2181F.toInt()); d.c.drawCircle(160f, 300f, 4f, d.p)
    }

    private fun arcadeCabinet(d: Pen) {
        val side = 0xFF1C1D24.toInt()
        // The left side panel, seen at an angle, with its side art and red trim.
        val sidePanel = d.poly(108f, 52f, 170f, 40f, 160f, 700f, 96f, 690f)
        d.vgrad(40f, 700f, d.shade(side, 0.9f), d.shade(side, 0.5f))
        d.c.drawPath(sidePanel, d.p)
        d.p.shader = LinearGradient(100f, 200f, 160f, 600f, 0xAA2357C8.toInt(), 0x66E0242C, Shader.TileMode.CLAMP)
        d.c.drawPath(d.poly(112f, 220f, 166f, 200f, 162f, 480f, 104f, 520f), d.p)
        d.stroke(0xFFC0242C.toInt(), 5f)
        d.c.drawPath(sidePanel, d.p)
        // Cabinet front.
        d.vgrad(40f, 700f, d.shade(side, 1.3f), d.shade(side, 0.7f))
        d.c.drawPath(d.poly(170f, 40f, 550f, 40f, 560f, 700f, 160f, 700f), d.p)
        d.stroke(0xFFC0242C.toInt(), 4f)
        d.c.drawLine(552f, 44f, 562f, 696f, d.p)
        // Marquee, lit from inside.
        d.vgrad(60f, 150f, 0xFFFFD36A.toInt(), 0xFFE58A1F.toInt())
        d.rr(190f, 60f, 530f, 150f, 8f)
        d.text("ARCADE", 360f, 122f, 46f, 0xFF2A1A08.toInt(), italic = true, spacing = 0.1f)
        d.slot(360f, 52f, 200f, 12f)
        // The screen, glowing.
        d.fill(0xFF0A0A0E.toInt()); d.rr(200f, 170f, 520f, 420f, 12f)
        d.vgrad(190f, 400f, 0xFF253E6B.toInt(), 0xFF0E1830.toInt()); d.rr(220f, 190f, 500f, 400f, 18f)
        d.p.shader = RadialGradient(360f, 295f, 160f, 0x553FA9FF, 0x00000000, Shader.TileMode.CLAMP); d.rr(220f, 190f, 500f, 400f, 18f)
        // Control panel with a ball-top stick and buttons, then the coin door.
        d.vgrad(430f, 500f, 0xFF2D2F38.toInt(), 0xFF15161B.toInt())
        d.c.drawPath(d.poly(180f, 440f, 540f, 440f, 580f, 500f, 140f, 500f), d.p)
        d.fill(0xFF0A0A0C.toInt()); d.rr(244f, 440f, 252f, 470f, 3f)
        d.button(248f, 440f, 15f, 0xFFD0202A.toInt())
        for ((i, col) in listOf(0xFFD0202A.toInt(), 0xFF2357C8.toInt(), 0xFFF1C230.toInt(), 0xFF2FA05A.toInt()).withIndex()) {
            d.button(350f + i * 40f, 470f - (i % 2) * 10f, 12f, col)
        }
        d.fill(0xFF0D0E12.toInt()); d.rr(290f, 560f, 430f, 680f, 6f)
        d.fill(0xFFE0242C.toInt()); d.rr(320f, 590f, 340f, 620f, 3f); d.rr(380f, 590f, 400f, 620f, 3f)
    }
}
