package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.Game
import com.retrohero.app.data.GameDossier
import com.retrohero.app.ui.components.Console3dProfile
import com.retrohero.app.ui.components.Console3dStageCanvas
import com.retrohero.app.ui.components.M3Console3dInspectorDialog
import com.retrohero.app.ui.components.M3PhysicalBoxViewerSection
import com.retrohero.app.ui.components.PhysicalViewerSubject
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-night-xxhdpi")
class Console3dViewerTest {
    @get:Rule val compose = createComposeRule()

    private fun save(name: String) {
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    }

    @Test
    fun hardwareProfilesMatchRealConsoles() {
        val ps1 = Console3dProfile.forConsole("psx")
        assertEquals("SCPH-1001", ps1.modelCode)
        assertTrue(ps1.supportsLidToggle)
        assertTrue(ps1.rearPorts.size >= 4)

        val gc = Console3dProfile.forConsole("gc")
        assertEquals("DOL-001", gc.modelCode)
        assertTrue(gc.supportsLidToggle)

        val wii = Console3dProfile.forConsole("wii")
        assertEquals("RVL-001", wii.modelCode)
    }

    @Test
    fun renderFullscreenConsole3dInspector() {
        compose.setContent {
            RetroHeroTheme {
                Box(Modifier.fillMaxSize().background(Color(0xFF0A0B0F))) {
                    M3Console3dInspectorDialog(
                        console = "gc",
                        secondsPlayed = 10L * 3600L,
                        equippedId = null,
                        initialEditionId = null,
                        onEquip = {},
                        onDismiss = {},
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(400)
        compose.onNodeWithText("Nintendo GameCube").assertExists()
        compose.onNodeWithText("Open Lid").assertExists()
        save("console3d_inspector_gc.png")
    }

    @Test
    fun renderGameInfoConsoleTabAndRearIo() {
        val game = Game("ps1_ff7", "Final Fantasy VII.chd", "psx", "tree", "doc", 1L)
        val dossier = GameDossier.localFallback(game)
        compose.setContent {
            RetroHeroTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    M3PhysicalBoxViewerSection(
                        game = game,
                        dossier = dossier,
                        initialSubject = PhysicalViewerSubject.CONSOLE,
                        initialYawDeg = 22f,
                        onPlay = {},
                    )
                    // Rear I/O 180-degree showcase directly below
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Console3dStageCanvas(
                            console = "psx",
                            edition = null,
                            yawDeg = 180f,
                            pitchDeg = -4f,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                        Console3dStageCanvas(
                            console = "n64",
                            edition = ConsoleEditions.find("n64.atomic"),
                            yawDeg = 180f,
                            pitchDeg = -4f,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(400)
        compose.onNodeWithText("Console").assertExists()
        save("console3d_game_info_and_rear.png")
    }

    @Test
    fun renderPolished3dHardwareShowcaseGrid() {
        compose.setContent {
            RetroHeroTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1016))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    listOf(
                        listOf("psx", "gc"),
                        listOf("nes", "wii"),
                        listOf("n64", "gba"),
                        listOf("3ds", "snes"),
                    ).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { cid ->
                                Console3dStageCanvas(
                                    console = cid,
                                    edition = null,
                                    yawDeg = 20f,
                                    pitchDeg = -6f,
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(400)
        save("console3d_polished_showcase.png")
    }

    @Test
    fun renderPolished3dHardwareShowcaseGrid2() {
        compose.setContent {
            RetroHeroTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1016))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    listOf(
                        listOf("ps2", "psp"),
                        listOf("switch", "gbc"),
                        listOf("gb", "genesis"),
                        listOf("saturn", "dc"),
                    ).forEach { pair ->
                        Row(
                            Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { cid ->
                                Console3dStageCanvas(
                                    console = cid,
                                    edition = null,
                                    yawDeg = 20f,
                                    pitchDeg = -6f,
                                    modifier = Modifier.weight(1f).fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(400)
        save("console3d_polished_showcase_2.png")
    }

    @Test
    fun renderReal3dMultiAngleAndArticulatedShowcase() {
        compose.setContent {
            RetroHeroTheme {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1016))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Row 1: Exact angles from user feedback (NES Right Profile + NES Rear-Left 3/4 + GBA Back)
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Console3dStageCanvas("nes", null, yawDeg = -84f, pitchDeg = -4f, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("nes", null, yawDeg = 148f, pitchDeg = -4f, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("gba", null, yawDeg = 176f, pitchDeg = 0f, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                    // Row 2: Articulated 3D open lids / tray / door!
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Console3dStageCanvas("psx", null, yawDeg = -22f, pitchDeg = -10f, lidOpen = true, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("gc", null, yawDeg = -28f, pitchDeg = -8f, lidOpen = true, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("ps2", null, yawDeg = -28f, pitchDeg = -6f, lidOpen = true, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                    // Row 3: PSP rear open UMD, NES open door, Switch + Game Boy
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Console3dStageCanvas("psp", null, yawDeg = 152f, pitchDeg = -4f, lidOpen = true, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("nes", null, yawDeg = -24f, pitchDeg = -4f, lidOpen = true, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("switch", null, yawDeg = -20f, pitchDeg = 0f, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                    // Row 4: Translucent Atomic Purple N64 (3D PCB inside!), Dreamcast open lid, Game Boy DMG
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Console3dStageCanvas("n64", ConsoleEditions.find("n64.atomic"), yawDeg = -26f, pitchDeg = -8f, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("dc", null, yawDeg = -24f, pitchDeg = -8f, lidOpen = true, modifier = Modifier.weight(1f).fillMaxSize())
                        Console3dStageCanvas("gb", null, yawDeg = -24f, pitchDeg = 0f, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(900)
        save("console3d_real_meshes_audit.png")
    }

    @Test
    fun stillConsoleStopsRedrawingAndMovesRenderInBackground() {
        val frames = com.retrohero.app.ui.components.Console3dRenderer.framesDrawn
        val yaw = androidx.compose.runtime.mutableFloatStateOf(-26f)
        compose.setContent {
            RetroHeroTheme {
                Console3dStageCanvas("gc", null, yawDeg = yaw.floatValue, pitchDeg = 0f, modifier = Modifier.fillMaxSize())
            }
        }
        compose.waitForIdle()
        val settled = frames.get()
        // Two seconds of frames with nothing moving: no new renders.
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        assertEquals(settled, frames.get())
        // Turning it draws a new frame (on a background thread).
        yaw.floatValue = 40f
        compose.waitForIdle() // Robolectric: lets the recomposition and the frame loop run
        compose.waitUntil(5_000) { frames.get() > settled }
        compose.waitForIdle()
        Thread.sleep(200)
        val turned = frames.get()
        // Jitter below 1/20 degree (tilt sensor noise) does not.
        yaw.floatValue = 40.01f
        compose.waitForIdle()
        Thread.sleep(200)
        compose.waitForIdle()
        assertEquals(turned, frames.get())
    }
}
