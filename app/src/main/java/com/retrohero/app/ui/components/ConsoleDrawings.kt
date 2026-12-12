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
 * Consoles RetroHero has no photo of, drawn to look like the real hardware: a three-quarter view
 * from slightly above, like the photos, 720 px wide, on a transparent background. Each is drawn
 * in its stock colours; editions repaint it afterwards (see [ConsoleArt]).
 */
object ConsoleDrawings {
    const val W = 720

    /** Set once so the 32X can be drawn sitting on the Genesis photo. */
    @Volatile var appContext: Context? = null

    val consoles = setOf("sms", "gg", "32x", "vb", "lynx", "ngp", "ws", "pce", "neogeo", "atari2600", "atari7800", "coleco", "jaguar", "arcade")

    fun layout(console: String): DrawnConsoleLayout? = when (console) {
        "sms" -> DrawnConsoleLayout(440, 0.60f, 182f / 440f, 0.115f, 0.80f, 150f, 120f)
        "gg" -> DrawnConsoleLayout(420, 0.50f, 92f / 420f, 0.30f, 0.40f, 112f, 100f)
        "32x" -> DrawnConsoleLayout(634, 0.60f, 74f / 634f, 0.605f, (120f + 0.705f * 514f) / 634f, 150f, 134f)
        "vb" -> DrawnConsoleLayout(540, 0.50f, 112f / 540f, 0.27f, 0.36f, 120f, 120f)
        "lynx" -> DrawnConsoleLayout(380, 0.73f, 86f / 380f, 0.31f, 0.30f, 104f, 96f)
        "ngp" -> DrawnConsoleLayout(420, 0.50f, 92f / 420f, 0.33f, 0.33f, 100f, 90f)
        "ws" -> DrawnConsoleLayout(380, 0.50f, 92f / 380f, 0.28f, 0.32f, 104f, 92f)
        "pce" -> DrawnConsoleLayout(430, 0.50f, 254f / 430f, 0.80f, 0.80f, 96f, 92f)
        "neogeo" -> DrawnConsoleLayout(430, 0.50f, 172f / 430f, 0.12f, 0.78f, 184f, 150f)
        "atari2600" -> DrawnConsoleLayout(450, 0.50f, 168f / 450f, 0.09f, 0.70f, 120f, 132f)
        "atari7800" -> DrawnConsoleLayout(430, 0.50f, 168f / 430f, 0.83f, 0.52f, 120f, 132f)
        "coleco" -> DrawnConsoleLayout(440, 0.72f, 222f / 440f, 0.86f, 0.80f, 120f, 120f)
        "jaguar" -> DrawnConsoleLayout(450, 0.50f, 150f / 450f, 0.20f, 0.74f, 150f, 120f)
        "arcade" -> DrawnConsoleLayout(720, 0.50f, 52f / 720f, 0.50f, 0.14f, 140f, 110f)
        else -> null
    }

    /** Hue of each drawing's stock body colour, or null when the body is neutral. */
    fun stockHue(console: String): Float? = when (console) {
        "vb" -> 355f
        else -> null
    }

    fun render(console: String): Bitmap? {
        val lay = layout(console) ?: return null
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
        return bmp
    }

    // ---------------------------------------------------------------------------------------
    // Drawing helpers
    // ---------------------------------------------------------------------------------------

    private class Pen(val c: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        fun shade(color: Int, f: Float): Int {
            val r = ((color shr 16 and 255) * f).toInt().coerceIn(0, 255)
            val g = ((color shr 8 and 255) * f).toInt().coerceIn(0, 255)
            val b = ((color and 255) * f).toInt().coerceIn(0, 255)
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
            stroke(0x30FFFFFF, 1.5f)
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
        d.handheldBody(50f, 96f, 670f, 390f, 70f, body)
        d.slot(360f, 92f, 210f, 14f)
        d.screen(222f, 130f, 498f, 340f, 0xFF2B2D34.toInt(), 0xFF203328.toInt(), 22f)
        d.text("GAME GEAR", 360f, 368f, 17f, 0xFFE8E8EC.toInt(), italic = true)
        d.dpad(130f, 240f, 30f)
        d.button(560f, 262f, 30f, 0xFF2C3550.toInt()); d.button(626f, 218f, 30f, 0xFF2C3550.toInt())
        d.text("1", 560f, 312f, 16f, 0xFF9DA4B8.toInt()); d.text("2", 626f, 268f, 16f, 0xFF9DA4B8.toInt())
        d.fill(0xFF2357C8.toInt()); d.rr(560f, 140f, 612f, 158f, 9f)
        d.text("START", 586f, 178f, 13f, 0xFF9DA4B8.toInt())
        d.stroke(0x66000000, 3f)
        for (i in 0 until 4) d.c.drawLine(98f + i * 14f, 320f, 120f + i * 14f, 300f, d.p)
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
        // The bipod stand.
        d.vgrad(300f, 520f, 0xFF2A2B30.toInt(), 0xFF111216.toInt())
        d.c.drawPath(d.poly(300f, 300f, 330f, 300f, 250f, 520f, 210f, 520f), d.p)
        d.c.drawPath(d.poly(390f, 300f, 420f, 300f, 510f, 520f, 470f, 520f), d.p)
        d.fill(0xFF0B0C0F.toInt()); d.rr(190f, 510f, 270f, 530f, 8f); d.rr(450f, 510f, 530f, 530f, 8f)
        // Visor: red top shell over a black lower half, with the rubber eye hood at the back.
        d.fill(0xFF0A0A0C.toInt())
        d.rr(220f, 70f, 500f, 150f, 40f)
        d.slab(130f, 590f, 100f, 620f, 110f, 210f, 320f, red, 26f)
        d.vgrad(240f, 320f, d.shade(black, 1.2f), black)
        d.rr(100f, 250f, 620f, 320f, 26f)
        d.slot(360f, 112f, 230f, 14f)
        d.fill(0xFF0C0C0E.toInt()); d.rr(300f, 264f, 420f, 300f, 18f)
        d.text("VIRTUAL BOY", 150f, 238f, 26f, 0xFFF2F2F2.toInt(), italic = true, align = Paint.Align.LEFT)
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
        d.slot(518f, 222f, 200f, 22f)
        d.text("COLECOVISION", 150f, 370f, 20f, 0xFFE8E8EC.toInt(), align = Paint.Align.LEFT, spacing = 0.15f)
    }

    private fun jaguar(d: Pen) {
        val body = 0xFF17181C.toInt()
        // A curvy body: one rounded hump rising from a wide base.
        val outline = Path().apply {
            moveTo(40f, 330f)
            cubicTo(40f, 200f, 160f, 110f, 360f, 110f)
            cubicTo(560f, 110f, 680f, 200f, 680f, 330f)
            lineTo(680f, 380f)
            quadTo(680f, 410f, 650f, 410f)
            lineTo(70f, 410f)
            quadTo(40f, 410f, 40f, 380f)
            close()
        }
        d.vgrad(110f, 410f, d.shade(body, 1.7f), d.shade(body, 0.7f))
        d.c.drawPath(outline, d.p)
        d.p.shader = RadialGradient(300f, 170f, 260f, 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        d.c.drawPath(outline, d.p)
        d.slot(360f, 150f, 300f, 26f)
        d.text("JAGUAR", 90f, 360f, 40f, 0xFFD2181F.toInt(), italic = true, align = Paint.Align.LEFT, spacing = 0.02f)
        d.text("64-BIT", 630f, 360f, 18f, 0xFFE8E8EC.toInt(), align = Paint.Align.RIGHT)
        d.fill(0xFF0A0A0C.toInt()); d.rr(470f, 300f, 600f, 330f, 8f)
    }

    private fun arcadeCabinet(d: Pen) {
        val side = 0xFF1C1D24.toInt()
        // Cabinet sides and front.
        d.vgrad(40f, 700f, d.shade(side, 1.3f), d.shade(side, 0.7f))
        d.c.drawPath(d.poly(170f, 40f, 550f, 40f, 560f, 700f, 160f, 700f), d.p)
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
