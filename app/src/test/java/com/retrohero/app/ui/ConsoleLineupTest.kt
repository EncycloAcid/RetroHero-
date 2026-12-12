package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.ui.components.ConsolePreview
import com.retrohero.app.ui.components.allConsoles
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Every console in its stock shell, side by side. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w1600dp-h1400dp-night-xhdpi")
class ConsoleLineupTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lineup() {
        val ids = (System.getProperty("lineup.systems")?.split(",")) ?: ConsoleEditions.allConsoles()
        compose.setContent {
            RetroHeroTheme {
                Column(Modifier.background(Color(0xFF15141A))) {
                    ids.chunked(6).forEach { row ->
                        Row {
                            row.forEach { id ->
                                Box(Modifier.size(266.dp, 250.dp), contentAlignment = Alignment.BottomCenter) {
                                    ConsolePreview(id, ConsoleEditions.editionsFor(id).first(), Modifier.size(260.dp, 220.dp).align(Alignment.TopCenter))
                                    Text(id, color = Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(File("build/screenshots").apply { mkdirs() }, "console_lineup.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
    }
}
