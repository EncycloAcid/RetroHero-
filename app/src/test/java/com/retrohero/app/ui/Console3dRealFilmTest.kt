package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.ui.components.Console3dStageCanvas
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * 3D Console View turntable sheet, for checking console models by eye. Runs only when asked:
 * MESH_IDS=n64,ps1 MESH_OUT=x.png ./gradlew testDebugUnitTest --tests '*Console3dRealFilmTest*' --rerun
 * writes app/build/screenshots/x.png: per console, 5 angles, then the lid open and an edition.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1920dp-h6000dp-night-mdpi")
class Console3dRealFilmTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sheet() {
        org.junit.Assume.assumeTrue(System.getenv("MESH_IDS") != null)
        val ids = System.getenv("MESH_IDS")!!.split(",")
        val views = listOf(-26f to 0f, 0f to 0f, 35f to 0f, 90f to 0f, 180f to 0f)
        compose.setContent {
            RetroHeroTheme {
                Column(Modifier.background(Color(0xFF0A0B0F))) {
                    ids.forEach { id ->
                        Row {
                            views.forEach { (yaw, pitch) ->
                                Console3dStageCanvas(console = id, edition = null, yawDeg = yaw, pitchDeg = pitch, modifier = Modifier.size(270.dp))
                            }
                            Console3dStageCanvas(console = id, edition = null, yawDeg = -26f, pitchDeg = -20f, lidOpen = true, modifier = Modifier.size(270.dp))
                            val ed = ConsoleEditions.editionsFor(id).firstOrNull { !it.isStock }
                            Box(Modifier.size(270.dp)) {
                                Console3dStageCanvas(console = id, edition = ed, yawDeg = -26f, pitchDeg = 0f, modifier = Modifier.size(270.dp))
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, System.getenv("MESH_OUT") ?: "mesh_sheet.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    }
}
