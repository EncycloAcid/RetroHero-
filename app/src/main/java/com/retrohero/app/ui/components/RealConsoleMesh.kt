package com.retrohero.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Real console models for the 3D viewer, exported from the same Blender scenes as the console
 * renders (tools/console3d/mesh/export.py): a decimated triangle mesh with smoothing-split normals,
 * baked per-vertex ambient occlusion and a baked albedo atlas (`assets/console3d/<id>.bin` and
 * `<id>.webp`). Moving parts (disc lids, doors, clamshells) carry their hinge.
 *
 * Binary layout (little endian): "RHM1", nv, nt, nMat, nJoint, nLed (int32), elevation, yaw, minY,
 * maxY (float32); materials (argb u32, role u8, roughness, metallic, coat, emissive f32, textured
 * u8); joints (part u8, pivot xyz f32, open and closed rotation about X in degrees f32); LEDs
 * (xyz f32, argb u32); vertices (position 3 x i16 / 32767, normal 3 x i8 / 127, uv 2 x u16 / 65535,
 * ao u8, part u8); triangles (3 x u16, or u32 when nv > 65535, material u8, part u8).
 */
internal object RealConsoleMesh {
    private val cache = LruCache<String, ConsoleMesh3d>(3)
    private val missing = HashSet<String>()

    fun available(context: Context, console: String): Boolean =
        console !in missing && runCatching { context.assets.list("console3d")?.contains("$console.bin") == true }.getOrDefault(false)

    /** Source models whose faces are wound inconsistently. */
    private val DOUBLE_SIDED = setOf("wii")

    /** Handhelds whose real model lies face up: start the camera higher so the screen is in view. */
    private val FLAT_VIEW = mapOf(
        "ws" to 44f, "ngp" to 44f, "lynx" to 40f, "gg" to 40f, "psvita" to 46f,
        "gw" to 48f, "supervision" to 46f, "pokemini" to 48f,
    )

    fun load(context: Context, console: String, procedural: ConsoleMesh3d?): ConsoleMesh3d? {
        cache.get(console)?.let { return it }
        if (console in missing) return null
        val mesh = runCatching {
            val bytes = context.assets.open("console3d/$console.bin").use { it.readBytes() }
            val tex = context.assets.open("console3d/$console.webp").use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = Bitmap.Config.ARGB_8888 })
            }
            val mask = runCatching {
                context.assets.open("console3d/${console}_mask.png").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false }) }
            }.getOrNull()?.let { m ->
                val px = IntArray(m.width * m.height).also { m.getPixels(it, 0, m.width, 0, 0, m.width, m.height) }
                m.recycle()
                if (tex != null && m.width == tex.width && m.height == tex.height) BooleanArray(px.size) { (px[it] shr 8 and 255) > 127 } else null
            }
            parse(bytes, tex, procedural, stockHueFor(console), mask, console in DOUBLE_SIDED, FLAT_VIEW[console])
        }.getOrNull()
        if (mesh == null) { missing += console; return null }
        cache.put(console, mesh)
        return mesh
    }

    /** Hue of the baked shell colour, for edition repaints (null: a grey, black or white shell). */
    private fun stockHueFor(console: String): Float? = when (console) {
        "gc" -> 246f
        "switch" -> -1f // the coloured Joy-Con, not the black tablet
        "gba" -> 226f
        "3ds" -> 199f
        "gbc" -> 180f
        "vb" -> 355f
        else -> null
    }

    fun parse(bytes: ByteArray, texture: Bitmap?, procedural: ConsoleMesh3d?, stockHue: Float?, shellMask: BooleanArray? = null, doubleSided: Boolean = false, elevation: Float? = null): ConsoleMesh3d {
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = ByteArray(4).also { b.get(it) }
        require(String(magic) == "RHM1") { "not a RetroHero mesh" }
        val nv = b.int; val nt = b.int; val nm = b.int; val nj = b.int; val nl = b.int
        val elev = b.float; val yaw = b.float; val minY = b.float; val maxY = b.float
        val roles = MaterialRole.values()
        val mats = Array(nm) {
            val argb = b.int
            val role = roles.getOrElse(b.get().toInt() and 255) { MaterialRole.PRIMARY_SHELL }
            val rough = b.float; val metal = b.float; val coat = b.float; val emit = b.float
            val textured = b.get().toInt() != 0
            Material3d(argb, role, rough, metal, coat, emit) to textured
        }
        val joints = List(nj) {
            val part = b.get().toInt() and 255
            val px = b.float; val py = b.float; val pz = b.float
            val open = b.float; val closed = b.float
            JointSpec(part, px, py, pz, openRotXDeg = open, closedRotXDeg = closed)
        }
        val leds = List(nl) {
            val x = b.float; val y = b.float; val z = b.float
            LedLight3d(x, y, z, b.int, radius = 0.035f)
        }
        val vx = FloatArray(nv); val vy = FloatArray(nv); val vz = FloatArray(nv)
        val nx = FloatArray(nv); val ny = FloatArray(nv); val nz = FloatArray(nv)
        val u = FloatArray(nv); val v = FloatArray(nv); val ao = FloatArray(nv)
        for (i in 0 until nv) {
            vx[i] = b.short / 32767f; vy[i] = b.short / 32767f; vz[i] = b.short / 32767f
            nx[i] = b.get() / 127f; ny[i] = b.get() / 127f; nz[i] = b.get() / 127f
            u[i] = (b.short.toInt() and 0xFFFF) / 65535f; v[i] = (b.short.toInt() and 0xFFFF) / 65535f
            // Keep crevices readable without crushing the baked colours.
            ao[i] = 0.45f + 0.55f * ((b.get().toInt() and 255) / 255f)
            b.get()
        }
        val wide = nv > 65535
        val ta = IntArray(nt); val tb = IntArray(nt); val tc = IntArray(nt); val tm = IntArray(nt); val tp = IntArray(nt)
        for (t in 0 until nt) {
            if (wide) { ta[t] = b.int; tb[t] = b.int; tc[t] = b.int } else {
                ta[t] = b.short.toInt() and 0xFFFF; tb[t] = b.short.toInt() and 0xFFFF; tc[t] = b.short.toInt() and 0xFFFF
            }
            tm[t] = b.get().toInt() and 255
            tp[t] = b.get().toInt() and 255
        }
        // Keep the app's framing for this console and its lamp colour when the export has none.
        val ledList = if (leds.isNotEmpty()) leds else emptyList()
        return ConsoleMesh3d(
            vx = vx, vy = vy, vz = vz, nx = nx, ny = ny, nz = nz, ao = ao,
            triA = ta, triB = tb, triC = tc, triMat = tm, triPart = tp,
            materials = mats.map { it.first }.toTypedArray(),
            joints = joints,
            decals = emptyList(),
            leds = ledList,
            defaultElevationDeg = elevation ?: procedural?.defaultElevationDeg ?: elev,
            defaultYawDeg = procedural?.defaultYawDeg ?: yaw,
            boundingRadius = 1f,
            minY = minY,
            maxY = maxY,
            u = u, v = v,
            texture = texture,
            matTextured = BooleanArray(nm) { mats[it].second },
            stockHue = stockHue,
            shellMask = shellMask,
            doubleSided = doubleSided,
        )
    }
}
