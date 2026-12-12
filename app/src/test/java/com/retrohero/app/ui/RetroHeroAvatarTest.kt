package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.ui.components.HeroPose
import com.retrohero.app.ui.components.RetroHeroAvatar
import com.retrohero.app.ui.components.RetroHeroPullIndicator
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders the mascot's poses and the library's pull-down states. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h600dp-night-xxhdpi")
class RetroHeroAvatarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersMascotAndPullStates() {
        compose.setContent {
            RetroHeroTheme {
                Column(Modifier.background(MaterialTheme.colorScheme.background).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        HeroPose.entries.forEach { RetroHeroAvatar(it, size = 64.dp) }
                    }
                    listOf(0.6f to false, 1.2f to false, 1f to true).forEach { (pull, refreshing) ->
                        val state = rememberPullToRefreshState()
                        LaunchedEffect(Unit) { state.snapTo(pull) }
                        Box(Modifier.fillMaxWidth().height(110.dp)) {
                            RetroHeroPullIndicator(state, refreshing, folder = "roms/snes", found = { 128 })
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(File("build/screenshots").apply { mkdirs() }, "retrohero_avatar.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    }
}
