package com.retrohero.app.emulator

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The in-game Wireless page in its main states, side by side. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w2752dp-h900dp-night-xhdpi")
class WirelessPanelShotTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun wirelessStates() {
        val rooms = listOf(
            LinkRoom("a", "Gary's Pixel 8", "Pokémon Blue", "gb", "192.168.1.30", 4000),
            LinkRoom("b", "May's Galaxy", "Pokémon Emerald", "gba", "192.168.1.31", 4001),
        )
        val states: List<Pair<LinkState, Boolean>> = listOf(
            LinkState.Idle to false,
            LinkState.Hosting("192.168.1.23:41234") to false,
            LinkState.Searching to false,
            LinkState.Linked("Gary's Pixel 8", "Pokémon Blue", host = true) to false,
            LinkState.Idle to true,
        )
        // Internet: setting up the relay, the online choices, an open room, linked.
        val online: List<Pair<LinkState, String>> = listOf(
            LinkState.Idle to "",
            LinkState.Idle to "https://retrohero-relay.ash.workers.dev",
            LinkState.Hosting(null, "K7Q42M", "https://retrohero-relay.ash.workers.dev") to "https://retrohero-relay.ash.workers.dev",
        )
        compose.setContent {
            RetroHeroTheme {
                Row(Modifier.background(MaterialTheme.colorScheme.surface)) {
                    states.forEach { (state, needsCore) ->
                        Box(Modifier.width(344.dp).fillMaxHeight().padding(8.dp)) {
                            Surface(shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                                Column(Modifier.padding(18.dp)) {
                                    WirelessPanel(
                                        family = if (needsCore) LinkFamily.GBA else LinkFamily.GB,
                                        state = state,
                                        rooms = if (state == LinkState.Searching) rooms else emptyList(),
                                        needsCore = needsCore,
                                        onSwitchCore = {}, onHost = {}, onSearch = {}, onJoin = {}, onJoinCode = {},
                                        onLeave = {}, onBackToGame = {},
                                    )
                                    Box(Modifier.padding(top = 16.dp)) { WirelessHudPill(state, onClick = {}) }
                                }
                            }
                        }
                    }
                    online.forEach { (state, relay) ->
                        Box(Modifier.width(344.dp).fillMaxHeight().padding(8.dp)) {
                            Surface(shape = RoundedCornerShape(30.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                                Column(Modifier.padding(18.dp)) {
                                    WirelessPanel(
                                        family = LinkFamily.GB,
                                        state = state,
                                        rooms = emptyList(),
                                        needsCore = false,
                                        onSwitchCore = {}, onHost = {}, onSearch = {}, onJoin = {}, onJoinCode = {},
                                        onLeave = {}, onBackToGame = {},
                                        relay = relay,
                                        startOnline = true,
                                    )
                                    Box(Modifier.padding(top = 16.dp)) { WirelessHudPill(state, onClick = {}) }
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(700)
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "wireless_panel_states.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    }
}
