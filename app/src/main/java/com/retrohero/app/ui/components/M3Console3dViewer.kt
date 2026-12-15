package com.retrohero.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.retrohero.app.data.ConsoleEdition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.PhysicalMediaSpec
import com.retrohero.app.ui.EditionSwatch
import com.retrohero.app.ui.hoursLabel
import com.retrohero.app.ui.rarityColor
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Authentic rear hardware I/O & chassis feature metadata for each 3D console model. */
internal enum class ConsoleRearPort(val label: String) {
    AC_IN("AC IN"),
    DC_IN("DC IN"),
    AV_MULTI("AV MULTI"),
    DIGITAL_AV("DIGITAL AV"),
    RCA_AV("RCA AV"),
    RF_OUT("RF OUT"),
    PARALLEL_IO("PARALLEL I/O"),
    SERIAL_IO("SERIAL I/O"),
    OPTICAL("OPTICAL"),
    USB("USB ×2"),
    SENSOR_BAR("SENSOR BAR"),
    MODEM("MODEM"),
    HDMI("USB-C / DOCK"),
    FAN_GRILLE("EXHAUST"),
    EXPANSION_BAY("EXPANSION"),
    CART_BAY("GAME PAK"),
    UMD_RING("UMD DRIVE"),
    KICKSTAND("KICKSTAND"),
    BATTERY_DOOR("BATTERY"),
}

/** Real-world hardware profile used by the interactive 3D Console Mesh View. */
internal data class Console3dProfile(
    val consoleId: String,
    val modelCode: String,
    val manufacturer: String,
    val releaseYear: Int,
    val mediaLabel: String,
    val isHandheld: Boolean,
    val rearPorts: List<ConsoleRearPort>,
    val supportsLidToggle: Boolean = false,
    val openLabel: String = "Open Lid",
    val closeLabel: String = "Close Lid",
    val hasPowerLed: Boolean = true,
    val ledColor: Color = Color(0xFF34EB6E),
) {
    companion object {
        fun forConsole(systemId: String): Console3dProfile {
            val id = ConsoleEditions.consoleOf(systemId)
            return when (id) {
                "psx" -> Console3dProfile(
                    consoleId = id, modelCode = "SCPH-1001", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 1994, mediaLabel = "CD-ROM", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.PARALLEL_IO, ConsoleRearPort.SERIAL_IO, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RCA_AV, ConsoleRearPort.AC_IN),
                    supportsLidToggle = true, openLabel = "Open Lid", closeLabel = "Close Lid",
                    ledColor = Color(0xFF34EB6E),
                )
                "ps2" -> Console3dProfile(
                    consoleId = id, modelCode = "SCPH-30001", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 2000, mediaLabel = "DVD-ROM", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.OPTICAL, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    supportsLidToggle = true, openLabel = "Open Tray", closeLabel = "Close Tray",
                    ledColor = Color(0xFF2E8BFF),
                )
                "gc" -> Console3dProfile(
                    consoleId = id, modelCode = "DOL-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2001, mediaLabel = "8cm Mini-DVD", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.DIGITAL_AV, ConsoleRearPort.AV_MULTI, ConsoleRearPort.DC_IN),
                    supportsLidToggle = true, openLabel = "Open Lid", closeLabel = "Close Lid",
                    ledColor = Color(0xFFFF9828),
                )
                "nes" -> Console3dProfile(
                    consoleId = id, modelCode = "NES-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1985, mediaLabel = "72-Pin Game Pak", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.RCA_AV),
                    supportsLidToggle = true, openLabel = "Open Door", closeLabel = "Close Door",
                    ledColor = Color(0xFFFF2A36),
                )
                "snes" -> Console3dProfile(
                    consoleId = id, modelCode = "SNS-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1991, mediaLabel = "SNES Game Pak", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.AV_MULTI),
                    ledColor = Color(0xFFFF2A36),
                )
                "n64" -> Console3dProfile(
                    consoleId = id, modelCode = "NUS-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1996, mediaLabel = "N64 Game Pak", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AV_MULTI, ConsoleRearPort.DC_IN),
                    ledColor = Color(0xFFFF2A36),
                )
                "wii", "wiiu" -> Console3dProfile(
                    consoleId = id, modelCode = if (id == "wiiu") "WUP-001" else "RVL-001",
                    manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = if (id == "wiiu") 2012 else 2006,
                    mediaLabel = "12cm Optical Disc", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.USB, ConsoleRearPort.SENSOR_BAR, ConsoleRearPort.AV_MULTI, ConsoleRearPort.DC_IN),
                    supportsLidToggle = id == "wii", openLabel = "Open Flap", closeLabel = "Close Flap",
                    ledColor = Color(0xFF38C4FF),
                )
                "switch" -> Console3dProfile(
                    consoleId = id, modelCode = "HAC-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2017, mediaLabel = "Game Card", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.KICKSTAND, ConsoleRearPort.HDMI),
                    supportsLidToggle = true, openLabel = "Kickstand", closeLabel = "Fold Stand",
                    hasPowerLed = false,
                )
                "gb" -> Console3dProfile(
                    consoleId = id, modelCode = "DMG-01", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1989, mediaLabel = "GB Game Pak", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledColor = Color(0xFFFF2A36),
                )
                "gbc" -> Console3dProfile(
                    consoleId = id, modelCode = "CGB-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1998, mediaLabel = "GBC Game Pak", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledColor = Color(0xFFFF2A36),
                )
                "gba" -> Console3dProfile(
                    consoleId = id, modelCode = "AGB-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2001, mediaLabel = "GBA Game Pak", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledColor = Color(0xFF34EB6E),
                )
                "nds" -> Console3dProfile(
                    consoleId = id, modelCode = "USG-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2006, mediaLabel = "DS Game Card", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    supportsLidToggle = true, openLabel = "Fold Shut", closeLabel = "Open Lid",
                    ledColor = Color(0xFF34EB6E),
                )
                "3ds" -> Console3dProfile(
                    consoleId = id, modelCode = "CTR-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2011, mediaLabel = "3DS Game Card", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    supportsLidToggle = true, openLabel = "Fold Shut", closeLabel = "Open Lid",
                    ledColor = Color(0xFF33B2FF),
                )
                "psp" -> Console3dProfile(
                    consoleId = id, modelCode = "PSP-1000", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 2004, mediaLabel = "UMD Optical Disc", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.UMD_RING, ConsoleRearPort.BATTERY_DOOR),
                    supportsLidToggle = true, openLabel = "Open UMD", closeLabel = "Close UMD",
                    ledColor = Color(0xFF34EB6E),
                )
                "genesis" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-1631", manufacturer = "SEGA Enterprises",
                    releaseYear = 1989, mediaLabel = "16-Bit Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                    ledColor = Color(0xFFFF2A36),
                )
                "dc" -> Console3dProfile(
                    consoleId = id, modelCode = "HKT-3020", manufacturer = "SEGA Enterprises",
                    releaseYear = 1998, mediaLabel = "GD-ROM", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.MODEM, ConsoleRearPort.SERIAL_IO, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    supportsLidToggle = true, openLabel = "Open Lid", closeLabel = "Close Lid",
                    ledColor = Color(0xFFFF6E24),
                )
                "saturn" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-80000", manufacturer = "SEGA Enterprises",
                    releaseYear = 1994, mediaLabel = "CD-ROM", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    supportsLidToggle = true, openLabel = "Open Lid", closeLabel = "Close Lid",
                    ledColor = Color(0xFF34EB6E),
                )
                "segacd" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-4102", manufacturer = "SEGA Enterprises",
                    releaseYear = 1993, mediaLabel = "CD-ROM + Cart", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RCA_AV, ConsoleRearPort.AV_MULTI),
                    supportsLidToggle = true, openLabel = "Open Lid", closeLabel = "Close Lid",
                    ledColor = Color(0xFF34EB6E),
                )
                "sms" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-3010", manufacturer = "SEGA Enterprises",
                    releaseYear = 1986, mediaLabel = "8-Bit Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                )
                "gg" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-2110", manufacturer = "SEGA Enterprises",
                    releaseYear = 1990, mediaLabel = "GG Cartridge", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledColor = Color(0xFFFF2A36),
                )
                "32x" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-84000", manufacturer = "SEGA Enterprises",
                    releaseYear = 1994, mediaLabel = "32X Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI),
                )
                "pce" -> Console3dProfile(
                    consoleId = id, modelCode = "PI-TG001", manufacturer = "NEC / Hudson Soft",
                    releaseYear = 1987, mediaLabel = "HuCard", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "neogeo" -> Console3dProfile(
                    consoleId = id, modelCode = "NEO-AEC", manufacturer = "SNK Corporation",
                    releaseYear = 1990, mediaLabel = "AES Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RCA_AV),
                )
                "atari2600" -> Console3dProfile(
                    consoleId = id, modelCode = "CX2600", manufacturer = "Atari, Inc.",
                    releaseYear = 1977, mediaLabel = "2600 Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "atari7800" -> Console3dProfile(
                    consoleId = id, modelCode = "CX7800", manufacturer = "Atari Corp.",
                    releaseYear = 1986, mediaLabel = "7800 Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "coleco" -> Console3dProfile(
                    consoleId = id, modelCode = "2400", manufacturer = "Coleco Industries",
                    releaseYear = 1982, mediaLabel = "Coleco Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "jaguar" -> Console3dProfile(
                    consoleId = id, modelCode = "JAG-100", manufacturer = "Atari Corp.",
                    releaseYear = 1993, mediaLabel = "64-Bit Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                )
                "vb" -> Console3dProfile(
                    consoleId = id, modelCode = "VUE-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1995, mediaLabel = "VB Game Pak", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "lynx" -> Console3dProfile(
                    consoleId = id, modelCode = "PA2027", manufacturer = "Atari Corp.",
                    releaseYear = 1989, mediaLabel = "Lynx Game Card", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "ngp" -> Console3dProfile(
                    consoleId = id, modelCode = "NEOP-A1", manufacturer = "SNK Corporation",
                    releaseYear = 1999, mediaLabel = "NGP Cartridge", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "ws" -> Console3dProfile(
                    consoleId = id, modelCode = "SW-001", manufacturer = "Bandai",
                    releaseYear = 1999, mediaLabel = "WS Cartridge", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "psvita" -> Console3dProfile(
                    consoleId = id, modelCode = "PCH-1000", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 2011, mediaLabel = "Vita Game Card", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.USB),
                )
                "intellivision" -> Console3dProfile(
                    consoleId = id, modelCode = "2609", manufacturer = "Mattel Electronics",
                    releaseYear = 1979, mediaLabel = "Intellivision Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RF_OUT),
                )
                "vectrex" -> Console3dProfile(
                    consoleId = id, modelCode = "HP-3000", manufacturer = "General Consumer Electronics",
                    releaseYear = 1982, mediaLabel = "Vectrex Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.EXPANSION_BAY),
                )
                "msx" -> Console3dProfile(
                    consoleId = id, modelCode = "DPC-200", manufacturer = "Daewoo / Microsoft",
                    releaseYear = 1985, mediaLabel = "MSX Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.PARALLEL_IO),
                )
                "c64" -> Console3dProfile(
                    consoleId = id, modelCode = "C64", manufacturer = "Commodore Business Machines",
                    releaseYear = 1982, mediaLabel = "Cartridge / 5.25\" Disk", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.SERIAL_IO, ConsoleRearPort.EXPANSION_BAY),
                )
                "amiga" -> Console3dProfile(
                    consoleId = id, modelCode = "A500", manufacturer = "Commodore",
                    releaseYear = 1987, mediaLabel = "3.5\" Floppy", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RCA_AV, ConsoleRearPort.PARALLEL_IO, ConsoleRearPort.SERIAL_IO),
                )
                "cdi" -> Console3dProfile(
                    consoleId = id, modelCode = "CDI 450", manufacturer = "Philips",
                    releaseYear = 1994, mediaLabel = "CD-i Disc", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RCA_AV),
                )
                "channelf" -> Console3dProfile(
                    consoleId = id, modelCode = "System II", manufacturer = "Fairchild Camera and Instrument",
                    releaseYear = 1979, mediaLabel = "Videocart", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RF_OUT),
                )
                "zxspectrum" -> Console3dProfile(
                    consoleId = id, modelCode = "ZX Spectrum 48K", manufacturer = "Sinclair Research",
                    releaseYear = 1982, mediaLabel = "Cassette Tape", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.EXPANSION_BAY),
                )
                "amstradcpc" -> Console3dProfile(
                    consoleId = id, modelCode = "CPC 6128", manufacturer = "Amstrad",
                    releaseYear = 1985, mediaLabel = "3\" Disk", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.PARALLEL_IO, ConsoleRearPort.EXPANSION_BAY),
                )
                "atarist" -> Console3dProfile(
                    consoleId = id, modelCode = "1040STE", manufacturer = "Atari Corp.",
                    releaseYear = 1989, mediaLabel = "3.5\" Floppy", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.PARALLEL_IO, ConsoleRearPort.SERIAL_IO),
                )
                "x68000" -> Console3dProfile(
                    consoleId = id, modelCode = "CZ-600C", manufacturer = "Sharp Corporation",
                    releaseYear = 1987, mediaLabel = "5.25\" Floppy", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RCA_AV, ConsoleRearPort.PARALLEL_IO),
                )
                "pc98" -> Console3dProfile(
                    consoleId = id, modelCode = "PC-9801UX", manufacturer = "NEC",
                    releaseYear = 1987, mediaLabel = "Floppy Disk", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.PARALLEL_IO, ConsoleRearPort.SERIAL_IO),
                )
                "gw" -> Console3dProfile(
                    consoleId = id, modelCode = "OC-22", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1981, mediaLabel = "Built-in Game", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.BATTERY_DOOR, ConsoleRearPort.KICKSTAND),
                )
                "3do" -> Console3dProfile(
                    consoleId = id, modelCode = "FZ-1", manufacturer = "Panasonic",
                    releaseYear = 1993, mediaLabel = "3DO CD-ROM", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RCA_AV, ConsoleRearPort.EXPANSION_BAY),
                )
                "odyssey2" -> Console3dProfile(
                    consoleId = id, modelCode = "Odyssey²", manufacturer = "Magnavox",
                    releaseYear = 1978, mediaLabel = "Odyssey² Cartridge", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RF_OUT),
                )
                "pcfx" -> Console3dProfile(
                    consoleId = id, modelCode = "PC-FX", manufacturer = "NEC Home Electronics",
                    releaseYear = 1994, mediaLabel = "PC-FX CD-ROM", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.RCA_AV, ConsoleRearPort.EXPANSION_BAY),
                )
                "supervision" -> Console3dProfile(
                    consoleId = id, modelCode = "WDL-1001", manufacturer = "Watara",
                    releaseYear = 1992, mediaLabel = "Supervision Cartridge", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "pokemini" -> Console3dProfile(
                    consoleId = id, modelCode = "MIN-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2001, mediaLabel = "Pokémon mini Game Pak", isHandheld = true,
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                else -> Console3dProfile(
                    consoleId = id, modelCode = id.uppercase(), manufacturer = "Retro Hardware",
                    releaseYear = 1995, mediaLabel = "Game Media", isHandheld = false,
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI),
                )
            }
        }
    }
}

/**
 * Interactive Real-Time 3D Solid Mesh Console Stage.
 *
 * Renders genuine beveled 3D CAD console meshes with per-pixel Phong + PBR studio softbox lighting,
 * exact Z-buffer depth sorting, smooth articulated 3D joints (hinged optical disc lids, motorized
 * PS2 disc trays, NES cartridge flap, PSP rear UMD door, DS/3DS dual-screen clamshells, Switch
 * kickstand), real 3D internal motherboard PCBs for translucent editions, perspective-mapped 3D
 * decals, and depth-tested Power LEDs. Zero stacked 2D images.
 */
@Composable
internal fun Console3dStageCanvas(
    console: String,
    edition: ConsoleEdition?,
    yawDeg: Float,
    pitchDeg: Float,
    lidOpen: Boolean = false,
    poweredOn: Boolean = true,
    floorShadow: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val mesh = remember(console) { Console3dModelLibrary.meshFor(console, context.applicationContext) }
    // Three output bitmaps: the screen keeps showing one while the next frame is drawn into another.
    val renderer = remember(console) { Console3dRenderer(width = 540, height = 540, buffers = 3) }

    val openProgress = animateFloatAsState(
        targetValue = if (lidOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "console3dOpenProgress",
    )

    // Only consoles with a power LED pulse; the rest have nothing to redraw while the view is still.
    val ledPulse = if (mesh.hasPulsingLed && poweredOn) {
        rememberInfiniteTransition(label = "console3dLedPulse").animateFloat(
            initialValue = 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
            label = "ledPulse",
        )
    } else {
        null
    }

    // Combine the console's studio hero elevation with user vertical pitch drag:
    // Dragging down (more negative pitchDeg) tilts higher overhead to look into open disc bays;
    // dragging up tilts underneath to inspect rubber feet and bottom chassis!
    val studioElevation = (mesh.defaultElevationDeg - pitchDeg).coerceIn(-68f, 76f)
    // Angles rounded to 1/20 degree so sensor jitter from tilt-to-look does not force new frames.
    val yawQ = (yawDeg * 20f).roundToInt() / 20f
    val pitchQ = (studioElevation * 20f).roundToInt() / 20f
    val inputs = rememberUpdatedState(Triple(yawQ, pitchQ, Triple(edition, poweredOn, floorShadow)))

    fun frameNow(): StageFrame {
        val (yaw, pitch, rest) = inputs.value
        val pulse = ledPulse?.value ?: 1f
        return StageFrame(yaw, pitch, (openProgress.value * 200f).roundToInt() / 200f, rest.first, rest.second, (pulse * 32f).roundToInt() / 32f, rest.third)
    }

    fun draw(f: StageFrame): android.graphics.Bitmap = renderer.render(
        mesh = mesh,
        yawDeg = f.yaw,
        pitchDeg = f.pitch,
        openProgress = f.open,
        edition = f.edition,
        poweredOn = f.poweredOn,
        ledPulse = f.pulse,
        floorShadow = f.floorShadow,
    )

    // The first frame is drawn at once so the console never appears blank; after that, frames are
    // drawn on a background thread, only when something they show has changed, skipping any that
    // are already out of date by the time the previous one finishes.
    val firstFrame = remember(console) { frameNow() }
    var shown by remember(console) { mutableStateOf(draw(firstFrame)) }
    LaunchedEffect(console) {
        var last = firstFrame
        snapshotFlow { frameNow() }
            .conflate()
            .collect { f ->
                if (f == last) return@collect
                last = f
                shown = withContext(Dispatchers.Default) { draw(f) }
            }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w < 8f || h < 8f) return@Canvas

        val side = min(w, h)
        val dstW = side.roundToInt().coerceAtLeast(1)
        val dstH = side.roundToInt().coerceAtLeast(1)
        val dstX = ((w - dstW) * 0.5f).roundToInt()
        val dstY = ((h - dstH) * 0.5f).roundToInt()

        drawImage(
            image = shown.asImageBitmap(),
            dstOffset = IntOffset(dstX, dstY),
            dstSize = IntSize(dstW, dstH),
            filterQuality = FilterQuality.High,
        )
    }
}

/** Everything one rendered console frame depends on. */
private data class StageFrame(
    val yaw: Float,
    val pitch: Float,
    val open: Float,
    val edition: ConsoleEdition?,
    val poweredOn: Boolean,
    val pulse: Float,
    val floorShadow: Boolean,
)

/** Human-readable readout of the current 3D Console turntable angle. */
internal fun describeConsoleAngle(yawDeg: Float, lidOpen: Boolean): String {
    val norm = normalizeSignedDegrees(yawDeg)
    val base = when {
        abs(norm) <= 12f -> "Front View"
        abs(norm) >= 165f -> "Rear I/O Panel"
        norm in 12f..62f -> "Front-Left 3/4"
        norm in -62f..-12f -> "Front-Right 3/4"
        norm in 62f..118f -> "Left Profile"
        norm in -118f..-62f -> "Right Profile"
        norm > 118f -> "Rear-Left 3/4"
        else -> "Rear-Right 3/4"
    }
    return if (lidOpen) "$base · Open" else base
}

/**
 * Fullscreen Interactive 3D Console Showcase & Edition Inspector Dialog.
 *
 * Lets the user orbit any real 3D console model 360° in yaw & pitch, pinch-zoom up to 3.2×, flip
 * to inspect the 3D Rear I/O Panel, open/close articulated 3D disc lids/trays/doors/clamshells,
 * toggle the Power LED, and preview or equip unlocked Console Editions (including translucent
 * editions revealing the 3D internal motherboard PCB!).
 */
@Composable
internal fun M3Console3dInspectorDialog(
    console: String,
    secondsPlayed: Long,
    equippedId: String?,
    initialEditionId: String?,
    onEquip: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current

    val profile = remember(console) { Console3dProfile.forConsole(console) }
    val editions = remember(console) { ConsoleEditions.editionsFor(console) }
    val equipped = editions.firstOrNull { it.id == equippedId } ?: editions.first()
    var previewId by remember(console, initialEditionId) { mutableStateOf(initialEditionId ?: equipped.id) }
    val preview = editions.firstOrNull { it.id == previewId } ?: equipped
    val previewUnlocked = ConsoleEditions.isUnlocked(preview, secondsPlayed)
    val accentColor = remember(preview.id) {
        preview.shell?.let { Color(it.toInt()) }
            ?: ConsoleHardwareSpec.forSystem(profile.consoleId, PhysicalMediaSpec.forSystem(profile.consoleId)).accentColor
    }

    val yawAnim = remember(console) { Animatable(-26f) }
    var pitchDeg by remember(console) { mutableFloatStateOf(0f) }
    var zoom by remember(console) { mutableFloatStateOf(1f) }
    var panOffset by remember(console) { mutableStateOf(Offset.Zero) }
    var autoSpin by remember(console) { mutableStateOf(false) }
    var lidOpen by remember(console) { mutableStateOf(false) }
    var poweredOn by remember(console) { mutableStateOf(true) }
    var tiltResetNonce by remember(console) { mutableIntStateOf(0) }

    val (tiltAvailable, tiltOffset) = rememberDeviceTiltAngles(
        enabled = !reducedMotion && !autoSpin && zoom <= 1.05f,
        recenterNonce = tiltResetNonce,
    )

    LaunchedEffect(autoSpin, reducedMotion) {
        if (!autoSpin || reducedMotion) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (isActive && autoSpin) {
            val now = withFrameNanos { it }
            val dtSec = ((now - lastNanos).coerceIn(0L, 64_000_000L)) / 1_000_000_000f
            lastNanos = now
            yawAnim.snapTo(normalizeSignedDegrees(yawAnim.value + dtSec * 38f))
        }
    }

    fun snapTo(targetYaw: Float, targetPitch: Float = 0f) {
        autoSpin = false
        zoom = 1f
        panOffset = Offset.Zero
        pitchDeg = targetPitch
        tiltResetNonce++
        scope.launch {
            val cur = normalizeSignedDegrees(yawAnim.value)
            yawAnim.snapTo(cur)
            var d = normalizeSignedDegrees(targetYaw - cur)
            if (d > 180f) d -= 360f
            if (d < -180f) d += 360f
            yawAnim.animateTo(
                cur + d,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val effectiveYaw = yawAnim.value + if (tiltAvailable && !autoSpin && zoom <= 1.05f) tiltOffset.value.x else 0f
    val effectivePitch = (pitchDeg + if (tiltAvailable && !autoSpin && zoom <= 1.05f) tiltOffset.value.y else 0f)
        .coerceIn(-62f, 62f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xF70A0B0F))
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            // Top bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = consoleName(profile.consoleId),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${profile.modelCode} · ${profile.releaseYear} · ${profile.mediaLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (zoom > 1.05f) {
                        IconButton(onClick = { zoom = 1f; panOffset = Offset.Zero }) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset zoom", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close 3D console view", tint = Color.White)
                    }
                }
            }

            // Center 3D Console Mesh Turntable Viewport
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
                    .pointerInput(console) {
                        detectTapGestures(
                            onDoubleTap = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                val norm = abs(normalizeSignedDegrees(yawAnim.value))
                                if (norm > 95f) snapTo(-26f, 0f) else snapTo(180f, 8f)
                            },
                        )
                    }
                    .pointerInput(console) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            autoSpin = false
                            val nextZoom = (zoom * gestureZoom).coerceIn(1f, 3.2f)
                            zoom = nextZoom
                            if (nextZoom > 1.12f) {
                                val maxPan = 380f * (nextZoom - 1f)
                                panOffset = Offset(
                                    (panOffset.x + pan.x).coerceIn(-maxPan, maxPan),
                                    (panOffset.y + pan.y).coerceIn(-maxPan, maxPan),
                                )
                            } else {
                                scope.launch {
                                    yawAnim.snapTo(normalizeSignedDegrees(yawAnim.value + pan.x * 0.52f))
                                }
                                pitchDeg = (pitchDeg - pan.y * 0.36f).coerceIn(-56f, 56f)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to accentColor.copy(alpha = 0.24f),
                            0.55f to accentColor.copy(alpha = 0.06f),
                            1f to Color.Transparent,
                            center = Offset(size.width * 0.5f, size.height * 0.46f),
                            radius = size.minDimension * 0.72f,
                        ),
                        radius = size.minDimension * 0.72f,
                        center = Offset(size.width * 0.5f, size.height * 0.46f),
                    )
                }

                Console3dStageCanvas(
                    console = console,
                    edition = preview,
                    yawDeg = effectiveYaw,
                    pitchDeg = effectivePitch,
                    lidOpen = lidOpen,
                    poweredOn = poweredOn,
                    floorShadow = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                )

                // Top-left active edition rarity pill
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (previewUnlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = rarityColor(preview.rarity),
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = preview.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    if (!previewUnlocked) {
                        Text(
                            text = "· Locked (${hoursLabel(preview.unlockSeconds)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.68f),
                        )
                    }
                }

                // Bottom-center live angle readout
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.11f))
                        .padding(horizontal = 13.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = describeConsoleAngle(effectiveYaw, lidOpen),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "· Drag 360° · Double-tap to flip",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
            }

            // Quick Angle, Articulated Lid/Tray/Door & Power Controls
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val normYaw = normalizeSignedDegrees(effectiveYaw)
                ConsoleDarkChip(
                    label = "3/4 View",
                    active = !autoSpin && abs(normYaw) in 12f..55f && abs(pitchDeg) < 22f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(-26f, 0f) },
                )
                ConsoleDarkChip(
                    label = "Front",
                    active = !autoSpin && abs(normYaw) < 12f && abs(pitchDeg) < 22f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(0f, 12f) },
                )
                ConsoleDarkChip(
                    label = "Side",
                    active = !autoSpin && abs(normYaw) in 62f..118f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(-86f, 6f) },
                )
                ConsoleDarkChip(
                    label = "Back I/O",
                    active = !autoSpin && abs(normYaw) >= 155f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(180f, 10f) },
                )
                ConsoleDarkChip(
                    label = "Top",
                    active = !autoSpin && pitchDeg <= -32f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(0f, -44f) },
                )
                if (profile.supportsLidToggle) {
                    ConsoleDarkChip(
                        label = if (lidOpen) profile.closeLabel else profile.openLabel,
                        active = lidOpen,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            lidOpen = !lidOpen
                            if (profile.consoleId == "psp" || profile.consoleId == "switch") {
                                if (lidOpen) snapTo(154f, 4f)
                            } else if (abs(normalizeSignedDegrees(yawAnim.value)) > 95f) {
                                snapTo(-24f, -6f)
                            }
                        },
                    )
                }
                if (profile.hasPowerLed) {
                    ConsoleDarkChip(
                        label = if (poweredOn) "Power On" else "Power Off",
                        active = poweredOn,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            poweredOn = !poweredOn
                        },
                    )
                }
                ConsoleDarkChip(
                    label = if (autoSpin) "Pause" else "Spin",
                    active = autoSpin,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        autoSpin = !autoSpin
                    },
                )
            }

            // Live Edition Switcher Rail + Equip Bar
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF13151C))
                    .padding(top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "EDITIONS · ${hoursLabel(secondsPlayed)} PLAYED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
                            color = Color.White.copy(alpha = 0.62f),
                        )
                        Text(
                            text = preview.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.84f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    val isEquipped = preview.id == equipped.id
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .background(
                                when {
                                    isEquipped -> cs.primary.copy(alpha = 0.24f)
                                    previewUnlocked -> cs.primary
                                    else -> Color.White.copy(alpha = 0.12f)
                                },
                            )
                            .clickable(enabled = previewUnlocked && !isEquipped) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onEquip(if (preview.isStock) null else preview.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isEquipped) {
                            Icon(Icons.Rounded.Check, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                        } else if (!previewUnlocked) {
                            Icon(Icons.Rounded.Lock, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(13.dp))
                        }
                        Text(
                            text = when {
                                isEquipped -> "Equipped"
                                previewUnlocked -> "Equip"
                                else -> "Locked"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isEquipped -> cs.primary
                                previewUnlocked -> cs.onPrimary
                                else -> Color.White.copy(alpha = 0.72f)
                            },
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(editions, key = { it.id }) { e ->
                        val unlocked = ConsoleEditions.isUnlocked(e, secondsPlayed)
                        val selected = e.id == preview.id
                        val isEq = e.id == equipped.id
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                                .border(
                                    width = if (isEq) 1.5.dp else 1.dp,
                                    color = if (isEq) cs.primary else Color.White.copy(alpha = if (selected) 0.35f else 0.10f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    previewId = e.id
                                    if (unlocked) onEquip(if (e.isStock) null else e.id)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EditionSwatch(e, unlocked, Modifier.size(22.dp))
                            Column {
                                Text(
                                    text = e.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                                Text(
                                    text = if (isEq) "Equipped" else e.rarity.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isEq) cs.primary else rarityColor(e.rarity),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleDarkChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (active) cs.primaryContainer else Color.White.copy(alpha = 0.12f))
            .border(
                width = 1.dp,
                color = if (active) cs.primary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (active) cs.onPrimaryContainer else Color.White,
            maxLines = 1,
        )
    }
}
