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

/**
 * Insert-animation filmstrip, 7 steps per console, for checking rigs by eye. Runs only when asked:
 * FILM_IDS=nes,saturn FILM_OUT=x.png ./gradlew testDebugUnitTest --tests '*AllInsertFilmTest*' --rerun
 * writes app/build/screenshots/x.png.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w2380dp-h6720dp-night-mdpi")
class AllInsertFilmTest {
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
    fun filmstrip() {
        org.junit.Assume.assumeTrue(System.getenv("FILM_IDS") != null)
        val ids = System.getenv("FILM_IDS")!!.split(",")
        val steps = listOf(0.0f, 0.15f, 0.3f, 0.42f, 0.55f, 0.7f, 1.0f)
        compose.setContent {
            RetroHeroTheme {
                Column {
                    ids.forEach { id ->
                        Row {
                            steps.forEach { p ->
                                val game = Game("film_$id", "Sample Game (USA).bin", id, "tree", "doc", 1L)
                                val spec = PhysicalMediaSpec.forSystem(id)
                                val hw = ConsoleHardwareSpec.forSystem(id, spec)
                                Box(Modifier.size(340.dp, 420.dp)) {
                                    ConsoleInsertionStageContent(game, spec, hw, textures(game, spec), ConsoleInsertionMath.evaluate(p, hw), onSkip = {})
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
        File(out, System.getenv("FILM_OUT") ?: "disc_filmstrip.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
}
