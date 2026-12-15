package com.retrohero.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import com.retrohero.app.data.ConsoleEdition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// =================================================================================================
// Real-Time 3D Solid Mesh Engine for RetroHero Consoles
//
// Builds closed, beveled, CAD-proportioned 3D triangle meshes with articulated joints (hinged disc
// lids, motorized trays, cartridge doors, clamshells, rear UMD hatches, kickstands) and rasterizes
// them with a per-pixel Phong + PBR studio Z-buffer, Fresnel reflections, translucent internal PCBs,
// perspective-projected 3D decals, and depth-tested emissive Power LEDs.
// =================================================================================================

internal enum class MaterialRole {
    PRIMARY_SHELL,
    SECONDARY_SHELL,
    DARK_TRIM,
    ACCENT,
    BUTTON,
    METAL,
    CHROME,
    SCREEN_GLASS,
    SCREEN_LCD,
    RUBBER,
    LED,
    CAVITY,
    PCB_BOARD,
    PCB_CHIP,
}

internal data class Material3d(
    val colorArgb: Int,
    val role: MaterialRole = MaterialRole.PRIMARY_SHELL,
    val roughness: Float = 0.42f,
    val metallic: Float = 0.0f,
    val clearcoat: Float = 0.15f,
    val emissive: Float = 0.0f,
    val alpha: Float = 1.0f,
)

internal enum class Axis3d { X, Y, Z }

internal const val PART_BODY = 0
internal const val PART_LID = 1
internal const val PART_TRAY = 2
internal const val PART_SECONDARY_FLAP = 3
internal const val PART_INTERNAL_PCB = 4

/** Articulated transform for a moving sub-mesh (pivot rotation + linear translation). */
internal data class JointSpec(
    val partId: Int,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val pivotZ: Float = 0f,
    val openRotXDeg: Float = 0f,
    val openRotYDeg: Float = 0f,
    val openRotZDeg: Float = 0f,
    val closedRotXDeg: Float = 0f,
    val closedRotYDeg: Float = 0f,
    val closedRotZDeg: Float = 0f,
    val openTransX: Float = 0f,
    val openTransY: Float = 0f,
    val openTransZ: Float = 0f,
)

internal enum class DecalStyle {
    TEXT_ONLY,
    GAMECUBE_JEWEL,
    GC_FACEPLATE_MARKS,
    PS1_BADGE,
    PS2_TOP_LOGO,
    DREAMCAST_SWIRL,
    SATURN_LID_LOGO,
    GENESIS_BADGE,
    SWITCH_LOGO,
    N64_BADGE,
    SNES_RAINBOW,
    US_SNES_LOGO,
    NES_DOOR_LOGO,
    GB_BEZEL_STRIPES,
    DMG_LOGO,
    GBC_BEZEL_LOGO,
    DS_3DS_BAR,
    PSP_FRONT_BAR,
    SCREEN_BOOT,
    PORT_LABEL,
    SERIAL_PLATE,
}

/** 3D surface decal quad attached to a part so it rotates & moves cleanly with lids/doors. */
internal data class Decal3d(
    val tlX: Float, val tlY: Float, val tlZ: Float,
    val trX: Float, val trY: Float, val trZ: Float,
    val brX: Float, val brY: Float, val brZ: Float,
    val blX: Float, val blY: Float, val blZ: Float,
    val nx: Float, val ny: Float, val nz: Float,
    val partId: Int = PART_BODY,
    val text: String = "",
    val subText: String = "",
    val textArgb: Int = 0xFFFFFFFF.toInt(),
    val bgArgb: Int = 0x00000000,
    val accentArgb: Int = 0xFFE53935.toInt(),
    val style: DecalStyle = DecalStyle.TEXT_ONLY,
)

/** World-space emissive LED emitter (automatically hides behind solid geometry via Z-buffer). */
internal data class LedLight3d(
    val x: Float,
    val y: Float,
    val z: Float,
    val colorArgb: Int,
    val radius: Float = 0.035f,
    val partId: Int = PART_BODY,
)

/** Compiled indexed triangle mesh normalized into a consistent studio bounding sphere. */
internal class ConsoleMesh3d(
    val vx: FloatArray,
    val vy: FloatArray,
    val vz: FloatArray,
    val nx: FloatArray,
    val ny: FloatArray,
    val nz: FloatArray,
    val ao: FloatArray,
    val triA: IntArray,
    val triB: IntArray,
    val triC: IntArray,
    val triMat: IntArray,
    val triPart: IntArray,
    val materials: Array<Material3d>,
    val joints: List<JointSpec>,
    val decals: List<Decal3d>,
    val leds: List<LedLight3d>,
    val defaultElevationDeg: Float,
    val defaultYawDeg: Float,
    val boundingRadius: Float,
    val minY: Float,
    val maxY: Float,
    /** Real models: per-vertex texture coordinates into [texture], a baked albedo atlas. */
    val u: FloatArray? = null,
    val v: FloatArray? = null,
    val texture: Bitmap? = null,
    /** Per material: colour comes from [texture] (false: from the material, e.g. metal). */
    val matTextured: BooleanArray? = null,
    /** Hue of the texture's stock shell colour for edition repaints (null: neutral shell). */
    val stockHue: Float? = null,
    /** Per texel of [texture]: part of the plastic shell (editions repaint only these). */
    val shellMask: BooleanArray? = null,
    /** Draw back faces too (source models with mixed winding). */
    val doubleSided: Boolean = false,
) {
    val vertexCount: Int get() = vx.size
    val triCount: Int get() = triA.size

    /** Each vertex's articulated part (a vertex belongs to one part only). Worked out once. */
    val vertexPart: IntArray by lazy {
        val out = IntArray(vertexCount)
        for (t in 0 until triCount) {
            val p = triPart[t]
            if (p != PART_BODY) { out[triA[t]] = p; out[triB[t]] = p; out[triC[t]] = p }
        }
        out
    }

    /** A power LED that pulses: the only thing that changes while the view itself is still. */
    val hasPulsingLed: Boolean by lazy { leds.isNotEmpty() || materials.any { it.role == MaterialRole.LED } }
}

/**
 * Blender-inspired CAD mesh builder. Builds closed, beveled 3D solids in real-world centimetres
 * (Y-up, +Z toward viewer front, +X right), then normalizes scale & centers the model for the
 * studio camera while preserving exact aspect proportions and joint pivots.
 */
internal class ConsoleMeshBuilder {
    private val vx = FloatList(2048)
    private val vy = FloatList(2048)
    private val vz = FloatList(2048)
    private val nx = FloatList(2048)
    private val ny = FloatList(2048)
    private val nz = FloatList(2048)
    private val ao = FloatList(2048)

    private val triA = IntList(4096)
    private val triB = IntList(4096)
    private val triC = IntList(4096)
    private val triMat = IntList(4096)
    private val triPart = IntList(4096)

    private val materials = ArrayList<Material3d>(24)
    private val joints = ArrayList<JointSpec>(4)
    private val decals = ArrayList<Decal3d>(12)
    private val leds = ArrayList<LedLight3d>(4)

    fun mat(
        hexArgb: Long,
        role: MaterialRole = MaterialRole.PRIMARY_SHELL,
        roughness: Float = 0.42f,
        metallic: Float = 0.0f,
        clearcoat: Float = 0.15f,
        emissive: Float = 0.0f,
    ): Int {
        val idx = materials.size
        materials.add(Material3d(hexArgb.toInt(), role, roughness, metallic, clearcoat, emissive))
        return idx
    }

    fun addJoint(joint: JointSpec) {
        joints.add(joint)
    }

    fun addDecal(decal: Decal3d) {
        decals.add(decal)
    }

    fun addLed(x: Float, y: Float, z: Float, colorArgb: Long, radius: Float = 0.35f, part: Int = PART_BODY) {
        leds.add(LedLight3d(x, y, z, colorArgb.toInt(), radius, part))
    }

    private fun vtx(
        x: Float, y: Float, z: Float,
        nnx: Float, nny: Float, nnz: Float,
        occlusion: Float = 1f,
    ): Int {
        val i = vx.size
        val len = sqrt(nnx * nnx + nny * nny + nnz * nnz).coerceAtLeast(1e-6f)
        vx.add(x); vy.add(y); vz.add(z)
        nx.add(nnx / len); ny.add(nny / len); nz.add(nnz / len)
        ao.add(occlusion)
        return i
    }

    private fun tri(a: Int, b: Int, c: Int, mat: Int, part: Int) {
        triA.add(a); triB.add(b); triC.add(c)
        triMat.add(mat); triPart.add(part)
    }

    /** Adds a flat or smooth quad (CCW winding when viewed from outside along normal). */
    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val wx = x3 - x0; val wy = y3 - y0; val wz = z3 - z0
        val fnx = uy * wz - uz * wy
        val fny = uz * wx - ux * wz
        val fnz = ux * wy - uy * wx
        val a = vtx(x0, y0, z0, fnx, fny, fnz, occlusion)
        val b = vtx(x1, y1, z1, fnx, fny, fnz, occlusion)
        val c = vtx(x2, y2, z2, fnx, fny, fnz, occlusion)
        val d = vtx(x3, y3, z3, fnx, fny, fnz, occlusion)
        tri(a, b, c, mat, part)
        tri(a, c, d, mat, part)
    }

    private fun addSmoothQuad(
        x0: Float, y0: Float, z0: Float, nx0: Float, ny0: Float, nz0: Float,
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float,
        mat: Int,
        part: Int,
        occlusion: Float,
    ) {
        val a = vtx(x0, y0, z0, nx0, ny0, nz0, occlusion)
        val b = vtx(x1, y1, z1, nx1, ny1, nz1, occlusion)
        val c = vtx(x2, y2, z2, nx2, ny2, nz2, occlusion)
        val d = vtx(x3, y3, z3, nx3, ny3, nz3, occlusion)
        tri(a, b, c, mat, part)
        tri(a, c, d, mat, part)
    }

    /** Fast axis-aligned solid box (for small buttons, slots, pins, louvers). */
    fun addBox(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val x0 = cx - w * 0.5f; val x1 = cx + w * 0.5f
        val y0 = cy - h * 0.5f; val y1 = cy + h * 0.5f
        val z0 = cz - d * 0.5f; val z1 = cz + d * 0.5f
        // Front (+Z), Back (-Z), Right (+X), Left (-X), Top (+Y), Bottom (-Y)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, mat, part, occlusion)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, mat, part, occlusion)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, mat, part, occlusion)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, mat, part, occlusion)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, mat, part, occlusion)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, mat, part, occlusion * 0.85f)
    }

    /**
     * True 26-face chamfered / beveled 3D solid (like Blender's Bevel modifier!).
     * Smoothly interpolated normals along the 12 edge chamfers & 8 corner facets catch crisp
     * studio key & rim specular highlights on every single hardware edge!
     */
    fun addBeveledBox(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        bevel: Float,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val b = min(bevel, min(w, min(h, d)) * 0.36f)
        if (b <= 1e-4f) {
            addBox(cx, cy, cz, w, h, d, mat, part, occlusion)
            return
        }
        val hw = w * 0.5f; val hh = h * 0.5f; val hd = d * 0.5f
        val iw = hw - b; val ih = hh - b; val id = hd - b
        val k = 0.70710677f
        val c3 = 0.57735026f

        // Helper for world coords
        fun px(dx: Float) = cx + dx
        fun py(dy: Float) = cy + dy
        fun pz(dz: Float) = cz + dz

        // 6 main core faces (flat normals for razor-clean crisp reflections)
        addQuad(px(-iw), py(-ih), pz(hd), px(iw), py(-ih), pz(hd), px(iw), py(ih), pz(hd), px(-iw), py(ih), pz(hd), mat, part, occlusion) // +Z
        addQuad(px(iw), py(-ih), pz(-hd), px(-iw), py(-ih), pz(-hd), px(-iw), py(ih), pz(-hd), px(iw), py(ih), pz(-hd), mat, part, occlusion) // -Z
        addQuad(px(hw), py(-ih), pz(id), px(hw), py(-ih), pz(-id), px(hw), py(ih), pz(-id), px(hw), py(ih), pz(id), mat, part, occlusion) // +X
        addQuad(px(-hw), py(-ih), pz(-id), px(-hw), py(-ih), pz(id), px(-hw), py(ih), pz(id), px(-hw), py(ih), pz(-id), mat, part, occlusion) // -X
        addQuad(px(-iw), py(hh), pz(id), px(iw), py(hh), pz(id), px(iw), py(hh), pz(-id), px(-iw), py(hh), pz(-id), mat, part, occlusion) // +Y
        addQuad(px(-iw), py(-hh), pz(-id), px(iw), py(-hh), pz(-id), px(iw), py(-hh), pz(id), px(-iw), py(-hh), pz(id), mat, part, occlusion * 0.84f) // -Y

        // 12 beveled edge strips with smooth blended normals across the chamfer!
        // Top 4 edges
        addSmoothQuad(
            px(-iw), py(ih), pz(hd), 0f, k * 0.45f, k * 0.9f,
            px(iw), py(ih), pz(hd), 0f, k * 0.45f, k * 0.9f,
            px(iw), py(hh), pz(id), 0f, k * 0.9f, k * 0.45f,
            px(-iw), py(hh), pz(id), 0f, k * 0.9f, k * 0.45f,
            mat, part, occlusion,
        )
        addSmoothQuad(
            px(iw), py(ih), pz(-hd), 0f, k * 0.45f, -k * 0.9f,
            px(-iw), py(ih), pz(-hd), 0f, k * 0.45f, -k * 0.9f,
            px(-iw), py(hh), pz(-id), 0f, k * 0.9f, -k * 0.45f,
            px(iw), py(hh), pz(-id), 0f, k * 0.9f, -k * 0.45f,
            mat, part, occlusion,
        )
        addSmoothQuad(
            px(hw), py(ih), pz(id), k * 0.9f, k * 0.45f, 0f,
            px(hw), py(ih), pz(-id), k * 0.9f, k * 0.45f, 0f,
            px(iw), py(hh), pz(-id), k * 0.45f, k * 0.9f, 0f,
            px(iw), py(hh), pz(id), k * 0.45f, k * 0.9f, 0f,
            mat, part, occlusion,
        )
        addSmoothQuad(
            px(-hw), py(ih), pz(-id), -k * 0.9f, k * 0.45f, 0f,
            px(-hw), py(ih), pz(id), -k * 0.9f, k * 0.45f, 0f,
            px(-iw), py(hh), pz(id), -k * 0.45f, k * 0.9f, 0f,
            px(-iw), py(hh), pz(-id), -k * 0.45f, k * 0.9f, 0f,
            mat, part, occlusion,
        )

        // Bottom 4 edges
        val bAo = occlusion * 0.9f
        addSmoothQuad(
            px(-iw), py(-hh), pz(id), 0f, -k * 0.9f, k * 0.45f,
            px(iw), py(-hh), pz(id), 0f, -k * 0.9f, k * 0.45f,
            px(iw), py(-ih), pz(hd), 0f, -k * 0.45f, k * 0.9f,
            px(-iw), py(-ih), pz(hd), 0f, -k * 0.45f, k * 0.9f,
            mat, part, bAo,
        )
        addSmoothQuad(
            px(iw), py(-hh), pz(-id), 0f, -k * 0.9f, -k * 0.45f,
            px(-iw), py(-hh), pz(-id), 0f, -k * 0.9f, -k * 0.45f,
            px(-iw), py(-ih), pz(-hd), 0f, -k * 0.45f, -k * 0.9f,
            px(iw), py(-ih), pz(-hd), 0f, -k * 0.45f, -k * 0.9f,
            mat, part, bAo,
        )
        addSmoothQuad(
            px(iw), py(-hh), pz(id), k * 0.45f, -k * 0.9f, 0f,
            px(iw), py(-hh), pz(-id), k * 0.45f, -k * 0.9f, 0f,
            px(hw), py(-ih), pz(-id), k * 0.9f, -k * 0.45f, 0f,
            px(hw), py(-ih), pz(id), k * 0.9f, -k * 0.45f, 0f,
            mat, part, bAo,
        )
        addSmoothQuad(
            px(-iw), py(-hh), pz(-id), -k * 0.45f, -k * 0.9f, 0f,
            px(-iw), py(-hh), pz(id), -k * 0.45f, -k * 0.9f, 0f,
            px(-hw), py(-ih), pz(id), -k * 0.9f, -k * 0.45f, 0f,
            px(-hw), py(-ih), pz(-id), -k * 0.9f, -k * 0.45f, 0f,
            mat, part, bAo,
        )

        // 4 vertical edges
        addSmoothQuad(
            px(iw), py(-ih), pz(hd), k * 0.45f, 0f, k * 0.9f,
            px(hw), py(-ih), pz(id), k * 0.9f, 0f, k * 0.45f,
            px(hw), py(ih), pz(id), k * 0.9f, 0f, k * 0.45f,
            px(iw), py(ih), pz(hd), k * 0.45f, 0f, k * 0.9f,
            mat, part, occlusion,
        )
        addSmoothQuad(
            px(-hw), py(-ih), pz(id), -k * 0.9f, 0f, k * 0.45f,
            px(-iw), py(-ih), pz(hd), -k * 0.45f, 0f, k * 0.9f,
            px(-iw), py(ih), pz(hd), -k * 0.45f, 0f, k * 0.9f,
            px(-hw), py(ih), pz(id), -k * 0.9f, 0f, k * 0.45f,
            mat, part, occlusion,
        )
        addSmoothQuad(
            px(hw), py(-ih), pz(-id), k * 0.9f, 0f, -k * 0.45f,
            px(iw), py(-ih), pz(-hd), k * 0.45f, 0f, -k * 0.9f,
            px(iw), py(ih), pz(-hd), k * 0.45f, 0f, -k * 0.9f,
            px(hw), py(ih), pz(-id), k * 0.9f, 0f, -k * 0.45f,
            mat, part, occlusion,
        )
        addSmoothQuad(
            px(-iw), py(-ih), pz(-hd), -k * 0.45f, 0f, -k * 0.9f,
            px(-hw), py(-ih), pz(-id), -k * 0.9f, 0f, -k * 0.45f,
            px(-hw), py(ih), pz(-id), -k * 0.9f, 0f, -k * 0.45f,
            px(-iw), py(ih), pz(-hd), -k * 0.45f, 0f, -k * 0.9f,
            mat, part, occlusion,
        )

        // 8 triangular corner chamfers
        for (sx in intArrayOf(-1, 1)) {
            for (sy in intArrayOf(-1, 1)) {
                for (sz in intArrayOf(-1, 1)) {
                    val pX = vtx(px(sx * hw), py(sy * ih), pz(sz * id), sx * c3, sy * c3, sz * c3, occlusion)
                    val pY = vtx(px(sx * iw), py(sy * hh), pz(sz * id), sx * c3, sy * c3, sz * c3, occlusion)
                    val pZ = vtx(px(sx * iw), py(sy * ih), pz(sz * hd), sx * c3, sy * c3, sz * c3, occlusion)
                    if (sx * sy * sz > 0) {
                        tri(pX, pY, pZ, mat, part)
                    } else {
                        tri(pX, pZ, pY, mat, part)
                    }
                }
            }
        }
    }

    /** Sloped frustum / trapezoid box (NES lower tapered shell, slanted plinths, Wii wedges). */
    fun addTrapezoidBox(
        cx: Float, cy: Float, cz: Float,
        wBot: Float, dBot: Float,
        wTop: Float, dTop: Float,
        h: Float,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val y0 = cy - h * 0.5f; val y1 = cy + h * 0.5f
        val bx0 = cx - wBot * 0.5f; val bx1 = cx + wBot * 0.5f
        val bz0 = cz - dBot * 0.5f; val bz1 = cz + dBot * 0.5f
        val tx0 = cx - wTop * 0.5f; val tx1 = cx + wTop * 0.5f
        val tz0 = cz - dTop * 0.5f; val tz1 = cz + dTop * 0.5f

        addQuad(bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, mat, part, occlusion) // +Z
        addQuad(bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, mat, part, occlusion) // -Z
        addQuad(bx1, y0, bz1, bx1, y0, bz0, tx1, y1, tz0, tx1, y1, tz1, mat, part, occlusion) // +X
        addQuad(bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, tx0, y1, tz0, mat, part, occlusion) // -X
        addQuad(tx0, y1, tz1, tx1, y1, tz1, tx1, y1, tz0, tx0, y1, tz0, mat, part, occlusion) // +Y
        addQuad(bx0, y0, bz0, bx1, y0, bz0, bx1, y0, bz1, bx0, y0, bz1, mat, part, occlusion * 0.84f) // -Y
    }

    /**
     * Extrudes an arbitrary 2D CCW polygon `(u, v)` along [axis] with beveled front & back rims
     * and smooth perimeter normals. Used for Game Boy rounded corner, GBA curved body, SNES
     * rounded shoulders, PSP candybar pill, Switch Joy-Cons, N64 body, and Dreamcast chassis!
     */
    fun addExtrudedPolygon(
        pts2D: List<Pair<Float, Float>>,
        depth: Float,
        cx: Float, cy: Float, cz: Float,
        axis: Axis3d,
        bevel: Float = 0f,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val n = pts2D.size
        if (n < 3) return
        val halfD = depth * 0.5f
        val b = min(bevel, halfD * 0.45f)

        // Centroid for inward bevel shrinking & cap fan
        var cu = 0f; var cv = 0f
        for (p in pts2D) { cu += p.first; cv += p.second }
        cu /= n; cv /= n

        // Compute smooth outward 2D normals for each vertex
        val nu = FloatArray(n)
        val nv = FloatArray(n)
        for (i in 0 until n) {
            val prev = pts2D[(i - 1 + n) % n]
            val curr = pts2D[i]
            val next = pts2D[(i + 1) % n]
            val e1u = curr.first - prev.first; val e1v = curr.second - prev.second
            val l1 = sqrt(e1u * e1u + e1v * e1v).coerceAtLeast(1e-5f)
            val n1u = e1v / l1; val n1v = -e1u / l1
            val e2u = next.first - curr.first; val e2v = next.second - curr.second
            val l2 = sqrt(e2u * e2u + e2v * e2v).coerceAtLeast(1e-5f)
            val n2u = e2v / l2; val n2v = -e2u / l2
            val su = n1u + n2u; val sv = n1v + n2v
            val sl = sqrt(su * su + sv * sv).coerceAtLeast(1e-5f)
            nu[i] = su / sl; nv[i] = sv / sl
        }

        // Map local (u, v, w) to world (x, y, z) where w runs along extrusion axis
        fun toWorld(u: Float, v: Float, w: Float): FloatArray = when (axis) {
            Axis3d.Z -> floatArrayOf(cx + u, cy + v, cz + w)
            Axis3d.Y -> floatArrayOf(cx + u, cy + w, cz - v)
            Axis3d.X -> floatArrayOf(cx + w, cy + v, cz - u)
        }
        fun toNormal(dnU: Float, dnV: Float, dnW: Float): FloatArray = when (axis) {
            Axis3d.Z -> floatArrayOf(dnU, dnV, dnW)
            Axis3d.Y -> floatArrayOf(dnU, dnW, -dnV)
            Axis3d.X -> floatArrayOf(dnW, dnV, -dnU)
        }

        val innerPts = Array(n) { i ->
            val p = pts2D[i]
            if (b > 1e-4f) (p.first - nu[i] * b) to (p.second - nv[i] * b) else p
        }

        val wBack = -halfD
        val wBackIn = -halfD + b
        val wFrontIn = halfD - b
        val wFront = halfD

        // Front cap (+w)
        val fn = toNormal(0f, 0f, 1f)
        val fc = toWorld(cu, cv, wFront)
        val fCenter = vtx(fc[0], fc[1], fc[2], fn[0], fn[1], fn[2], occlusion)
        val fRing = IntArray(n) { i ->
            val p = toWorld(innerPts[i].first, innerPts[i].second, wFront)
            vtx(p[0], p[1], p[2], fn[0], fn[1], fn[2], occlusion)
        }
        for (i in 0 until n) {
            tri(fCenter, fRing[i], fRing[(i + 1) % n], mat, part)
        }

        // Back cap (-w)
        val bn = toNormal(0f, 0f, -1f)
        val bc = toWorld(cu, cv, wBack)
        val bCenter = vtx(bc[0], bc[1], bc[2], bn[0], bn[1], bn[2], occlusion * 0.9f)
        val bRing = IntArray(n) { i ->
            val p = toWorld(innerPts[i].first, innerPts[i].second, wBack)
            vtx(p[0], p[1], p[2], bn[0], bn[1], bn[2], occlusion * 0.9f)
        }
        for (i in 0 until n) {
            tri(bCenter, bRing[(i + 1) % n], bRing[i], mat, part)
        }

        // Side wall rings (with optional front & back chamfer bevel bands)
        val outerFront = IntArray(n)
        val outerBack = IntArray(n)
        for (i in 0 until n) {
            val p = pts2D[i]
            val sn = toNormal(nu[i], nv[i], 0f)
            val pf = toWorld(p.first, p.second, wFrontIn)
            val pb = toWorld(p.first, p.second, wBackIn)
            outerFront[i] = vtx(pf[0], pf[1], pf[2], sn[0], sn[1], sn[2], occlusion)
            outerBack[i] = vtx(pb[0], pb[1], pb[2], sn[0], sn[1], sn[2], occlusion * 0.94f)
        }
        for (i in 0 until n) {
            val j = (i + 1) % n
            tri(outerBack[i], outerBack[j], outerFront[j], mat, part)
            tri(outerBack[i], outerFront[j], outerFront[i], mat, part)
        }

        if (b > 1e-4f) {
            // Front bevel band
            val bfIn = IntArray(n)
            val bfOut = IntArray(n)
            val bbIn = IntArray(n)
            val bbOut = IntArray(n)
            for (i in 0 until n) {
                val nfi = toNormal(nu[i] * 0.45f, nv[i] * 0.45f, 0.89f)
                val nfo = toNormal(nu[i] * 0.89f, nv[i] * 0.89f, 0.45f)
                val pfi = toWorld(innerPts[i].first, innerPts[i].second, wFront)
                val pfo = toWorld(pts2D[i].first, pts2D[i].second, wFrontIn)
                bfIn[i] = vtx(pfi[0], pfi[1], pfi[2], nfi[0], nfi[1], nfi[2], occlusion)
                bfOut[i] = vtx(pfo[0], pfo[1], pfo[2], nfo[0], nfo[1], nfo[2], occlusion)

                val nbi = toNormal(nu[i] * 0.45f, nv[i] * 0.45f, -0.89f)
                val nbo = toNormal(nu[i] * 0.89f, nv[i] * 0.89f, -0.45f)
                val pbi = toWorld(innerPts[i].first, innerPts[i].second, wBack)
                val pbo = toWorld(pts2D[i].first, pts2D[i].second, wBackIn)
                bbIn[i] = vtx(pbi[0], pbi[1], pbi[2], nbi[0], nbi[1], nbi[2], occlusion * 0.92f)
                bbOut[i] = vtx(pbo[0], pbo[1], pbo[2], nbo[0], nbo[1], nbo[2], occlusion * 0.92f)
            }
            for (i in 0 until n) {
                val j = (i + 1) % n
                tri(bfOut[i], bfOut[j], bfIn[j], mat, part)
                tri(bfOut[i], bfIn[j], bfIn[i], mat, part)
                tri(bbIn[i], bbIn[j], bbOut[j], mat, part)
                tri(bbIn[i], bbOut[j], bbOut[i], mat, part)
            }
        }
    }

    /** Smooth 3D cylinder with optional beveled rims (buttons, disc lids, sockets, spindles, sticks). */
    fun addCylinder(
        cx: Float, cy: Float, cz: Float,
        radius: Float,
        height: Float,
        axis: Axis3d = Axis3d.Y,
        segs: Int = 24,
        bevel: Float = 0f,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val pts = ArrayList<Pair<Float, Float>>(segs)
        for (i in 0 until segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            pts.add((cos(a) * radius) to (sin(a) * radius))
        }
        addExtrudedPolygon(pts, height, cx, cy, cz, axis, bevel, mat, part, occlusion)
    }

    /** Hollow 3D cylindrical ring (PSP chrome UMD ring, Genesis red dome ring, disc well rim). */
    fun addRing(
        cx: Float, cy: Float, cz: Float,
        outerR: Float,
        innerR: Float,
        height: Float,
        axis: Axis3d = Axis3d.Y,
        segs: Int = 28,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val halfH = height * 0.5f
        fun toWorld(u: Float, v: Float, w: Float): FloatArray = when (axis) {
            Axis3d.Z -> floatArrayOf(cx + u, cy + v, cz + w)
            Axis3d.Y -> floatArrayOf(cx + u, cy + w, cz - v)
            Axis3d.X -> floatArrayOf(cx + w, cy + v, cz - u)
        }
        fun toNorm(du: Float, dv: Float, dw: Float): FloatArray = when (axis) {
            Axis3d.Z -> floatArrayOf(du, dv, dw)
            Axis3d.Y -> floatArrayOf(du, dw, -dv)
            Axis3d.X -> floatArrayOf(dw, dv, -du)
        }

        val fn = toNorm(0f, 0f, 1f)
        val bn = toNorm(0f, 0f, -1f)
        for (i in 0 until segs) {
            val a0 = (2.0 * PI * i / segs).toFloat()
            val a1 = (2.0 * PI * ((i + 1) % segs) / segs).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            // Outer wall
            val of0 = toWorld(c0 * outerR, s0 * outerR, halfH)
            val of1 = toWorld(c1 * outerR, s1 * outerR, halfH)
            val ob0 = toWorld(c0 * outerR, s0 * outerR, -halfH)
            val ob1 = toWorld(c1 * outerR, s1 * outerR, -halfH)
            val on0 = toNorm(c0, s0, 0f); val on1 = toNorm(c1, s1, 0f)
            addSmoothQuad(
                ob0[0], ob0[1], ob0[2], on0[0], on0[1], on0[2],
                ob1[0], ob1[1], ob1[2], on1[0], on1[1], on1[2],
                of1[0], of1[1], of1[2], on1[0], on1[1], on1[2],
                of0[0], of0[1], of0[2], on0[0], on0[1], on0[2],
                mat, part, occlusion,
            )

            // Inner wall (normals point INWARD)
            val if0 = toWorld(c0 * innerR, s0 * innerR, halfH)
            val if1 = toWorld(c1 * innerR, s1 * innerR, halfH)
            val ib0 = toWorld(c0 * innerR, s0 * innerR, -halfH)
            val ib1 = toWorld(c1 * innerR, s1 * innerR, -halfH)
            val in0 = toNorm(-c0, -s0, 0f); val in1 = toNorm(-c1, -s1, 0f)
            addSmoothQuad(
                ib1[0], ib1[1], ib1[2], in1[0], in1[1], in1[2],
                ib0[0], ib0[1], ib0[2], in0[0], in0[1], in0[2],
                if0[0], if0[1], if0[2], in0[0], in0[1], in0[2],
                if1[0], if1[1], if1[2], in1[0], in1[1], in1[2],
                mat, part, occlusion * 0.82f,
            )

            // Front & back annular caps
            addSmoothQuad(
                if0[0], if0[1], if0[2], fn[0], fn[1], fn[2],
                of0[0], of0[1], of0[2], fn[0], fn[1], fn[2],
                of1[0], of1[1], of1[2], fn[0], fn[1], fn[2],
                if1[0], if1[1], if1[2], fn[0], fn[1], fn[2],
                mat, part, occlusion,
            )
            addSmoothQuad(
                ob0[0], ob0[1], ob0[2], bn[0], bn[1], bn[2],
                ib0[0], ib0[1], ib0[2], bn[0], bn[1], bn[2],
                ib1[0], ib1[1], ib1[2], bn[0], bn[1], bn[2],
                ob1[0], ob1[1], ob1[2], bn[0], bn[1], bn[2],
                mat, part, occlusion * 0.9f,
            )
        }
    }

    /** Complete 3D optical disc drive bay: recessed dark circular well, floor, metallic spindle hub, laser rail & blue lens. */
    fun addOpticalDiscBay(
        cx: Float, topY: Float, cz: Float,
        radius: Float,
        depth: Float,
        wallMat: Int,
        floorMat: Int,
        metalMat: Int,
        lensMat: Int,
        part: Int = PART_BODY,
    ) {
        // Raised dark bezel ring + crisp recessed optical well floor sitting cleanly above topY
        addRing(cx, topY + 0.14f, cz, radius * 1.05f, radius * 0.92f, 0.30f, Axis3d.Y, 32, wallMat, part, 0.78f)
        addCylinder(cx, topY + 0.04f, cz, radius * 0.96f, 0.10f, Axis3d.Y, 32, 0f, floorMat, part, 0.72f)
        // Stepped inner platter track + brushed-metal spindle motor hub + 3 chrome clamp bearings
        addRing(cx, topY + 0.09f, cz, radius * 0.86f, radius * 0.78f, 0.06f, Axis3d.Y, 28, wallMat, part, 0.82f)
        addCylinder(cx, topY + 0.14f, cz, radius * 0.26f, 0.16f, Axis3d.Y, 22, 0.03f, wallMat, part, 0.90f)
        addCylinder(cx, topY + 0.24f, cz, radius * 0.15f, 0.24f, Axis3d.Y, 18, 0.04f, metalMat, part, 1.0f)
        // Diagonal laser sled channel, dual chrome guide rails, & glowing blue optical pickup lens!
        addBox(cx + radius * 0.42f, topY + 0.12f, cz + radius * 0.16f, radius * 0.56f, 0.10f, radius * 0.26f, wallMat, part, 0.84f)
        addBox(cx + radius * 0.42f, topY + 0.16f, cz + radius * 0.08f, radius * 0.50f, 0.05f, 0.07f, metalMat, part, 0.96f)
        addBox(cx + radius * 0.42f, topY + 0.16f, cz + radius * 0.24f, radius * 0.50f, 0.05f, 0.07f, metalMat, part, 0.96f)
        addCylinder(cx + radius * 0.38f, topY + 0.20f, cz + radius * 0.16f, radius * 0.10f, 0.12f, Axis3d.Y, 14, 0.02f, lensMat, part, 1.0f)
    }

    /** Real 3D extruded cross D-pad with beveled arms and central pivot dimple. */
    fun addDPad(
        cx: Float, cy: Float, cz: Float,
        armLen: Float,
        armThick: Float,
        depth: Float,
        mat: Int,
        part: Int = PART_BODY,
    ) {
        addBeveledBox(cx, cy, cz, armLen, armThick, depth, depth * 0.22f, mat, part)
        addBeveledBox(cx, cy, cz, armThick, armLen, depth, depth * 0.22f, mat, part)
    }

    /** Real 3D internal motherboard PCB with CPU/GPU QFP chips, capacitors & gold headers for translucent shells! */
    fun addInternalPcb(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
    ) {
        val pcbGreen = mat(0xFF288E50, MaterialRole.PCB_BOARD, roughness = 0.40f, clearcoat = 0.28f)
        val icBlack = mat(0xFF1A1C22, MaterialRole.PCB_CHIP, roughness = 0.34f)
        val capSilver = mat(0xFFD6DCE6, MaterialRole.METAL, roughness = 0.20f, metallic = 0.88f)
        val goldPin = mat(0xFFE6BE50, MaterialRole.METAL, roughness = 0.24f, metallic = 0.88f)

        val thick = min(h * 0.20f, 0.38f).coerceAtLeast(0.18f)
        addBox(cx, cy, cz, w * 0.84f, thick, d * 0.80f, pcbGreen, PART_INTERNAL_PCB, 0.95f)
        // Main CPU / GPU QFP chips
        addBeveledBox(cx - w * 0.16f, cy + thick * 0.95f, cz - d * 0.08f, w * 0.22f, thick * 1.15f, d * 0.22f, 0.04f, icBlack, PART_INTERNAL_PCB)
        addBeveledBox(cx + w * 0.17f, cy + thick * 0.85f, cz + d * 0.10f, w * 0.18f, thick * 0.95f, d * 0.18f, 0.04f, icBlack, PART_INTERNAL_PCB)
        addBeveledBox(cx - w * 0.20f, cy + thick * 0.75f, cz + d * 0.20f, w * 0.14f, thick * 0.75f, d * 0.10f, 0.03f, icBlack, PART_INTERNAL_PCB)
        // Electrolytic cylindrical capacitors
        addCylinder(cx + w * 0.30f, cy + thick * 1.4f, cz - d * 0.20f, min(w, d) * 0.060f, thick * 2.2f, Axis3d.Y, 12, 0.02f, capSilver, PART_INTERNAL_PCB)
        addCylinder(cx + w * 0.22f, cy + thick * 1.4f, cz - d * 0.22f, min(w, d) * 0.050f, thick * 1.9f, Axis3d.Y, 12, 0.02f, capSilver, PART_INTERNAL_PCB)
        // Gold bus trace strip & connector edge
        addBox(cx, cy + thick * 0.58f, cz - d * 0.32f, w * 0.58f, 0.10f, d * 0.10f, goldPin, PART_INTERNAL_PCB)
    }

    /** Real 3D rear I/O port cluster (DC IN, RCA yellow/red/white, AV MULTI, RF, HDMI/USB) on the -Z rear face. */
    fun addRearIoCluster(
        cx: Float, cy: Float, rearZ: Float,
        spanW: Float,
        portH: Float,
        includeRca: Boolean = true,
        includeFan: Boolean = false,
        part: Int = PART_BODY,
    ) {
        val bayDark = mat(0xFF14151A, MaterialRole.CAVITY, roughness = 0.85f)
        val metal = mat(0xFFA9B0BA, MaterialRole.METAL, roughness = 0.26f, metallic = 0.85f)
        val yellow = mat(0xFFE5B822, MaterialRole.ACCENT, roughness = 0.36f)
        val white = mat(0xFFE6E8EC, MaterialRole.ACCENT, roughness = 0.36f)
        val red = mat(0xFFD63232, MaterialRole.ACCENT, roughness = 0.36f)

        // Recessed rear I/O bay plate
        addBox(cx, cy, rearZ + 0.08f, spanW, portH, 0.20f, bayDark, part, 0.72f)
        val r = (portH * 0.24f).coerceIn(0.18f, 0.45f)
        // DC / AC power jack (left)
        addCylinder(cx - spanW * 0.36f, cy, rearZ - 0.04f, r, 0.26f, Axis3d.Z, 14, 0.03f, metal, part)
        addCylinder(cx - spanW * 0.36f, cy, rearZ - 0.14f, r * 0.52f, 0.14f, Axis3d.Z, 12, 0f, bayDark, part)
        // AV Multi rectangular trapezoid port (center)
        addBox(cx - spanW * 0.08f, cy, rearZ - 0.04f, spanW * 0.18f, portH * 0.44f, 0.22f, metal, part)
        addBox(cx - spanW * 0.08f, cy, rearZ - 0.14f, spanW * 0.14f, portH * 0.26f, 0.12f, bayDark, part)

        if (includeRca) {
            val rcaColors = intArrayOf(yellow, white, red)
            for (i in 0..2) {
                val rx = cx + spanW * (0.14f + i * 0.11f)
                addCylinder(rx, cy, rearZ - 0.05f, r * 0.92f, 0.28f, Axis3d.Z, 12, 0.03f, rcaColors[i], part)
                addCylinder(rx, cy, rearZ - 0.16f, r * 0.36f, 0.14f, Axis3d.Z, 10, 0f, bayDark, part)
            }
        } else {
            // Dual USB / Digital AV ports
            for (i in 0..1) {
                val ux = cx + spanW * (0.18f + i * 0.16f)
                addBox(ux, cy, rearZ - 0.04f, spanW * 0.12f, portH * 0.40f, 0.20f, metal, part)
                addBox(ux, cy, rearZ - 0.13f, spanW * 0.09f, portH * 0.22f, 0.10f, bayDark, part)
            }
        }

        if (includeFan) {
            val fanX = cx + spanW * 0.38f
            val fanR = portH * 0.48f
            addRing(fanX, cy, rearZ - 0.04f, fanR, fanR * 0.80f, 0.16f, Axis3d.Z, 18, bayDark, part, 0.72f)
            addRing(fanX, cy, rearZ - 0.04f, fanR * 0.54f, fanR * 0.38f, 0.16f, Axis3d.Z, 16, bayDark, part, 0.72f)
        }
    }

    /** Builds a 2D rounded rectangle CCW polygon (supports independent corner radii like Game Boy!). */
    fun roundedRect2D(
        w: Float,
        h: Float,
        rBL: Float,
        rBR: Float,
        rTR: Float,
        rTL: Float,
        arcSegs: Int = 5,
    ): List<Pair<Float, Float>> {
        val hw = w * 0.5f; val hh = h * 0.5f
        val pts = ArrayList<Pair<Float, Float>>(arcSegs * 4 + 4)
        val corners = arrayOf(
            floatArrayOf(-hw + rBL, -hh + rBL, rBL, 180f, 270f),
            floatArrayOf(hw - rBR, -hh + rBR, rBR, 270f, 360f),
            floatArrayOf(hw - rTR, hh - rTR, rTR, 0f, 90f),
            floatArrayOf(-hw + rTL, hh - rTL, rTL, 90f, 180f),
        )
        for (c in corners) {
            val cx = c[0]; val cy = c[1]; val r = c[2]
            if (r <= 1e-4f) {
                pts.add(cx to cy)
            } else {
                for (i in 0..arcSegs) {
                    val deg = c[3] + (c[4] - c[3]) * (i.toFloat() / arcSegs)
                    val rad = Math.toRadians(deg.toDouble()).toFloat()
                    pts.add((cx + cos(rad) * r) to (cy + sin(rad) * r))
                }
            }
        }
        return pts
    }

    /** Builds a smooth 2D CCW ellipse polygon `(rx, ry)` for oval bowls, domes, and speaker dishes. */
    fun ellipse2D(rx: Float, ry: Float, segs: Int = 28): List<Pair<Float, Float>> {
        val pts = ArrayList<Pair<Float, Float>>(segs)
        for (i in 0 until segs) {
            val a = (2.0 * PI * i / segs).toFloat()
            pts.add((cos(a) * rx) to (sin(a) * ry))
        }
        return pts
    }

    /**
     * Multi-ring smooth lofted 3D organic hull (like Blender's Bridge Edge Loops + Smooth Shading!).
     * Each entry in [rings] is `(polygon2D, wCoord)` ordered strictly ascending along [axis],
     * all with the same vertex count `n`. Vertex normals along the loft skin are area-averaged
     * across neighboring quads so curved consoles (N64 carapace, GBA pillowed shell, PSP candybar,
     * GBC contoured body) shade as one continuous sculpted surface without slab seams!
     */
    fun addLoftedHull(
        rings: List<Pair<List<Pair<Float, Float>>, Float>>,
        cx: Float, cy: Float, cz: Float,
        axis: Axis3d,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val m = rings.size
        if (m < 2) return
        val n = rings[0].first.size
        if (n < 3) return

        fun toWorld(u: Float, v: Float, w: Float): FloatArray = when (axis) {
            Axis3d.Z -> floatArrayOf(cx + u, cy + v, cz + w)
            Axis3d.Y -> floatArrayOf(cx + u, cy + w, cz - v)
            Axis3d.X -> floatArrayOf(cx + w, cy + v, cz - u)
        }
        fun toNormal(dnU: Float, dnV: Float, dnW: Float): FloatArray = when (axis) {
            Axis3d.Z -> floatArrayOf(dnU, dnV, dnW)
            Axis3d.Y -> floatArrayOf(dnU, dnW, -dnV)
            Axis3d.X -> floatArrayOf(dnW, dnV, -dnU)
        }

        // Compute world coordinates for all m x n ring vertices
        val px = Array(m) { FloatArray(n) }
        val py = Array(m) { FloatArray(n) }
        val pz = Array(m) { FloatArray(n) }
        for (r in 0 until m) {
            val pts = rings[r].first
            val w = rings[r].second
            for (i in 0 until n) {
                val p = toWorld(pts[i].first, pts[i].second, w)
                px[r][i] = p[0]; py[r][i] = p[1]; pz[r][i] = p[2]
            }
        }

        // Accumulate smooth vertex-averaged normals from all side quads
        val anx = Array(m) { FloatArray(n) }
        val any = Array(m) { FloatArray(n) }
        val anz = Array(m) { FloatArray(n) }
        for (r in 0 until m - 1) {
            for (i in 0 until n) {
                val j = (i + 1) % n
                val x0 = px[r][i]; val y0 = py[r][i]; val z0 = pz[r][i]
                val x1 = px[r][j]; val y1 = py[r][j]; val z1 = pz[r][j]
                val x2 = px[r + 1][j]; val y2 = py[r + 1][j]; val z2 = pz[r + 1][j]
                val x3 = px[r + 1][i]; val y3 = py[r + 1][i]; val z3 = pz[r + 1][i]
                val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
                val vxq = x3 - x0; val vyq = y3 - y0; val vzq = z3 - z0
                val fnx = uy * vzq - uz * vyq
                val fny = uz * vxq - ux * vzq
                val fnz = ux * vyq - uy * vxq
                anx[r][i] += fnx; any[r][i] += fny; anz[r][i] += fnz
                anx[r][j] += fnx; any[r][j] += fny; anz[r][j] += fnz
                anx[r + 1][j] += fnx; any[r + 1][j] += fny; anz[r + 1][j] += fnz
                anx[r + 1][i] += fnx; any[r + 1][i] += fny; anz[r + 1][i] += fnz
            }
        }

        // Emit loft vertices and side skin quads
        val vIdx = Array(m) { r ->
            val rAo = occlusion * (0.92f + 0.08f * (r.toFloat() / (m - 1)))
            IntArray(n) { i ->
                vtx(px[r][i], py[r][i], pz[r][i], anx[r][i], any[r][i], anz[r][i], rAo)
            }
        }
        for (r in 0 until m - 1) {
            for (i in 0 until n) {
                val j = (i + 1) % n
                tri(vIdx[r][i], vIdx[r][j], vIdx[r + 1][j], mat, part)
                tri(vIdx[r][i], vIdx[r + 1][j], vIdx[r + 1][i], mat, part)
            }
        }

        // Front/Top cap (+w) with crisp flat cap normal
        val topPts = rings.last().first
        val topW = rings.last().second
        var tcu = 0f; var tcv = 0f
        for (p in topPts) { tcu += p.first; tcv += p.second }
        tcu /= n; tcv /= n
        val fn = toNormal(0f, 0f, 1f)
        val fc = toWorld(tcu, tcv, topW)
        val fCenter = vtx(fc[0], fc[1], fc[2], fn[0], fn[1], fn[2], occlusion)
        val fRing = IntArray(n) { i ->
            vtx(px[m - 1][i], py[m - 1][i], pz[m - 1][i], fn[0], fn[1], fn[2], occlusion)
        }
        for (i in 0 until n) tri(fCenter, fRing[i], fRing[(i + 1) % n], mat, part)

        // Back/Bottom cap (-w)
        val botPts = rings.first().first
        val botW = rings.first().second
        var bcu = 0f; var bcv = 0f
        for (p in botPts) { bcu += p.first; bcv += p.second }
        bcu /= n; bcv /= n
        val bn = toNormal(0f, 0f, -1f)
        val bc = toWorld(bcu, bcv, botW)
        val bCenter = vtx(bc[0], bc[1], bc[2], bn[0], bn[1], bn[2], occlusion * 0.88f)
        val bRing = IntArray(n) { i ->
            vtx(px[0][i], py[0][i], pz[0][i], bn[0], bn[1], bn[2], occlusion * 0.88f)
        }
        for (i in 0 until n) tri(bCenter, bRing[(i + 1) % n], bRing[i], mat, part)
    }

    /**
     * Smooth curved 3D tubular U-arch extending along -Z (e.g., GameCube curved rear carrying handle).
     * Sweeps a rounded 12-segment elliptical tube along a smooth rounded-U spine with continuous normals.
     */
    fun addCurvedArch(
        cx: Float, cy: Float, cz: Float,
        spanX: Float,
        reachZ: Float,
        tubeRadiusX: Float,
        tubeRadiusY: Float,
        cornerRadius: Float = 1.6f,
        tubeSegs: Int = 12,
        mat: Int,
        part: Int = PART_BODY,
        occlusion: Float = 1f,
    ) {
        val hw = spanX * 0.5f
        val cr = min(cornerRadius, min(hw * 0.65f, reachZ * 0.72f))
        val spine = ArrayList<Pair<Float, Float>>(24)
        // Start at left anchor (-hw, 0) -> curve around back-left corner -> back crossbar -> back-right corner -> (+hw, 0)
        spine.add(-hw to 0.25f)
        spine.add(-hw to -(reachZ - cr))
        for (i in 1..6) {
            val a = Math.toRadians(180.0 + 90.0 * (i / 6.0)).toFloat()
            spine.add((-hw + cr + cos(a) * cr) to (-(reachZ - cr) + sin(a) * cr))
        }
        spine.add((hw - cr) to -reachZ)
        for (i in 1..6) {
            val a = Math.toRadians(270.0 + 90.0 * (i / 6.0)).toFloat()
            spine.add((hw - cr + cos(a) * cr) to (-(reachZ - cr) + sin(a) * cr))
        }
        spine.add(hw to 0.25f)

        val m = spine.size
        val ringIdx = Array(m) { IntArray(tubeSegs) }
        for (k in 0 until m) {
            val prev = spine[max(0, k - 1)]
            val next = spine[min(m - 1, k + 1)]
            var tx = next.first - prev.first
            var tz = next.second - prev.second
            val tl = sqrt(tx * tx + tz * tz).coerceAtLeast(1e-5f)
            tx /= tl; tz /= tl
            // Right-handed frame (B, U, T) with U = (0, 1, 0), B = U x T = (tz, 0, -tx)
            val bx = tz; val bz = -tx
            val sx = cx + spine[k].first
            val sz = cz + spine[k].second
            for (i in 0 until tubeSegs) {
                val a = (2.0 * PI * i / tubeSegs).toFloat()
                val ca = cos(a); val sa = sin(a)
                val vxP = sx + bx * (ca * tubeRadiusX)
                val vyP = cy + sa * tubeRadiusY
                val vzP = sz + bz * (ca * tubeRadiusX)
                val nxP = bx * (ca / tubeRadiusX)
                val nyP = sa / tubeRadiusY
                val nzP = bz * (ca / tubeRadiusX)
                ringIdx[k][i] = vtx(vxP, vyP, vzP, nxP, nyP, nzP, occlusion)
            }
        }
        for (k in 0 until m - 1) {
            for (i in 0 until tubeSegs) {
                val j = (i + 1) % tubeSegs
                tri(ringIdx[k][i], ringIdx[k][j], ringIdx[k + 1][j], mat, part)
                tri(ringIdx[k][i], ringIdx[k + 1][j], ringIdx[k + 1][i], mat, part)
            }
        }
    }

    /**
     * Rotates all vertices, normals, decals, joints, and LEDs created inside [block] about
     * `(pivotX, pivotY, pivotZ)` by Euler angles `(rotXDeg, rotYDeg, rotZDeg)` (Rz * Ry * Rx).
     * Enables exact 10° backward-tilted Wii monoliths, -26° Game Boy pills, -60° speaker slots, etc.
     */
    fun withTilt(
        pivotX: Float, pivotY: Float, pivotZ: Float,
        rotXDeg: Float = 0f, rotYDeg: Float = 0f, rotZDeg: Float = 0f,
        block: ConsoleMeshBuilder.() -> Unit,
    ) {
        val vStart = vx.size
        val dStart = decals.size
        val lStart = leds.size
        val jStart = joints.size
        block()

        val rx = Math.toRadians(rotXDeg.toDouble()).toFloat()
        val ry = Math.toRadians(rotYDeg.toDouble()).toFloat()
        val rz = Math.toRadians(rotZDeg.toDouble()).toFloat()
        val cx = cos(rx); val sx = sin(rx)
        val cy = cos(ry); val sy = sin(ry)
        val cz = cos(rz); val sz = sin(rz)
        val r00 = cz * cy; val r01 = cz * sy * sx - sz * cx; val r02 = cz * sy * cx + sz * sx
        val r10 = sz * cy; val r11 = sz * sy * sx + cz * cx; val r12 = sz * sy * cx - cz * sx
        val r20 = -sy; val r21 = cy * sx; val r22 = cy * cx

        fun rotPt(x: Float, y: Float, z: Float): FloatArray {
            val dx = x - pivotX; val dy = y - pivotY; val dz = z - pivotZ
            return floatArrayOf(
                r00 * dx + r01 * dy + r02 * dz + pivotX,
                r10 * dx + r11 * dy + r12 * dz + pivotY,
                r20 * dx + r21 * dy + r22 * dz + pivotZ,
            )
        }
        fun rotDir(x: Float, y: Float, z: Float): FloatArray = floatArrayOf(
            r00 * x + r01 * y + r02 * z,
            r10 * x + r11 * y + r12 * z,
            r20 * x + r21 * y + r22 * z,
        )

        for (i in vStart until vx.size) {
            val p = rotPt(vx[i], vy[i], vz[i])
            vx[i] = p[0]; vy[i] = p[1]; vz[i] = p[2]
            val n = rotDir(nx[i], ny[i], nz[i])
            nx[i] = n[0]; ny[i] = n[1]; nz[i] = n[2]
        }
        for (i in dStart until decals.size) {
            val d = decals[i]
            val p0 = rotPt(d.tlX, d.tlY, d.tlZ)
            val p1 = rotPt(d.trX, d.trY, d.trZ)
            val p2 = rotPt(d.brX, d.brY, d.brZ)
            val p3 = rotPt(d.blX, d.blY, d.blZ)
            val n = rotDir(d.nx, d.ny, d.nz)
            decals[i] = d.copy(
                tlX = p0[0], tlY = p0[1], tlZ = p0[2],
                trX = p1[0], trY = p1[1], trZ = p1[2],
                brX = p2[0], brY = p2[1], brZ = p2[2],
                blX = p3[0], blY = p3[1], blZ = p3[2],
                nx = n[0], ny = n[1], nz = n[2],
            )
        }
        for (i in lStart until leds.size) {
            val l = leds[i]
            val p = rotPt(l.x, l.y, l.z)
            leds[i] = l.copy(x = p[0], y = p[1], z = p[2])
        }
        for (i in jStart until joints.size) {
            val j = joints[i]
            val p = rotPt(j.pivotX, j.pivotY, j.pivotZ)
            joints[i] = j.copy(pivotX = p[0], pivotY = p[1], pivotZ = p[2])
        }
    }

    /** Finalizes, centers at the origin, and normalizes to a crisp 1.0 unit radius studio scale. */
    fun build(
        defaultElevationDeg: Float = 22f,
        defaultYawDeg: Float = -26f,
    ): ConsoleMesh3d {
        val count = vx.size
        var minX = Float.POSITIVE_INFINITY; var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY; var maxZ = Float.NEGATIVE_INFINITY
        for (i in 0 until count) {
            val x = vx[i]; val y = vy[i]; val z = vz[i]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f

        var maxR2 = 1e-4f
        for (i in 0 until count) {
            val dx = vx[i] - cx; val dy = vy[i] - cy; val dz = vz[i] - cz
            val r2 = dx * dx + dy * dy + dz * dz
            if (r2 > maxR2) maxR2 = r2
        }
        val invR = 1.0f / sqrt(maxR2)

        val outVx = FloatArray(count) { (vx[it] - cx) * invR }
        val outVy = FloatArray(count) { (vy[it] - cy) * invR }
        val outVz = FloatArray(count) { (vz[it] - cz) * invR }
        val outJoints = joints.map { j ->
            j.copy(
                pivotX = (j.pivotX - cx) * invR,
                pivotY = (j.pivotY - cy) * invR,
                pivotZ = (j.pivotZ - cz) * invR,
                openTransX = j.openTransX * invR,
                openTransY = j.openTransY * invR,
                openTransZ = j.openTransZ * invR,
            )
        }
        val outDecals = decals.map { d ->
            d.copy(
                tlX = (d.tlX - cx) * invR, tlY = (d.tlY - cy) * invR, tlZ = (d.tlZ - cz) * invR,
                trX = (d.trX - cx) * invR, trY = (d.trY - cy) * invR, trZ = (d.trZ - cz) * invR,
                brX = (d.brX - cx) * invR, brY = (d.brY - cy) * invR, brZ = (d.brZ - cz) * invR,
                blX = (d.blX - cx) * invR, blY = (d.blY - cy) * invR, blZ = (d.blZ - cz) * invR,
            )
        }
        val outLeds = leds.map { l ->
            l.copy(
                x = (l.x - cx) * invR,
                y = (l.y - cy) * invR,
                z = (l.z - cz) * invR,
                radius = l.radius * invR,
            )
        }

        return ConsoleMesh3d(
            vx = outVx,
            vy = outVy,
            vz = outVz,
            nx = nx.toArray(),
            ny = ny.toArray(),
            nz = nz.toArray(),
            ao = ao.toArray(),
            triA = triA.toArray(),
            triB = triB.toArray(),
            triC = triC.toArray(),
            triMat = triMat.toArray(),
            triPart = triPart.toArray(),
            materials = materials.toTypedArray(),
            joints = outJoints,
            decals = outDecals,
            leds = outLeds,
            defaultElevationDeg = defaultElevationDeg,
            defaultYawDeg = defaultYawDeg,
            boundingRadius = 1.0f,
            minY = (minY - cy) * invR,
            maxY = (maxY - cy) * invR,
        )
    }
}

// Lightweight primitive lists to avoid boxing millions of floats during mesh compilation
private class FloatList(cap: Int) {
    private var arr = FloatArray(cap)
    var size = 0; private set
    fun add(v: Float) {
        if (size == arr.size) arr = arr.copyOf(arr.size * 2)
        arr[size++] = v
    }
    operator fun get(i: Int) = arr[i]
    operator fun set(i: Int, v: Float) { arr[i] = v }
    fun toArray(): FloatArray = arr.copyOf(size)
}

private class IntList(cap: Int) {
    private var arr = IntArray(cap)
    var size = 0; private set
    fun add(v: Int) {
        if (size == arr.size) arr = arr.copyOf(arr.size * 2)
        arr[size++] = v
    }
    fun toArray(): IntArray = arr.copyOf(size)
}

// =================================================================================================
// Per-Pixel Phong + PBR Studio Z-Buffer Rasterizer
// =================================================================================================

/**
 * [buffers] output bitmaps are used in turn, so a frame being drawn never writes into the one the
 * screen may still be showing (3 when rendering off the UI thread).
 */
internal class Console3dRenderer(val width: Int = 460, val height: Int = 460, buffers: Int = 1) {
    private val pixels = IntArray(width * height)
    private val aaPixels = IntArray(width * height)
    private val zBuf = FloatArray(width * height)
    // Deferred shading: the visible triangle per pixel (index + 1, negative when drawn flipped) and
    // its first two barycentric weights, so each pixel is lit once however many triangles overlap it.
    private val triBuf = IntArray(width * height)
    private val bl0 = FloatArray(width * height)
    private val bl1 = FloatArray(width * height)
    private var triRow0 = IntArray(0)
    private var triRow1 = IntArray(0)
    private val outputs = Array(buffers.coerceAtLeast(1)) { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888) }
    private val outputCanvases = Array(outputs.size) { AndroidCanvas(outputs[it]) }
    private var outIndex = 0
    companion object {
        /** Frames drawn by every renderer since start-up (tests check that still views stop drawing). */
        val framesDrawn = java.util.concurrent.atomic.AtomicLong()
    }

    /** The bitmap the last [render] drew. */
    val bitmap: Bitmap get() = outputs[outIndex]
    private val bmpCanvas: AndroidCanvas get() = outputCanvases[outIndex]
    private val polyMatrix = Matrix()
    private val decalPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val ledPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Reusable per-frame vertex buffers
    private var tx = FloatArray(4096)
    private var ty = FloatArray(4096)
    private var tz = FloatArray(4096)
    private var tnx = FloatArray(4096)
    private var tny = FloatArray(4096)
    private var tnz = FloatArray(4096)
    private var sx = FloatArray(4096)
    private var sy = FloatArray(4096)
    private var iw = FloatArray(4096)

    // Current real-model texture (recoloured for the edition), sampled per pixel.
    private var doubleSided = false
    private var texKey: Any? = null
    private var texPx: IntArray? = null
    private var texW = 0
    private var texH = 0
    private var curU: FloatArray? = null
    private var curV: FloatArray? = null
    private var curMatTex: BooleanArray? = null

    // Resolved material colors/params per frame
    private var matR = FloatArray(32)
    private var matG = FloatArray(32)
    private var matB = FloatArray(32)
    private var matRough = FloatArray(32)
    private var matMetal = FloatArray(32)
    private var matCoat = FloatArray(32)
    private var matEmit = FloatArray(32)
    private var matAlpha = FloatArray(32)
    private var matSpec = FloatArray(32)
    private var matDiffuse = FloatArray(32)
    private var matEnvW = FloatArray(32)
    private var matSoftbox = FloatArray(32)

    // Pre-computed per-part articulated joint matrices (up to 6 parts)
    private val jActive = BooleanArray(6)
    private val jPivX = FloatArray(6); private val jPivY = FloatArray(6); private val jPivZ = FloatArray(6)
    private val jTrX = FloatArray(6); private val jTrY = FloatArray(6); private val jTrZ = FloatArray(6)
    private val jR00 = FloatArray(6); private val jR01 = FloatArray(6); private val jR02 = FloatArray(6)
    private val jR10 = FloatArray(6); private val jR11 = FloatArray(6); private val jR12 = FloatArray(6)
    private val jR20 = FloatArray(6); private val jR21 = FloatArray(6); private val jR22 = FloatArray(6)

    fun render(
        mesh: ConsoleMesh3d,
        yawDeg: Float,
        pitchDeg: Float,
        openProgress: Float,
        edition: ConsoleEdition?,
        poweredOn: Boolean,
        ledPulse: Float,
        floorShadow: Boolean,
    ): Bitmap {
        outIndex = (outIndex + 1) % outputs.size
        framesDrawn.incrementAndGet()
        pixels.fill(0)
        zBuf.fill(-1e9f)
        triBuf.fill(0)
        doubleSided = mesh.doubleSided

        val vc = mesh.vertexCount
        if (tx.size < vc) {
            tx = FloatArray(vc); ty = FloatArray(vc); tz = FloatArray(vc)
            tnx = FloatArray(vc); tny = FloatArray(vc); tnz = FloatArray(vc)
            sx = FloatArray(vc); sy = FloatArray(vc); iw = FloatArray(vc)
        }
        prepareTexture(mesh, edition)

        val mc = mesh.materials.size
        if (matR.size < mc) {
            matR = FloatArray(mc); matG = FloatArray(mc); matB = FloatArray(mc)
            matRough = FloatArray(mc); matMetal = FloatArray(mc)
            matCoat = FloatArray(mc); matEmit = FloatArray(mc); matAlpha = FloatArray(mc)
            matSpec = FloatArray(mc); matDiffuse = FloatArray(mc); matEnvW = FloatArray(mc); matSoftbox = FloatArray(mc)
        }
        val isTranslucent = edition?.translucent == true
        val edArgb = edition?.shell?.toInt()
        val isGoldOrMetalEd = edition != null && (edition.id.endsWith(".gold") || edition.id.endsWith(".silver") || edition.id.endsWith(".platinum"))

        for (i in 0 until mc) {
            val m = mesh.materials[i]
            var argb = m.colorArgb
            var rough = m.roughness
            var metal = m.metallic
            var coat = m.clearcoat
            var emit = m.emissive
            var alpha = m.alpha

            if (edArgb != null) {
                when (m.role) {
                    MaterialRole.PRIMARY_SHELL -> {
                        argb = edArgb
                        if (isTranslucent) {
                            alpha = 0.48f
                            rough = 0.12f
                            coat = 0.90f
                        } else if (isGoldOrMetalEd) {
                            metal = 0.72f
                            rough = 0.24f
                            coat = 0.55f
                        }
                    }
                    MaterialRole.SECONDARY_SHELL -> {
                        argb = blendArgb(edArgb, argb, 0.42f)
                        if (isTranslucent) {
                            alpha = 0.58f
                            rough = 0.16f
                            coat = 0.75f
                        }
                    }
                    else -> {}
                }
            }
            if (m.role == MaterialRole.LED) {
                emit = if (poweredOn) 0.75f + 0.25f * ledPulse else 0.04f
            }

            matR[i] = ((argb ushr 16) and 0xFF) / 255f
            matG[i] = ((argb ushr 8) and 0xFF) / 255f
            matB[i] = (argb and 0xFF) / 255f
            matRough[i] = rough
            matMetal[i] = metal
            matCoat[i] = coat
            matEmit[i] = emit
            matAlpha[i] = alpha
            val smooth = 1f - rough
            matSpec[i] = smooth * (0.42f + 0.58f * metal) + coat * 0.44f
            matDiffuse[i] = 1f - metal * 0.58f
            matEnvW[i] = metal * 0.62f + coat * 0.30f + smooth * smooth * 0.16f
            matSoftbox[i] = 0.40f + smooth * 0.60f
        }

        // Prepare articulated joints
        jActive.fill(false)
        val openT = openProgress.coerceIn(0f, 1f)
        for (j in mesh.joints) {
            if (j.partId !in 0..5) continue
            jActive[j.partId] = true
            jPivX[j.partId] = j.pivotX; jPivY[j.partId] = j.pivotY; jPivZ[j.partId] = j.pivotZ
            jTrX[j.partId] = j.openTransX * openT
            jTrY[j.partId] = j.openTransY * openT
            jTrZ[j.partId] = j.openTransZ * openT

            val rx = Math.toRadians((j.closedRotXDeg + (j.openRotXDeg - j.closedRotXDeg) * openT).toDouble()).toFloat()
            val ry = Math.toRadians((j.closedRotYDeg + (j.openRotYDeg - j.closedRotYDeg) * openT).toDouble()).toFloat()
            val rz = Math.toRadians((j.closedRotZDeg + (j.openRotZDeg - j.closedRotZDeg) * openT).toDouble()).toFloat()
            val cx = cos(rx); val sxr = sin(rx)
            val cy = cos(ry); val syr = sin(ry)
            val cz = cos(rz); val szr = sin(rz)
            // R = Rz * Ry * Rx
            jR00[j.partId] = cz * cy
            jR01[j.partId] = cz * syr * sxr - szr * cx
            jR02[j.partId] = cz * syr * cx + szr * sxr
            jR10[j.partId] = szr * cy
            jR11[j.partId] = szr * syr * sxr + cz * cx
            jR12[j.partId] = szr * syr * cx - cz * sxr
            jR20[j.partId] = -syr
            jR21[j.partId] = cy * sxr
            jR22[j.partId] = cy * cx
        }

        // Camera view rotation: orbit around Y (yaw), then elevate around X (pitch)
        val yr = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pr = Math.toRadians(pitchDeg.toDouble()).toFloat()
        val cosY = cos(yr); val sinY = sin(yr)
        val cosP = cos(pr); val sinP = sin(pr)

        val camDist = 3.25f
        val focal = min(width, height) * 1.18f
        val halfW = width * 0.5f
        val halfH = height * 0.49f

        // Helper to transform a point + normal with optional part joint
        fun xformPoint(x: Float, y: Float, z: Float, part: Int, out: FloatArray) {
            var px = x; var py = y; var pz = z
            if (part in 0..5 && jActive[part]) {
                val dx = px - jPivX[part]; val dy = py - jPivY[part]; val dz = pz - jPivZ[part]
                px = jR00[part] * dx + jR01[part] * dy + jR02[part] * dz + jPivX[part] + jTrX[part]
                py = jR10[part] * dx + jR11[part] * dy + jR12[part] * dz + jPivY[part] + jTrY[part]
                pz = jR20[part] * dx + jR21[part] * dy + jR22[part] * dz + jPivZ[part] + jTrZ[part]
            }
            // Yaw around Y
            val x1 = px * cosY + pz * sinY
            val z1 = -px * sinY + pz * cosY
            // Pitch around X (positive pitch looks down onto top of console)
            val y2 = py * cosP - z1 * sinP
            val z2 = py * sinP + z1 * cosP
            out[0] = x1; out[1] = y2; out[2] = z2
        }

        fun xformNormal(x: Float, y: Float, z: Float, part: Int, out: FloatArray) {
            var px = x; var py = y; var pz = z
            if (part in 0..5 && jActive[part]) {
                val dx = px; val dy = py; val dz = pz
                px = jR00[part] * dx + jR01[part] * dy + jR02[part] * dz
                py = jR10[part] * dx + jR11[part] * dy + jR12[part] * dz
                pz = jR20[part] * dx + jR21[part] * dy + jR22[part] * dz
            }
            val x1 = px * cosY + pz * sinY
            val z1 = -px * sinY + pz * cosY
            val y2 = py * cosP - z1 * sinP
            val z2 = py * sinP + z1 * cosP
            out[0] = x1; out[1] = y2; out[2] = z2
        }

        val vPart = mesh.vertexPart
        val tc = mesh.triCount

        val tmp = FloatArray(3)
        var minScreenX = width.toFloat(); var maxScreenX = 0f
        var maxScreenY = 0f
        val mvx = mesh.vx; val mvy = mesh.vy; val mvz = mesh.vz
        val mnx = mesh.nx; val mny = mesh.ny; val mnz = mesh.nz
        val fx = focal
        for (i in 0 until vc) {
            val p = vPart[i]
            var px0 = mvx[i]; var py0 = mvy[i]; var pz0 = mvz[i]
            var nx0 = mnx[i]; var ny0 = mny[i]; var nz0 = mnz[i]
            if (p in 0..5 && jActive[p]) {
                val dx = px0 - jPivX[p]; val dy = py0 - jPivY[p]; val dz = pz0 - jPivZ[p]
                px0 = jR00[p] * dx + jR01[p] * dy + jR02[p] * dz + jPivX[p] + jTrX[p]
                py0 = jR10[p] * dx + jR11[p] * dy + jR12[p] * dz + jPivY[p] + jTrY[p]
                pz0 = jR20[p] * dx + jR21[p] * dy + jR22[p] * dz + jPivZ[p] + jTrZ[p]
                val ax = nx0; val ay = ny0; val az = nz0
                nx0 = jR00[p] * ax + jR01[p] * ay + jR02[p] * az
                ny0 = jR10[p] * ax + jR11[p] * ay + jR12[p] * az
                nz0 = jR20[p] * ax + jR21[p] * ay + jR22[p] * az
            }
            // Yaw around Y, then pitch around X (positive pitch looks down onto the top)
            val x1 = px0 * cosY + pz0 * sinY
            val z1 = -px0 * sinY + pz0 * cosY
            val wy = py0 * cosP - z1 * sinP
            val wz = py0 * sinP + z1 * cosP
            tx[i] = x1; ty[i] = wy; tz[i] = wz
            val invDepth = 1f / (camDist - wz).coerceAtLeast(0.45f)
            iw[i] = invDepth
            val px = halfW + x1 * fx * invDepth
            val py = halfH - wy * fx * invDepth
            sx[i] = px; sy[i] = py
            if (p != PART_INTERNAL_PCB) {
                if (px < minScreenX) minScreenX = px
                if (px > maxScreenX) maxScreenX = px
                if (py > maxScreenY) maxScreenY = py
            }
            val n1 = -nx0 * sinY + nz0 * cosY
            tnx[i] = nx0 * cosY + nz0 * sinY
            tny[i] = ny0 * cosP - n1 * sinP
            tnz[i] = ny0 * sinP + n1 * cosP
        }

        // Pass 1: Opaque triangles (including internal 3D PCB only when edition is translucent!).
        // Depth and triangle id first, then light each visible pixel once; both split into screen
        // bands across the CPU cores.
        val triPart = mesh.triPart; val triMat = mesh.triMat
        val ta = mesh.triA; val tb = mesh.triB; val tcc = mesh.triC
        // Each triangle's screen rows, worked out once (-1: skipped or facing away), so a band only
        // touches the triangles that cross it.
        if (triRow0.size < tc) { triRow0 = IntArray(tc); triRow1 = IntArray(tc) }
        val row0 = triRow0; val row1 = triRow1
        for (t in 0 until tc) {
            row0[t] = -1
            if (triPart[t] == PART_INTERNAL_PCB && !isTranslucent) continue
            if (matAlpha[triMat[t]] < 0.99f) continue
            val i0 = ta[t]; val i1 = tb[t]; val i2 = tcc[t]
            val x0 = sx[i0]; val y0 = sy[i0]; val y1 = sy[i1]; val y2 = sy[i2]
            if (!doubleSided && (sx[i1] - x0) * (y2 - y0) - (y1 - y0) * (sx[i2] - x0) >= -0.05f) continue
            val r0 = max(0, min(y0, min(y1, y2)).toInt())
            val r1 = min(height - 1, max(y0, max(y1, y2)).toInt() + 1)
            if (r0 > r1) continue
            row0[t] = r0; row1[t] = r1
        }
        RenderBands.run(height) { y0, y1 ->
            for (t in 0 until tc) {
                val r0 = row0[t]
                if (r0 < 0 || r0 >= y1 || row1[t] < y0) continue
                rasterizeDepth(t, ta[t], tb[t], tcc[t], false, y0, y1)
            }
        }
        RenderBands.run(height) { y0, y1 -> shadeVisible(mesh, y0, y1) }

        // Pass 2: Translucent shell pass over the opaque internal PCB & hardware!
        if (isTranslucent) {
            for (t in 0 until tc) {
                val m = mesh.triMat[t]
                if (matAlpha[m] >= 0.99f) continue
                rasterizeTriangle(mesh.triA[t], mesh.triB[t], mesh.triC[t], m, mesh.ao, alphaBlend = true)
            }
        }

        // Screen-space depth-buffer contact AO casts soft crevice & seam shadows across every console!
        // (real scanned meshes carry their own ray-traced occlusion; screen-space AO only adds false
        //  shadows on their sloped, finely tessellated surfaces)
        if (!isTranslucent && mesh.texture == null) {
            RenderBands.run(height) { y0, y1 -> applyDepthContactAO(y0, y1) }
        }

        // Contrast-adaptive interior + outer silhouette anti-aliasing pass
        System.arraycopy(pixels, 0, aaPixels, 0, pixels.size)
        RenderBands.run(height) { y0, y1 -> smoothAliasedEdges(y0, y1) }

        bitmap.setPixels(aaPixels, 0, width, 0, 0, width, height)

        // Ground contact shadow painted cleanly underneath the console silhouette
        if (floorShadow && maxScreenX > minScreenX) {
            drawStudioFloorShadow(minScreenX, maxScreenX, maxScreenY)
        }

        // Perspective-projected 3D decals (logos, port labels, jewels, boot screens)
        for (d in mesh.decals) {
            draw3dDecal(d, ::xformPoint, ::xformNormal, camDist, focal, halfW, halfH, poweredOn)
        }

        // World-space Z-tested Power LED bloom
        if (poweredOn) {
            for (led in mesh.leds) {
                xformPoint(led.x, led.y, led.z, led.partId, tmp)
                val wx = tmp[0]; val wy = tmp[1]; val wz = tmp[2]
                val invDepth = 1f / (camDist - wz).coerceAtLeast(0.45f)
                val lx = halfW + wx * focal * invDepth
                val ly = halfH - wy * focal * invDepth
                val ix = lx.toInt().coerceIn(0, width - 1)
                val iy = ly.toInt().coerceIn(0, height - 1)
                // Only draw bloom if LED is not occluded behind the console shell!
                if (wz >= zBuf[iy * width + ix] - 0.06f) {
                    val glowR = (led.radius * focal * invDepth * 3.8f).coerceIn(7f, 26f)
                    val alpha = (0.65f + 0.35f * ledPulse).coerceIn(0f, 1f)
                    val c = led.colorArgb
                    val r = AndroidColor.red(c); val g = AndroidColor.green(c); val b = AndroidColor.blue(c)
                    ledPaint.shader = RadialGradient(
                        lx, ly, glowR,
                        intArrayOf(
                            AndroidColor.argb((220 * alpha).toInt(), 255, 255, 255),
                            AndroidColor.argb((185 * alpha).toInt(), r, g, b),
                            AndroidColor.argb((55 * alpha).toInt(), r, g, b),
                            0x00000000,
                        ),
                        floatArrayOf(0f, 0.25f, 0.58f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                    bmpCanvas.drawCircle(lx, ly, glowR, ledPaint)
                }
            }
        }

        return bitmap
    }

    private fun prepareTexture(mesh: ConsoleMesh3d, edition: ConsoleEdition?) {
        val tex = mesh.texture
        if (tex == null || mesh.u == null || mesh.v == null) {
            texPx = null; curU = null; curV = null; curMatTex = null; texKey = null
            return
        }
        curU = mesh.u; curV = mesh.v; curMatTex = mesh.matTextured
        val key = Pair(System.identityHashCode(mesh), edition?.id)
        if (key == texKey && texPx != null) return
        val shell = edition?.shell?.toInt()
        // one shared copy of each (model, edition) texture, however many viewers show it
        val px = SharedTexturePixels.get(key) {
            val bmp = if (shell != null) ConsoleArt.recolor(tex, mesh.stockHue, shell, false, mesh.shellMask) else tex
            val out = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
            if (bmp !== tex) bmp.recycle()
            out
        }
        texW = tex.width; texH = tex.height
        texPx = px
        texKey = key
    }

    /**
     * Depth pass for one opaque triangle, limited to screen rows [yStart, yEnd): keeps the nearest
     * triangle per pixel and its barycentric weights for [shadeVisible].
     */
    private fun rasterizeDepth(t: Int, i0: Int, i1: Int, i2: Int, flip: Boolean, yStart: Int, yEnd: Int) {
        val x0 = sx[i0]; val y0 = sy[i0]
        val x1 = sx[i1]; val y1 = sy[i1]
        val x2 = sx[i2]; val y2 = sy[i2]
        val minY = max(yStart, min(y0, min(y1, y2)).toInt())
        val maxY = min(yEnd - 1, max(y0, max(y1, y2)).toInt() + 1)
        if (minY > maxY) return

        // Screen-space signed area (CCW in Y-up becomes CW in Y-down screen space => area < 0 is front-facing)
        val area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0)
        if (area >= -0.05f) {
            // Real scanned models are not always wound consistently: draw their back faces too,
            // lit from the side the camera sees.
            if (doubleSided && !flip && area > 0.05f) rasterizeDepth(t, i0, i2, i1, true, yStart, yEnd)
            return // Backface cull!
        }
        val minX = max(0, min(x0, min(x1, x2)).toInt())
        val maxX = min(width - 1, max(x0, max(x1, x2)).toInt() + 1)
        if (minX > maxX) return

        val invArea = 1f / area
        val z0 = tz[i0]; val z1 = tz[i1]; val z2 = tz[i2]
        val a12 = y1 - y2; val a20 = y2 - y0; val a01 = y0 - y1
        val id = if (flip) -(t + 1) else t + 1
        val cx0 = minX + 0.5f
        for (py in minY..maxY) {
            val cy = py + 0.5f
            val rowOff = py * width
            var w0 = (x2 - x1) * (cy - y1) - (y2 - y1) * (cx0 - x1)
            var w1 = (x0 - x2) * (cy - y2) - (y0 - y2) * (cx0 - x2)
            var w2 = (x1 - x0) * (cy - y0) - (y1 - y0) * (cx0 - x0)
            for (px in minX..maxX) {
                // Since area < 0, inside triangle means w0 <= 0 && w1 <= 0 && w2 <= 0
                if (w0 <= 0f && w1 <= 0f && w2 <= 0f) {
                    val l0 = w0 * invArea
                    val l1 = w1 * invArea
                    val z = l0 * z0 + l1 * z1 + (1f - l0 - l1) * z2
                    val idx = rowOff + px
                    if (z > zBuf[idx]) {
                        zBuf[idx] = z
                        triBuf[idx] = id
                        bl0[idx] = l0
                        bl1[idx] = l1
                    }
                }
                w0 += a12
                w1 += a20
                w2 += a01
            }
        }
    }

    /** Lights every pixel the depth pass kept, in rows [yStart, yEnd). */
    private fun shadeVisible(mesh: ConsoleMesh3d, yStart: Int, yEnd: Int) {
        val ta = mesh.triA; val tb = mesh.triB; val tcc = mesh.triC; val tm = mesh.triMat
        val aoArr = mesh.ao
        val tpx = texPx
        val uArr = curU; val vArr = curV; val matTex = curMatTex
        for (idx in yStart * width until yEnd * width) {
            val id = triBuf[idx]
            if (id == 0) continue
            val flip = id < 0
            val t = (if (flip) -id else id) - 1
            val i0 = ta[t]
            val i1 = if (flip) tcc[t] else tb[t]
            val i2 = if (flip) tb[t] else tcc[t]
            val mat = tm[t]
            val l0 = bl0[idx]; val l1 = bl1[idx]; val l2 = 1f - l0 - l1

            // Interpolated smooth normal (Phong shading!)
            var nnx = l0 * tnx[i0] + l1 * tnx[i1] + l2 * tnx[i2]
            var nny = l0 * tny[i0] + l1 * tny[i1] + l2 * tny[i2]
            var nnz = l0 * tnz[i0] + l1 * tnz[i1] + l2 * tnz[i2]
            var invN = 1f / sqrt(nnx * nnx + nny * nny + nnz * nnz).coerceAtLeast(1e-6f)
            if (flip) invN = -invN
            nnx *= invN; nny *= invN; nnz *= invN
            val occ = l0 * aoArr[i0] + l1 * aoArr[i1] + l2 * aoArr[i2]

            var pr = matR[mat]; var pg = matG[mat]; var pb = matB[mat]
            if (tpx != null && uArr != null && vArr != null && (matTex?.getOrNull(mat) ?: true)) {
                val c = texel(i0, i1, i2, l0, l1, l2)
                pr = ((c shr 16) and 255) / 255f; pg = ((c shr 8) and 255) / 255f; pb = (c and 255) / 255f
            }
            pixels[idx] = light(mat, nnx, nny, nnz, occ, pr, pg, pb)
        }
    }

    /** Bilinear, perspective-correct sample of the baked albedo at barycentric (l0, l1, l2). */
    private fun texel(i0: Int, i1: Int, i2: Int, l0: Float, l1: Float, l2: Float): Int {
        val tpx = texPx!!; val uArr = curU!!; val vArr = curV!!
        val tw = texW; val th = texH
        val q0 = iw[i0]; val q1 = iw[i1]; val q2 = iw[i2]
        val qs = 1f / (l0 * q0 + l1 * q1 + l2 * q2)
        val fu = ((l0 * uArr[i0] * q0 + l1 * uArr[i1] * q1 + l2 * uArr[i2] * q2) * qs).coerceIn(0f, 1f) * (tw - 1)
        val fv = ((l0 * vArr[i0] * q0 + l1 * vArr[i1] * q1 + l2 * vArr[i2] * q2) * qs).coerceIn(0f, 1f) * (th - 1)
        val ix = fu.toInt().coerceIn(0, tw - 2); val iy = fv.toInt().coerceIn(0, th - 2)
        val fx = fu - ix; val fy = fv - iy
        val o = iy * tw + ix
        val c00 = tpx[o]; val c10 = tpx[o + 1]; val c01 = tpx[o + tw]; val c11 = tpx[o + tw + 1]
        val w00 = (1f - fx) * (1f - fy); val w10 = fx * (1f - fy); val w01 = (1f - fx) * fy; val w11 = fx * fy
        val r = ((c00 shr 16) and 255) * w00 + ((c10 shr 16) and 255) * w10 + ((c01 shr 16) and 255) * w01 + ((c11 shr 16) and 255) * w11
        val g = ((c00 shr 8) and 255) * w00 + ((c10 shr 8) and 255) * w10 + ((c01 shr 8) and 255) * w01 + ((c11 shr 8) and 255) * w11
        val b = (c00 and 255) * w00 + (c10 and 255) * w10 + (c01 and 255) * w01 + (c11 and 255) * w11
        return (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)
    }

    /** Blinn-Phong highlight of the key light for a unit view-space normal. */
    private fun keySpecular(mat: Int, nnx: Float, nny: Float, nnz: Float): Float {
        // Key half-vector with view (0, 0, 1)
        val ndh = (nnx * -0.226f + nny * 0.407f + nnz * 0.885f).coerceIn(0f, 1f)
        val nh2 = ndh * ndh
        val nh4 = nh2 * nh2
        val nh8 = nh4 * nh4
        return if (matRough[mat] < 0.25f) nh8 * nh8 * matSpec[mat] else nh8 * matSpec[mat] * 0.82f
    }

    /**
     * Studio lighting for one pixel: unit view-space normal, ambient occlusion and albedo in, opaque
     * ARGB out. 3-point softbox lights, hemisphere ambient, Fresnel rim and an analytic softbox
     * environment reflection, then a gentle filmic shoulder.
     */
    private fun light(mat: Int, nnx: Float, nny: Float, nnz: Float, occ: Float, pr: Float, pg: Float, pb: Float): Int {
        val metal = matMetal[mat]
        val coat = matCoat[mat]
        val emit = matEmit[mat]
        val diffuseScale = matDiffuse[mat]

        // Hemisphere sky/floor studio ambient with gentle overhead softbox wrap
        val skyT = (nny * 0.5f + 0.5f).coerceIn(0f, 1f)
        val ambR = (0.15f + 0.19f * skyT) * occ
        val ambG = (0.16f + 0.20f * skyT) * occ
        val ambB = (0.19f + 0.21f * skyT) * occ

        // Wrap-diffuse key (warm top-front-left) + cool fill (front-right) + rim (upper back-right)
        val ndlKey = ((nnx * -0.40f + nny * 0.72f + nnz * 0.567f) * 0.88f + 0.12f).coerceIn(0f, 1f) * occ
        val ndlFill = (nnx * 0.72f + nny * 0.26f + nnz * 0.643f).coerceIn(0f, 1f) * occ
        val ndlRim = (nnx * 0.32f + nny * 0.78f + nnz * -0.538f).coerceIn(0f, 1f)

        val spec = keySpecular(mat, nnx, nny, nnz)

        // Grazing Fresnel rim sheen (makes dark matte & glossy hardware look truly 3D!)
        val om = 1f - nnz.coerceIn(0f, 1f)
        val fresnel = om * om * om
        val rimGlow = (fresnel * (0.20f + coat * 0.34f + metal * 0.30f) + ndlRim * fresnel * 0.34f)

        // Analytical Blender Studio Softbox HDRI Environment Reflection (R = 2*(N·V)*N - V)
        val refX = 2f * nnz * nnx
        val refY = 2f * nnz * nny
        // Studio dome vertical gradient: dark slate floor -> clean horizon -> bright studio ceiling
        val envGrad = if (refY >= 0f) 0.24f + 0.38f * refY else (0.24f + refY * 0.20f).coerceAtLeast(0.05f)
        // Primary warm-white overhead softbox panel (top-left)
        val sbMain = ((refY - 0.30f) * 2.2f).coerceIn(0f, 1f) * (1f - (abs(refX + 0.28f) * 1.45f).coerceIn(0f, 1f))
        // Secondary cool vertical studio strip softbox (right flank highlight!)
        val sbStrip = ((refX - 0.46f) * 2.6f).coerceIn(0f, 1f) * (1f - (abs(refY - 0.22f) * 1.4f).coerceIn(0f, 1f))
        val envEnergy = (envGrad + (sbMain * 0.92f + sbStrip * 0.68f) * matSoftbox[mat]) * matEnvW[mat] * (0.32f + 0.68f * fresnel) * occ

        val diffR = (ambR + ndlKey * 0.86f + ndlFill * 0.26f) * diffuseScale
        val diffG = (ambG + ndlKey * 0.84f + ndlFill * 0.30f) * diffuseScale
        val diffB = (ambB + ndlKey * 0.80f + ndlFill * 0.36f) * diffuseScale

        // Metallic tint on specular & HDRI environment reflection
        val tintR = 1f - metal + metal * pr
        val tintG = 1f - metal + metal * pg
        val tintB = 1f - metal + metal * pb
        val spR = (spec + envEnergy * 1.00f) * tintR + rimGlow * (0.88f + 0.12f * pr)
        val spG = (spec + envEnergy * 1.01f) * tintG + rimGlow * (0.91f + 0.09f * pg)
        val spB = (spec + envEnergy * 1.06f) * tintB + rimGlow * (0.98f + 0.02f * pb)

        var cr = pr * diffR + spR + pr * emit * 1.4f
        var cg = pg * diffG + spG + pg * emit * 1.4f
        var cb = pb * diffB + spB + pb * emit * 1.4f

        // Gentle filmic tone-map shoulder so specular highlights stay lush without harsh clipping
        cr = cr / (1f + cr * 0.18f)
        cg = cg / (1f + cg * 0.18f)
        cb = cb / (1f + cb * 0.18f)

        val ri = (cr * 255f).toInt().coerceIn(0, 255)
        val gi = (cg * 255f).toInt().coerceIn(0, 255)
        val bi = (cb * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
    }

    /** Translucent edition shells: drawn after the opaque pass, blended in triangle order. */
    private fun rasterizeTriangle(
        i0: Int, i1: Int, i2: Int,
        mat: Int,
        aoArr: FloatArray,
        alphaBlend: Boolean,
        flip: Boolean = false,
    ) {
        val x0 = sx[i0]; val y0 = sy[i0]
        val x1 = sx[i1]; val y1 = sy[i1]
        val x2 = sx[i2]; val y2 = sy[i2]

        val area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0)
        if (area >= -0.05f) {
            if (doubleSided && !flip && area > 0.05f) rasterizeTriangle(i0, i2, i1, mat, aoArr, alphaBlend, flip = true)
            return // Backface cull!
        }

        val invArea = 1f / area
        val minX = max(0, min(x0, min(x1, x2)).toInt())
        val maxX = min(width - 1, max(x0, max(x1, x2)).toInt() + 1)
        val minY = max(0, min(y0, min(y1, y2)).toInt())
        val maxY = min(height - 1, max(y0, max(y1, y2)).toInt() + 1)
        if (minX > maxX || minY > maxY) return

        val z0 = tz[i0]; val z1 = tz[i1]; val z2 = tz[i2]
        val nx0 = tnx[i0]; val ny0 = tny[i0]; val nz0 = tnz[i0]
        val nx1 = tnx[i1]; val ny1 = tny[i1]; val nz1 = tnz[i1]
        val nx2 = tnx[i2]; val ny2 = tny[i2]; val nz2 = tnz[i2]
        val ao0 = aoArr[i0]; val ao1 = aoArr[i1]; val ao2 = aoArr[i2]
        val br = matR[mat]; val bg = matG[mat]; val bb = matB[mat]
        val useTex = texPx != null && curU != null && curV != null && (curMatTex?.getOrNull(mat) ?: true)
        val baseAlpha = matAlpha[mat]

        val a12 = y1 - y2; val a20 = y2 - y0; val a01 = y0 - y1
        for (py in minY..maxY) {
            val cy = py + 0.5f
            val cx0 = minX + 0.5f
            val rowOff = py * width
            var w0 = (x2 - x1) * (cy - y1) - (y2 - y1) * (cx0 - x1)
            var w1 = (x0 - x2) * (cy - y2) - (y0 - y2) * (cx0 - x2)
            var w2 = (x1 - x0) * (cy - y0) - (y1 - y0) * (cx0 - x0)

            for (px in minX..maxX) {
                if (w0 <= 0f && w1 <= 0f && w2 <= 0f) {
                    val l0 = w0 * invArea
                    val l1 = w1 * invArea
                    val l2 = 1f - l0 - l1
                    val z = l0 * z0 + l1 * z1 + l2 * z2
                    val idx = rowOff + px
                    if (z > zBuf[idx]) {
                        var nnx = l0 * nx0 + l1 * nx1 + l2 * nx2
                        var nny = l0 * ny0 + l1 * ny1 + l2 * ny2
                        var nnz = l0 * nz0 + l1 * nz1 + l2 * nz2
                        var invN = 1f / sqrt(nnx * nnx + nny * nny + nnz * nnz).coerceAtLeast(1e-6f)
                        if (flip) invN = -invN
                        nnx *= invN; nny *= invN; nnz *= invN
                        val occ = l0 * ao0 + l1 * ao1 + l2 * ao2
                        var pr = br; var pg = bg; var pb = bb
                        if (useTex) {
                            val c = texel(i0, i1, i2, l0, l1, l2)
                            pr = ((c shr 16) and 255) / 255f; pg = ((c shr 8) and 255) / 255f; pb = (c and 255) / 255f
                        }
                        val rgb = light(mat, nnx, nny, nnz, occ, pr, pg, pb)
                        val ri = (rgb shr 16) and 0xFF; val gi = (rgb shr 8) and 0xFF; val bi = rgb and 0xFF
                        val om = 1f - nnz.coerceIn(0f, 1f)
                        val a = (baseAlpha + om * om * om * 0.34f + keySpecular(mat, nnx, nny, nnz) * 0.4f).coerceIn(0.35f, 0.96f)
                        val dst = pixels[idx]
                        if ((dst ushr 24) and 0xFF == 0) {
                            val ai = (a * 255f).toInt().coerceIn(0, 255)
                            pixels[idx] = (ai shl 24) or (ri shl 16) or (gi shl 8) or bi
                        } else {
                            val invA = 1f - a
                            val orr = (ri * a + ((dst ushr 16) and 0xFF) * invA).toInt().coerceIn(0, 255)
                            val og = (gi * a + ((dst ushr 8) and 0xFF) * invA).toInt().coerceIn(0, 255)
                            val ob = (bi * a + (dst and 0xFF) * invA).toInt().coerceIn(0, 255)
                            pixels[idx] = (0xFF shl 24) or (orr shl 16) or (og shl 8) or ob
                        }
                        zBuf[idx] = z
                    }
                }
                w0 += a12
                w1 += a20
                w2 += a01
            }
        }
    }

    /**
     * Fast 8-tap Depth-Buffer Screen-Space Contact Ambient Occlusion (SSAO-lite).
     * Automatically shades crevices, lid seams, button wells, faceplate borders, louvers, and overhangs
     * by checking whether nearby pixels sit closer to the camera within a short physical depth radius.
     */
    private fun applyDepthContactAO(yStart: Int, yEnd: Int) {
        val w = width; val h = height
        val rNear = 2; val rFar = 5
        val wNear = rNear * w; val wFar = rFar * w
        for (y in max(rFar, yStart) until min(h - rFar, yEnd)) {
            val row = y * w
            for (x in rFar until w - rFar) {
                val idx = row + x
                val c = pixels[idx]
                if ((c ushr 24) != 0xFF) continue
                val z = zBuf[idx]
                var occ = 0f

                // 4 near cardinal depth taps (±2px) for tight button/seam crevices
                var dz = zBuf[idx - rNear] - z
                if (dz > 0.008f && dz < 0.14f) occ += dz * 5.2f
                dz = zBuf[idx + rNear] - z
                if (dz > 0.008f && dz < 0.14f) occ += dz * 5.2f
                dz = zBuf[idx - wNear] - z
                if (dz > 0.008f && dz < 0.14f) occ += dz * 5.2f
                dz = zBuf[idx + wNear] - z
                if (dz > 0.008f && dz < 0.14f) occ += dz * 5.2f

                // 4 wider diagonal depth taps (±5px) for broader studio overhang contact shadows
                dz = zBuf[idx - wFar - rFar] - z
                if (dz > 0.014f && dz < 0.22f) occ += dz * 2.4f
                dz = zBuf[idx - wFar + rFar] - z
                if (dz > 0.014f && dz < 0.22f) occ += dz * 2.4f
                dz = zBuf[idx + wFar - rFar] - z
                if (dz > 0.014f && dz < 0.22f) occ += dz * 2.4f
                dz = zBuf[idx + wFar + rFar] - z
                if (dz > 0.014f && dz < 0.22f) occ += dz * 2.4f

                if (occ > 0.01f) {
                    val shade = 1f - (occ * 0.28f).coerceAtMost(0.36f)
                    val r = (((c ushr 16) and 0xFF) * shade).toInt()
                    val g = (((c ushr 8) and 0xFF) * shade).toInt()
                    val b = ((c and 0xFF) * shade).toInt()
                    pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }
    }

    /**
     * Full-frame contrast-adaptive interior + silhouette edge anti-aliasing (FXAA-lite).
     * Eliminates 1px stair-stepping on both outer silhouettes AND interior high-contrast bevels,
     * circular port rims, faceplates, and stripes without blurring flat textures!
     */
    private fun smoothAliasedEdges(yStart: Int, yEnd: Int) {
        val w = width; val h = height
        for (y in max(1, yStart) until min(h - 1, yEnd)) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = pixels[idx]
                val l = pixels[idx - 1]; val r = pixels[idx + 1]
                val u = pixels[idx - w]; val d = pixels[idx + w]

                if (c == 0) {
                    // Outer silhouette 1px coverage feathering
                    var count = 0; var sr = 0; var sg = 0; var sb = 0
                    if ((l ushr 24) == 0xFF) { count++; sr += (l ushr 16) and 0xFF; sg += (l ushr 8) and 0xFF; sb += l and 0xFF }
                    if ((r ushr 24) == 0xFF) { count++; sr += (r ushr 16) and 0xFF; sg += (r ushr 8) and 0xFF; sb += r and 0xFF }
                    if ((u ushr 24) == 0xFF) { count++; sr += (u ushr 16) and 0xFF; sg += (u ushr 8) and 0xFF; sb += u and 0xFF }
                    if ((d ushr 24) == 0xFF) { count++; sr += (d ushr 16) and 0xFF; sg += (d ushr 8) and 0xFF; sb += d and 0xFF }
                    if (count >= 2) {
                        val aa = if (count == 2) 118 else 192
                        aaPixels[idx] = (aa shl 24) or ((sr / count) shl 16) or ((sg / count) shl 8) or (sb / count)
                    }
                    continue
                }

                // Interior FXAA-lite: only smooth pixels sitting directly on high-contrast interior edges
                if ((c ushr 24) != 0xFF || (l ushr 24) != 0xFF || (r ushr 24) != 0xFF || (u ushr 24) != 0xFF || (d ushr 24) != 0xFF) {
                    continue
                }
                val lc = ((c ushr 16) and 0xFF) * 3 + ((c ushr 8) and 0xFF) * 6 + (c and 0xFF)
                val ll = ((l ushr 16) and 0xFF) * 3 + ((l ushr 8) and 0xFF) * 6 + (l and 0xFF)
                val lr = ((r ushr 16) and 0xFF) * 3 + ((r ushr 8) and 0xFF) * 6 + (r and 0xFF)
                val lu = ((u ushr 16) and 0xFF) * 3 + ((u ushr 8) and 0xFF) * 6 + (u and 0xFF)
                val ld = ((d ushr 16) and 0xFF) * 3 + ((d ushr 8) and 0xFF) * 6 + (d and 0xFF)
                val lMax = max(lc, max(max(ll, lr), max(lu, ld)))
                val lMin = min(lc, min(min(ll, lr), min(lu, ld)))
                if (lMax - lMin < 260) continue // Smooth flat surface -> keep razor sharp!

                // Blend 28% with the two neighbors along the gentler gradient (edge-preserving AA!)
                val dh = abs(ll - lr)
                val dv = abs(lu - ld)
                val n1: Int; val n2: Int
                if (dv >= dh) { n1 = u; n2 = d } else { n1 = l; n2 = r }
                val cr = (c ushr 16) and 0xFF; val cg = (c ushr 8) and 0xFF; val cb = c and 0xFF
                val avgR = (((n1 ushr 16) and 0xFF) + ((n2 ushr 16) and 0xFF)) ushr 1
                val avgG = (((n1 ushr 8) and 0xFF) + ((n2 ushr 8) and 0xFF)) ushr 1
                val avgB = ((n1 and 0xFF) + (n2 and 0xFF)) ushr 1
                val outR = (cr * 3 + avgR) ushr 2
                val outG = (cg * 3 + avgG) ushr 2
                val outB = (cb * 3 + avgB) ushr 2
                aaPixels[idx] = (0xFF shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }
    }

    private fun drawStudioFloorShadow(minX: Float, maxX: Float, maxY: Float) {
        val cx = (minX + maxX) * 0.5f
        val rx = ((maxX - minX) * 0.58f).coerceIn(42f, width * 0.45f)
        val ry = (rx * 0.19f).coerceIn(12f, 38f)
        val cy = (maxY + ry * 0.08f).coerceAtMost(height - ry - 6f)
        // Draw BEHIND the console using DST_OVER so it never paints over bottom hardware
        shadowPaint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_OVER)
        shadowPaint.style = Paint.Style.FILL
        shadowPaint.shader = RadialGradient(
            cx, cy, rx,
            intArrayOf(0xAA000000.toInt(), 0x48000000, 0x00000000),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP,
        )
        bmpCanvas.save()
        bmpCanvas.scale(1f, ry / rx, cx, cy)
        bmpCanvas.drawCircle(cx, cy, rx, shadowPaint)
        bmpCanvas.restore()

        // Crisp subtle turntable halo ring right on the contact plane
        shadowPaint.shader = null
        shadowPaint.style = Paint.Style.STROKE
        shadowPaint.strokeWidth = 1.4f
        shadowPaint.color = 0x20FFFFFF
        bmpCanvas.drawOval(RectF(cx - rx * 1.10f, cy - ry * 1.15f, cx + rx * 1.10f, cy + ry * 1.15f), shadowPaint)

        shadowPaint.style = Paint.Style.FILL
        shadowPaint.xfermode = null
    }

    private fun draw3dDecal(
        d: Decal3d,
        xformPoint: (Float, Float, Float, Int, FloatArray) -> Unit,
        xformNormal: (Float, Float, Float, Int, FloatArray) -> Unit,
        camDist: Float,
        focal: Float,
        halfW: Float,
        halfH: Float,
        poweredOn: Boolean,
    ) {
        val nrm = FloatArray(3)
        xformNormal(d.nx, d.ny, d.nz, d.partId, nrm)
        if (nrm[2] < 0.14f) return // Facing away from camera

        val p0 = FloatArray(3); val p1 = FloatArray(3); val p2 = FloatArray(3); val p3 = FloatArray(3)
        xformPoint(d.tlX, d.tlY, d.tlZ, d.partId, p0)
        xformPoint(d.trX, d.trY, d.trZ, d.partId, p1)
        xformPoint(d.brX, d.brY, d.brZ, d.partId, p2)
        xformPoint(d.blX, d.blY, d.blZ, d.partId, p3)

        // Check center Z visibility against Z-buffer so decals never bleed through solid parts
        val midX = (p0[0] + p1[0] + p2[0] + p3[0]) * 0.25f
        val midY = (p0[1] + p1[1] + p2[1] + p3[1]) * 0.25f
        val midZ = (p0[2] + p1[2] + p2[2] + p3[2]) * 0.25f
        val midInv = 1f / (camDist - midZ).coerceAtLeast(0.45f)
        val msx = (halfW + midX * focal * midInv).toInt().coerceIn(0, width - 1)
        val msy = (halfH - midY * focal * midInv).toInt().coerceIn(0, height - 1)
        if (midZ < zBuf[msy * width + msx] - 0.08f) return

        fun proj(p: FloatArray): Pair<Float, Float> {
            val inv = 1f / (camDist - p[2]).coerceAtLeast(0.45f)
            return (halfW + p[0] * focal * inv) to (halfH - p[1] * focal * inv)
        }
        val s0 = proj(p0); val s1 = proj(p1); val s2 = proj(p2); val s3 = proj(p3)

        val tex = DecalCache.get(d, poweredOn)
        val src = floatArrayOf(0f, 0f, tex.width.toFloat(), 0f, tex.width.toFloat(), tex.height.toFloat(), 0f, tex.height.toFloat())
        val dst = floatArrayOf(s0.first, s0.second, s1.first, s1.second, s2.first, s2.second, s3.first, s3.second)
        polyMatrix.reset()
        if (!polyMatrix.setPolyToPoly(src, 0, dst, 0, 4)) return

        // Angle-coupled shading on decal so it integrates naturally with lighting
        val shade = (0.58f + 0.42f * nrm[2].coerceIn(0f, 1f)).coerceIn(0.4f, 1f)
        val sByte = (shade * 255f).toInt().coerceIn(0, 255)
        decalPaint.colorFilter = if (d.style == DecalStyle.SCREEN_BOOT && poweredOn) null else {
            android.graphics.LightingColorFilter(AndroidColor.rgb(sByte, sByte, sByte), 0)
        }
        bmpCanvas.save()
        bmpCanvas.concat(polyMatrix)
        bmpCanvas.drawBitmap(tex, 0f, 0f, decalPaint)
        bmpCanvas.restore()
        decalPaint.colorFilter = null
    }
}

private fun blendArgb(a: Int, b: Int, t: Float): Int {
    val inv = 1f - t
    val r = (((a ushr 16) and 0xFF) * inv + ((b ushr 16) and 0xFF) * t).toInt().coerceIn(0, 255)
    val g = (((a ushr 8) and 0xFF) * inv + ((b ushr 8) and 0xFF) * t).toInt().coerceIn(0, 255)
    val bl = ((a and 0xFF) * inv + (b and 0xFF) * t).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
}

/** Caches crisp vector-rendered decal bitmaps (branding badges, jewels, boot screens, serial plates). */
private object DecalCache {
    private val cache = HashMap<String, Bitmap>(64)

    fun get(d: Decal3d, poweredOn: Boolean): Bitmap {
        val key = "${d.style}_${d.text}_${d.subText}_${d.textArgb}_${d.bgArgb}_${d.accentArgb}_$poweredOn"
        cache[key]?.let { return it }
        val isSquare = d.style == DecalStyle.GAMECUBE_JEWEL ||
            d.style == DecalStyle.PS1_BADGE ||
            d.style == DecalStyle.DREAMCAST_SWIRL ||
            d.style == DecalStyle.SATURN_LID_LOGO
        val w = if (isSquare) 240 else 360
        val h = when {
            isSquare -> 240
            d.style == DecalStyle.PS2_TOP_LOGO -> 180
            d.style == DecalStyle.GC_FACEPLATE_MARKS -> 160
            else -> 120
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        when (d.style) {
            DecalStyle.TEXT_ONLY -> {
                if (d.bgArgb != 0) {
                    p.color = d.bgArgb
                    c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 14f, 14f, p)
                }
                tp.color = d.textArgb
                tp.textSize = if (d.subText.isEmpty()) 44f else 38f
                c.drawText(d.text, w * 0.5f, if (d.subText.isEmpty()) h * 0.64f else h * 0.48f, tp)
                if (d.subText.isNotEmpty()) {
                    tp.textSize = 22f
                    tp.letterSpacing = 0.08f
                    c.drawText(d.subText, w * 0.5f, h * 0.80f, tp)
                }
            }
            DecalStyle.GAMECUBE_JEWEL -> {
                p.color = 0xFF101218.toInt()
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.47f, p)
                // Glossy circular dome specular highlight
                p.shader = android.graphics.LinearGradient(
                    w * 0.15f, h * 0.10f, w * 0.85f, h * 0.85f,
                    intArrayOf(0x36FFFFFF, 0x06FFFFFF, 0x00000000),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.45f, p)
                p.shader = null
                p.style = Paint.Style.STROKE
                p.strokeWidth = 4f
                p.color = 0x55FFFFFF
                c.drawCircle(w * 0.5f, h * 0.5f, w * 0.44f, p)
                p.style = Paint.Style.FILL
                tp.color = 0xFFECEEF6.toInt()
                tp.textSize = 19f
                tp.letterSpacing = 0.14f
                c.drawText("NINTENDO", w * 0.5f, h * 0.45f, tp)
                tp.textSize = 27f
                tp.letterSpacing = 0.06f
                c.drawText("GAMECUBE", w * 0.5f, h * 0.63f, tp)
            }
            DecalStyle.GC_FACEPLATE_MARKS -> {
                // Authentic DOL-001 controller port dots (• / •• / ••• / ••••) above ports & SLOT A / SLOT B below flaps!
                p.color = 0xFF565963.toInt()
                val portCenters = floatArrayOf(w * 0.155f, w * 0.385f, w * 0.615f, w * 0.845f)
                for (portIdx in 0..3) {
                    val count = portIdx + 1
                    val cx = portCenters[portIdx]
                    val spacing = 10f
                    val startX = cx - (count - 1) * spacing * 0.5f
                    for (dot in 0 until count) {
                        c.drawCircle(startX + dot * spacing, h * 0.12f, 3.6f, p)
                    }
                }
                tp.color = 0xFF565963.toInt()
                tp.textSize = 15f
                tp.letterSpacing = 0.08f
                c.drawText("SLOT A", w * 0.27f, h * 0.94f, tp)
                c.drawText("SLOT B", w * 0.73f, h * 0.94f, tp)
            }
            DecalStyle.PS1_BADGE -> {
                // Iconic 4-color retro PlayStation P/S emblem + PlayStation wordmark below!
                p.color = 0xFFD92B2B.toInt()
                c.drawRoundRect(RectF(w * 0.43f, h * 0.10f, w * 0.56f, h * 0.66f), 7f, 7f, p)
                p.color = 0xFFF2C12E.toInt()
                c.drawRoundRect(RectF(w * 0.52f, h * 0.16f, w * 0.72f, h * 0.44f), 12f, 12f, p)
                p.color = 0xFF1F9D73.toInt()
                c.drawRoundRect(RectF(w * 0.18f, h * 0.45f, w * 0.48f, h * 0.62f), 10f, 10f, p)
                p.color = 0xFF2864CC.toInt()
                c.drawRoundRect(RectF(w * 0.52f, h * 0.48f, w * 0.82f, h * 0.63f), 10f, 10f, p)
                if (d.text != "ICON_ONLY") {
                    tp.color = 0xFF262830.toInt()
                    tp.textSize = 29f
                    tp.letterSpacing = 0.02f
                    c.drawText("PlayStation", w * 0.5f, h * 0.86f, tp)
                }
            }
            DecalStyle.PS2_TOP_LOGO -> {
                // Authentic Sony SCPH-30001 geometric angular cyan-blue PS2 line-art logo + PlayStation 2 subtext!
                p.style = Paint.Style.STROKE
                p.strokeWidth = 9.5f
                p.strokeCap = Paint.Cap.SQUARE
                p.strokeJoin = Paint.Join.MITER
                p.shader = android.graphics.LinearGradient(
                    w * 0.12f, h * 0.18f, w * 0.88f, h * 0.68f,
                    intArrayOf(0xFF1E5EE8.toInt(), 0xFF399BFF.toInt(), 0xFF2678F0.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                // Geometric 'P'
                val pPath = android.graphics.Path().apply {
                    moveTo(w * 0.14f, h * 0.64f)
                    lineTo(w * 0.14f, h * 0.22f)
                    lineTo(w * 0.34f, h * 0.22f)
                    lineTo(w * 0.34f, h * 0.44f)
                    lineTo(w * 0.18f, h * 0.44f)
                }
                c.drawPath(pPath, p)
                // Geometric 'S'
                val sPath = android.graphics.Path().apply {
                    moveTo(w * 0.60f, h * 0.22f)
                    lineTo(w * 0.40f, h * 0.22f)
                    lineTo(w * 0.40f, h * 0.43f)
                    lineTo(w * 0.59f, h * 0.43f)
                    lineTo(w * 0.59f, h * 0.64f)
                    lineTo(w * 0.39f, h * 0.64f)
                }
                c.drawPath(sPath, p)
                // Geometric '2'
                val n2Path = android.graphics.Path().apply {
                    moveTo(w * 0.66f, h * 0.22f)
                    lineTo(w * 0.86f, h * 0.22f)
                    lineTo(w * 0.86f, h * 0.43f)
                    lineTo(w * 0.66f, h * 0.43f)
                    lineTo(w * 0.66f, h * 0.64f)
                    lineTo(w * 0.86f, h * 0.64f)
                }
                c.drawPath(n2Path, p)
                p.shader = null
                p.style = Paint.Style.FILL
                tp.color = 0xFF568CE8.toInt()
                tp.textSize = 20f
                tp.letterSpacing = 0.08f
                c.drawText("PlayStation 2", w * 0.5f, h * 0.88f, tp)
            }
            DecalStyle.DREAMCAST_SWIRL -> {
                p.style = Paint.Style.STROKE
                p.strokeCap = Paint.Cap.ROUND
                p.color = d.accentArgb
                p.strokeWidth = 13f
                c.drawArc(RectF(46f, 22f, w - 46f, h - 78f), 18f, 290f, false, p)
                p.strokeWidth = 9.5f
                c.drawArc(RectF(72f, 48f, w - 72f, h - 104f), 40f, 260f, false, p)
                p.strokeWidth = 7.5f
                c.drawArc(RectF(96f, 72f, w - 96f, h - 128f), 60f, 210f, false, p)
                p.style = Paint.Style.FILL
                tp.color = 0xFF3E4048.toInt()
                tp.textSize = 28f
                c.drawText("Dreamcast", w * 0.5f, h * 0.88f, tp)
            }
            DecalStyle.SATURN_LID_LOGO -> {
                // Iconic Sega Saturn ringed planet + SEGA SATURN wordmark matching console_saturn.webp
                p.color = 0xFFDCE2EC.toInt()
                c.drawCircle(w * 0.5f, h * 0.36f, w * 0.14f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 7f
                p.color = 0xFFB8C2D4.toInt()
                c.save()
                c.rotate(-18f, w * 0.5f, h * 0.36f)
                c.drawOval(RectF(w * 0.20f, h * 0.28f, w * 0.80f, h * 0.44f), p)
                c.restore()
                p.style = Paint.Style.FILL
                tp.color = 0xFFDCE2EE.toInt()
                tp.textSize = 24f
                tp.letterSpacing = 0.08f
                c.drawText("SEGA SATURN", w * 0.5f, h * 0.74f, tp)
            }
            DecalStyle.GENESIS_BADGE -> {
                // Iconic Sega Genesis Model 2 white oval GENESIS emblem matching console_genesis.webp
                p.style = Paint.Style.STROKE
                p.strokeWidth = 4f
                p.color = 0xFFDCE0EA.toInt()
                c.drawOval(RectF(w * 0.08f, h * 0.14f, w * 0.92f, h * 0.86f), p)
                p.style = Paint.Style.FILL
                tp.color = 0xFFECEFF6.toInt()
                tp.textSize = 40f
                tp.letterSpacing = 0.08f
                c.drawText("GENESIS", w * 0.5f, h * 0.64f, tp)
            }
            DecalStyle.N64_BADGE -> {
                // Glossy black trapezoidal NINTENDO 64 front nose badge + 4-color 3D N cube!
                p.color = 0xFF0E1015.toInt()
                val trap = android.graphics.Path().apply {
                    moveTo(w * 0.05f, h * 0.06f)
                    lineTo(w * 0.95f, h * 0.06f)
                    lineTo(w * 0.84f, h * 0.94f)
                    lineTo(w * 0.16f, h * 0.94f)
                    close()
                }
                c.drawPath(trap, p)
                tp.color = 0xFFF2F4FA.toInt()
                tp.textSize = 28f
                tp.letterSpacing = 0.08f
                c.drawText("NINTENDO 64", w * 0.5f, h * 0.36f, tp)
                // 4-color 3D N cube emblem
                p.color = 0xFF1FA64B.toInt()
                c.drawRect(w * 0.36f, h * 0.46f, w * 0.44f, h * 0.84f, p)
                p.color = 0xFF2260D8.toInt()
                c.drawRect(w * 0.56f, h * 0.46f, w * 0.64f, h * 0.84f, p)
                p.color = 0xFFE53228.toInt()
                val diag = android.graphics.Path().apply {
                    moveTo(w * 0.42f, h * 0.46f); lineTo(w * 0.50f, h * 0.46f)
                    lineTo(w * 0.58f, h * 0.84f); lineTo(w * 0.50f, h * 0.84f); close()
                }
                c.drawPath(diag, p)
                p.color = 0xFFF2C222.toInt()
                c.drawRect(w * 0.44f, h * 0.44f, w * 0.56f, h * 0.52f, p)
            }
            DecalStyle.SNES_RAINBOW -> {
                // Iconic PAL SNES / Super Famicom 4-color diagonal ovals + SUPER NINTENDO wordmark
                val cols = intArrayOf(0xFFE02828.toInt(), 0xFFF2C422.toInt(), 0xFF2858D8.toInt(), 0xFF209E4E.toInt())
                c.save()
                c.rotate(-22f, w * 0.18f, h * 0.50f)
                for (i in 0..3) {
                    p.color = cols[i]
                    val ox = w * (0.07f + i * 0.065f)
                    c.drawOval(RectF(ox, h * 0.24f, ox + w * 0.055f, h * 0.76f), p)
                }
                c.restore()
                tp.textAlign = Paint.Align.LEFT
                tp.color = 0xFF3E3D46.toInt()
                tp.textSize = 24f
                tp.letterSpacing = 0.03f
                c.drawText("SUPER NINTENDO", w * 0.32f, h * 0.52f, tp)
                tp.textSize = 13f
                tp.letterSpacing = 0.06f
                c.drawText("ENTERTAINMENT SYSTEM", w * 0.32f, h * 0.76f, tp)
                tp.textAlign = Paint.Align.CENTER
            }
            DecalStyle.US_SNES_LOGO -> {
                // Authentic US SNS-001 embossed SUPER NINTENDO typography matching console_snes.webp!
                tp.color = 0xFF625A78.toInt()
                tp.textSize = 31f
                tp.letterSpacing = 0.05f
                c.drawText("SUPER NINTENDO", w * 0.5f, h * 0.48f, tp)
                tp.color = 0xFF726B86.toInt()
                tp.textSize = 14f
                tp.letterSpacing = 0.10f
                c.drawText("ENTERTAINMENT SYSTEM", w * 0.5f, h * 0.78f, tp)
            }
            DecalStyle.NES_DOOR_LOGO -> {
                // Authentic left-aligned red NES-001 cartridge door typography
                tp.textAlign = Paint.Align.LEFT
                tp.color = 0xFFC82230.toInt()
                tp.textSize = 44f
                c.drawText("Nintendo", w * 0.06f, h * 0.52f, tp)
                tp.textSize = 18f
                tp.letterSpacing = 0.07f
                c.drawText("ENTERTAINMENT SYSTEM", w * 0.06f, h * 0.80f, tp)
                tp.textAlign = Paint.Align.CENTER
            }
            DecalStyle.GB_BEZEL_STRIPES -> {
                // Authentic DMG-01 magenta + navy twin bezel stripes & DOT MATRIX header
                p.color = 0xFF9A1E60.toInt()
                c.drawRect(w * 0.03f, h * 0.24f, w * 0.28f, h * 0.38f, p)
                c.drawRect(w * 0.82f, h * 0.24f, w * 0.97f, h * 0.38f, p)
                p.color = 0xFF282B7E.toInt()
                c.drawRect(w * 0.03f, h * 0.54f, w * 0.28f, h * 0.68f, p)
                c.drawRect(w * 0.82f, h * 0.54f, w * 0.97f, h * 0.68f, p)
                tp.color = 0xFFE6E6EC.toInt()
                tp.textSize = 15f
                tp.letterSpacing = 0.05f
                c.drawText("DOT MATRIX WITH STEREO SOUND", w * 0.55f, h * 0.62f, tp)
            }
            DecalStyle.DMG_LOGO -> {
                // Authentic DMG-01 navy "Nintendo GAME BOY TM" printed below the grey bezel
                tp.textAlign = Paint.Align.LEFT
                tp.color = 0xFF292E78.toInt()
                tp.textSize = 26f
                c.drawText("Nintendo", w * 0.04f, h * 0.68f, tp)
                tp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
                tp.textSize = 36f
                tp.letterSpacing = 0.04f
                c.drawText("GAME BOY", w * 0.40f, h * 0.70f, tp)
                tp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                tp.textAlign = Paint.Align.CENTER
            }
            DecalStyle.GBC_BEZEL_LOGO -> {
                // Iconic Game Boy Color bezel: silver-grey GAME BOY + 5-color rainbow COLOR matching console_gbc.webp!
                tp.textAlign = Paint.Align.LEFT
                tp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
                tp.color = 0xFFA4A8B4.toInt()
                tp.textSize = 30f
                c.drawText("GAME BOY", w * 0.06f, h * 0.68f, tp)
                val letters = arrayOf("C", "O", "L", "O", "R")
                val colors = intArrayOf(
                    0xFFE53048.toInt(),
                    0xFF8C46D8.toInt(),
                    0xFF32B854.toInt(),
                    0xFFF0C622.toInt(),
                    0xFF28A4E6.toInt(),
                )
                tp.textSize = 33f
                for (i in letters.indices) {
                    tp.color = colors[i]
                    c.drawText(letters[i], w * (0.56f + i * 0.082f), h * 0.69f, tp)
                }
                tp.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                tp.textAlign = Paint.Align.CENTER
            }
            DecalStyle.DS_3DS_BAR -> {
                // Authentic Nintendo 3DS glossy SELECT · HOME · START bottom bar
                p.color = 0xFF107A92.toInt()
                c.drawRoundRect(RectF(6f, 10f, w - 6f, h - 10f), 16f, 16f, p)
                p.color = 0x44FFFFFF
                c.drawRect(w * 0.33f, 14f, w * 0.34f, h - 14f, p)
                c.drawRect(w * 0.66f, 14f, w * 0.67f, h - 14f, p)
                tp.color = 0xFFEAF6FA.toInt()
                tp.textSize = 24f
                c.drawText("SELECT", w * 0.17f, h * 0.62f, tp)
                c.drawText("HOME", w * 0.50f, h * 0.62f, tp)
                c.drawText("START", w * 0.83f, h * 0.62f, tp)
            }
            DecalStyle.PSP_FRONT_BAR -> {
                // Authentic PSP-1000 bottom curved strip: HOME  - VOL +  PSP  ♪  SELECT  START
                tp.color = 0xFFB8C0CE.toInt()
                tp.textSize = 18f
                c.drawText("HOME", w * 0.11f, h * 0.62f, tp)
                c.drawText("-  VOL  +", w * 0.30f, h * 0.62f, tp)
                tp.color = 0xFFE8ECF6.toInt()
                tp.textSize = 24f
                tp.letterSpacing = 0.12f
                c.drawText("PSP", w * 0.51f, h * 0.64f, tp)
                tp.color = 0xFFB8C0CE.toInt()
                tp.textSize = 17f
                tp.letterSpacing = 0.04f
                c.drawText("SELECT", w * 0.72f, h * 0.62f, tp)
                c.drawText("START", w * 0.89f, h * 0.62f, tp)
            }
            DecalStyle.SWITCH_LOGO -> {
                p.color = 0x38FFFFFF
                c.drawRoundRect(RectF(w * 0.30f, h * 0.16f, w * 0.47f, h * 0.84f), 18f, 18f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 7f
                c.drawRoundRect(RectF(w * 0.53f, h * 0.16f, w * 0.70f, h * 0.84f), 18f, 18f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(w * 0.385f, h * 0.38f, 9f, p)
                c.drawCircle(w * 0.615f, h * 0.62f, 9f, p)
            }
            DecalStyle.SCREEN_BOOT -> {
                p.shader = android.graphics.LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    if (poweredOn) intArrayOf(d.bgArgb, blendArgb(d.bgArgb, d.accentArgb, 0.26f), d.bgArgb)
                    else intArrayOf(0xFF101318.toInt(), 0xFF181E26.toInt(), 0xFF0C0F14.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
                p.shader = null
                if (poweredOn && d.text.isNotEmpty()) {
                    tp.color = d.textArgb
                    tp.textSize = 28f
                    tp.letterSpacing = 0.10f
                    c.drawText(d.text, w * 0.5f, h * 0.58f, tp)
                }
                // Crisp dual-band Blender studio glass softbox reflection streak!
                p.shader = android.graphics.LinearGradient(
                    0f, 0f, w * 0.65f, h.toFloat(),
                    intArrayOf(0x28FFFFFF, 0x0CFFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP,
                )
                val sheen = android.graphics.Path().apply {
                    moveTo(0f, 0f); lineTo(w * 0.46f, 0f); lineTo(w * 0.12f, h.toFloat()); lineTo(0f, h.toFloat()); close()
                }
                c.drawPath(sheen, p)
                p.shader = null
                p.color = 0x16FFFFFF
                val strip = android.graphics.Path().apply {
                    moveTo(w * 0.56f, 0f); lineTo(w * 0.64f, 0f); lineTo(w * 0.30f, h.toFloat()); lineTo(w * 0.22f, h.toFloat()); close()
                }
                c.drawPath(strip, p)
            }
            DecalStyle.PORT_LABEL -> {
                tp.color = d.textArgb
                tp.textSize = 26f
                tp.letterSpacing = 0.08f
                c.drawText(d.text, w * 0.5f, h * 0.66f, tp)
            }
            DecalStyle.SERIAL_PLATE -> {
                p.color = 0xFF1A1C22.toInt()
                c.drawRoundRect(RectF(6f, 6f, w - 6f, h - 6f), 10f, 10f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = 0x44FFFFFF
                c.drawRoundRect(RectF(10f, 10f, w - 10f, h - 10f), 8f, 8f, p)
                p.style = Paint.Style.FILL
                tp.color = 0xFFD8DCE6.toInt()
                tp.textSize = 22f
                c.drawText(d.text, w * 0.5f, h * 0.44f, tp)
                tp.color = 0x99CBD0DC.toInt()
                tp.textSize = 16f
                c.drawText(d.subText, w * 0.5f, h * 0.74f, tp)
            }
        }
        cache[key] = bmp
        return bmp
    }
}


/** Texture pixels for the real console meshes, shared by every viewer (about 4 MB each, 16 MB cap). */
internal object SharedTexturePixels {
    private val cache = object : android.util.LruCache<Any, IntArray>(16 * 1024 * 1024) {
        override fun sizeOf(key: Any, value: IntArray) = value.size * 4
    }
    @Synchronized
    fun get(key: Any, make: () -> IntArray): IntArray = cache.get(key) ?: make().also { cache.put(key, it) }
}

/**
 * Splits a frame's rows into bands and works them on several cores. The calling thread takes bands
 * too, so a frame never waits on an idle pool, and nested or concurrent frames cannot deadlock.
 */
internal object RenderBands {
    private val workers = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
    private val pool: java.util.concurrent.ExecutorService? = if (workers <= 1) null else
        java.util.concurrent.Executors.newFixedThreadPool(workers - 1) { r ->
            Thread(r, "console3d-render").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
        }

    /** Runs [body] over row ranges covering 0 until [height], in parallel. */
    fun run(height: Int, body: (yStart: Int, yEnd: Int) -> Unit) {
        val p = pool
        if (p == null) { body(0, height); return }
        // More bands than cores: the console fills the middle rows, so equal thirds would not balance.
        val bands = workers * 4
        val step = (height + bands - 1) / bands
        val next = java.util.concurrent.atomic.AtomicInteger(0)
        val task = Runnable {
            while (true) {
                val b = next.getAndIncrement()
                if (b >= bands) break
                val y0 = b * step
                if (y0 < height) body(y0, min(height, y0 + step))
            }
        }
        val futures = List(workers - 1) { p.submit(task) }
        task.run()
        futures.forEach { it.get() }
    }
}

