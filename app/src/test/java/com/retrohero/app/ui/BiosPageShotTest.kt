package com.retrohero.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.retrohero.app.data.BiosManager
import com.retrohero.app.ui.theme.RetroHeroTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The BIOS page before and after a folder is picked for scanning. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w840dp-h900dp-night-xxhdpi")
class BiosPageShotTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun biosPageWithFolderScan() {
        compose.setContent {
            RetroHeroTheme {
                Row(Modifier.background(MaterialTheme.colorScheme.surface)) {
                    listOf(null, "RomM_5.4.1_BIOS_Pack").forEach { folder ->
                        Box(Modifier.width(420.dp).fillMaxHeight()) {
                            M3BiosManagerPage(
                                biosStatusOf = { if (it.fileName == "gba_bios.bin") BiosManager.Status.Verified else BiosManager.Status.Missing },
                                onImportBios = {},
                                onDownloadBiosLink = {},
                                onDeleteBios = {},
                                onBack = {},
                                biosFolderName = folder,
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "bios_page_folder_scan.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    }
}
