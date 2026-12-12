package com.retrohero.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.Game
import com.retrohero.app.data.PlayStat
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The console collection page and the unlock pop-up. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-night-xxhdpi")
class ConsoleCollectionRenderTest {
    @get:Rule val compose = createComposeRule()

    private val games = listOf(
        Game("g1", "Racer.iso", "ps2", "tree", "doc", 1L),
        Game("g2", "Kart.z64", "n64", "tree", "doc", 1L),
        Game("g3", "Quest.gb", "gb", "tree", "doc", 1L),
    )
    private val stats = mapOf(
        "g1" to PlayStat(9L * 3600, 20, 0),
        "g2" to PlayStat(4L * 3600, 9, 0),
        "g3" to PlayStat(1800, 2, 0),
    )

    private fun save(name: String) {
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun collectionPage() {
        compose.setContent {
            RetroHeroTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    M3ConsoleCollectionPage(games, stats, mapOf("n64" to "n64.atomic"), { _, _ -> }, {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        save("console_collection.png")
    }

    @Test fun unlockDialog() {
        val fresh = ConsoleEditions.unlockedIds(ConsoleEditions.secondsByConsole(games, stats))
            .mapNotNull { ConsoleEditions.find(it) }
        compose.setContent {
            RetroHeroTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NewEditionDialog(fresh, {}, {}, {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        save("edition_unlocked.png")
    }
}
