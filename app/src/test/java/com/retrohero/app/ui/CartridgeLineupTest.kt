package com.retrohero.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrohero.app.data.Game
import com.retrohero.app.data.GameDossier
import com.retrohero.app.data.PhysicalMediaSpec
import com.retrohero.app.ui.components.Physical3dStageCanvas
import com.retrohero.app.ui.components.PhysicalViewerBitmaps
import com.retrohero.app.ui.components.PhysicalViewerSubject
import com.retrohero.app.ui.components.rememberPhysicalTextures
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders every cartridge / card system's game medium side by side, same angle, for review. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1280dp-h1000dp-night-mdpi")
class CartridgeLineupTest {
    @get:Rule
    val compose = createComposeRule()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private val systems = listOf(
        "nes" to "Super Mario Bros.", "snes" to "Chrono Trigger", "n64" to "Super Mario 64", "vb" to "Wario Land",
        "gb" to "Tetris", "gbc" to "Pokemon Gold", "gba" to "Pokemon Emerald", "nds" to "Pokemon Platinum",
        "3ds" to "Zelda", "switch" to "Mario Kart", "genesis" to "Sonic the Hedgehog", "32x" to "Knuckles Chaotix",
        "sms" to "Alex Kidd", "gg" to "Sonic Chaos", "pce" to "Bonk's Adventure", "neogeo" to "Metal Slug",
        "ngp" to "SNK vs Capcom", "ws" to "Gunpey", "lynx" to "California Games", "atari2600" to "Pitfall!",
        "atari7800" to "Food Fight", "coleco" to "Donkey Kong", "jaguar" to "Tempest 2000", "arcade" to "Street Fighter II",
    )

    private fun shot(r: Int, g: Int, b: Int) = Bitmap.createBitmap(320, 224, Bitmap.Config.ARGB_8888).apply {
        Canvas(this).apply {
            drawColor(AndroidColor.rgb(r, g, b))
            drawCircle(160f, 112f, 60f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.rgb(255, 200, 70) })
        }
    }

    private fun render(yaw: Float, name: String) {
        val carts = systems.filter { (id, _) -> !PhysicalMediaSpec.forSystem(id).mediaKind.isOpticalDisc }
        val art = PhysicalViewerBitmaps(screenshot1 = shot(30, 60, 140), screenshot2 = shot(80, 20, 90))
        compose.setContent {
            RetroHeroTheme {
                Column(
                    Modifier.fillMaxSize().background(Color(0xFF111114)).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    carts.chunked(6).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { (id, title) ->
                                val game = Game("lineup_$id", "$title (USA).rom", id, "tree", "doc", 1L)
                                val dossier = GameDossier.localFallback(game).copy(title = title, publisher = "Publisher", esrbRating = "E")
                                val spec = PhysicalMediaSpec.forSystem(id)
                                val tex = rememberPhysicalTextures(game, dossier, spec, art)
                                Column(Modifier.width(200.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.fillMaxWidth().height(200.dp)) {
                                        Physical3dStageCanvas(
                                            subject = PhysicalViewerSubject.GAME_MEDIA,
                                            spec = spec,
                                            textures = tex,
                                            boxAspect = spec.defaultBoxAspect,
                                            yawDeg = yaw,
                                            pitchDeg = 8f,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    Text("${id.uppercase()} · ${spec.mediaKind.name}", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun lineupFront() = render(-22f, "cart_lineup_front.png")
    @Test fun lineupStraight() = render(0f, "cart_lineup_straight.png")
}
