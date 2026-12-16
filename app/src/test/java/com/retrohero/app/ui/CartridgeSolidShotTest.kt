package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.data.Game
import com.retrohero.app.data.GameDossier
import com.retrohero.app.data.PhysicalMediaSpec
import com.retrohero.app.ui.components.M3PhysicalBoxViewerSection
import com.retrohero.app.ui.components.ResolvedPhysicalTextures
import com.retrohero.app.ui.components.buildProceduralBackBitmap
import com.retrohero.app.ui.components.buildProceduralCartBackBitmap
import com.retrohero.app.ui.components.buildProceduralCartFrontBitmap
import com.retrohero.app.ui.components.buildProceduralDiscLabelBitmap
import com.retrohero.app.ui.components.buildProceduralDiscUndersideBitmap
import com.retrohero.app.ui.components.buildProceduralFrontBitmap
import com.retrohero.app.ui.components.buildProceduralSpineBitmap
import com.retrohero.app.ui.components.PhysicalViewerSubject
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Cartridges turned well away from the camera, where their thickness shows most. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1640dp-h1320dp-night-xhdpi")
class CartridgeSolidShotTest {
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
    fun cartridgesAtSteepAngles() {
        val systems = listOf("nes", "snes", "n64", "gb", "gba", "psp")
        val yaws = listOf(38f, 62f, 142f)
        compose.setContent {
            RetroHeroTheme {
                Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                    yaws.forEach { yaw ->
                        Row {
                            systems.forEach { id ->
                                val game = Game("cart_$id", "Sample Adventure (USA).bin", id, "tree", "doc", 1L)
                                Box(Modifier.size(272.dp, 440.dp)) {
                                    M3PhysicalBoxViewerSection(
                                        game = game,
                                        dossier = GameDossier.localFallback(game),
                                        initialSubject = PhysicalViewerSubject.GAME_MEDIA,
                                        initialYawDeg = yaw,
                                        preloadedTextures = textures(game, PhysicalMediaSpec.forSystem(id)),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val out = File("build/screenshots").apply { mkdirs() }
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(out, System.getenv("CART_OUT") ?: "cartridges_solid.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
    }
}
