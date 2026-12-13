package com.retrohero.app.ui.components

import android.util.LruCache
import com.retrohero.app.data.ConsoleEditions
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// =================================================================================================
// One-for-One Reference-Matched 3D CAD Console Models
//
// Sculpted from real-world centimetre dimensions, Evan-Amos studio reference photographs, and
// tools/console3d hardware blueprints (Y-up, +Z toward viewer front, +X right).
// Each mesh is compiled once and cached in memory (~3–5 ms build time, zero APK bloat).
// =================================================================================================

internal object Console3dModelLibrary {
    private val cache = LruCache<String, ConsoleMesh3d>(24)

    fun meshFor(systemId: String): ConsoleMesh3d {
        val id = ConsoleEditions.consoleOf(systemId)
        cache.get(id)?.let { return it }
        val built = when (id) {
            "nes" -> buildNes3d()
            "snes" -> buildSnes3d()
            "n64" -> buildN643d()
            "gc" -> buildGameCube3d()
            "psx" -> buildPs13d()
            "ps2" -> buildPs23d()
            "wii" -> buildWii3d()
            "wiiu" -> buildWiiU3d()
            "switch" -> buildSwitch3d()
            "gb" -> buildGameBoy3d(isColor = false)
            "gbc" -> buildGameBoy3d(isColor = true)
            "gba" -> buildGba3d()
            "nds" -> buildClamshell3d(is3ds = false)
            "3ds" -> buildClamshell3d(is3ds = true)
            "psp" -> buildPsp3d()
            "genesis" -> buildGenesis3d()
            "dc" -> buildDreamcast3d()
            "saturn" -> buildSaturn3d()
            "segacd" -> buildSegaCd3d()
            "gg" -> buildGameGear3d()
            "sms" -> buildMasterSystem3d()
            "atari2600", "atari7800" -> buildAtari3d(is7800 = id == "atari7800")
            "neogeo" -> buildNeoGeo3d()
            "pce" -> buildPcEngine3d()
            "vb" -> buildVirtualBoy3d()
            "lynx", "ngp", "ws" -> buildCompactHandheld3d(id)
            else -> buildRetroDeck3d(id)
        }
        cache.put(id, built)
        return built
    }

    // ---------------------------------------------------------------------------------------------
    // 1. Nintendo Entertainment System (NES-001) — 1:1 from tools/console3d/nes.py & Evan-Amos ref
    // ---------------------------------------------------------------------------------------------
    private fun buildNes3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 25.6f; val H = 9.0f; val D = 20.3f
        val zs = 4.45f; val fz = D * 0.5f; val bz = -D * 0.5f

        val light = mat(0xFFD1D0CA, MaterialRole.PRIMARY_SHELL, roughness = 0.42f, clearcoat = 0.14f)
        val mid = mat(0xFF7D7C79, MaterialRole.SECONDARY_SHELL, roughness = 0.48f)
        val midRec = mat(0xFF6B6A67, MaterialRole.SECONDARY_SHELL, roughness = 0.56f)
        val black = mat(0xFF1A1B1E, MaterialRole.DARK_TRIM, roughness = 0.34f, clearcoat = 0.28f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.90f)
        val seam = mat(0xFF4C4C4E, MaterialRole.DARK_TRIM, roughness = 0.72f)
        val btn = mat(0xFF93918C, MaterialRole.BUTTON, roughness = 0.40f)
        val grip = mat(0xFFEBEAE6, MaterialRole.PRIMARY_SHELL, roughness = 0.36f)
        val led = mat(0xFFFF2C38, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        val rcaRed = mat(0xFFD63232, MaterialRole.ACCENT, roughness = 0.34f)
        val rcaYel = mat(0xFFE8BA24, MaterialRole.ACCENT, roughness = 0.34f)
        val rubber = mat(0xFF1A1B1E, MaterialRole.RUBBER, roughness = 0.80f)

        addInternalPcb(0f, 3.2f, 0f, W * 0.85f, 3.2f, D * 0.82f)

        // Trapezoidal inward-sloping mid-grey lower chassis + 4 corner rubber pads
        addTrapezoidBox(0f, zs * 0.5f, 0f, W - 2.6f, D - 1.7f, W - 0.2f, D - 0.1f, zs, mid)
        for (fx in floatArrayOf(-10.2f, 10.2f)) {
            for (fzFoot in floatArrayOf(-7.8f, 7.8f)) {
                addCylinder(fx, -0.22f, fzFoot, 1.1f, 0.44f, Axis3d.Y, 14, 0.08f, rubber, PART_BODY, 0.7f)
            }
        }
        // Crisp horizontal parting groove between lower and upper shells
        addBox(0f, zs, 0f, W - 0.04f, 0.14f, D - 0.04f, seam, PART_BODY, 0.72f)

        // Upper light-grey shell split around the real hollow 72-pin cartridge bay!
        val upperH = H - zs
        val upperCy = zs + upperH * 0.5f
        addBeveledBox(0f, upperCy, -1.8f, W, upperH, D - 3.6f, 0.28f, light)
        addBeveledBox(-11.15f, upperCy, fz - 1.85f, 3.3f, upperH, 3.7f, 0.22f, light)
        addBeveledBox(9.15f, upperCy, fz - 1.85f, 7.3f, upperH, 3.7f, 0.22f, light)
        addBeveledBox(-1.95f, zs + 0.42f, fz - 1.8f, 15.2f, 0.85f, 3.6f, 0.12f, light)
        addBox(-1.95f, zs + 2.65f, fz - 2.6f, 14.8f, 3.4f, 2.2f, cavity, PART_BODY, 0.55f)

        // Articulated 3D front cartridge door with exact seam outline, white thumb grip & left-aligned red NES logo!
        val doorW = 15.05f; val doorH = H - 5.3f
        addBeveledBox(-1.95f, 5.3f + doorH * 0.5f, fz - 0.15f, doorW, doorH, 0.42f, 0.10f, light, PART_LID)
        addBeveledBox(-1.95f, H - 0.16f, fz - 1.35f, doorW, 0.32f, 2.55f, 0.08f, light, PART_LID)
        // Thin dark door perimeter seam & white raised bottom thumb-grip lip
        addBox(-9.48f, 5.3f + doorH * 0.5f, fz + 0.06f, 0.10f, doorH, 0.08f, seam, PART_LID)
        addBox(-1.95f, 5.30f, fz + 0.06f, doorW, 0.09f, 0.08f, seam, PART_LID)
        addBox(-1.95f, H + 0.01f, fz - 2.60f, doorW, 0.08f, 0.10f, seam, PART_LID)
        addBeveledBox(-1.95f, 5.42f, fz + 0.12f, 3.0f, 0.22f, 0.18f, 0.05f, grip, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = -1.95f, pivotY = H, pivotZ = fz - 0.1f, openRotXDeg = -112f))
        addDecal(
            Decal3d(
                -9.2f, 7.65f, fz + 0.13f, 2.8f, 7.65f, fz + 0.13f,
                2.8f, 5.80f, fz + 0.13f, -9.2f, 5.80f, fz + 0.13f,
                0f, 0f, 1f, partId = PART_LID, style = DecalStyle.NES_DOOR_LOGO,
            ),
        )

        // Signature matte-black vertical/top wrap band + 18 precision light-grey cooling slats!
        val scx = 7.54f; val sw = 3.92f
        addBeveledBox(scx, H * 0.5f + 0.04f, 0f, sw, H + 0.08f, D + 0.12f, 0.20f, black)
        addBox(scx, H - 0.04f, 0f, sw - 0.28f, 0.28f, D - 7.5f, cavity, PART_BODY, 0.72f)
        for (i in 0 until 18) {
            val rz = -6.1f + i * 0.72f
            addBeveledBox(scx, H + 0.07f, rz, sw - 0.20f, 0.22f, 0.40f, 0.05f, light)
        }
        // Subtle front step ledge on the black band right above controller ports 1 & 2
        addBeveledBox(scx, zs + 0.42f, fz + 0.14f, sw - 0.04f, 0.78f, 0.24f, 0.06f, black)

        // Front-right 2 recessed chamfered 7-pin controller sockets + red "1" & "2" labels!
        for (i in 0..1) {
            val px = 6.62f + i * 1.84f
            addBeveledBox(px, 2.45f, fz + 0.10f, 1.56f, 2.60f, 0.28f, 0.08f, black)
            addBox(px, 2.45f, fz + 0.22f, 1.24f, 2.15f, 0.16f, cavity, PART_BODY, 0.65f)
            addBox(px + 0.04f, 2.45f, fz + 0.28f, 0.78f, 1.56f, 0.14f, mid)
            // 7 dark pin sockets inside each port!
            for (r in 0..3) addBox(px - 0.14f, 2.95f - r * 0.34f, fz + 0.35f, 0.18f, 0.18f, 0.06f, cavity)
            for (r in 0..2) addBox(px + 0.22f, 2.78f - r * 0.34f, fz + 0.35f, 0.18f, 0.18f, 0.06f, cavity)
        }
        addDecal(
            Decal3d(
                5.7f, 4.35f, fz + 0.18f, 9.4f, 4.35f, fz + 0.18f,
                9.4f, 3.72f, fz + 0.18f, 5.7f, 3.72f, fz + 0.18f,
                0f, 0f, 1f, text = "1     2", textArgb = 0xFFC82230.toInt(), style = DecalStyle.PORT_LABEL,
            ),
        )

        // Front-left recessed POWER / RESET bay with red printed button labels & square red LED!
        addBox(-6.5f, 2.35f, fz - 0.12f, 7.6f, 3.0f, 0.34f, midRec, PART_BODY, 0.80f)
        addBeveledBox(-7.42f, 2.35f, fz + 0.28f, 2.55f, 0.96f, 0.82f, 0.09f, btn)
        addBeveledBox(-4.62f, 2.35f, fz + 0.28f, 2.55f, 0.96f, 0.82f, 0.09f, btn)
        addDecal(Decal3d(-8.6f, 2.72f, fz + 0.72f, -6.2f, 2.72f, fz + 0.72f, -6.2f, 1.98f, fz + 0.72f, -8.6f, 1.98f, fz + 0.72f, 0f, 0f, 1f, text = "POWER", textArgb = 0xFFC82230.toInt(), style = DecalStyle.PORT_LABEL))
        addDecal(Decal3d(-5.8f, 2.72f, fz + 0.72f, -3.4f, 2.72f, fz + 0.72f, -3.4f, 1.98f, fz + 0.72f, -5.8f, 1.98f, fz + 0.72f, 0f, 0f, 1f, text = "RESET", textArgb = 0xFFC82230.toInt(), style = DecalStyle.PORT_LABEL))
        addBox(-9.42f, 2.38f, fz + 0.12f, 0.44f, 0.44f, 0.22f, led)
        addLed(-9.42f, 2.38f, fz + 0.26f, 0xFFFF2A36, 0.35f)

        // Right-side recessed AUDIO (red) & VIDEO (yellow) RCA jacks!
        addBox(W * 0.5f - 0.2f, 2.65f, -3.9f, 0.5f, 2.3f, 4.4f, cavity, PART_BODY, 0.7f)
        addCylinder(W * 0.5f + 0.06f, 2.65f, -3.1f, 0.42f, 0.45f, Axis3d.X, 14, 0.04f, rcaRed)
        addCylinder(W * 0.5f + 0.06f, 2.65f, -4.7f, 0.42f, 0.45f, Axis3d.X, 14, 0.04f, rcaYel)

        // Rear I/O panel + Nintendo serial plate
        addRearIoCluster(-4.8f, 2.6f, bz - 0.05f, 10.2f, 2.4f, includeRca = false)
        addDecal(
            Decal3d(
                8.8f, 3.6f, bz - 0.14f, 1.6f, 3.6f, bz - 0.14f,
                1.6f, 1.4f, bz - 0.14f, 8.8f, 1.4f, bz - 0.14f,
                0f, 0f, -1f, text = "NINTENDO CO., LTD.", subText = "MODEL NO. NES-001 · 1985",
                style = DecalStyle.SERIAL_PLATE,
            ),
        )
    }.build(defaultElevationDeg = 22f, defaultYawDeg = -28f)

    // ---------------------------------------------------------------------------------------------
    // 2. Super Nintendo / Super Famicom (SNS-001) — 1:1 from tools/console3d/snes.py
    // ---------------------------------------------------------------------------------------------
    private fun buildSnes3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 20.0f; val D = 24.2f; val topY = 6.0f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val body = mat(0xFFB4B2B8, MaterialRole.PRIMARY_SHELL, roughness = 0.44f, clearcoat = 0.15f)
        val deck = mat(0xFFA09FA6, MaterialRole.SECONDARY_SHELL, roughness = 0.48f)
        val frame = mat(0xFFDAD9D7, MaterialRole.PRIMARY_SHELL, roughness = 0.42f)
        val plinth = mat(0xFF5D5E64, MaterialRole.DARK_TRIM, roughness = 0.58f)
        val cavity = mat(0xFF0E0F13, MaterialRole.CAVITY, roughness = 0.88f)
        val purple = mat(0xFF5A4BA8, MaterialRole.ACCENT, roughness = 0.34f, clearcoat = 0.28f)
        val lavender = mat(0xFF9C8FCC, MaterialRole.BUTTON, roughness = 0.34f, clearcoat = 0.25f)
        val gold = mat(0xFFCFA848, MaterialRole.METAL, roughness = 0.28f, metallic = 0.85f)
        val led = mat(0xFFFF2E3A, MaterialRole.LED, roughness = 0.2f, emissive = 0.9f)

        addInternalPcb(0f, 2.8f, 0f, W * 0.82f, 2.4f, D * 0.82f)

        // Dark plinth base + rounded-corner lower & upper shells (exact 2.6 cm radii!)
        addExtrudedPolygon(roundedRect2D(W - 2.6f, D - 2.6f, 1.8f, 1.8f, 1.8f, 1.8f, 5), 1.4f, 0f, 0.7f, 0f, Axis3d.Y, 0.14f, plinth)
        addExtrudedPolygon(roundedRect2D(W, D, 2.6f, 2.6f, 2.6f, 2.6f, 6), 2.6f, 0f, 2.7f, 0f, Axis3d.Y, 0.28f, body)
        addExtrudedPolygon(roundedRect2D(W - 0.1f, D - 0.1f, 2.6f, 2.6f, 2.6f, 2.6f, 6), 2.1f, 0f, 5.0f, 0f, Axis3d.Y, 0.65f, body)

        // Recessed top deck & raised cartridge hump with deep cartridge slot + gold connector pins
        addExtrudedPolygon(roundedRect2D(16.6f, 16.8f, 1.2f, 1.2f, 1.2f, 1.2f, 4), 0.25f, 0f, topY + 0.08f, -1.8f, Axis3d.Y, 0.06f, deck)
        addExtrudedPolygon(roundedRect2D(14.8f, 8.8f, 0.7f, 0.7f, 0.7f, 0.7f, 4), 1.0f, 0f, topY + 0.46f, -5.8f, Axis3d.Y, 0.22f, body)
        addBox(0f, topY + 0.78f, -5.8f, 13.4f, 0.65f, 3.2f, cavity, PART_BODY, 0.60f)
        addBox(0f, topY + 0.60f, -5.8f, 11.4f, 0.22f, 0.45f, gold)

        // Framed recessed wells around POWER, EJECT, RESET switches + red Power LED!
        for (bx in floatArrayOf(-5.3f, 5.3f)) {
            addExtrudedPolygon(roundedRect2D(3.15f, 4.25f, 0.4f, 0.4f, 0.4f, 0.4f, 4), 0.14f, bx, topY + 0.14f, 2.6f, Axis3d.Y, 0.04f, frame)
            addExtrudedPolygon(roundedRect2D(2.85f, 3.95f, 0.3f, 0.3f, 0.3f, 0.3f, 4), 0.12f, bx, topY + 0.17f, 2.6f, Axis3d.Y, 0f, cavity, PART_BODY, 0.7f)
        }
        addBeveledBox(-5.3f, topY + 0.38f, 2.6f, 2.55f, 0.56f, 3.45f, 0.12f, purple)
        addBox(0f, topY + 0.14f, 2.6f, 6.0f, 0.16f, 4.35f, cavity, PART_BODY, 0.7f)
        addBeveledBox(0f, topY + 0.40f, 2.6f, 5.65f, 0.62f, 4.05f, 0.18f, lavender)
        addBeveledBox(5.3f, topY + 0.38f, 2.6f, 2.55f, 0.56f, 3.45f, 0.12f, lavender)
        addCylinder(-7.5f, topY + 0.18f, 3.0f, 0.24f, 0.22f, Axis3d.Y, 12, 0.04f, led)
        addLed(-7.5f, topY + 0.32f, 3.0f, 0xFFFF2C38, 0.32f)

        // Iconic 4-color diagonal rainbow emblem + SUPER NINTENDO fascia!
        addDecal(
            Decal3d(
                -7.2f, topY + 0.14f, 6.2f, 7.2f, topY + 0.14f, 6.2f,
                7.2f, topY + 0.14f, 9.8f, -7.2f, topY + 0.14f, 9.8f,
                0f, 1f, 0f, style = DecalStyle.SNES_RAINBOW,
            ),
        )

        // Front pill-shaped recessed controller band + 2 D-shaped 7-pin controller sockets
        addExtrudedPolygon(roundedRect2D(14.8f, 3.0f, 1.4f, 1.4f, 1.4f, 1.4f, 5), 0.35f, 0f, 3.4f, fz - 0.05f, Axis3d.Z, 0.08f, deck)
        for (px in floatArrayOf(-3.4f, 3.4f)) {
            val isLeft = px < 0f
            addExtrudedPolygon(
                roundedRect2D(3.8f, 1.35f, if (isLeft) 0.60f else 0.18f, if (isLeft) 0.18f else 0.60f, if (isLeft) 0.18f else 0.60f, if (isLeft) 0.60f else 0.18f, 4),
                0.28f, px, 3.45f, fz + 0.10f, Axis3d.Z, 0.06f, plinth,
            )
            addBox(px, 3.45f, fz + 0.20f, 3.1f, 0.72f, 0.14f, cavity, PART_BODY, 0.65f)
        }

        addRearIoCluster(0f, 3.1f, bz - 0.04f, 11.4f, 2.2f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    // ---------------------------------------------------------------------------------------------
    // 3. Nintendo 64 (NUS-001) — 1:1 from console_n64_hd.jpg (Organic sculpted arch + charcoal bay + N64 badge!)
    // ---------------------------------------------------------------------------------------------
    private fun buildN643d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 26.0f; val D = 19.0f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val shell = mat(0xFF33353C, MaterialRole.PRIMARY_SHELL, roughness = 0.36f, clearcoat = 0.28f)
        val trim = mat(0xFF282A31, MaterialRole.SECONDARY_SHELL, roughness = 0.42f)
        val portLight = mat(0xFFB8BBC4, MaterialRole.BUTTON, roughness = 0.38f)
        val flap = mat(0xFF565962, MaterialRole.BUTTON, roughness = 0.42f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.88f)
        val gold = mat(0xFFD2AA44, MaterialRole.METAL, roughness = 0.26f, metallic = 0.85f)
        val led = mat(0xFFFF242E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        val rubber = mat(0xFF1A1B20, MaterialRole.RUBBER, roughness = 0.78f)

        addInternalPcb(0f, 2.8f, -0.4f, W * 0.78f, 2.6f, D * 0.76f)

        // Sculpted main dome chassis + smooth layered arched upper carapace + twin rounded front legs!
        addExtrudedPolygon(roundedRect2D(W, D - 1.6f, 3.0f, 3.0f, 3.6f, 3.6f, 7), 4.4f, 0f, 2.6f, -0.6f, Axis3d.Y, 0.85f, shell)
        addExtrudedPolygon(roundedRect2D(W - 2.4f, D - 3.8f, 3.2f, 3.2f, 3.4f, 3.4f, 7), 2.5f, 0f, 5.2f, -0.9f, Axis3d.Y, 1.05f, shell)
        // Twin iconic rounded front corner legs with recessed dark rubber feet underneath
        for (lx in floatArrayOf(-9.4f, 9.4f)) {
            addCylinder(lx, 2.4f, fz - 2.3f, 3.7f, 4.4f, Axis3d.Y, 24, 0.72f, shell)
            addCylinder(lx, 0.15f, fz - 2.3f, 2.9f, 0.65f, Axis3d.Y, 20, 0.10f, rubber, PART_BODY, 0.75f)
        }
        // Central arched front nose hump above the NINTENDO 64 badge
        addExtrudedPolygon(roundedRect2D(10.8f, 4.2f, 1.4f, 1.4f, 1.4f, 1.4f, 5), 2.6f, 0f, 4.4f, fz - 2.6f, Axis3d.Y, 0.65f, shell)

        // Curved recessed cartridge slot + twin dark-grey spring dust doors + 16-slot cooling louver row!
        addExtrudedPolygon(roundedRect2D(14.8f, 4.6f, 1.1f, 1.1f, 1.1f, 1.1f, 5), 0.55f, 0f, 6.42f, -4.4f, Axis3d.Y, 0.18f, trim)
        addBox(0f, 6.66f, -4.4f, 12.6f, 0.34f, 2.4f, cavity, PART_BODY, 0.58f)
        addBeveledBox(0f, 6.76f, -5.05f, 12.2f, 0.16f, 0.92f, 0.04f, flap)
        addBeveledBox(0f, 6.76f, -3.75f, 12.2f, 0.16f, 0.92f, 0.04f, flap)
        addBox(0f, 6.58f, -4.4f, 10.6f, 0.14f, 0.30f, gold)
        // Exact 16-slot black ventilation louver row right in front of the cartridge slot!
        for (i in 0 until 16) {
            val vx = -5.6f + i * 0.746f
            addBox(vx, 6.46f, -1.25f, 0.34f, 0.24f, 1.15f, cavity, PART_BODY, 0.65f)
        }

        // Authentic flush charcoal-grey MEMORY EXPANSION hatch cover (NOT bright red!)
        addExtrudedPolygon(roundedRect2D(6.8f, 4.2f, 0.85f, 0.85f, 0.85f, 0.85f, 5), 0.24f, 0f, 6.38f, 2.35f, Axis3d.Y, 0.08f, cavity, PART_BODY, 0.72f)
        addExtrudedPolygon(roundedRect2D(6.5f, 3.9f, 0.75f, 0.75f, 0.75f, 0.75f, 5), 0.28f, 0f, 6.42f, 2.35f, Axis3d.Y, 0.08f, shell)
        addBeveledBox(0f, 6.56f, 0.85f, 1.35f, 0.16f, 0.38f, 0.04f, trim)

        // Recessed oval wells + curved dark-grey POWER slide switch (left) & RESET pill (right)!
        addExtrudedPolygon(roundedRect2D(2.5f, 4.2f, 1.1f, 1.1f, 1.1f, 1.1f, 5), 0.26f, -7.2f, 5.52f, 2.7f, Axis3d.Y, 0.08f, trim)
        addExtrudedPolygon(roundedRect2D(1.9f, 3.2f, 0.85f, 0.85f, 0.85f, 0.85f, 5), 0.56f, -7.2f, 5.74f, 2.7f, Axis3d.Y, 0.18f, flap)
        addExtrudedPolygon(roundedRect2D(2.5f, 4.2f, 1.1f, 1.1f, 1.1f, 1.1f, 5), 0.26f, 7.2f, 5.52f, 2.7f, Axis3d.Y, 0.08f, trim)
        addExtrudedPolygon(roundedRect2D(1.9f, 3.2f, 0.85f, 0.85f, 0.85f, 0.85f, 5), 0.48f, 7.2f, 5.70f, 2.7f, Axis3d.Y, 0.16f, flap)

        // Iconic glossy black trapezoidal NINTENDO 64 nose badge + 4-color N cube + oval red POWER LED below!
        addDecal(
            Decal3d(
                -2.6f, 4.35f, fz - 0.60f, 2.6f, 4.35f, fz - 0.60f,
                2.6f, 2.15f, fz - 0.45f, -2.6f, 2.15f, fz - 0.45f,
                0f, 0.22f, 0.97f, style = DecalStyle.N64_BADGE,
            ),
        )
        addExtrudedPolygon(roundedRect2D(1.15f, 0.42f, 0.20f, 0.20f, 0.20f, 0.20f, 4), 0.24f, 0f, 1.35f, fz - 0.72f, Axis3d.Z, 0.05f, led)
        addLed(0f, 1.35f, fz - 0.52f, 0xFFFF242E, 0.36f)

        // 4 iconic LIGHT-GREY rounded-D controller port collars flanking the nose badge (2 left, 2 right)!
        for (px in floatArrayOf(-7.1f, -3.95f, 3.95f, 7.1f)) {
            addCylinder(px, 2.35f, fz - 0.86f, 1.32f, 0.36f, Axis3d.Z, 18, 0.08f, portLight)
            addExtrudedPolygon(roundedRect2D(1.65f, 1.05f, 0.36f, 0.36f, 0.18f, 0.18f, 4), 0.22f, px, 2.38f, fz - 0.70f, Axis3d.Z, 0.04f, cavity, PART_BODY, 0.60f)
            // 3 tiny horizontal socket pins
            for (k in -1..1) addBox(px + k * 0.42f, 2.38f, fz - 0.60f, 0.22f, 0.22f, 0.08f, portLight)
        }

        addRearIoCluster(0f, 2.6f, bz + 0.4f, 13.0f, 2.6f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -22f)

    // ---------------------------------------------------------------------------------------------
    // 4. Nintendo GameCube (DOL-001) — 1:1 from console_gc_closed_hd.jpg
    //    Flush rounded-square lid + black jewel, grey POWER / indigo RESET & OPEN, ports ABOVE slots,
    //    square 5×5 side exhaust vents, and BLACK rear carrying handle!
    // ---------------------------------------------------------------------------------------------
    private fun buildGameCube3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 15.0f; val H = 11.0f; val D = 16.1f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val indigo = mat(0xFF4F4698, MaterialRole.PRIMARY_SHELL, roughness = 0.36f, clearcoat = 0.24f)
        val frontGrey = mat(0xFFC9CBCF, MaterialRole.SECONDARY_SHELL, roughness = 0.40f)
        val dark = mat(0xFF1A1B20, MaterialRole.DARK_TRIM, roughness = 0.46f, clearcoat = 0.26f)
        val cavity = mat(0xFF0C0D12, MaterialRole.CAVITY, roughness = 0.88f)
        val seam = mat(0xFF282452, MaterialRole.DARK_TRIM, roughness = 0.72f)
        val powerGrey = mat(0xFFD2D4DA, MaterialRole.BUTTON, roughness = 0.32f, clearcoat = 0.28f)
        val metal = mat(0xFFC4CAD4, MaterialRole.METAL, roughness = 0.24f, metallic = 0.85f)
        val lens = mat(0xFF3A88FF, MaterialRole.CHROME, roughness = 0.12f, clearcoat = 0.9f, emissive = 0.22f)
        val led = mat(0xFFFF9826, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        val rubber = mat(0xFF15161A, MaterialRole.RUBBER, roughness = 0.82f)

        addInternalPcb(0f, 4.4f, 0f, W * 0.80f, 4.8f, D * 0.78f)

        // Lower indigo skirt + crisp parting seam + main indigo cube chassis + 4 black corner feet
        addBeveledBox(0f, 1.25f, 0f, W - 0.12f, 2.5f, D - 0.12f, 0.28f, indigo)
        addBox(0f, 2.52f, 0f, W - 0.04f, 0.10f, D - 0.04f, seam, PART_BODY, 0.72f)
        addBeveledBox(0f, 6.50f, 0f, W, 7.90f, D, 0.44f, indigo)
        for (fx in floatArrayOf(-5.6f, 5.6f)) {
            for (fzFoot in floatArrayOf(-6.2f, 6.2f)) {
                addBeveledBox(fx, -0.18f, fzFoot, 1.3f, 0.42f, 1.3f, 0.08f, rubber, PART_BODY, 0.7f)
            }
        }

        // Real 3D recessed circular 8cm Mini-DVD optical disc drive bay cleanly seated on the cube top!
        val topDeckY = 10.45f
        addOpticalDiscBay(0f, topDeckY, -0.35f, radius = 4.65f, depth = 1.45f, wallMat = dark, floorMat = cavity, metalMat = metal, lensMat = lens)

        // 1:1 FLUSH ROUNDED-SQUARE HINGED TOP LID with dark perimeter seam & inlaid glossy black circular jewel!
        val lidCenterY = topDeckY + 0.34f
        addExtrudedPolygon(roundedRect2D(10.6f, 11.4f, 2.2f, 2.2f, 0.8f, 0.8f, 6), 0.12f, 0f, topDeckY + 0.06f, -0.45f, Axis3d.Y, 0f, seam)
        addExtrudedPolygon(roundedRect2D(10.2f, 11.0f, 2.0f, 2.0f, 0.7f, 0.7f, 6), 0.46f, 0f, lidCenterY, -0.45f, Axis3d.Y, 0.12f, indigo, PART_LID)
        addCylinder(0f, topDeckY + 0.14f, -0.35f, 1.45f, 0.14f, Axis3d.Y, 20, 0.04f, dark, PART_LID)
        // Flush inlaid glossy black circular NINTENDO GAMECUBE jewel!
        addCylinder(0f, lidCenterY + 0.24f, -0.35f, 3.15f, 0.10f, Axis3d.Y, 28, 0.03f, dark, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = 0f, pivotY = lidCenterY, pivotZ = -6.0f, openRotXDeg = -76f))
        addDecal(
            Decal3d(
                -2.95f, lidCenterY + 0.31f, -3.30f, 2.95f, lidCenterY + 0.31f, -3.30f,
                2.95f, lidCenterY + 0.31f, 2.60f, -2.95f, lidCenterY + 0.31f, 2.60f,
                0f, 1f, 0f, partId = PART_LID, style = DecalStyle.GAMECUBE_JEWEL,
            ),
        )

        // 1:1 EXACT TOP BUTTONS: Light-grey POWER (back-left), Indigo RESET (front-left), Indigo OPEN (front-right)!
        // Recessed dark circular rings around each button
        addRing(-5.45f, topDeckY + 0.06f, -3.85f, 1.38f, 1.15f, 0.12f, Axis3d.Y, 20, seam)
        addCylinder(-5.45f, topDeckY + 0.18f, -3.85f, 1.15f, 0.36f, Axis3d.Y, 20, 0.10f, powerGrey)
        addRing(-5.45f, topDeckY + 0.06f, 4.95f, 1.25f, 1.02f, 0.12f, Axis3d.Y, 20, seam)
        addCylinder(-5.45f, topDeckY + 0.16f, 4.95f, 1.02f, 0.32f, Axis3d.Y, 20, 0.09f, indigo)
        addRing(5.45f, topDeckY + 0.06f, 4.95f, 1.38f, 1.15f, 0.12f, Axis3d.Y, 20, seam)
        addCylinder(5.45f, topDeckY + 0.16f, 4.95f, 1.15f, 0.32f, Axis3d.Y, 20, 0.09f, indigo)
        // Subtle orange acrylic power LED crescent right in front of the square lid!
        addExtrudedPolygon(roundedRect2D(2.1f, 0.42f, 0.18f, 0.18f, 0.18f, 0.18f, 4), 0.18f, 0f, topDeckY + 0.14f, 5.45f, Axis3d.Y, 0.04f, led)
        addLed(0f, topDeckY + 0.28f, 5.45f, 0xFFFF9826, 0.36f)

        // 1:1 FRONT LIGHT-GREY FACEPLATE: 4 controller ports ON TOP, 2 Memory Card slots (SLOT A / SLOT B) BELOW!
        addExtrudedPolygon(roundedRect2D(W - 2.0f, 6.2f, 0.45f, 0.45f, 0.45f, 0.45f, 5), 0.42f, 0f, 5.35f, fz + 0.06f, Axis3d.Z, 0.12f, frontGrey)
        for (px in floatArrayOf(-4.5f, -1.5f, 1.5f, 4.5f)) {
            addCylinder(px, 6.45f, fz + 0.24f, 1.05f, 0.22f, Axis3d.Z, 18, 0.04f, dark)
            addCylinder(px, 6.45f, fz + 0.32f, 0.80f, 0.16f, Axis3d.Z, 16, 0f, cavity, PART_BODY, 0.62f)
        }
        for (mx in floatArrayOf(-3.15f, 3.15f)) {
            addBeveledBox(mx, 3.55f, fz + 0.22f, 4.45f, 1.05f, 0.20f, 0.06f, frontGrey)
            addBox(mx, 3.55f, fz + 0.30f, 3.90f, 0.36f, 0.12f, cavity, PART_BODY, 0.68f)
        }

        // 1:1 SQUARE 5×5 RECESSED LOUVERED SIDE EXHAUST GRILLES (left & right!)
        for (sx in floatArrayOf(-W * 0.5f - 0.02f, W * 0.5f + 0.02f)) {
            addBox(sx, 5.85f, -0.2f, 0.24f, 5.4f, 5.6f, cavity, PART_BODY, 0.64f)
            for (k in -2..2) {
                addBox(sx, 5.85f + k * 1.05f, -0.2f, 0.28f, 0.24f, 5.6f, indigo)
                addBox(sx, 5.85f, -0.2f + k * 1.08f, 0.28f, 5.4f, 0.24f, indigo)
            }
        }

        // 1:1 BLACK CURVED REAR CARRYING HANDLE ARCH!
        addBeveledBox(-4.6f, 8.8f, bz - 1.25f, 1.15f, 1.15f, 2.7f, 0.22f, dark)
        addBeveledBox(4.6f, 8.8f, bz - 1.25f, 1.15f, 1.15f, 2.7f, 0.22f, dark)
        addBeveledBox(0f, 8.8f, bz - 2.30f, 10.35f, 1.20f, 1.25f, 0.32f, dark)

        addRearIoCluster(0f, 3.2f, bz - 0.05f, 10.6f, 2.6f, includeRca = false)
    }.build(defaultElevationDeg = 22f, defaultYawDeg = -28f)

    // ---------------------------------------------------------------------------------------------
    // 5. PlayStation 1 (SCPH-1001) — 1:1 from console_ps1_closed_hd.jpg
    //    3-zone stepped deck, ribbed side vents, flush circular CD lid + PlayStation wordmark,
    //    recessed front center bridge with 1/2 Memory Cards + 3-lobe DualShock ports!
    // ---------------------------------------------------------------------------------------------
    private fun buildPs13d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 27.0f; val D = 18.8f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val grey = mat(0xFFB2B3B7, MaterialRole.PRIMARY_SHELL, roughness = 0.42f, clearcoat = 0.14f)
        val darkGrey = mat(0xFF93959B, MaterialRole.SECONDARY_SHELL, roughness = 0.46f)
        val seam = mat(0xFF42444B, MaterialRole.DARK_TRIM, roughness = 0.70f)
        val dark = mat(0xFF1F2127, MaterialRole.DARK_TRIM, roughness = 0.50f)
        val cavity = mat(0xFF0C0D12, MaterialRole.CAVITY, roughness = 0.88f)
        val btn = mat(0xFFA7A9B0, MaterialRole.BUTTON, roughness = 0.38f)
        val metal = mat(0xFFC5CCD6, MaterialRole.METAL, roughness = 0.24f, metallic = 0.85f)
        val lens = mat(0xFF3E92FF, MaterialRole.CHROME, roughness = 0.12f, clearcoat = 0.9f, emissive = 0.22f)
        val led = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 2.4f, 0f, W * 0.82f, 2.0f, D * 0.80f)

        // Lower recessed body + 3-zone stepped upper deck (raised left/right wing terraces + center lid bay!)
        addBeveledBox(0f, 1.45f, 0f, W - 0.8f, 2.9f, D - 0.8f, 0.24f, darkGrey)
        addBeveledBox(0f, 3.85f, -0.35f, W - 1.0f, 3.1f, D - 0.7f, 0.32f, grey)
        // Raised left & right curved wing terraces (creating the exact PS1 recessed front center bay!)
        addBeveledBox(-10.15f, 3.92f, 0.15f, 6.7f, 3.28f, D + 0.15f, 0.42f, grey)
        addBeveledBox(10.15f, 3.92f, 0.15f, 6.7f, 3.28f, D + 0.15f, 0.42f, grey)
        // Signature ribbed cooling louvers all along both left & right flanks!
        for (sx in floatArrayOf(-W * 0.5f - 0.04f, W * 0.5f + 0.04f)) {
            for (k in -7..7) {
                addBox(sx, 3.75f, k * 1.05f, 0.22f, 2.0f, 0.46f, seam, PART_BODY, 0.74f)
            }
        }
        // Top-left SONY branding on left wing terrace
        addDecal(
            Decal3d(
                -12.5f, 5.59f, -7.8f, -8.2f, 5.59f, -7.8f,
                -8.2f, 5.59f, -6.2f, -12.5f, 5.59f, -6.2f,
                0f, 1f, 0f, text = "SONY", textArgb = 0xFFF2F4F8.toInt(), style = DecalStyle.PORT_LABEL,
            ),
        )

        // Real 3D recessed circular optical CD drive bay cleanly seated on the center deck!
        val deckY = 5.40f
        addOpticalDiscBay(0f, deckY, -0.65f, radius = 6.55f, depth = 1.35f, wallMat = dark, floorMat = cavity, metalMat = metal, lensMat = lens)

        // 1:1 FLUSH CIRCULAR BEVELED CD LID + concentric seam ring + 4-color PlayStation badge + wordmark!
        addRing(0f, deckY + 0.12f, -0.65f, 7.65f, 7.30f, 0.18f, Axis3d.Y, 36, seam)
        addCylinder(0f, deckY + 0.44f, -0.65f, 7.38f, 0.48f, Axis3d.Y, 36, 0.16f, grey, PART_LID)
        addCylinder(0f, deckY + 0.16f, -0.65f, 1.85f, 0.12f, Axis3d.Y, 20, 0.03f, dark, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = 0f, pivotY = deckY + 0.40f, pivotZ = -7.85f, openRotXDeg = -76f))
        addDecal(
            Decal3d(
                -2.6f, deckY + 0.70f, 0.2f, 2.6f, deckY + 0.70f, 0.2f,
                2.6f, deckY + 0.70f, 4.6f, -2.6f, deckY + 0.70f, 4.6f,
                0f, 1f, 0f, partId = PART_LID, style = DecalStyle.PS1_BADGE,
            ),
        )

        // 1:1 EXACT BUTTONS ON WING TERRACES: Big flat POWER (front-left) + green LED slit, small RESET behind it, big OPEN (front-right)!
        val terraceY = 5.56f
        addRing(-10.15f, terraceY + 0.04f, 5.25f, 2.05f, 1.80f, 0.12f, Axis3d.Y, 24, seam)
        addCylinder(-10.15f, terraceY + 0.14f, 5.25f, 1.80f, 0.28f, Axis3d.Y, 24, 0.08f, btn)
        addDecal(Decal3d(-11.7f, terraceY + 0.30f, 4.7f, -8.6f, terraceY + 0.30f, 4.7f, -8.6f, terraceY + 0.30f, 5.8f, -11.7f, terraceY + 0.30f, 5.8f, 0f, 1f, 0f, text = "POWER", textArgb = 0xFF2FA87C.toInt(), style = DecalStyle.PORT_LABEL))
        addRing(-10.65f, terraceY + 0.04f, 1.65f, 1.05f, 0.88f, 0.10f, Axis3d.Y, 18, seam)
        addCylinder(-10.65f, terraceY + 0.12f, 1.65f, 0.88f, 0.24f, Axis3d.Y, 18, 0.06f, btn)
        addRing(10.15f, terraceY + 0.04f, 5.25f, 2.05f, 1.80f, 0.12f, Axis3d.Y, 24, seam)
        addCylinder(10.15f, terraceY + 0.14f, 5.25f, 1.80f, 0.28f, Axis3d.Y, 24, 0.08f, btn)
        addDecal(Decal3d(8.6f, terraceY + 0.30f, 4.7f, 11.7f, terraceY + 0.30f, 4.7f, 11.7f, terraceY + 0.30f, 5.8f, 8.6f, terraceY + 0.30f, 5.8f, 0f, 1f, 0f, text = "OPEN", textArgb = 0xFF3E7AE0.toInt(), style = DecalStyle.PORT_LABEL))
        // Vertical green Power LED slit right in front of the POWER button!
        addBox(-10.15f, terraceY + 0.06f, 8.05f, 0.36f, 0.22f, 0.92f, led)
        addLed(-10.15f, terraceY + 0.22f, 8.05f, 0xFF34EB6E, 0.34f)

        // 1:1 RECESSED FRONT CENTER BRIDGE with 1 & 2 MEMORY CARD flaps above 3-lobe PlayStation controller sockets!
        for (px in floatArrayOf(-3.45f, 3.45f)) {
            addBeveledBox(px, 2.25f, fz - 0.18f, 5.8f, 2.65f, 0.42f, 0.10f, darkGrey)
            addBox(px, 3.05f, fz + 0.04f, 5.0f, 0.56f, 0.14f, seam, PART_BODY, 0.72f)
            // 3-lobe scalloped 9-pin controller socket
            addBox(px, 1.65f, fz + 0.04f, 4.8f, 1.10f, 0.16f, cavity, PART_BODY, 0.60f)
            for (g in -1..1) {
                addBeveledBox(px + g * 1.48f, 1.65f, fz + 0.10f, 1.24f, 0.74f, 0.12f, 0.04f, dark)
            }
        }

        // Rear Parallel I/O cover + Serial/AV/RCA/AC ports
        addBeveledBox(-8.2f, 2.8f, bz - 0.05f, 6.2f, 2.4f, 0.24f, 0.08f, darkGrey)
        addRearIoCluster(3.4f, 2.8f, bz - 0.05f, 13.6f, 2.4f, includeRca = true)
    }.build(defaultElevationDeg = 26f, defaultYawDeg = -22f)

    // ---------------------------------------------------------------------------------------------
    // 6. PlayStation 2 (SCPH-30001) — 1:1 from tools/console3d/ps2.py
    // ---------------------------------------------------------------------------------------------
    private fun buildPs23d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 30.1f; val H = 7.8f; val D = 18.2f
        val zb = 2.72f; val fz = D * 0.5f; val bz = -D * 0.5f

        val shell = mat(0xFF23252B, MaterialRole.PRIMARY_SHELL, roughness = 0.42f, clearcoat = 0.24f)
        val base = mat(0xFF17181D, MaterialRole.SECONDARY_SHELL, roughness = 0.52f)
        val groove = mat(0xFF090A0D, MaterialRole.CAVITY, roughness = 0.90f)
        val blue = mat(0xFF225AD4, MaterialRole.ACCENT, roughness = 0.34f, clearcoat = 0.32f)
        val metal = mat(0xFFA8B0BC, MaterialRole.METAL, roughness = 0.24f, metallic = 0.85f)
        val greenLed = mat(0xFF2EE86C, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        val blueLed = mat(0xFF3388FF, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 3.6f, 0f, W * 0.84f, 3.2f, D * 0.78f)

        // Recessed asymmetric lower base plinth + blue USB/i.LINK block + 5×12 ribbed vent grille!
        addBeveledBox(-0.9f, zb * 0.5f, 0f, W - 2.9f, zb, D - 1.8f, 0.14f, base)
        val bfz = fz - 0.9f
        addBeveledBox(-11.8f, zb * 0.55f, bfz + 0.08f, 3.8f, zb * 0.82f, 0.28f, 0.06f, blue)
        addBox(-12.5f, zb * 0.72f, bfz + 0.22f, 1.35f, 0.50f, 0.14f, metal)
        addBox(-12.5f, zb * 0.36f, bfz + 0.22f, 1.35f, 0.50f, 0.14f, metal)
        addBox(-11.1f, zb * 0.54f, bfz + 0.22f, 0.58f, 0.68f, 0.14f, metal)
        addBox(0.4f, zb * 0.52f, bfz + 0.04f, 17.8f, zb * 0.72f, 0.18f, groove, PART_BODY, 0.65f)
        for (i in 0..5) addBox(0.4f, 0.38f + i * 0.38f, bfz + 0.12f, 17.8f, 0.12f, 0.16f, base)
        for (k in 0..11) addBox(-8.2f + k * 1.56f, zb * 0.52f, bfz + 0.13f, 0.12f, zb * 0.72f, 0.16f, base)

        // Six crisp horizontal fin layers separated by deep dark cooling grooves!
        val finCount = 6
        val lh = (H - zb) / finCount
        for (i in 0 until finCount) {
            val yBot = zb + i * lh
            val thick = lh - if (i < finCount - 1) 0.16f else 0f
            addBeveledBox(0f, yBot + thick * 0.5f, 0f, W, thick, D, 0.08f, shell)
            if (i < finCount - 1) {
                addBox(0f, yBot + lh - 0.08f, 0f, W - 1.4f, 0.18f, D - 1.4f, groove, PART_BODY, 0.6f)
            }
        }

        // Articulated 3D motorized front disc tray (slides smoothly out along +Z!)
        val trayCx = 5.05f; val trayW = 13.8f; val trayY = zb + lh * 1.45f
        addBeveledBox(trayCx, trayY, fz - 6.6f, trayW, 0.52f, 13.4f, 0.08f, base, PART_TRAY)
        addRing(trayCx, trayY + 0.28f, fz - 6.6f, 5.95f, 5.45f, 0.16f, Axis3d.Y, 28, shell, PART_TRAY)
        addCylinder(trayCx, trayY + 0.24f, fz - 6.6f, 5.45f, 0.12f, Axis3d.Y, 28, 0f, groove, PART_TRAY, 0.68f)
        addCylinder(trayCx, trayY + 0.34f, fz - 6.6f, 0.85f, 0.24f, Axis3d.Y, 16, 0.04f, metal, PART_TRAY)
        addBeveledBox(trayCx, trayY + 0.35f, fz + 0.06f, trayW + 0.1f, lh * 2.1f, 0.32f, 0.06f, shell, PART_TRAY)
        addJoint(JointSpec(partId = PART_TRAY, openTransZ = 11.2f))

        // 2 Memory Card slots + 2 DualShock 2 3-bay controller sockets (left front)
        for (cx in floatArrayOf(-10.4f, -4.9f)) {
            addBeveledBox(cx, 6.2f, fz + 0.06f, 3.8f, 0.54f, 0.22f, 0.04f, groove)
            addBeveledBox(cx, 4.2f, fz + 0.08f, 4.0f, 0.88f, 0.24f, 0.06f, groove)
        }

        // Right-column POWER (green) & EJECT (blue) buttons + glowing LEDs!
        addBeveledBox(13.5f, 6.6f, fz + 0.10f, 1.15f, 1.15f, 0.24f, 0.06f, base)
        addBox(13.5f, 6.6f, fz + 0.24f, 0.42f, 0.42f, 0.12f, greenLed)
        addLed(13.5f, 6.6f, fz + 0.34f, 0xFF2EE86C, 0.35f)
        addBeveledBox(13.5f, 4.1f, fz + 0.10f, 1.15f, 1.15f, 0.24f, 0.06f, base)
        addBox(13.5f, 4.1f, fz + 0.24f, 0.42f, 0.42f, 0.12f, blueLed)
        addLed(13.5f, 4.1f, fz + 0.34f, 0xFF3388FF, 0.32f)

        // Iconic blue PS2 top branding decal!
        addDecal(
            Decal3d(
                -5.6f, H + 0.06f, -3.2f, 5.6f, H + 0.06f, -3.2f,
                5.6f, H + 0.06f, 3.2f, -5.6f, H + 0.06f, 3.2f,
                0f, 1f, 0f, text = "PS2", subText = "PlayStation 2",
                textArgb = 0xFF3A7BFF.toInt(),
            ),
        )

        addBeveledBox(-7.8f, 4.2f, bz - 0.04f, 9.8f, 4.2f, 0.22f, 0.08f, base)
        addRearIoCluster(5.8f, 4.0f, bz - 0.05f, 14.4f, 3.6f, includeRca = false, includeFan = true)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -28f)

    // ---------------------------------------------------------------------------------------------
    // 7. Nintendo Wii (RVL-001) — 1:1 from console_wii_hd.jpg (10° backward lean in silver stand!)
    // ---------------------------------------------------------------------------------------------
    private fun buildWii3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 4.5f; val H = 21.5f; val D = 15.8f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val white = mat(0xFFF3F5F9, MaterialRole.PRIMARY_SHELL, roughness = 0.10f, clearcoat = 0.96f)
        val seamWhite = mat(0xFFD6DAE2, MaterialRole.SECONDARY_SHELL, roughness = 0.30f)
        val silver = mat(0xFFB5BBC5, MaterialRole.METAL, roughness = 0.26f, metallic = 0.74f, clearcoat = 0.36f)
        val discBase = mat(0xFFDCE1EA, MaterialRole.CHROME, roughness = 0.18f, metallic = 0.42f, clearcoat = 0.85f)
        val darkSlot = mat(0xFF0D1118, MaterialRole.CAVITY, roughness = 0.85f)
        val blueLed = mat(0xFF38C4FF, MaterialRole.LED, roughness = 0.12f, emissive = 0.95f)
        val greenLed = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.15f, emissive = 0.95f)
        val btn = mat(0xFFE6EAF2, MaterialRole.BUTTON, roughness = 0.22f)

        // Wide thin circular frosted-silver base disc offset toward the rear + angled silver cradle stand!
        addCylinder(0f, 0.24f, -2.2f, 6.8f, 0.48f, Axis3d.Y, 32, 0.10f, discBase)
        addTrapezoidBox(0f, 2.2f, -0.2f, W + 1.5f, D + 1.6f, W + 1.2f, D + 1.1f, 3.7f, silver)

        // Entire glossy piano-white Wii monolith tilted backward by the EXACT iconic 10° angle!
        withTilt(pivotX = 0f, pivotY = 2.0f, pivotZ = 0f, rotXDeg = -10f) {
            addInternalPcb(0f, H * 0.52f + 1.4f, 0f, W * 0.65f, H * 0.72f, D * 0.74f)
            addBeveledBox(0f, H * 0.5f + 1.4f, 0f, W, H, D, 0.22f, white)

            // Dual top hinged GameCube port covers (PART_LID flips open!)
            addBeveledBox(0f, H + 1.48f, 1.8f, W - 0.35f, 0.24f, D * 0.42f, 0.07f, white, PART_LID)
            addBeveledBox(0f, H + 1.48f, -3.6f, W - 0.35f, 0.24f, D * 0.34f, 0.07f, white, PART_LID)
            addJoint(JointSpec(partId = PART_LID, pivotX = -W * 0.45f, pivotY = H + 1.45f, pivotZ = -0.5f, openRotZDeg = 72f))

            // Right column: Iconic glowing cyan/electric-blue vertical optical disc slot!
            addBeveledBox(0.95f, H * 0.54f + 1.4f, fz + 0.06f, 0.80f, 13.8f, 0.20f, 0.08f, blueLed)
            addBox(0.95f, H * 0.54f + 1.4f, fz + 0.16f, 0.28f, 12.8f, 0.14f, darkSlot, PART_BODY, 0.6f)
            addLed(0.95f, H * 0.54f + 1.4f, fz + 0.28f, 0xFF38C4FF, 0.58f)

            // Left column: exact rectangular POWER pill (+ green LED dot on left), RESET pill, SD door, EJECT pill!
            addBeveledBox(-0.98f, H * 0.85f + 1.4f, fz + 0.08f, 1.48f, 0.64f, 0.18f, 0.08f, btn)
            addBox(-1.42f, H * 0.85f + 1.4f, fz + 0.18f, 0.20f, 0.20f, 0.10f, greenLed)
            addLed(-1.42f, H * 0.85f + 1.4f, fz + 0.28f, 0xFF34EB6E, 0.30f)

            addBeveledBox(-0.98f, H * 0.77f + 1.4f, fz + 0.08f, 1.48f, 0.44f, 0.18f, 0.06f, btn)
            // Vertical SD Card hinged flap with subtle seam outline
            addBox(-0.98f, H * 0.52f + 1.4f, fz + 0.05f, 1.56f, 6.8f, 0.10f, seamWhite)
            addBeveledBox(-0.98f, H * 0.52f + 1.4f, fz + 0.08f, 1.42f, 6.6f, 0.12f, 0.05f, white)
            addBeveledBox(-0.98f, H * 0.22f + 1.4f, fz + 0.08f, 1.48f, 0.62f, 0.18f, 0.08f, btn)

            // Subtle grey Wii logo at bottom front above silver cradle
            addDecal(
                Decal3d(
                    -1.7f, 4.4f, fz + 0.13f, 1.7f, 4.4f, fz + 0.13f,
                    1.7f, 3.1f, fz + 0.13f, -1.7f, 3.1f, fz + 0.13f,
                    0f, 0f, 1f, text = "Wii", textArgb = 0xFF8C929E.toInt(),
                ),
            )

            addRearIoCluster(0f, H * 0.44f + 1.4f, bz - 0.05f, 3.4f, 10.5f, includeRca = false, includeFan = true)
        }
    }.build(defaultElevationDeg = 12f, defaultYawDeg = -32f)

    // ---------------------------------------------------------------------------------------------
    // 8. Nintendo Switch (HAC-001) — Sleek Tablet + Neon Blue & Neon Red Joy-Cons + Rear Kickstand!
    // ---------------------------------------------------------------------------------------------
    private fun buildSwitch3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val tabW = 17.3f; val H = 10.2f; val D = 1.42f
        val jcW = 3.45f; val fz = D * 0.5f; val bz = -D * 0.5f

        val tablet = mat(0xFF1F2127, MaterialRole.DARK_TRIM, roughness = 0.36f, clearcoat = 0.22f)
        val glass = mat(0xFF0E1016, MaterialRole.SCREEN_GLASS, roughness = 0.08f, clearcoat = 0.96f)
        val neonBlue = mat(0xFF0AB9E6, MaterialRole.PRIMARY_SHELL, roughness = 0.32f, clearcoat = 0.32f)
        val neonRed = mat(0xFFFF3C28, MaterialRole.ACCENT, roughness = 0.32f, clearcoat = 0.32f)
        val btn = mat(0xFF1A1B20, MaterialRole.BUTTON, roughness = 0.38f)
        val stick = mat(0xFF282A32, MaterialRole.RUBBER, roughness = 0.65f)
        val metal = mat(0xFFA0A6B2, MaterialRole.METAL, roughness = 0.25f, metallic = 0.8f)

        addInternalPcb(0f, 0f, 0f, tabW * 0.85f, H * 0.78f, D * 0.45f)

        addBeveledBox(0f, 0f, 0f, tabW, H, D, 0.20f, tablet)
        addBeveledBox(0f, 0f, fz + 0.04f, tabW - 0.7f, H - 0.7f, 0.12f, 0.06f, glass)
        addDecal(
            Decal3d(
                -7.0f, 4.0f, fz + 0.14f, 7.0f, 4.0f, fz + 0.14f,
                7.0f, -4.0f, fz + 0.14f, -7.0f, -4.0f, fz + 0.14f,
                0f, 0f, 1f, text = "NINTENDO SWITCH",
                textArgb = 0xFFFFFFFF.toInt(), bgArgb = 0xFFE60012.toInt(), accentArgb = 0xFFFF5252.toInt(),
                style = DecalStyle.SCREEN_BOOT,
            ),
        )

        // Left Neon Blue Joy-Con (with -, Capture, stick, directional buttons, L & ZL!)
        val lx = -(tabW * 0.5f + jcW * 0.5f - 0.08f)
        addExtrudedPolygon(roundedRect2D(jcW, H, 1.85f, 0.12f, 0.12f, 1.85f, 6), D, lx, 0f, 0f, Axis3d.Z, 0.26f, neonBlue)
        addCylinder(lx + 0.1f, 2.0f, fz + 0.36f, 0.92f, 0.62f, Axis3d.Z, 18, 0.14f, stick)
        for (o in arrayOf(0f to 0.92f, 0f to -0.92f, -0.92f to 0f, 0.92f to 0f)) {
            addCylinder(lx + 0.1f + o.first, -1.6f + o.second, fz + 0.18f, 0.34f, 0.28f, Axis3d.Z, 12, 0.06f, btn)
        }
        addBox(lx + 0.95f, 3.65f, fz + 0.14f, 0.58f, 0.16f, 0.14f, btn) // minus
        addBox(lx + 0.85f, -3.55f, fz + 0.14f, 0.44f, 0.44f, 0.14f, btn) // capture
        addBeveledBox(lx - 0.2f, H * 0.5f + 0.08f, -0.05f, jcW * 0.72f, 0.38f, D * 0.78f, 0.12f, btn)
        addBeveledBox(lx - 0.15f, H * 0.38f, bz - 0.24f, jcW * 0.64f, 1.55f, 0.42f, 0.14f, btn) // ZL

        // Right Neon Red Joy-Con (with +, Home, ABXY, lower stick, R & ZR!)
        val rx = (tabW * 0.5f + jcW * 0.5f - 0.08f)
        addExtrudedPolygon(roundedRect2D(jcW, H, 0.12f, 1.85f, 1.85f, 0.12f, 6), D, rx, 0f, 0f, Axis3d.Z, 0.26f, neonRed)
        for (o in arrayOf(0f to 0.92f, 0f to -0.92f, -0.92f to 0f, 0.92f to 0f)) {
            addCylinder(rx - 0.1f + o.first, 2.0f + o.second, fz + 0.18f, 0.34f, 0.28f, Axis3d.Z, 12, 0.06f, btn)
        }
        addCylinder(rx - 0.1f, -1.6f, fz + 0.36f, 0.92f, 0.62f, Axis3d.Z, 18, 0.14f, stick)
        addBox(rx - 0.95f, 3.65f, fz + 0.14f, 0.58f, 0.16f, 0.14f, btn) // plus h
        addBox(rx - 0.95f, 3.65f, fz + 0.14f, 0.16f, 0.58f, 0.14f, btn) // plus v
        addCylinder(rx - 0.85f, -3.55f, fz + 0.14f, 0.28f, 0.14f, Axis3d.Z, 12, 0.04f, btn) // home
        addBeveledBox(rx + 0.2f, H * 0.5f + 0.08f, -0.05f, jcW * 0.72f, 0.38f, D * 0.78f, 0.12f, btn)
        addBeveledBox(rx + 0.15f, H * 0.38f, bz - 0.24f, jcW * 0.64f, 1.55f, 0.42f, 0.14f, btn) // ZR

        addBox(0.8f, H * 0.5f + 0.02f, 0f, 3.6f, 0.16f, 0.65f, metal)
        addBeveledBox(-6.5f, H * 0.5f + 0.08f, 0f, 0.75f, 0.20f, 0.32f, 0.05f, btn)
        addBeveledBox(-4.6f, H * 0.5f + 0.08f, 0f, 1.75f, 0.20f, 0.32f, 0.05f, btn)
        addBeveledBox(5.6f, H * 0.5f + 0.05f, 0f, 2.6f, 0.18f, 0.65f, 0.05f, tablet, PART_LID)
        addBeveledBox(-4.6f, -1.8f, bz - 0.08f, 2.1f, 5.2f, 0.18f, 0.06f, tablet, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = -4.6f, pivotY = 0.8f, pivotZ = bz - 0.06f, openRotXDeg = -46f))

        addDecal(
            Decal3d(
                3.2f, 2.8f, bz - 0.06f, -3.2f, 2.8f, bz - 0.06f,
                -3.2f, -2.8f, bz - 0.06f, 3.2f, -2.8f, bz - 0.06f,
                0f, 0f, -1f, style = DecalStyle.SWITCH_LOGO,
            ),
        )
    }.build(defaultElevationDeg = 8f, defaultYawDeg = -20f)

    // ---------------------------------------------------------------------------------------------
    // 9. Game Boy (DMG-01) & Game Boy Color (CGB-01) — 1:1 from tools/console3d/gb.py
    //    Twin bezel stripes, -26° angled SELECT/START pills, 6 diagonal -60° speaker slots, side wheels!
    // ---------------------------------------------------------------------------------------------
    private fun buildGameBoy3d(isColor: Boolean): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = if (isColor) 7.8f else 9.0f
        val H = if (isColor) 13.3f else 14.8f
        val D = if (isColor) 2.7f else 3.2f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val shellHex = if (isColor) 0xFF7032A8 else 0xFFCFCBC6
        val body = mat(shellHex, MaterialRole.PRIMARY_SHELL, roughness = if (isColor) 0.34f else 0.44f, clearcoat = if (isColor) 0.30f else 0.16f)
        val bezel = mat(if (isColor) 0xFF282930 else 0xFF6B6971, MaterialRole.DARK_TRIM, roughness = 0.36f)
        val lcd = mat(if (isColor) 0xFF3E6A8C else 0xFF6C7D22, MaterialRole.SCREEN_LCD, roughness = 0.14f, clearcoat = 0.88f)
        val black = mat(0xFF1B1C20, MaterialRole.BUTTON, roughness = 0.38f)
        val abMat = mat(if (isColor) 0xFF1F2026 else 0xFF9E1058, MaterialRole.ACCENT, roughness = 0.28f, clearcoat = 0.42f)
        val pill = mat(0xFF606068, MaterialRole.RUBBER, roughness = 0.65f)
        val seam = mat(0xFF8C8B86, MaterialRole.DARK_TRIM, roughness = 0.65f)
        val cavity = mat(0xFF14151A, MaterialRole.CAVITY, roughness = 0.88f)
        val gold = mat(0xFFD2AA44, MaterialRole.METAL, roughness = 0.28f, metallic = 0.85f)
        val led = mat(0xFFFF242E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 0f, 0f, W * 0.78f, H * 0.82f, D * 0.45f)

        val rBR = if (isColor) 1.55f else 2.35f
        addExtrudedPolygon(roundedRect2D(W, H, 0.55f, rBR, 0.55f, 0.55f, 6), D, 0f, 0f, 0f, Axis3d.Z, 0.30f, body)

        // Authentic DMG-01 top cap overhang & horizontal seam groove
        if (!isColor) {
            addBox(0f, H * 0.42f, fz + 0.02f, W - 0.2f, 0.08f, 0.08f, seam)
            addBox(-3.9f, H * 0.45f, fz + 0.02f, 0.08f, 0.75f, 0.08f, seam)
            addBox(3.1f, H * 0.45f, fz + 0.02f, 0.08f, 0.75f, 0.08f, seam)
        }

        // Screen bezel + authentic magenta/navy twin stripes + recessed LCD + red BATTERY LED!
        val bx = -0.2f; val by = H * 0.21f
        addExtrudedPolygon(roundedRect2D(W * 0.79f, H * 0.40f, 0.26f, 1.35f, 0.26f, 0.26f, 5), 0.18f, bx, by, fz + 0.04f, Axis3d.Z, 0.05f, bezel)
        if (!isColor) {
            addDecal(
                Decal3d(
                    bx - W * 0.36f, by + H * 0.19f, fz + 0.15f, bx + W * 0.36f, by + H * 0.19f, fz + 0.15f,
                    bx + W * 0.36f, by + H * 0.14f, fz + 0.15f, bx - W * 0.36f, by + H * 0.14f, fz + 0.15f,
                    0f, 0f, 1f, style = DecalStyle.GB_BEZEL_STRIPES,
                ),
            )
        }
        addBox(bx + 0.15f, by - 0.06f, fz + 0.13f, W * 0.51f, W * 0.49f, 0.06f, lcd)
        addDecal(
            Decal3d(
                bx + 0.15f - W * 0.24f, by - 0.06f + W * 0.23f, fz + 0.18f,
                bx + 0.15f + W * 0.24f, by - 0.06f + W * 0.23f, fz + 0.18f,
                bx + 0.15f + W * 0.24f, by - 0.06f - W * 0.23f, fz + 0.18f,
                bx + 0.15f - W * 0.24f, by - 0.06f - W * 0.23f, fz + 0.18f,
                0f, 0f, 1f,
                text = if (isColor) "GAME BOY" else "Nintendo",
                textArgb = if (isColor) 0xFFFFFFFF.toInt() else 0xFF1D2A0A.toInt(),
                bgArgb = if (isColor) 0xFF2858A8.toInt() else 0xFF7B902A.toInt(),
                accentArgb = if (isColor) 0xFFE63946.toInt() else 0xFF9AB03C.toInt(),
                style = DecalStyle.SCREEN_BOOT,
            ),
        )
        addCylinder(-W * 0.35f, by + 0.65f, fz + 0.14f, 0.18f, 0.10f, Axis3d.Z, 12, 0f, led)
        addLed(-W * 0.35f, by + 0.65f, fz + 0.22f, 0xFFFF242E, 0.28f)

        // Real 3D Cross D-Pad + round A/B buttons inside dark collars!
        addDPad(-W * 0.29f, -H * 0.18f, fz + 0.20f, 2.15f, 0.78f, 0.44f, black)
        addCylinder(W * 0.30f, -H * 0.14f, fz + 0.18f, 0.62f, 0.46f, Axis3d.Z, 18, 0.12f, abMat)
        addCylinder(W * 0.14f, -H * 0.21f, fz + 0.18f, 0.62f, 0.46f, Axis3d.Z, 18, 0.12f, abMat)

        // Authentic -26° angled SELECT & START rubber pills!
        for (px in floatArrayOf(-0.95f, 0.55f)) {
            withTilt(px, -H * 0.33f, fz + 0.10f, rotZDeg = 26f) {
                addBeveledBox(px, -H * 0.33f, fz + 0.10f, 1.15f, 0.32f, 0.24f, 0.09f, pill)
            }
        }

        // Authentic 6 diagonal (-58°) speaker grille slots in the curved bottom-right corner!
        for (i in 0..5) {
            val sx = 1.15f + i * 0.44f
            val sy = -H * 0.42f + i * 0.22f
            withTilt(sx, sy, fz + 0.04f, rotZDeg = 32f) {
                addBox(sx, sy, fz + 0.04f, 0.15f, 1.25f, 0.10f, cavity, PART_BODY, 0.68f)
            }
        }
        // Side volume & contrast thumbwheels
        addCylinder(W * 0.5f - 0.15f, 2.2f, 0f, 0.62f, 0.28f, Axis3d.X, 14, 0.04f, pill)
        addCylinder(-W * 0.5f + 0.15f, 2.2f, 0f, 0.62f, 0.28f, Axis3d.X, 14, 0.04f, pill)

        // Rear recessed Game Pak bay + gold pins + battery cover + serial plate
        addBeveledBox(0f, H * 0.24f, bz - 0.04f, W * 0.74f, H * 0.36f, 0.34f, 0.10f, cavity, PART_BODY, 0.62f)
        addBox(0f, H * 0.12f, bz - 0.10f, W * 0.56f, 0.45f, 0.18f, gold)
        addBeveledBox(0f, -H * 0.22f, bz - 0.08f, W * 0.66f, H * 0.36f, 0.22f, 0.08f, body)
        addDecal(
            Decal3d(
                W * 0.32f, -0.4f, bz - 0.18f, -W * 0.32f, -0.4f, bz - 0.18f,
                -W * 0.32f, -2.0f, bz - 0.18f, W * 0.32f, -2.0f, bz - 0.18f,
                0f, 0f, -1f, text = "NINTENDO", subText = if (isColor) "CGB-001 · 1998" else "DMG-01 · 1989",
                style = DecalStyle.SERIAL_PLATE,
            ),
        )
    }.build(defaultElevationDeg = 8f, defaultYawDeg = -22f)

    // ---------------------------------------------------------------------------------------------
    // 10. Game Boy Advance (AGB-001) — 1:1 from console_gba_hd.jpg
    //     True arched organic widebody contour, trapezoidal dark screen bezel, 5 horizontal speaker
    //     slits lower-right, tiny START/SELECT circles lower-left, curved L/R shoulder triggers!
    // ---------------------------------------------------------------------------------------------
    private fun buildGba3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 14.4f; val H = 8.2f; val D = 2.45f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val indigo = mat(0xFF544CA8, MaterialRole.PRIMARY_SHELL, roughness = 0.36f, clearcoat = 0.24f)
        val grey = mat(0xFFC5C7CE, MaterialRole.SECONDARY_SHELL, roughness = 0.36f, clearcoat = 0.22f)
        val bezel = mat(0xFF1F2127, MaterialRole.DARK_TRIM, roughness = 0.26f, clearcoat = 0.45f)
        val btn = mat(0xFFD2D4DC, MaterialRole.BUTTON, roughness = 0.32f)
        val cavity = mat(0xFF101116, MaterialRole.CAVITY, roughness = 0.88f)
        val gold = mat(0xFFD2AA44, MaterialRole.METAL, roughness = 0.28f, metallic = 0.85f)
        val led = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 0f, 0f, W * 0.78f, H * 0.70f, D * 0.45f)

        // True organic arched GBA contour (gently bowed top crest & bottom palm belly + ergonomic side arcs!)
        val gbaBody2D = buildArchedGbaOutline(W, H)
        addExtrudedPolygon(gbaBody2D, D, 0f, 0f, 0f, Axis3d.Z, 0.38f, indigo)

        // Sculpted light-grey side grip bumpers & curved L/R shoulder triggers hugging the top arcs!
        addExtrudedPolygon(roundedRect2D(1.05f, 5.2f, 0.45f, 0.2f, 0.2f, 0.45f, 4), D * 0.74f, -W * 0.482f, -0.35f, 0f, Axis3d.Z, 0.14f, grey)
        addExtrudedPolygon(roundedRect2D(1.05f, 5.2f, 0.2f, 0.45f, 0.45f, 0.2f, 4), D * 0.74f, W * 0.482f, -0.35f, 0f, Axis3d.Z, 0.14f, grey)
        withTilt(-5.0f, 3.65f, 0f, rotZDeg = 12f) {
            addExtrudedPolygon(roundedRect2D(3.8f, 0.92f, 0.2f, 0.2f, 0.3f, 0.65f, 4), D * 0.84f, -5.0f, 3.65f, -0.05f, Axis3d.Z, 0.18f, grey)
        }
        withTilt(5.0f, 3.65f, 0f, rotZDeg = -12f) {
            addExtrudedPolygon(roundedRect2D(3.8f, 0.92f, 0.2f, 0.2f, 0.65f, 0.3f, 4), D * 0.84f, 5.0f, 3.65f, -0.05f, Axis3d.Z, 0.18f, grey)
        }

        // Exact curved trapezoidal dark-grey screen bezel (wider at top, slightly tapered at bottom!)
        val bezelPts = listOf(
            -3.75f to -2.75f, 3.75f to -2.75f,
            4.15f to 2.95f, -4.15f to 2.95f,
        )
        addExtrudedPolygon(bezelPts, 0.16f, 0f, 0.10f, fz + 0.04f, Axis3d.Z, 0.05f, bezel)
        addDecal(
            Decal3d(
                -3.15f, 2.50f, fz + 0.15f, 3.15f, 2.50f, fz + 0.15f,
                3.15f, -1.55f, fz + 0.15f, -3.15f, -1.55f, fz + 0.15f,
                0f, 0f, 1f, text = "",
                textArgb = 0xFFFFFFFF.toInt(), bgArgb = 0xFF3E4644.toInt(), accentArgb = 0xFF60706C.toInt(),
                style = DecalStyle.SCREEN_BOOT,
            ),
        )
        // Iconic GAME BOY ADVANCE wordmark right along the bottom of the dark trapezoidal bezel!
        addDecal(
            Decal3d(
                -3.3f, -1.78f, fz + 0.15f, 3.3f, -1.78f, fz + 0.15f,
                3.3f, -2.55f, fz + 0.15f, -3.3f, -2.55f, fz + 0.15f,
                0f, 0f, 1f, text = "GAME BOY ADVANCE", textArgb = 0xFFD4D8E2.toInt(), style = DecalStyle.PORT_LABEL,
            ),
        )

        // Exact controls: light-grey D-pad (left), tiny circular START & SELECT lower-left, B & A right, 5 speaker slits lower-right, green LED top-right!
        addDPad(-5.45f, 0.90f, fz + 0.20f, 2.05f, 0.70f, 0.42f, btn)
        addCylinder(-4.65f, -1.30f, fz + 0.14f, 0.26f, 0.26f, Axis3d.Z, 12, 0.06f, btn) // START
        addCylinder(-4.65f, -2.15f, fz + 0.14f, 0.26f, 0.26f, Axis3d.Z, 12, 0.06f, btn) // SELECT
        addCylinder(4.55f, 0.25f, fz + 0.18f, 0.62f, 0.44f, Axis3d.Z, 18, 0.12f, btn) // B
        addCylinder(5.85f, 0.85f, fz + 0.18f, 0.62f, 0.44f, Axis3d.Z, 18, 0.12f, btn) // A
        // 5 horizontal speaker grille slits lower-right (exact match to console_gba_hd.jpg!)
        for (i in 0..4) {
            addBox(5.15f, -1.35f - i * 0.36f, fz + 0.04f, 1.85f, 0.14f, 0.10f, cavity, PART_BODY, 0.66f)
        }
        addCylinder(4.75f, 2.65f, fz + 0.10f, 0.18f, 0.14f, Axis3d.Z, 12, 0f, led)
        addLed(4.75f, 2.65f, fz + 0.20f, 0xFF34EB6E, 0.28f)

        // Top recessed GBA Game Pak slot + rear sculpted battery compartment & AGB-001 serial plate!
        addBox(0f, H * 0.48f, -0.05f, 6.2f, 0.45f, 1.05f, cavity, PART_BODY, 0.60f)
        addBox(0f, H * 0.46f, -0.05f, 5.2f, 0.18f, 0.26f, gold)
        addBeveledBox(0f, 2.2f, bz - 0.08f, 6.6f, 2.4f, 0.26f, 0.08f, cavity, PART_BODY, 0.72f)
        addBeveledBox(0f, -1.35f, bz - 0.14f, 6.2f, 3.6f, 0.36f, 0.12f, indigo)
        addDecal(
            Decal3d(
                3.0f, -0.1f, bz - 0.34f, -3.0f, -0.1f, bz - 0.34f,
                -3.0f, -2.5f, bz - 0.34f, 3.0f, -2.5f, bz - 0.34f,
                0f, 0f, -1f, text = "NINTENDO CO., LTD.", subText = "MODEL NO. AGB-001 · 2001",
                style = DecalStyle.SERIAL_PLATE,
            ),
        )
    }.build(defaultElevationDeg = 8f, defaultYawDeg = -22f)

    // ---------------------------------------------------------------------------------------------
    // 11. Nintendo DS Lite (USG-001) & Nintendo 3DS (CTR-001) — 1:1 from console_3ds_hd.jpg
    //     3-layer stepped Aqua Blue chassis, Circle Pad, SELECT·HOME·START bar, 3D slider, dual cameras!
    // ---------------------------------------------------------------------------------------------
    private fun buildClamshell3d(is3ds: Boolean): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 13.4f; val D = 7.4f
        val baseH = 1.24f; val lidH = 0.88f
        val bz = -D * 0.5f; val fz = D * 0.5f

        val shellHex = if (is3ds) 0xFF1398B4 else 0xFFF0F2F6
        val shell = mat(shellHex, MaterialRole.PRIMARY_SHELL, roughness = 0.12f, clearcoat = 0.94f)
        val inner = mat(if (is3ds) 0xFF148AA4 else 0xFFE6E8EE, MaterialRole.SECONDARY_SHELL, roughness = 0.26f, clearcoat = 0.45f)
        val lowerTub = mat(if (is3ds) 0xFF1E222A else 0xFFE2E5EC, MaterialRole.DARK_TRIM, roughness = 0.44f)
        val glass = mat(0xFF0E1016, MaterialRole.SCREEN_GLASS, roughness = 0.06f, clearcoat = 0.98f)
        val btn = mat(if (is3ds) 0xFF15809A else 0xFFD6D8E0, MaterialRole.BUTTON, roughness = 0.30f, clearcoat = 0.38f)
        val circlePad = mat(0xFFC5C3BC, MaterialRole.RUBBER, roughness = 0.52f)
        val chrome = mat(0xFFD2D8E2, MaterialRole.CHROME, roughness = 0.18f, metallic = 0.90f)
        val cavity = mat(0xFF101116, MaterialRole.CAVITY, roughness = 0.88f)
        val led = mat(if (is3ds) 0xFF33B2FF else 0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 0.55f, 0f, W * 0.82f, 0.5f, D * 0.78f)

        // Stepped 2-tier lower deck (dark underside tub + metallic Aqua Blue / Polar White main deck!)
        addExtrudedPolygon(roundedRect2D(W - 0.5f, D - 0.4f, 0.75f, 0.75f, 0.75f, 0.75f, 5), 0.56f, 0f, 0.28f, 0f, Axis3d.Y, 0.12f, lowerTub)
        addExtrudedPolygon(roundedRect2D(W, D, 0.85f, 0.85f, 0.85f, 0.85f, 5), 0.76f, 0f, 0.88f, 0f, Axis3d.Y, 0.16f, shell)
        addBeveledBox(0f, baseH + 0.02f, 0.1f, W - 0.4f, 0.10f, D - 0.5f, 0.04f, inner)
        // Cylindrical dual-barrel hinge
        addCylinder(0f, baseH + 0.32f, bz + 0.55f, 0.46f, W - 0.5f, Axis3d.X, 18, 0.08f, shell)

        // Bottom resistive touchscreen + authentic SELECT · HOME · START glossy bottom bar on 3DS!
        addBox(0f, baseH + 0.10f, -0.15f, 6.4f, 0.08f, 4.7f, glass)
        addDecal(
            Decal3d(
                -3.05f, baseH + 0.16f, -2.35f, 3.05f, baseH + 0.16f, -2.35f,
                3.05f, baseH + 0.16f, 2.05f, -3.05f, baseH + 0.16f, 2.05f,
                0f, 1f, 0f, text = "",
                textArgb = 0xFFDCEEFF.toInt(), bgArgb = 0xFF3E4652.toInt(), accentArgb = 0xFF60748C.toInt(),
                style = DecalStyle.SCREEN_BOOT,
            ),
        )
        if (is3ds) {
            addDecal(
                Decal3d(
                    -3.2f, baseH + 0.14f, 2.35f, 3.2f, baseH + 0.14f, 2.35f,
                    3.2f, baseH + 0.14f, 3.30f, -3.2f, baseH + 0.14f, 3.30f,
                    0f, 1f, 0f, style = DecalStyle.DS_3DS_BAR,
                ),
            )
            // Light-grey analog Circle Pad above metallic Aqua Blue D-pad!
            addCylinder(-4.85f, baseH + 0.18f, -1.25f, 0.95f, 0.24f, Axis3d.Y, 20, 0.08f, circlePad)
            addBox(-4.85f, baseH + 0.16f, 1.35f, 1.55f, 0.24f, 0.50f, btn)
            addBox(-4.85f, baseH + 0.16f, 1.35f, 0.50f, 0.24f, 1.55f, btn)
            // Circular POWER button lower-right
            addCylinder(4.35f, baseH + 0.12f, 2.75f, 0.36f, 0.16f, Axis3d.Y, 14, 0.04f, btn)
        } else {
            addBox(-4.85f, baseH + 0.18f, 0.15f, 1.85f, 0.28f, 0.62f, btn)
            addBox(-4.85f, baseH + 0.18f, 0.15f, 0.62f, 0.28f, 1.85f, btn)
        }
        for (o in arrayOf(0f to -0.88f, 0f to 0.88f, -0.88f to 0f, 0.88f to 0f)) {
            addCylinder(4.85f + o.first, baseH + 0.18f, 0.05f + o.second, 0.38f, 0.24f, Axis3d.Y, 16, 0.06f, btn)
        }

        // Rear Slot-1 Game Card bay + L/R shoulder triggers + status LED
        addBox(0f, baseH * 0.52f, bz - 0.04f, 3.6f, 0.42f, 0.24f, cavity, PART_BODY, 0.62f)
        addBeveledBox(-W * 0.38f, baseH * 0.62f, bz - 0.05f, 2.8f, 0.58f, 0.38f, 0.10f, btn)
        addBeveledBox(W * 0.38f, baseH * 0.62f, bz - 0.05f, 2.8f, 0.58f, 0.38f, 0.10f, btn)
        addBox(5.6f, baseH + 0.12f, fz - 0.35f, 0.32f, 0.14f, 0.24f, led)
        addLed(5.6f, baseH + 0.22f, fz - 0.35f, if (is3ds) 0xFF33B2FF else 0xFF34EB6E, 0.26f)

        // Articulated 3D Upper Clamshell Lid (full-width glossy black upper bezel + widescreen 3D LCD + silver 3D slider!)
        val lidY = baseH + lidH * 0.5f + 0.12f
        addExtrudedPolygon(roundedRect2D(W, D, 0.85f, 0.85f, 0.85f, 0.85f, 5), lidH, 0f, lidY, 0f, Axis3d.Y, 0.18f, shell, PART_LID)
        if (is3ds) {
            // Full-width glossy black glass inner faceplate + metallic 3D depth slider on right + stereo speakers!
            addBeveledBox(0f, baseH + 0.10f, 0.05f, W - 0.55f, 0.10f, D - 0.65f, 0.04f, glass, PART_LID)
            addBeveledBox(W * 0.46f, baseH + 0.18f, -1.6f, 0.36f, 0.22f, 0.72f, 0.05f, chrome, PART_LID)
            // Inner centered camera lens
            addCylinder(0f, baseH + 0.06f, 3.05f, 0.22f, 0.06f, Axis3d.Y, 12, 0f, circlePad, PART_LID)
            // Outer lid twin 3D stereo cameras
            addCylinder(-2.1f, baseH + lidH + 0.14f, 1.4f, 0.34f, 0.12f, Axis3d.Y, 14, 0.02f, glass, PART_LID)
            addCylinder(2.1f, baseH + lidH + 0.14f, 1.4f, 0.34f, 0.12f, Axis3d.Y, 14, 0.02f, glass, PART_LID)
        } else {
            addBox(0f, baseH + 0.10f, 0.15f, 7.6f, 0.08f, 5.4f, glass, PART_LID)
        }
        val screenW = if (is3ds) 8.2f else 6.6f
        addDecal(
            Decal3d(
                -screenW * 0.48f, baseH + 0.04f, 2.45f, screenW * 0.48f, baseH + 0.04f, 2.45f,
                screenW * 0.48f, baseH + 0.04f, -2.35f, -screenW * 0.48f, baseH + 0.04f, -2.35f,
                0f, -1f, 0f, partId = PART_LID,
                text = if (is3ds) "NINTENDO 3DS" else "NINTENDO DS",
                textArgb = 0xFFFFFFFF.toInt(), bgArgb = if (is3ds) 0xFF183654.toInt() else 0xFF203864.toInt(),
                accentArgb = if (is3ds) 0xFF1AD6E8.toInt() else 0xFF60A8FF.toInt(),
                style = DecalStyle.SCREEN_BOOT,
            ),
        )
        addJoint(
            JointSpec(
                partId = PART_LID,
                pivotX = 0f, pivotY = baseH + 0.25f, pivotZ = bz + 0.55f,
                closedRotXDeg = -136f,
                openRotXDeg = 0f,
            ),
        )
    }.build(defaultElevationDeg = 22f, defaultYawDeg = -24f)

    // ---------------------------------------------------------------------------------------------
    // 12. Sony PSP (PSP-1000) — Glossy piano-black candybar + twin rear palm grips + hinged chrome UMD ring!
    // ---------------------------------------------------------------------------------------------
    private fun buildPsp3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 17.0f; val H = 7.4f; val D = 2.25f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val piano = mat(0xFF16181F, MaterialRole.PRIMARY_SHELL, roughness = 0.08f, clearcoat = 0.98f)
        val matteGrip = mat(0xFF22242C, MaterialRole.SECONDARY_SHELL, roughness = 0.46f)
        val chrome = mat(0xFFD6DCE6, MaterialRole.CHROME, roughness = 0.14f, metallic = 0.92f, clearcoat = 0.72f)
        val steel = mat(0xFFA2AAB6, MaterialRole.METAL, roughness = 0.26f, metallic = 0.86f)
        val glass = mat(0xFF0A0C12, MaterialRole.SCREEN_GLASS, roughness = 0.06f, clearcoat = 0.98f)
        val btn = mat(0xFF282B36, MaterialRole.BUTTON, roughness = 0.22f, clearcoat = 0.70f)
        val clear = mat(0xFFD2DAE6, MaterialRole.CHROME, roughness = 0.12f, clearcoat = 0.92f)
        val cavity = mat(0xFF0B0C10, MaterialRole.CAVITY, roughness = 0.88f)
        val led = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.16f, emissive = 0.95f)

        addInternalPcb(0f, 0f, 0f, W * 0.78f, H * 0.70f, D * 0.40f)

        addExtrudedPolygon(roundedRect2D(W, H, 3.3f, 3.3f, 3.3f, 3.3f, 8), D, 0f, 0f, 0f, Axis3d.Z, 0.34f, piano)
        addExtrudedPolygon(roundedRect2D(W + 0.14f, H + 0.14f, 3.35f, 3.35f, 3.35f, 3.35f, 8), 0.36f, 0f, 0f, 0f, Axis3d.Z, 0.06f, chrome)
        // Twin contoured rear ergonomic palm swells flanking the UMD door!
        addExtrudedPolygon(roundedRect2D(4.2f, 6.2f, 2.0f, 0.6f, 0.6f, 2.0f, 6), 0.48f, -6.1f, 0f, bz - 0.12f, Axis3d.Z, 0.18f, matteGrip)
        addExtrudedPolygon(roundedRect2D(4.2f, 6.2f, 0.6f, 2.0f, 2.0f, 0.6f, 6), 0.48f, 6.1f, 0f, bz - 0.12f, Axis3d.Z, 0.18f, matteGrip)

        // Clear polycarbonate L & R shoulder triggers
        addExtrudedPolygon(roundedRect2D(3.8f, 0.75f, 0.2f, 0.2f, 0.4f, 0.7f, 4), D * 0.78f, -5.6f, H * 0.49f, 0f, Axis3d.Z, 0.14f, clear)
        addExtrudedPolygon(roundedRect2D(3.8f, 0.75f, 0.2f, 0.2f, 0.7f, 0.4f, 4), D * 0.78f, 5.6f, H * 0.49f, 0f, Axis3d.Z, 0.14f, clear)

        // 4.3" widescreen glossy LCD
        addBox(0f, 0.22f, fz + 0.04f, 9.6f, 5.45f, 0.08f, glass)
        addDecal(
            Decal3d(
                -4.65f, 2.80f, fz + 0.12f, 4.65f, 2.80f, fz + 0.12f,
                4.65f, -2.35f, fz + 0.12f, -4.65f, -2.35f, fz + 0.12f,
                0f, 0f, 1f, text = "PSP", subText = "PlayStation Portable",
                textArgb = 0xFFFFFFFF.toInt(), bgArgb = 0xFF102448.toInt(), accentArgb = 0xFF3E8EFF.toInt(),
                style = DecalStyle.SCREEN_BOOT,
            ),
        )

        addDPad(-6.45f, 1.05f, fz + 0.14f, 2.0f, 0.65f, 0.32f, btn)
        addCylinder(-6.45f, -1.45f, fz + 0.18f, 0.62f, 0.30f, Axis3d.Z, 16, 0.08f, btn)
        for (o in arrayOf(0f to 0.92f, 0f to -0.92f, -0.92f to 0f, 0.92f to 0f)) {
            addCylinder(6.45f + o.first, 0.75f + o.second, fz + 0.14f, 0.36f, 0.26f, Axis3d.Z, 14, 0.06f, btn)
        }
        // Lower semi-circular HOME / Vol / Select / Start bar
        for (bx in floatArrayOf(-3.8f, -2.1f, -0.6f, 0.8f, 2.3f, 3.8f)) {
            addBeveledBox(bx, -3.02f, fz + 0.08f, 0.88f, 0.30f, 0.16f, 0.06f, btn)
        }
        addCylinder(7.65f, -0.85f, fz + 0.12f, 0.16f, 0.12f, Axis3d.Z, 12, 0f, led)
        addLed(7.65f, -0.85f, fz + 0.22f, 0xFF34EB6E, 0.28f)

        // Rear brushed stainless-steel UMD cage + articulated hinged door with wide chrome PSP ring!
        addBox(0f, 0.1f, bz + 0.18f, 6.8f, 5.4f, 0.45f, cavity, PART_BODY, 0.60f)
        addRing(0f, 0.1f, bz + 0.08f, 2.55f, 2.15f, 0.16f, Axis3d.Z, 24, steel, PART_BODY, 0.88f)
        addCylinder(0f, 0.1f, bz + 0.04f, 0.68f, 0.22f, Axis3d.Z, 16, 0.04f, steel)

        addExtrudedPolygon(roundedRect2D(7.3f, 5.8f, 0.8f, 0.8f, 0.8f, 0.8f, 5), 0.28f, 0f, 0.1f, bz - 0.10f, Axis3d.Z, 0.08f, piano, PART_LID)
        addRing(0f, 0.1f, bz - 0.26f, 2.55f, 2.02f, 0.14f, Axis3d.Z, 28, chrome, PART_LID)
        addDecal(
            Decal3d(
                1.8f, 0.8f, bz - 0.28f, -1.8f, 0.8f, bz - 0.28f,
                -1.8f, -0.6f, bz - 0.28f, 1.8f, -0.6f, bz - 0.28f,
                0f, 0f, -1f, partId = PART_LID, text = "PSP", textArgb = 0xFFDCE2EC.toInt(),
            ),
        )
        addJoint(JointSpec(partId = PART_LID, pivotX = 0f, pivotY = -2.8f, pivotZ = bz - 0.08f, openRotXDeg = -52f))
    }.build(defaultElevationDeg = 8f, defaultYawDeg = -22f)

    // ---------------------------------------------------------------------------------------------
    // 13. Sega Genesis / Mega Drive Model 2 — Matte-black angular deck + red circular dome ring!
    // ---------------------------------------------------------------------------------------------
    private fun buildGenesis3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 22.0f; val H = 4.9f; val D = 21.2f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val black = mat(0xFF1E2025, MaterialRole.PRIMARY_SHELL, roughness = 0.42f, clearcoat = 0.20f)
        val trim = mat(0xFF2B2D34, MaterialRole.SECONDARY_SHELL, roughness = 0.46f)
        val red = mat(0xFFD82828, MaterialRole.ACCENT, roughness = 0.30f, clearcoat = 0.35f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.88f)
        val gold = mat(0xFFD2AA44, MaterialRole.METAL, roughness = 0.28f, metallic = 0.85f)
        val led = mat(0xFFFF242E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 2.0f, 0f, W * 0.80f, 1.8f, D * 0.80f)

        addTrapezoidBox(0f, 2.35f, 0f, W, D, W - 1.2f, D - 1.2f, H, black)
        addCylinder(0f, H + 0.14f, -0.8f, 7.6f, 0.52f, Axis3d.Y, 32, 0.16f, trim)
        addRing(0f, H + 0.42f, -0.8f, 6.85f, 6.25f, 0.12f, Axis3d.Y, 32, red)
        addBox(0f, H + 0.36f, -0.8f, 10.6f, 0.42f, 2.35f, cavity, PART_BODY, 0.58f)
        addBox(0f, H + 0.22f, -0.8f, 9.2f, 0.18f, 0.34f, gold)
        addBeveledBox(-6.6f, H + 0.16f, 6.4f, 2.2f, 0.45f, 2.2f, 0.10f, red)
        addBeveledBox(6.6f, H + 0.16f, 6.4f, 1.8f, 0.45f, 1.8f, 0.10f, trim)
        addCylinder(0f, H + 0.16f, 7.4f, 0.26f, 0.18f, Axis3d.Y, 12, 0f, led)
        addLed(0f, H + 0.32f, 7.4f, 0xFFFF242E, 0.34f)
        for (px in floatArrayOf(-4.5f, 4.5f)) {
            addBox(px, 2.1f, fz - 0.18f, 3.6f, 1.35f, 0.35f, cavity, PART_BODY, 0.65f)
        }
        addDecal(
            Decal3d(
                -4.8f, H + 0.18f, 8.2f, 4.8f, H + 0.18f, 8.2f,
                4.8f, H + 0.18f, 9.6f, -4.8f, H + 0.18f, 9.6f,
                0f, 1f, 0f, text = "SEGA GENESIS", textArgb = 0xFFDCDFE8.toInt(),
            ),
        )
        addRearIoCluster(0f, 2.2f, bz + 0.25f, 10.2f, 2.2f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    // ---------------------------------------------------------------------------------------------
    // 14. Sega Dreamcast (HKT-3020) — 1:1 from console_dc.webp
    //     Sweeping rear wing, recessed POWER & OPEN buttons, protruding 4-port block + SEGA logo,
    //     orange swirl + Dreamcast wordmark, triangular orange LED, right cooling slots & Modem!
    // ---------------------------------------------------------------------------------------------
    private fun buildDreamcast3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 19.0f; val H = 7.4f; val D = 19.5f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val white = mat(0xFFECEEEB, MaterialRole.PRIMARY_SHELL, roughness = 0.36f, clearcoat = 0.22f)
        val grey = mat(0xFFD4D7DA, MaterialRole.SECONDARY_SHELL, roughness = 0.44f)
        val seam = mat(0xFF9EA2AA, MaterialRole.DARK_TRIM, roughness = 0.62f)
        val dark = mat(0xFF202228, MaterialRole.DARK_TRIM, roughness = 0.52f)
        val cavity = mat(0xFF0C0D12, MaterialRole.CAVITY, roughness = 0.88f)
        val metal = mat(0xFFC2C8D2, MaterialRole.METAL, roughness = 0.24f, metallic = 0.85f)
        val lens = mat(0xFF3E92FF, MaterialRole.CHROME, roughness = 0.12f, clearcoat = 0.9f, emissive = 0.22f)
        val orangeLed = mat(0xFFFF6E24, MaterialRole.LED, roughness = 0.16f, emissive = 0.95f)

        addInternalPcb(0f, 3.0f, 0f, W * 0.78f, 2.8f, D * 0.78f)

        // Compact square Dreamcast chassis with subtle rear wing step
        addExtrudedPolygon(roundedRect2D(W, D, 1.4f, 1.4f, 1.0f, 1.0f, 5), H, 0f, H * 0.5f, 0f, Axis3d.Y, 0.34f, white)
        // Recessed circular GD-ROM optical drive bay cleanly seated on top!
        addOpticalDiscBay(0f, H, -0.55f, radius = 6.2f, depth = 1.45f, wallMat = dark, floorMat = cavity, metalMat = metal, lensMat = lens)

        // Articulated 3D circular hinged GD-ROM lid + iconic orange swirl & Dreamcast wordmark!
        addRing(0f, H + 0.10f, -0.55f, 7.35f, 7.05f, 0.14f, Axis3d.Y, 34, seam)
        addCylinder(0f, H + 0.52f, -0.55f, 7.15f, 0.54f, Axis3d.Y, 34, 0.16f, white, PART_LID)
        addCylinder(0f, H + 0.22f, -0.55f, 1.75f, 0.12f, Axis3d.Y, 20, 0.03f, dark, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = 0f, pivotY = H + 0.46f, pivotZ = -7.55f, openRotXDeg = -75f))
        addDecal(
            Decal3d(
                -2.6f, H + 0.82f, -3.0f, 2.6f, H + 0.82f, -3.0f,
                2.6f, H + 0.82f, 2.0f, -2.6f, H + 0.82f, 2.0f,
                0f, 1f, 0f, partId = PART_LID, accentArgb = 0xFFFF6A1A.toInt(), style = DecalStyle.DREAMCAST_SWIRL,
            ),
        )

        // Recessed front-left POWER & front-right OPEN circular buttons + triangular translucent orange LED!
        addRing(-6.8f, H + 0.06f, 6.4f, 1.62f, 1.38f, 0.10f, Axis3d.Y, 18, seam)
        addCylinder(-6.8f, H + 0.14f, 6.4f, 1.32f, 0.34f, Axis3d.Y, 18, 0.10f, grey)
        addRing(6.8f, H + 0.06f, 6.4f, 1.62f, 1.38f, 0.10f, Axis3d.Y, 18, seam)
        addCylinder(6.8f, H + 0.14f, 6.4f, 1.32f, 0.34f, Axis3d.Y, 18, 0.10f, grey)
        addBeveledBox(0f, H + 0.18f, 7.4f, 1.05f, 0.24f, 0.85f, 0.08f, orangeLed)
        addLed(0f, H + 0.36f, 7.4f, 0xFFFF6E24, 0.38f)

        // Protruding white 4-port front controller block with SEGA wordmark right above it!
        addBeveledBox(0f, 2.15f, fz + 0.32f, 13.4f, 3.0f, 0.88f, 0.14f, grey)
        for (px in floatArrayOf(-4.65f, -1.55f, 1.55f, 4.65f)) {
            addExtrudedPolygon(roundedRect2D(1.85f, 1.65f, 0.65f, 0.65f, 0.22f, 0.22f, 4), 0.26f, px, 2.15f, fz + 0.72f, Axis3d.Z, 0.05f, cavity, PART_BODY, 0.60f)
        }
        addDecal(
            Decal3d(
                -2.6f, 4.9f, fz + 0.06f, 2.6f, 4.9f, fz + 0.06f,
                2.6f, 3.8f, fz + 0.06f, -2.6f, 3.8f, fz + 0.06f,
                0f, 0f, 1f, text = "SEGA", textArgb = 0xFF6A6D76.toInt(), style = DecalStyle.PORT_LABEL,
            ),
        )
        // Right-side 6 vertical cooling slots + removable modular Modem!
        for (i in 0..5) {
            addBox(W * 0.5f + 0.02f, 2.4f, 5.4f - i * 0.78f, 0.16f, 2.4f, 0.34f, cavity, PART_BODY, 0.68f)
        }
        addBeveledBox(W * 0.5f + 0.14f, 3.3f, -2.4f, 0.48f, 4.2f, 6.2f, 0.14f, grey)
        addRearIoCluster(0f, 3.0f, bz - 0.04f, 11.0f, 2.5f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    // ---------------------------------------------------------------------------------------------
    // 15. Sega Saturn (MK-80000) & 16. Sega CD (Genesis + CD Model 2)
    // ---------------------------------------------------------------------------------------------
    private fun buildSaturn3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 26.0f; val D = 23.0f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val charcoal = mat(0xFF23252C, MaterialRole.PRIMARY_SHELL, roughness = 0.42f, clearcoat = 0.22f)
        val trim = mat(0xFF323540, MaterialRole.SECONDARY_SHELL, roughness = 0.46f)
        val dark = mat(0xFF16171C, MaterialRole.DARK_TRIM, roughness = 0.54f)
        val cavity = mat(0xFF0A0B0F, MaterialRole.CAVITY, roughness = 0.88f)
        val metal = mat(0xFFC2C8D2, MaterialRole.METAL, roughness = 0.24f, metallic = 0.85f)
        val lens = mat(0xFF3E92FF, MaterialRole.CHROME, roughness = 0.12f, clearcoat = 0.9f, emissive = 0.22f)
        val led = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 3.2f, 0f, W * 0.80f, 2.8f, D * 0.78f)
        addTrapezoidBox(0f, 3.6f, 0f, W, D, W - 1.4f, D - 1.4f, 7.2f, charcoal)
        addBeveledBox(0f, 6.8f, -1.2f, W - 2.6f, 1.4f, D - 4.2f, 0.36f, trim)
        addBox(0f, 7.52f, -7.8f, 10.6f, 0.36f, 1.85f, cavity, PART_BODY, 0.60f)

        addOpticalDiscBay(0f, 7.50f, 1.2f, radius = 6.2f, depth = 1.45f, wallMat = dark, floorMat = cavity, metalMat = metal, lensMat = lens)
        addCylinder(0f, 8.04f, 1.2f, 7.05f, 0.58f, Axis3d.Y, 32, 0.18f, charcoal, PART_LID)
        addCylinder(0f, 7.72f, 1.2f, 1.75f, 0.12f, Axis3d.Y, 20, 0.03f, dark, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = 0f, pivotY = 7.98f, pivotZ = -5.65f, openRotXDeg = -75f))
        addDecal(
            Decal3d(
                -4.5f, 8.36f, 0.2f, 4.5f, 8.36f, 0.2f,
                4.5f, 8.36f, 2.2f, -4.5f, 8.36f, 2.2f,
                0f, 1f, 0f, partId = PART_LID, text = "SEGA SATURN", textArgb = 0xFFD4D8E2.toInt(),
            ),
        )
        addBeveledBox(-8.6f, 6.45f, 7.8f, 2.4f, 0.55f, 1.6f, 0.16f, trim)
        addBeveledBox(-5.6f, 6.45f, 7.8f, 2.2f, 0.55f, 1.5f, 0.16f, trim)
        addBeveledBox(8.6f, 6.45f, 7.8f, 2.4f, 0.55f, 1.6f, 0.16f, trim)
        addBox(-9.2f, 6.50f, 9.6f, 0.85f, 0.18f, 0.32f, led)
        addLed(-9.2f, 6.66f, 9.6f, 0xFF34EB6E, 0.36f)
        for (px in floatArrayOf(-5.6f, 5.6f)) {
            addBox(px, 2.8f, fz - 0.18f, 4.4f, 1.55f, 0.38f, cavity, PART_BODY, 0.65f)
        }
        addRearIoCluster(0f, 3.1f, bz + 0.25f, 12.6f, 2.6f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    private fun buildSegaCd3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 30.5f; val D = 21.5f
        val fz = D * 0.5f; val bz = -D * 0.5f

        val black = mat(0xFF1D1F25, MaterialRole.PRIMARY_SHELL, roughness = 0.42f, clearcoat = 0.22f)
        val trim = mat(0xFF2E313A, MaterialRole.SECONDARY_SHELL, roughness = 0.45f)
        val red = mat(0xFFD82828, MaterialRole.ACCENT, roughness = 0.32f)
        val cavity = mat(0xFF0A0B0F, MaterialRole.CAVITY, roughness = 0.88f)
        val metal = mat(0xFFC2C8D2, MaterialRole.METAL, roughness = 0.24f, metallic = 0.85f)
        val lens = mat(0xFF3E92FF, MaterialRole.CHROME, roughness = 0.12f, clearcoat = 0.9f, emissive = 0.22f)
        val greenLed = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)

        addInternalPcb(0f, 2.4f, 0f, W * 0.84f, 2.2f, D * 0.78f)
        addBeveledBox(0f, 1.4f, 0f, W, 2.8f, D, 0.28f, black)
        addTrapezoidBox(-7.4f, 4.2f, -0.4f, 14.8f, 18.6f, 13.8f, 17.6f, 3.8f, black)
        addCylinder(-7.4f, 6.22f, -0.8f, 5.2f, 0.42f, Axis3d.Y, 28, 0.14f, trim)
        addRing(-7.4f, 6.45f, -0.8f, 4.7f, 4.25f, 0.10f, Axis3d.Y, 28, red)
        addBox(-7.4f, 6.42f, -0.8f, 7.6f, 0.36f, 1.8f, cavity, PART_BODY, 0.60f)

        addBeveledBox(7.8f, 4.1f, -0.2f, 13.8f, 3.6f, 19.2f, 0.34f, trim)
        addOpticalDiscBay(7.8f, 5.90f, -0.4f, radius = 5.4f, depth = 1.35f, wallMat = black, floorMat = cavity, metalMat = metal, lensMat = lens)
        addCylinder(7.8f, 6.44f, -0.4f, 6.15f, 0.56f, Axis3d.Y, 30, 0.18f, black, PART_LID)
        addCylinder(7.8f, 6.14f, -0.4f, 1.65f, 0.12f, Axis3d.Y, 20, 0.03f, black, PART_LID)
        addJoint(JointSpec(partId = PART_LID, pivotX = 7.8f, pivotY = 6.38f, pivotZ = -6.35f, openRotXDeg = -75f))
        addDecal(
            Decal3d(
                4.2f, 6.76f, -1.3f, 11.4f, 6.76f, -1.3f,
                11.4f, 6.76f, 0.5f, 4.2f, 6.76f, 0.5f,
                0f, 1f, 0f, partId = PART_LID, text = "SEGA CD", textArgb = 0xFF4298FF.toInt(),
            ),
        )
        addBox(3.4f, 2.1f, fz + 0.06f, 0.85f, 0.38f, 0.18f, greenLed)
        addLed(3.4f, 2.1f, fz + 0.22f, 0xFF34EB6E, 0.36f)
        addRearIoCluster(0f, 2.4f, bz - 0.05f, 15.0f, 2.4f, includeRca = true)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -24f)

    // ---------------------------------------------------------------------------------------------
    // 17. Dedicated 3D Hardware Models for remaining RetroHero consoles
    // ---------------------------------------------------------------------------------------------
    private fun buildWiiU3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 17.2f; val H = 4.6f; val D = 26.8f; val fz = D * 0.5f; val bz = -D * 0.5f
        val white = mat(0xFFF0F2F6, MaterialRole.PRIMARY_SHELL, roughness = 0.10f, clearcoat = 0.96f)
        val slot = mat(0xFF0E1016, MaterialRole.CAVITY, roughness = 0.85f)
        val blueLed = mat(0xFF28B6FF, MaterialRole.LED, roughness = 0.15f, emissive = 0.95f)
        addInternalPcb(0f, 2.0f, 0f, W * 0.82f, 1.8f, D * 0.82f)
        addExtrudedPolygon(roundedRect2D(W, H, 2.2f, 2.2f, 2.2f, 2.2f, 7), D, 0f, H * 0.5f, 0f, Axis3d.Z, 0.45f, white)
        addBox(0f, H * 0.56f, fz + 0.06f, 11.4f, 0.34f, 0.18f, slot, PART_BODY, 0.6f)
        addBox(-6.4f, H * 0.56f, fz + 0.08f, 0.38f, 0.38f, 0.16f, blueLed)
        addLed(-6.4f, H * 0.56f, fz + 0.22f, 0xFF28B6FF, 0.36f)
        addRearIoCluster(0f, 2.2f, bz - 0.04f, 11.0f, 2.2f, includeRca = false)
    }.build(defaultElevationDeg = 22f, defaultYawDeg = -28f)

    private fun buildGameGear3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 21.0f; val H = 11.3f; val D = 3.8f; val fz = D * 0.5f; val bz = -D * 0.5f
        val black = mat(0xFF262830, MaterialRole.PRIMARY_SHELL, roughness = 0.44f, clearcoat = 0.18f)
        val bezel = mat(0xFF17181E, MaterialRole.DARK_TRIM, roughness = 0.34f)
        val btn = mat(0xFF3E424E, MaterialRole.BUTTON, roughness = 0.36f)
        val startBlue = mat(0xFF2272D8, MaterialRole.ACCENT, roughness = 0.32f)
        val led = mat(0xFFFF2C38, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        addInternalPcb(0f, 0f, 0f, W * 0.78f, H * 0.72f, D * 0.48f)
        addExtrudedPolygon(roundedRect2D(W, H, 4.4f, 4.4f, 4.4f, 4.4f, 8), D, 0f, 0f, 0f, Axis3d.Z, 0.48f, black)
        addExtrudedPolygon(roundedRect2D(9.8f, 7.6f, 0.7f, 0.7f, 0.7f, 0.7f, 5), 0.22f, 0f, 0.3f, fz + 0.05f, Axis3d.Z, 0.08f, bezel)
        addDecal(Decal3d(-3.8f, 3.0f, fz + 0.18f, 3.8f, 3.0f, fz + 0.18f, 3.8f, -2.4f, fz + 0.18f, -3.8f, -2.4f, fz + 0.18f, 0f, 0f, 1f, text = "GAME GEAR", textArgb = 0xFFFFFFFF.toInt(), bgArgb = 0xFF162448.toInt(), accentArgb = 0xFF3C8CFF.toInt(), style = DecalStyle.SCREEN_BOOT))
        addDPad(-7.2f, -0.2f, fz + 0.22f, 2.5f, 0.9f, 0.48f, btn)
        addCylinder(6.6f, -0.5f, fz + 0.20f, 0.76f, 0.48f, Axis3d.Z, 18, 0.12f, btn)
        addCylinder(8.2f, 0.2f, fz + 0.20f, 0.76f, 0.48f, Axis3d.Z, 18, 0.12f, btn)
        addCylinder(7.2f, 2.5f, fz + 0.18f, 0.65f, 0.42f, Axis3d.Z, 16, 0.10f, startBlue)
        addCylinder(-6.5f, 3.4f, fz + 0.14f, 0.22f, 0.14f, Axis3d.Z, 12, 0f, led)
        addLed(-6.5f, 3.4f, fz + 0.24f, 0xFFFF2C38, 0.32f)
        addBeveledBox(0f, 2.2f, bz - 0.10f, 8.2f, 4.4f, 0.32f, 0.10f, bezel)
    }.build(defaultElevationDeg = 8f, defaultYawDeg = -22f)

    private fun buildMasterSystem3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 36.0f; val H = 6.8f; val D = 17.0f; val bz = -D * 0.5f
        val black = mat(0xFF1D1F25, MaterialRole.PRIMARY_SHELL, roughness = 0.38f, clearcoat = 0.26f)
        val red = mat(0xFFD82828, MaterialRole.ACCENT, roughness = 0.32f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.88f)
        addInternalPcb(0f, 2.8f, 0f, W * 0.80f, 2.4f, D * 0.78f)
        addTrapezoidBox(0f, 3.4f, 0f, W, D, W - 2.4f, D - 1.8f, H, black)
        addBox(0f, H + 0.08f, 2.8f, W - 3.6f, 0.18f, 1.4f, red)
        addBox(-4.5f, H + 0.04f, -2.5f, 12.2f, 0.32f, 2.4f, cavity, PART_BODY, 0.60f)
        addRearIoCluster(0f, 2.8f, bz + 0.4f, 12.0f, 2.4f, includeRca = false)
    }.build(defaultElevationDeg = 22f, defaultYawDeg = -26f)

    private fun buildAtari3d(is7800: Boolean): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 34.5f; val H = 7.5f; val D = 22.8f; val fz = D * 0.5f; val bz = -D * 0.5f
        val black = mat(0xFF1E1F24, MaterialRole.PRIMARY_SHELL, roughness = 0.48f)
        val wood = mat(if (is7800) 0xFF9EA4B0 else 0xFF7C4A22, MaterialRole.SECONDARY_SHELL, roughness = if (is7800) 0.26f else 0.52f, metallic = if (is7800) 0.75f else 0f)
        val chrome = mat(0xFFD2D8E2, MaterialRole.CHROME, roughness = 0.18f, metallic = 0.90f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.88f)
        addInternalPcb(0f, 2.8f, 0f, W * 0.80f, 2.4f, D * 0.78f)
        addTrapezoidBox(0f, 3.6f, 0f, W, D, W - 1.4f, D - 2.2f, H, black)
        addBeveledBox(0f, 2.8f, fz - 0.4f, W - 2.4f, 3.8f, 1.4f, 0.18f, wood)
        for (i in 0 until 10) addBox(0f, H - 0.1f, -8.2f + i * 0.95f, W - 5.2f, 0.24f, 0.42f, cavity, PART_BODY, 0.7f)
        addBox(0f, H - 0.05f, 2.6f, 10.2f, 0.42f, 2.4f, cavity, PART_BODY, 0.6f)
        for (sx in floatArrayOf(-11.4f, -8.4f, -5.4f, 5.4f, 8.4f, 11.4f)) {
            addBeveledBox(sx, H - 0.1f, 6.2f, 0.55f, 1.35f, 0.95f, 0.08f, chrome)
        }
        addRearIoCluster(0f, 2.6f, bz + 0.4f, 10.0f, 2.2f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    private fun buildNeoGeo3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 32.5f; val H = 6.2f; val D = 23.7f; val bz = -D * 0.5f
        val black = mat(0xFF181A20, MaterialRole.PRIMARY_SHELL, roughness = 0.36f, clearcoat = 0.28f)
        val gold = mat(0xFFD6AE48, MaterialRole.ACCENT, roughness = 0.26f, metallic = 0.85f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.88f)
        addInternalPcb(0f, 2.6f, 0f, W * 0.82f, 2.2f, D * 0.80f)
        addExtrudedPolygon(roundedRect2D(W, D, 2.4f, 2.4f, 2.4f, 2.4f, 6), H, 0f, H * 0.5f, 0f, Axis3d.Y, 0.45f, black)
        addBox(0f, H + 0.06f, -1.6f, 16.5f, 0.42f, 3.2f, cavity, PART_BODY, 0.6f)
        addDecal(Decal3d(-6.8f, H + 0.10f, 3.6f, 6.8f, H + 0.10f, 3.6f, 6.8f, H + 0.10f, 6.8f, -6.8f, H + 0.10f, 6.8f, 0f, 1f, 0f, text = "NEO·GEO", subText = "MAX 330 MEGA", textArgb = 0xFFD6AE48.toInt()))
        addBox(0f, H + 0.08f, 7.6f, 14.0f, 0.12f, 0.25f, gold)
        addRearIoCluster(0f, 2.6f, bz - 0.04f, 13.0f, 2.4f, includeRca = true)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    private fun buildPcEngine3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 14.0f; val H = 3.8f; val D = 13.5f; val fz = D * 0.5f; val bz = -D * 0.5f
        val cream = mat(0xFFECEAE4, MaterialRole.PRIMARY_SHELL, roughness = 0.40f, clearcoat = 0.18f)
        val dark = mat(0xFF282A32, MaterialRole.DARK_TRIM, roughness = 0.45f)
        val red = mat(0xFFD62E2E, MaterialRole.ACCENT, roughness = 0.34f)
        addInternalPcb(0f, 1.8f, 0f, W * 0.78f, 1.4f, D * 0.78f)
        addBeveledBox(0f, H * 0.5f, 0f, W, H, D, 0.32f, cream)
        addBox(0f, H * 0.58f, fz + 0.04f, 6.2f, 0.42f, 0.18f, dark)
        addBeveledBox(-4.6f, H + 0.14f, 3.6f, 1.6f, 0.36f, 1.6f, 0.08f, red)
        addRearIoCluster(0f, 1.8f, bz - 0.04f, 7.8f, 1.8f, includeRca = false)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    private fun buildVirtualBoy3d(): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val red = mat(0xFFC81E24, MaterialRole.PRIMARY_SHELL, roughness = 0.34f, clearcoat = 0.30f)
        val black = mat(0xFF1A1B20, MaterialRole.DARK_TRIM, roughness = 0.48f)
        val metal = mat(0xFF8C929E, MaterialRole.METAL, roughness = 0.30f, metallic = 0.80f)
        addInternalPcb(0f, 9.0f, 0f, 13.0f, 5.2f, 6.0f)
        addCylinder(-4.8f, 3.2f, 0f, 0.48f, 7.2f, Axis3d.Y, 12, 0.06f, metal)
        addCylinder(4.8f, 3.2f, 0f, 0.48f, 7.2f, Axis3d.Y, 12, 0.06f, metal)
        addBeveledBox(0f, 6.2f, 0f, 10.6f, 0.85f, 1.4f, 0.16f, black)
        addBeveledBox(0f, 9.8f, 0.6f, 19.6f, 8.2f, 9.6f, 0.85f, red)
        addBeveledBox(0f, 9.4f, -4.6f, 16.4f, 6.8f, 2.2f, 0.45f, black)
    }.build(defaultElevationDeg = 14f, defaultYawDeg = -26f)

    private fun buildCompactHandheld3d(id: String): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 15.6f; val H = 8.4f; val D = 2.6f; val fz = D * 0.5f; val bz = -D * 0.5f
        val shellHex = when (id) {
            "ngp" -> 0xFF284890
            "ws" -> 0xFF2496A8
            else -> 0xFF2C2E36
        }
        val shell = mat(shellHex, MaterialRole.PRIMARY_SHELL, roughness = 0.36f, clearcoat = 0.26f)
        val bezel = mat(0xFF16181F, MaterialRole.DARK_TRIM, roughness = 0.30f)
        val btn = mat(0xFF3E424E, MaterialRole.BUTTON, roughness = 0.36f)
        val led = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        addInternalPcb(0f, 0f, 0f, W * 0.78f, H * 0.72f, D * 0.44f)
        addExtrudedPolygon(roundedRect2D(W, H, 2.2f, 2.2f, 2.2f, 2.2f, 6), D, 0f, 0f, 0f, Axis3d.Z, 0.34f, shell)
        addBox(0f, 0.2f, fz + 0.06f, 7.6f, 5.4f, 0.14f, bezel)
        addDecal(Decal3d(-3.4f, 2.6f, fz + 0.16f, 3.4f, 2.6f, fz + 0.16f, 3.4f, -2.2f, fz + 0.16f, -3.4f, -2.2f, fz + 0.16f, 0f, 0f, 1f, text = id.uppercase(), textArgb = 0xFFFFFFFF.toInt(), bgArgb = 0xFF182442.toInt(), accentArgb = 0xFF4298FF.toInt(), style = DecalStyle.SCREEN_BOOT))
        addDPad(-5.4f, 0.2f, fz + 0.18f, 2.1f, 0.72f, 0.38f, btn)
        addCylinder(5.8f, 0.6f, fz + 0.18f, 0.62f, 0.40f, Axis3d.Z, 16, 0.10f, btn)
        addCylinder(4.6f, -0.3f, fz + 0.18f, 0.62f, 0.40f, Axis3d.Z, 16, 0.10f, btn)
        addCylinder(-4.6f, 2.8f, fz + 0.12f, 0.18f, 0.12f, Axis3d.Z, 12, 0f, led)
        addLed(-4.6f, 2.8f, fz + 0.22f, 0xFF34EB6E, 0.28f)
        addBeveledBox(0f, 0.5f, bz - 0.08f, 6.2f, 4.4f, 0.24f, 0.08f, bezel)
    }.build(defaultElevationDeg = 8f, defaultYawDeg = -22f)

    private fun buildRetroDeck3d(id: String): ConsoleMesh3d = ConsoleMeshBuilder().apply {
        val W = 24.0f; val H = 6.2f; val D = 19.0f; val fz = D * 0.5f; val bz = -D * 0.5f
        val shell = mat(0xFF282B34, MaterialRole.PRIMARY_SHELL, roughness = 0.40f, clearcoat = 0.22f)
        val trim = mat(0xFF3A3E4A, MaterialRole.SECONDARY_SHELL, roughness = 0.46f)
        val accent = mat(0xFFD63838, MaterialRole.ACCENT, roughness = 0.32f)
        val cavity = mat(0xFF0A0B0E, MaterialRole.CAVITY, roughness = 0.88f)
        val led = mat(0xFF34EB6E, MaterialRole.LED, roughness = 0.18f, emissive = 0.95f)
        addInternalPcb(0f, 2.6f, 0f, W * 0.80f, 2.2f, D * 0.78f)
        addBeveledBox(0f, H * 0.5f, 0f, W, H, D, 0.42f, shell)
        addBeveledBox(0f, H + 0.14f, -1.8f, 14.2f, 0.45f, 4.4f, 0.14f, trim)
        addBox(0f, H + 0.30f, -1.8f, 11.6f, 0.32f, 2.2f, cavity, PART_BODY, 0.6f)
        addBeveledBox(-7.4f, H + 0.12f, 5.4f, 2.4f, 0.42f, 2.0f, 0.10f, accent)
        addBeveledBox(7.4f, H + 0.12f, 5.4f, 2.4f, 0.42f, 2.0f, 0.10f, trim)
        addBox(0f, H + 0.08f, 7.2f, 0.85f, 0.18f, 0.32f, led)
        addLed(0f, H + 0.24f, 7.2f, 0xFF34EB6E, 0.34f)
        for (px in floatArrayOf(-5.2f, 5.2f)) addBox(px, 2.4f, fz + 0.04f, 4.2f, 1.45f, 0.24f, cavity, PART_BODY, 0.65f)
        addRearIoCluster(0f, 2.6f, bz - 0.04f, 12.0f, 2.4f, includeRca = true)
    }.build(defaultElevationDeg = 24f, defaultYawDeg = -26f)

    /** Smooth curved arched GBA AGB-001 silhouette (bowed top crest, bowed bottom palm swell, curved grips). */
    private fun buildArchedGbaOutline(w: Float, h: Float): List<Pair<Float, Float>> {
        val hw = w * 0.5f
        val hh = h * 0.5f
        val pts = ArrayList<Pair<Float, Float>>(40)
        // Bottom curved palm arch (left -> right)
        for (i in 0..10) {
            val t = i / 10f
            val x = -hw * 0.78f + t * (w * 0.78f)
            val bow = sin(t * PI).toFloat() * 0.62f
            pts.add(x to (-hh + 0.52f - bow))
        }
        // Right rounded grip arc (bottom -> top)
        for (i in 1..7) {
            val a = (-72f + i * 21f) * (PI / 180.0)
            val x = hw - 1.55f + cos(a).toFloat() * 1.55f
            val y = -0.15f + sin(a).toFloat() * (hh - 0.65f)
            pts.add(x to y)
        }
        // Top arched crown (right -> left)
        for (i in 0..10) {
            val t = i / 10f
            val x = hw * 0.76f - t * (w * 0.76f)
            val bow = sin(t * PI).toFloat() * 0.58f
            pts.add(x to (hh - 0.55f + bow))
        }
        // Left rounded grip arc (top -> bottom)
        for (i in 1..7) {
            val a = (108f + i * 21f) * (PI / 180.0)
            val x = -hw + 1.55f + cos(a).toFloat() * 1.55f
            val y = -0.15f + sin(a).toFloat() * (hh - 0.65f)
            pts.add(x to y)
        }
        return pts
    }
}
