package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.data.Game
import com.retrohero.app.data.GameDossier
import com.retrohero.app.data.PhysicalMediaSpec
import com.retrohero.app.ui.components.ConsoleHardwareSpec
import com.retrohero.app.ui.components.ConsoleInsertionMath
import com.retrohero.app.ui.components.ConsoleInsertionStageContent
import com.retrohero.app.ui.components.ResolvedPhysicalTextures
import com.retrohero.app.ui.components.buildProceduralBackBitmap
import com.retrohero.app.ui.components.buildProceduralCartBackBitmap
import com.retrohero.app.ui.components.buildProceduralCartFrontBitmap
import com.retrohero.app.ui.components.buildProceduralDiscLabelBitmap
import com.retrohero.app.ui.components.buildProceduralDiscUndersideBitmap
import com.retrohero.app.ui.components.buildProceduralFrontBitmap
import com.retrohero.app.ui.components.buildProceduralSpineBitmap
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** A spread of console editions, to check the repainting. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1800dp-h1000dp-night-mdpi")
class EditionGalleryTest {
    @get:Rule val compose = createComposeRule()

    private fun textures(game: Game, spec: PhysicalMediaSpec): ResolvedPhysicalTextures {
        val dossier = GameDossier.localFallback(game)
        val front = buildProceduralFrontBitmap(game, dossier, spec)
        val aspect = front.width.toFloat() / front.height.coerceAtLeast(1)
        val disc = spec.mediaKind.isOpticalDisc
        return ResolvedPhysicalTextures(
            front = front,
            back = buildProceduralBackBitmap(game, dossier, spec, aspect, front, null),
            spine = buildProceduralSpineBitmap(game, dossier, spec, front, aspect),
            mediaFront = if (disc) buildProceduralDiscLabelBitmap(game, dossier, spec, front) else buildProceduralCartFrontBitmap(game, dossier, spec, front),
            mediaBack = if (disc) buildProceduralDiscUndersideBitmap(spec) else buildProceduralCartBackBitmap(game, spec),
            hasRealFront = false, hasRealBack = false, hasRealSpine = false, hasRealMedia = false,
        )
    }

    @Test
    fun rendersEditions() {
        val picks = listOf("ps2.aqua", "ps2.ocean", "n64.atomic", "n64.gold", "gc.spice", "gc.crystal", "gb.red", "gbc.teal", "dc.sports", "psx.debug", "nes.famicom", "saturn.skeleton")
        val pages = picks.chunked(12)
        compose.setContent {
            RetroHeroTheme {
                Column {
                    pages[0].chunked(6).forEach { row ->
                        Row {
                            row.forEach { eid ->
                                val ed = com.retrohero.app.data.ConsoleEditions.find(eid)!!
                                val id = ed.console
                                val game = Game("ed_$eid", "Sample Game (USA).bin", id, "tree", "doc", 1L)
                                val spec = PhysicalMediaSpec.forSystem(id)
                                val hw = ConsoleHardwareSpec.forSystem(id, spec)
                                Box(Modifier.size(300.dp, 500.dp)) {
                                    ConsoleInsertionStageContent(game.copy(fileName = ed.name + ".bin"), spec, hw, textures(game, spec), ConsoleInsertionMath.evaluate(0.995f, hw), onSkip = {}, edition = ed)
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(File("build/screenshots").apply { mkdirs() }, "edition_gallery.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
}
