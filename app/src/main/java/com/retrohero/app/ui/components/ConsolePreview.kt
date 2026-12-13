package com.retrohero.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.retrohero.app.R
import com.retrohero.app.data.ConsoleEdition
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.PhysicalMediaSpec

/** The photo behind each console that has one. */
internal fun consolePhotoRes(console: String): Int? = when (console) {
    "nes" -> R.drawable.console_nes_closed
    "snes" -> R.drawable.console_snes
    "n64" -> R.drawable.console_n64
    "gb" -> R.drawable.console_gb
    "gbc" -> R.drawable.console_gbc
    "gba" -> R.drawable.console_gba
    "nds" -> R.drawable.console_nds
    "3ds" -> R.drawable.console_3ds
    "switch" -> R.drawable.console_switch
    "genesis" -> R.drawable.console_genesis
    "psx" -> R.drawable.console_ps1_closed
    "psp" -> R.drawable.console_psp
    "gc" -> R.drawable.console_gc_closed
    "wii", "wiiu" -> R.drawable.console_wii
    "ps2" -> R.drawable.console_ps2
    "saturn" -> R.drawable.console_saturn
    "segacd" -> R.drawable.console_segacd
    "dc" -> R.drawable.console_dc
    else -> null
}

/** Friendly name of a console, e.g. "Sega Saturn". */
fun consoleName(console: String): String =
    ConsoleHardwareSpec.forSystem(console, PhysicalMediaSpec.forSystem(console)).consoleLabel

/**
 * A picture of [console] in [edition]'s colours: its photo or drawing, or for the consoles drawn
 * live (PS2, Dreamcast, Saturn, Sega CD, Wii) the same drawing the insert screen uses, closed up.
 */
@Composable
fun ConsolePreview(console: String, edition: ConsoleEdition?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val res = consolePhotoRes(console)
    val drawn = console in ConsoleDrawings.consoles
    val bitmap = remember(console, edition?.id) {
        when {
            res != null -> ConsoleArt.photo(context, res, edition)?.asImageBitmap()
            drawn -> {
                ConsoleDrawings.appContext = context.applicationContext
                ConsoleArt.drawn(console, edition)?.asImageBitmap()
            }
            else -> null
        }
    }
    if (bitmap != null) {
        Image(
            bitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.drawBehind {
                // Where the fitted picture's bottom edge lands, for a soft floor shadow.
                val k = minOf(size.width / bitmap.width, size.height / bitmap.height)
                val pw = bitmap.width * k
                val bottom = (size.height + bitmap.height * k) / 2f
                drawConsoleShadow(size.width / 2f, bottom - pw * 0.02f, pw * 0.92f, pw * 0.07f)
            },
        )
        return
    }
    val hw = remember(console, edition?.id) {
        ConsoleHardwareSpec.forSystem(console, PhysicalMediaSpec.forSystem(console)).withEdition(edition)
    }
    val frame = remember(hw) { ConsoleInsertionMath.evaluate(1f, hw).copy(ledGlow = 0.6f, bootFlash = 0f) }
    Box(modifier, contentAlignment = Alignment.Center) {
        // These drawings are laid out for the 340 x 360 dp insert stage; draw at that size, then shrink.
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val scale = minOf(maxWidth / 340.dp, maxHeight / 300.dp)
            Canvas(
                Modifier
                    .requiredSize(340.dp, 360.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationY = -20.dp.toPx() * scale
                    },
            ) {
                when (hw.loaderKind) {
                    ConsoleLoaderKind.DISC_SLIDE_TRAY -> { drawPs2ConsoleBack(frame, hw.tone); drawPs2ConsoleFront(frame, hw.tone) }
                    ConsoleLoaderKind.DISC_SLOT_IN -> { drawWiiConsoleBack(hw, frame); drawWiiConsoleFront(hw, frame) }
                    else -> { drawTopLidConsoleBack(hw, frame); drawTopLidConsoleFront(hw, frame) }
                }
            }
        }
    }
}

/** Every console that has editions, for counting the whole collection. */
internal fun ConsoleEditions.allConsoles(): List<String> = listOf(
    "nes", "snes", "n64", "gb", "gbc", "gba", "nds", "3ds", "switch", "genesis", "sms", "gg", "32x",
    "psx", "ps2", "psp", "gc", "wii", "dc", "saturn", "segacd", "vb", "lynx", "ngp", "ws", "pce",
    "neogeo", "atari2600", "atari7800", "coleco", "jaguar", "arcade",
)
