package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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

/** Renders every disc console's load sequence as a filmstrip, one row per console. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1800dp-h1000dp-night-mdpi")
class DiscInsertFilmstripTest {
    @get:Rule val compose = createComposeRule()

    private fun textures(game: Game, spec: PhysicalMediaSpec): ResolvedPhysicalTextures {
        val dossier = GameDossier.localFallback(game)
        val front = buildProceduralFrontBitmap(game, dossier, spec)
        val aspect = front.width.toFloat() / front.height.coerceAtLeast(1)
        return ResolvedPhysicalTextures(
            front = front,
            back = buildProceduralBackBitmap(game, dossier, spec, aspect, front, null),
            spine = buildProceduralSpineBitmap(game, dossier, spec, front, aspect),
            mediaFront = buildProceduralDiscLabelBitmap(game, dossier, spec, front),
            mediaBack = buildProceduralDiscUndersideBitmap(spec),
            hasRealFront = false, hasRealBack = false, hasRealSpine = false, hasRealMedia = false,
        )
    }

    @Test
    fun rendersDiscLoadFilmstrips() {
        val rows = listOf(
            listOf("psx" to "Final Fantasy VII", "gc" to "Super Smash Bros. Melee"),
            listOf("dc" to "Sonic Adventure 2", "saturn" to "Nights into Dreams"),
            listOf("segacd" to "Sonic CD", "ps2" to "Shadow of the Colossus"),
            listOf("psp" to "Crisis Core", "wii" to "Super Mario Galaxy"),
        )
        val steps = listOf(0.30f, 0.56f, 0.61f, 0.65f, 0.70f, 0.95f)
        val outDir = File("build/screenshots").apply { mkdirs() }
        val sheetIdx = androidx.compose.runtime.mutableStateOf(0)
        compose.setContent {
                RetroHeroTheme {
                    Column {
                        rows[sheetIdx.value].forEach { (id, title) ->
                            val game = Game("film_$id", "$title (USA).chd", id, "tree", "doc", 1L)
                            val spec = PhysicalMediaSpec.forSystem(id)
                            val hw = ConsoleHardwareSpec.forSystem(id, spec)
                            val tex = textures(game, spec)
                            Row {
                                steps.forEach { p ->
                                    Box(Modifier.size(300.dp, 500.dp)) {
                                        ConsoleInsertionStageContent(game, spec, hw, tex, ConsoleInsertionMath.evaluate(p, hw), onSkip = {})
                                    }
                                }
                            }
                        }
                    }
                }
        }
        rows.indices.forEach { sheet ->
            sheetIdx.value = sheet
            compose.waitForIdle()
            val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
            File(outDir, "disc_film_${sheet + 1}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 92, it) }
        }
    }
}
