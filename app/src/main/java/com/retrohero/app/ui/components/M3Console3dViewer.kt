package com.retrohero.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.util.LruCache
import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.exponentialDecay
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.PowerSettingsNew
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.retrohero.app.R
import com.retrohero.app.data.ConsoleEdition
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.PhysicalMediaSpec
import com.retrohero.app.ui.EditionSwatch
import com.retrohero.app.ui.hoursLabel
import com.retrohero.app.ui.rarityColor
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Authentic rear hardware I/O & chassis feature rendered on the back of a 3D console. */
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

/** Real-world hardware profile used by the interactive 3D Console View. */
internal data class Console3dProfile(
    val consoleId: String,
    val modelCode: String,
    val manufacturer: String,
    val releaseYear: Int,
    val mediaLabel: String,
    val isHandheld: Boolean,
    val depthRatio: Float,
    val shellRimArgb: Int,
    val rearPorts: List<ConsoleRearPort>,
    @DrawableRes val openPhotoRes: Int? = null,
    val ledNormalized: Offset? = null,
    val ledColor: Color = Color(0xFF34EB6E),
) {
    val supportsLidToggle: Boolean get() = openPhotoRes != null

    companion object {
        fun forConsole(systemId: String): Console3dProfile {
            val id = ConsoleEditions.consoleOf(systemId)
            return when (id) {
                "psx" -> Console3dProfile(
                    consoleId = id, modelCode = "SCPH-1001", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 1994, mediaLabel = "CD-ROM", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFFA4A6AC.toInt(),
                    rearPorts = listOf(ConsoleRearPort.PARALLEL_IO, ConsoleRearPort.SERIAL_IO, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RCA_AV, ConsoleRearPort.AC_IN),
                    openPhotoRes = R.drawable.console_ps1,
                    ledNormalized = Offset(0.136f, 0.788f), ledColor = Color(0xFF34EB6E),
                )
                "ps2" -> Console3dProfile(
                    consoleId = id, modelCode = "SCPH-30001", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 2000, mediaLabel = "DVD-ROM", isHandheld = false, depthRatio = 0.20f,
                    shellRimArgb = 0xFF202228.toInt(),
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.OPTICAL, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    ledNormalized = Offset(0.73f, 0.79f), ledColor = Color(0xFF2E8BFF),
                )
                "gc" -> Console3dProfile(
                    consoleId = id, modelCode = "DOL-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2001, mediaLabel = "8cm Mini-DVD", isHandheld = false, depthRatio = 0.24f,
                    shellRimArgb = 0xFF473E86.toInt(),
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.DIGITAL_AV, ConsoleRearPort.AV_MULTI, ConsoleRearPort.DC_IN),
                    openPhotoRes = R.drawable.console_gc,
                    ledNormalized = Offset(0.60f, 0.46f), ledColor = Color(0xFFFF9828),
                )
                "nes" -> Console3dProfile(
                    consoleId = id, modelCode = "NES-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1985, mediaLabel = "72-Pin Game Pak", isHandheld = false, depthRatio = 0.21f,
                    shellRimArgb = 0xFFBBB8AF.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.RCA_AV),
                    openPhotoRes = R.drawable.console_nes,
                    ledNormalized = Offset(0.109f, 0.715f), ledColor = Color(0xFFFF2A36),
                )
                "snes" -> Console3dProfile(
                    consoleId = id, modelCode = "SNS-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1991, mediaLabel = "SNES Game Pak", isHandheld = false, depthRatio = 0.17f,
                    shellRimArgb = 0xFFAEABB6.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT, ConsoleRearPort.AV_MULTI),
                    ledNormalized = Offset(0.099f, 0.878f), ledColor = Color(0xFFFF2A36),
                )
                "n64" -> Console3dProfile(
                    consoleId = id, modelCode = "NUS-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1996, mediaLabel = "N64 Game Pak", isHandheld = false, depthRatio = 0.19f,
                    shellRimArgb = 0xFF343740.toInt(),
                    rearPorts = listOf(ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    ledNormalized = Offset(0.50f, 0.90f), ledColor = Color(0xFFFF2A36),
                )
                "wii", "wiiu" -> Console3dProfile(
                    consoleId = id, modelCode = if (id == "wiiu") "WUP-001" else "RVL-001",
                    manufacturer = "Nintendo Co., Ltd.", releaseYear = if (id == "wiiu") 2012 else 2006,
                    mediaLabel = "Optical Disc", isHandheld = false, depthRatio = 0.18f,
                    shellRimArgb = 0xFFDCE1EA.toInt(),
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.USB, ConsoleRearPort.SENSOR_BAR, ConsoleRearPort.AV_MULTI, ConsoleRearPort.DC_IN),
                    ledNormalized = Offset(0.165f, 0.198f), ledColor = Color(0xFF39C6FF),
                )
                "switch" -> Console3dProfile(
                    consoleId = id, modelCode = "HAC-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2017, mediaLabel = "Game Card", isHandheld = true, depthRatio = 0.09f,
                    shellRimArgb = 0xFF282B33.toInt(),
                    rearPorts = listOf(ConsoleRearPort.KICKSTAND, ConsoleRearPort.HDMI, ConsoleRearPort.FAN_GRILLE),
                )
                "gb" -> Console3dProfile(
                    consoleId = id, modelCode = "DMG-01", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1989, mediaLabel = "Game Pak", isHandheld = true, depthRatio = 0.14f,
                    shellRimArgb = 0xFFB8B6AE.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledNormalized = Offset(0.113f, 0.249f), ledColor = Color(0xFFFF2E3A),
                )
                "gbc" -> Console3dProfile(
                    consoleId = id, modelCode = "CGB-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1998, mediaLabel = "Game Pak", isHandheld = true, depthRatio = 0.12f,
                    shellRimArgb = 0xFF2D9C98.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledNormalized = Offset(0.100f, 0.183f), ledColor = Color(0xFFFF2E3A),
                )
                "gba" -> Console3dProfile(
                    consoleId = id, modelCode = "AGB-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2001, mediaLabel = "GBA Game Pak", isHandheld = true, depthRatio = 0.11f,
                    shellRimArgb = 0xFF49488E.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledNormalized = Offset(0.795f, 0.320f), ledColor = Color(0xFF34EB6E),
                )
                "nds" -> Console3dProfile(
                    consoleId = id, modelCode = "USG-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2006, mediaLabel = "DS Game Card", isHandheld = true, depthRatio = 0.11f,
                    shellRimArgb = 0xFF1F2229.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledNormalized = Offset(0.825f, 0.578f), ledColor = Color(0xFF34EB6E),
                )
                "3ds" -> Console3dProfile(
                    consoleId = id, modelCode = "CTR-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 2011, mediaLabel = "3DS Game Card", isHandheld = true, depthRatio = 0.11f,
                    shellRimArgb = 0xFF1882A3.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                    ledNormalized = Offset(0.686f, 0.960f), ledColor = Color(0xFF39C6FF),
                )
                "psp" -> Console3dProfile(
                    consoleId = id, modelCode = "PSP-1000", manufacturer = "Sony Computer Entertainment",
                    releaseYear = 2004, mediaLabel = "UMD Disc", isHandheld = true, depthRatio = 0.10f,
                    shellRimArgb = 0xFF1D2028.toInt(),
                    rearPorts = listOf(ConsoleRearPort.UMD_RING, ConsoleRearPort.BATTERY_DOOR),
                    openPhotoRes = R.drawable.console_psp_rear_open,
                    ledNormalized = Offset(0.966f, 0.632f), ledColor = Color(0xFF34EB6E),
                )
                "genesis" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-1631", manufacturer = "SEGA Enterprises",
                    releaseYear = 1993, mediaLabel = "16-Bit Cartridge", isHandheld = false, depthRatio = 0.15f,
                    shellRimArgb = 0xFF23252C.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                    ledNormalized = Offset(0.50f, 0.69f), ledColor = Color(0xFFFF2E3A),
                )
                "dc" -> Console3dProfile(
                    consoleId = id, modelCode = "HKT-3020", manufacturer = "SEGA Enterprises",
                    releaseYear = 1999, mediaLabel = "GD-ROM", isHandheld = false, depthRatio = 0.17f,
                    shellRimArgb = 0xFFD4D6DC.toInt(),
                    rearPorts = listOf(ConsoleRearPort.FAN_GRILLE, ConsoleRearPort.MODEM, ConsoleRearPort.SERIAL_IO, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    openPhotoRes = R.drawable.console_dc_open,
                    ledNormalized = Offset(0.33f, 0.59f), ledColor = Color(0xFFFF7A26),
                )
                "saturn" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-80000", manufacturer = "SEGA Enterprises",
                    releaseYear = 1995, mediaLabel = "CD-ROM", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFF262930.toInt(),
                    rearPorts = listOf(ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.AV_MULTI, ConsoleRearPort.AC_IN),
                    openPhotoRes = R.drawable.console_saturn_open,
                    ledNormalized = Offset(0.23f, 0.57f), ledColor = Color(0xFF34EB6E),
                )
                "segacd" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-4102", manufacturer = "SEGA Enterprises",
                    releaseYear = 1993, mediaLabel = "CD-ROM", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFF22252C.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RCA_AV, ConsoleRearPort.AV_MULTI),
                    openPhotoRes = R.drawable.console_segacd_open,
                    ledNormalized = Offset(0.585f, 0.79f), ledColor = Color(0xFF34EB6E),
                )
                "sms" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-3010", manufacturer = "SEGA Enterprises",
                    releaseYear = 1986, mediaLabel = "Cartridge / Card", isHandheld = false, depthRatio = 0.15f,
                    shellRimArgb = 0xFF202228.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                )
                "gg" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-2110", manufacturer = "SEGA Enterprises",
                    releaseYear = 1990, mediaLabel = "Cartridge", isHandheld = true, depthRatio = 0.13f,
                    shellRimArgb = 0xFF2F323A.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "32x" -> Console3dProfile(
                    consoleId = id, modelCode = "MK-84000", manufacturer = "SEGA Enterprises",
                    releaseYear = 1994, mediaLabel = "32-Bit Cartridge", isHandheld = false, depthRatio = 0.19f,
                    shellRimArgb = 0xFF23252C.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI),
                )
                "pce" -> Console3dProfile(
                    consoleId = id, modelCode = "PI-TG001", manufacturer = "NEC Home Electronics",
                    releaseYear = 1987, mediaLabel = "HuCard", isHandheld = false, depthRatio = 0.14f,
                    shellRimArgb = 0xFFD2D1CC.toInt(),
                    rearPorts = listOf(ConsoleRearPort.EXPANSION_BAY, ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "neogeo" -> Console3dProfile(
                    consoleId = id, modelCode = "NEO-0", manufacturer = "SNK Corporation",
                    releaseYear = 1990, mediaLabel = "AES Cartridge", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFF22242A.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                )
                "atari2600" -> Console3dProfile(
                    consoleId = id, modelCode = "CX2600A", manufacturer = "Atari, Inc.",
                    releaseYear = 1977, mediaLabel = "ROM Cartridge", isHandheld = false, depthRatio = 0.17f,
                    shellRimArgb = 0xFF2B2622.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "atari7800" -> Console3dProfile(
                    consoleId = id, modelCode = "CX7800", manufacturer = "Atari Corp.",
                    releaseYear = 1986, mediaLabel = "ROM Cartridge", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFF27292E.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "coleco" -> Console3dProfile(
                    consoleId = id, modelCode = "Model 2400", manufacturer = "Coleco Industries",
                    releaseYear = 1982, mediaLabel = "ROM Cartridge", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFF26282E.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT),
                )
                "jaguar" -> Console3dProfile(
                    consoleId = id, modelCode = "J9000", manufacturer = "Atari Corp.",
                    releaseYear = 1993, mediaLabel = "64-Bit Cartridge", isHandheld = false, depthRatio = 0.17f,
                    shellRimArgb = 0xFF282A30.toInt(),
                    rearPorts = listOf(ConsoleRearPort.DC_IN, ConsoleRearPort.AV_MULTI, ConsoleRearPort.RF_OUT),
                )
                "vb" -> Console3dProfile(
                    consoleId = id, modelCode = "VUE-001", manufacturer = "Nintendo Co., Ltd.",
                    releaseYear = 1995, mediaLabel = "Game Pak", isHandheld = true, depthRatio = 0.22f,
                    shellRimArgb = 0xFFC02424.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "lynx" -> Console3dProfile(
                    consoleId = id, modelCode = "PAG-0201", manufacturer = "Atari Corp.",
                    releaseYear = 1989, mediaLabel = "Lynx Card", isHandheld = true, depthRatio = 0.11f,
                    shellRimArgb = 0xFF33363E.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "ngp" -> Console3dProfile(
                    consoleId = id, modelCode = "NEOP-A1", manufacturer = "SNK Corporation",
                    releaseYear = 1999, mediaLabel = "Pocket Cart", isHandheld = true, depthRatio = 0.11f,
                    shellRimArgb = 0xFF2F323A.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                "ws" -> Console3dProfile(
                    consoleId = id, modelCode = "SW-001", manufacturer = "Bandai Co., Ltd.",
                    releaseYear = 1999, mediaLabel = "WonderSwan Cart", isHandheld = true, depthRatio = 0.10f,
                    shellRimArgb = 0xFF343740.toInt(),
                    rearPorts = listOf(ConsoleRearPort.CART_BAY, ConsoleRearPort.BATTERY_DOOR),
                )
                else -> Console3dProfile(
                    consoleId = id, modelCode = id.uppercase(Locale.US), manufacturer = "Classic Hardware",
                    releaseYear = 1990, mediaLabel = "Game Media", isHandheld = false, depthRatio = 0.16f,
                    shellRimArgb = 0xFF383C46.toInt(),
                    rearPorts = listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.AV_MULTI),
                )
            }
        }
    }
}

private data class Console3dTexturePack(
    val front: Bitmap,
    val rear: Bitmap,
    val silhouette: Bitmap,
    val rimArgb: Int,
)

private object Console3dTextureCache {
    private val cache = object : LruCache<String, Console3dTexturePack>(heapShareKb(1f / 28f)) {
        override fun sizeOf(key: String, value: Console3dTexturePack): Int =
            (value.front.byteCount + value.rear.byteCount + value.silhouette.byteCount) / 1024
    }

    fun getOrBuild(
        context: Context,
        profile: Console3dProfile,
        edition: ConsoleEdition?,
        lidOpen: Boolean,
    ): Console3dTexturePack? {
        val key = "${profile.consoleId}:${edition?.id ?: "stock"}:${if (lidOpen && profile.supportsLidToggle) "open" else "closed"}"
        cache.get(key)?.let { return it }

        val resId = if (lidOpen && profile.openPhotoRes != null) {
            profile.openPhotoRes
        } else {
            consolePhotoRes(profile.consoleId)
        }
        val front = when {
            resId != null -> ConsoleArt.photo(context, resId, edition)
            profile.consoleId in ConsoleDrawings.consoles -> {
                ConsoleDrawings.appContext = context.applicationContext
                ConsoleArt.drawn(profile.consoleId, edition)
            }
            else -> null
        } ?: return null

        val rimArgb = edition?.shell?.toInt() ?: profile.shellRimArgb
        val silhouette = buildSilhouetteBitmap(front)
        val rear = buildSculptedRearHardwareBitmap(front, profile, edition, rimArgb)
        return Console3dTexturePack(front = front, rear = rear, silhouette = silhouette, rimArgb = rimArgb)
            .also { cache.put(key, it) }
    }

    private fun buildSilhouetteBitmap(src: Bitmap): Bitmap {
        // Downscale slightly if huge so 10-slice extrusion stays 60fps butter-smooth
        val maxDim = 420
        val scale = min(1f, maxDim.toFloat() / max(src.width, src.height).coerceAtLeast(1))
        val w = (src.width * scale).roundToInt().coerceAtLeast(16)
        val h = (src.height * scale).roundToInt().coerceAtLeast(16)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(AndroidColor.WHITE, PorterDuff.Mode.SRC_IN)
        }
        c.drawBitmap(src, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), p)
        return out
    }

    /**
     * Builds a console-authentic sculpted Rear Hardware Panel shaped to the horizontally mirrored
     * silhouette of [front], showing authentic labeled rear I/O ports, cooling vents, regulatory
     * model sticker, and translucent internal PCB when an equipped edition is translucent.
     */
    private fun buildSculptedRearHardwareBitmap(
        front: Bitmap,
        profile: Console3dProfile,
        edition: ConsoleEdition?,
        rimArgb: Int,
    ): Bitmap {
        val maxDim = 560
        val scale = min(1f, maxDim.toFloat() / max(front.width, front.height).coerceAtLeast(1))
        val w = (front.width * scale).roundToInt().coerceAtLeast(64)
        val h = (front.height * scale).roundToInt().coerceAtLeast(64)
        val wf = w.toFloat()
        val hf = h.toFloat()

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Molded matte ABS chassis base gradient matching the console / equipped edition
        val topCol = scaleRgb(rimArgb, 1.18f)
        val midCol = scaleRgb(rimArgb, 0.96f)
        val botCol = scaleRgb(rimArgb, 0.72f)
        p.shader = LinearGradient(
            0f, 0f, wf * 0.25f, hf,
            intArrayOf(topCol, midCol, botCol),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, wf, hf, p)
        p.shader = null

        // 2. If translucent edition, paint a subtle green PCB circuit board glowing inside the rear shell!
        if (edition?.translucent == true) {
            drawRearTranslucentPcb(c, wf, hf, p)
        }

        // 3. Subtle clamshell perimeter recess groove
        val insetX = wf * 0.08f
        val insetY = hf * 0.09f
        p.style = Paint.Style.STROKE
        p.strokeWidth = max(2f, wf * 0.006f)
        p.color = AndroidColor.argb(72, 0, 0, 0)
        c.drawRoundRect(RectF(insetX, insetY, wf - insetX, hf - insetY), wf * 0.04f, wf * 0.04f, p)
        p.style = Paint.Style.FILL

        // 4. Recessed corner screw bosses
        val screwInsetX = wf * 0.16f
        val screwInsetY = hf * 0.16f
        val screwR = max(3.5f, min(wf, hf) * 0.017f)
        listOf(
            Offset(screwInsetX, screwInsetY),
            Offset(wf - screwInsetX, screwInsetY),
            Offset(screwInsetX, hf - screwInsetY),
            Offset(wf - screwInsetX, hf - screwInsetY),
        ).forEach { pt ->
            p.color = AndroidColor.argb(120, 0, 0, 0)
            c.drawCircle(pt.x, pt.y, screwR, p)
            p.color = AndroidColor.argb(95, 195, 202, 214)
            c.drawCircle(pt.x, pt.y, screwR * 0.55f, p)
            p.color = AndroidColor.argb(150, 20, 22, 28)
            c.drawLine(pt.x - screwR * 0.35f, pt.y, pt.x + screwR * 0.35f, pt.y, p)
            c.drawLine(pt.x, pt.y - screwR * 0.35f, pt.x, pt.y + screwR * 0.35f, p)
        }

        // 5. Console-specific rear hardware features (handheld vs home console!)
        if (profile.isHandheld) {
            drawHandheldRearFeatures(c, wf, hf, profile, rimArgb, p)
        } else {
            drawHomeConsoleRearFeatures(c, wf, hf, profile, rimArgb, p)
        }

        // 6. Authentic metallic/matte regulatory model sticker plate
        drawRegulatoryPlate(c, wf, hf, profile, rimArgb, p)

        // 7. Subtle studio vignette + bevel catch-light
        p.shader = RadialGradient(
            wf * 0.42f, hf * 0.30f, max(wf, hf) * 0.72f,
            intArrayOf(AndroidColor.argb(38, 255, 255, 255), AndroidColor.argb(0, 0, 0, 0), AndroidColor.argb(86, 0, 0, 0)),
            floatArrayOf(0f, 0.56f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, wf, hf, p)
        p.shader = null

        // 8. Mask strictly to the horizontally-mirrored console alpha silhouette!
        val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val mc = AndroidCanvas(mask)
        val mirror = Matrix().apply {
            preScale(-1f, 1f)
            postTranslate(wf, 0f)
        }
        mc.concat(mirror)
        mc.drawBitmap(front, null, RectF(0f, 0f, wf, hf), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val xfer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
        c.drawBitmap(mask, 0f, 0f, xfer)
        mask.recycle()
        return out
    }

    private fun drawRearTranslucentPcb(c: AndroidCanvas, wf: Float, hf: Float, p: Paint) {
        val board = RectF(wf * 0.16f, hf * 0.18f, wf * 0.84f, hf * 0.82f)
        p.color = AndroidColor.argb(128, 24, 96, 56)
        c.drawRoundRect(board, wf * 0.03f, wf * 0.03f, p)
        val rnd = Random(wf.toInt() * 17 + hf.toInt())
        p.color = AndroidColor.argb(135, 206, 168, 86)
        p.strokeWidth = max(1.2f, wf * 0.003f)
        repeat(42) {
            val x = board.left + rnd.nextFloat() * board.width()
            val y = board.top + rnd.nextFloat() * board.height()
            val len = (0.05f + rnd.nextFloat() * 0.16f) * wf
            if (rnd.nextBoolean()) {
                c.drawLine(x, y, min(board.right, x + len), y, p)
            } else {
                c.drawLine(x, y, x, min(board.bottom, y + len * 0.6f), p)
            }
        }
        repeat(6) {
            val cw = (0.08f + rnd.nextFloat() * 0.11f) * wf
            val ch = cw * (0.45f + rnd.nextFloat() * 0.45f)
            val x = board.left + rnd.nextFloat() * (board.width() - cw)
            val y = board.top + rnd.nextFloat() * (board.height() - ch)
            p.color = AndroidColor.argb(165, 20, 22, 26)
            c.drawRoundRect(RectF(x, y, x + cw, y + ch), 4f, 4f, p)
        }
    }

    private fun drawHomeConsoleRearFeatures(
        c: AndroidCanvas,
        wf: Float,
        hf: Float,
        profile: Console3dProfile,
        rimArgb: Int,
        p: Paint,
    ) {
        // Upper rear cooling vent louvers
        val ventTop = hf * 0.19f
        val ventBot = hf * 0.34f
        val ventL = wf * 0.18f
        val ventR = wf * 0.82f
        val slots = 16
        val step = (ventR - ventL) / slots
        p.color = AndroidColor.argb(145, 12, 14, 18)
        for (i in 0 until slots) {
            val sx = ventL + i * step + step * 0.22f
            c.drawRoundRect(RectF(sx, ventTop, sx + step * 0.56f, ventBot), 3f, 3f, p)
        }

        // Recessed rear I/O connector bay strip
        val ioTop = hf * 0.40f
        val ioBot = hf * 0.64f
        val ioRect = RectF(wf * 0.15f, ioTop, wf * 0.85f, ioBot)
        p.color = AndroidColor.argb(185, 16, 18, 24)
        c.drawRoundRect(ioRect, 12f, 12f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = AndroidColor.argb(72, 255, 255, 255)
        c.drawRoundRect(ioRect, 12f, 12f, p)
        p.style = Paint.Style.FILL

        val ports = profile.rearPorts.take(5).ifEmpty { listOf(ConsoleRearPort.AC_IN, ConsoleRearPort.AV_MULTI) }
        val cellW = ioRect.width() / ports.size
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(215, 214, 220, 232)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = max(9f, min(13f, wf * 0.022f))
            textAlign = Paint.Align.CENTER
        }
        ports.forEachIndexed { idx, port ->
            val cx = ioRect.left + cellW * (idx + 0.5f)
            val cy = ioRect.centerY() - ioRect.height() * 0.08f
            val pw = min(cellW * 0.68f, wf * 0.14f)
            val ph = ioRect.height() * 0.38f
            drawPortSocket(c, port, cx, cy, pw, ph, p)
            c.drawText(port.label, cx, ioRect.bottom - ioRect.height() * 0.11f, labelPaint)
        }
    }

    private fun drawHandheldRearFeatures(
        c: AndroidCanvas,
        wf: Float,
        hf: Float,
        profile: Console3dProfile,
        rimArgb: Int,
        p: Paint,
    ) {
        when (profile.consoleId) {
            "psp" -> {
                // Iconic Sony PSP rear brushed stainless-steel UMD chrome ring!
                val cx = wf * 0.50f
                val cy = hf * 0.50f
                val ringR = min(wf, hf) * 0.31f
                p.color = AndroidColor.argb(140, 12, 14, 18)
                c.drawCircle(cx, cy, ringR * 1.08f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = ringR * 0.22f
                p.shader = LinearGradient(
                    cx - ringR, cy - ringR, cx + ringR, cy + ringR,
                    intArrayOf(AndroidColor.rgb(245, 248, 254), AndroidColor.rgb(154, 162, 178), AndroidColor.rgb(225, 232, 242)),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                c.drawCircle(cx, cy, ringR, p)
                p.shader = null
                p.style = Paint.Style.FILL
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.rgb(220, 226, 238)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textSize = ringR * 0.34f
                    letterSpacing = 0.20f
                    textAlign = Paint.Align.CENTER
                }
                c.drawText("PSP", cx, cy + tp.textSize * 0.35f, tp)
            }
            "switch" -> {
                // Embossed central Switch emblem + kickstand slot on lower right
                val cx = wf * 0.50f
                val cy = hf * 0.44f
                val s = min(wf, hf) * 0.16f
                p.color = AndroidColor.argb(72, 255, 255, 255)
                c.drawRoundRect(RectF(cx - s, cy - s * 0.9f, cx - s * 0.14f, cy + s * 0.9f), s * 0.35f, s * 0.35f, p)
                c.drawRoundRect(RectF(cx + s * 0.14f, cy - s * 0.9f, cx + s, cy + s * 0.9f), s * 0.35f, s * 0.35f, p)
                // Kickstand flap outline
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.5f
                p.color = AndroidColor.argb(120, 0, 0, 0)
                c.drawRoundRect(RectF(wf * 0.62f, hf * 0.44f, wf * 0.72f, hf * 0.84f), 8f, 8f, p)
                p.style = Paint.Style.FILL
            }
            else -> {
                // Cartridge slot recess on upper half + sculpted battery cover on lower half
                val slotRect = RectF(wf * 0.25f, hf * 0.16f, wf * 0.75f, hf * 0.42f)
                p.color = scaleRgb(rimArgb, 0.72f)
                c.drawRoundRect(slotRect, 12f, 12f, p)
                p.color = AndroidColor.argb(170, 14, 16, 20)
                c.drawRoundRect(RectF(slotRect.left + 12f, slotRect.top + 10f, slotRect.right - 12f, slotRect.top + slotRect.height() * 0.32f), 6f, 6f, p)

                val battRect = RectF(wf * 0.24f, hf * 0.48f, wf * 0.76f, hf * 0.74f)
                p.color = scaleRgb(rimArgb, 0.88f)
                c.drawRoundRect(battRect, 12f, 12f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                p.color = AndroidColor.argb(110, 0, 0, 0)
                c.drawRoundRect(battRect, 12f, 12f, p)
                p.style = Paint.Style.FILL
                // Thumb-slide grip ribs on battery latch
                p.color = AndroidColor.argb(95, 0, 0, 0)
                for (i in 0..3) {
                    val ry = battRect.top + 10f + i * 5f
                    c.drawRoundRect(RectF(battRect.centerX() - 22f, ry, battRect.centerX() + 22f, ry + 2.4f), 2f, 2f, p)
                }
            }
        }
    }

    private fun drawPortSocket(
        c: AndroidCanvas,
        port: ConsoleRearPort,
        cx: Float,
        cy: Float,
        pw: Float,
        ph: Float,
        p: Paint,
    ) {
        when (port) {
            ConsoleRearPort.RCA_AV -> {
                val r = min(pw * 0.20f, ph * 0.38f)
                val cols = intArrayOf(AndroidColor.rgb(232, 196, 42), AndroidColor.rgb(236, 238, 244), AndroidColor.rgb(218, 44, 44))
                cols.forEachIndexed { i, col ->
                    val rx = cx + (i - 1) * (r * 2.45f)
                    p.color = col
                    c.drawCircle(rx, cy, r, p)
                    p.color = AndroidColor.rgb(18, 20, 24)
                    c.drawCircle(rx, cy, r * 0.48f, p)
                }
            }
            ConsoleRearPort.AC_IN -> {
                val r = RectF(cx - pw * 0.42f, cy - ph * 0.40f, cx + pw * 0.42f, cy + ph * 0.40f)
                p.color = AndroidColor.rgb(28, 30, 36)
                c.drawRoundRect(r, ph * 0.35f, ph * 0.35f, p)
                p.color = AndroidColor.rgb(206, 178, 92)
                c.drawCircle(cx - pw * 0.16f, cy, ph * 0.14f, p)
                c.drawCircle(cx + pw * 0.16f, cy, ph * 0.14f, p)
            }
            ConsoleRearPort.DC_IN, ConsoleRearPort.RF_OUT -> {
                val r = min(pw * 0.34f, ph * 0.44f)
                p.color = AndroidColor.rgb(180, 186, 198)
                c.drawCircle(cx, cy, r, p)
                p.color = AndroidColor.rgb(16, 18, 22)
                c.drawCircle(cx, cy, r * 0.62f, p)
                p.color = AndroidColor.rgb(214, 186, 102)
                c.drawCircle(cx, cy, r * 0.22f, p)
            }
            ConsoleRearPort.FAN_GRILLE -> {
                val r = min(pw * 0.46f, ph * 0.56f)
                p.color = AndroidColor.rgb(22, 24, 30)
                c.drawCircle(cx, cy, r, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.8f
                p.color = AndroidColor.rgb(74, 80, 92)
                c.drawCircle(cx, cy, r * 0.72f, p)
                c.drawCircle(cx, cy, r * 0.40f, p)
                c.drawLine(cx - r, cy, cx + r, cy, p)
                c.drawLine(cx, cy - r, cx, cy + r, p)
                p.style = Paint.Style.FILL
            }
            else -> {
                val r = RectF(cx - pw * 0.46f, cy - ph * 0.36f, cx + pw * 0.46f, cy + ph * 0.36f)
                p.color = AndroidColor.rgb(164, 170, 184)
                c.drawRoundRect(r, 4f, 4f, p)
                p.color = AndroidColor.rgb(16, 18, 24)
                c.drawRoundRect(RectF(r.left + 3f, r.top + 3f, r.right - 3f, r.bottom - 3f), 3f, 3f, p)
                p.color = AndroidColor.rgb(214, 182, 92)
                c.drawRect(r.left + 6f, cy - 1.5f, r.right - 6f, cy + 1.5f, p)
            }
        }
    }

    private fun drawRegulatoryPlate(
        c: AndroidCanvas,
        wf: Float,
        hf: Float,
        profile: Console3dProfile,
        rimArgb: Int,
        p: Paint,
    ) {
        val plate = RectF(wf * 0.24f, hf * 0.72f, wf * 0.76f, hf * 0.86f)
        p.color = AndroidColor.argb(195, 22, 24, 30)
        c.drawRoundRect(plate, 8f, 8f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.5f
        p.color = AndroidColor.argb(120, 192, 198, 212)
        c.drawRoundRect(plate, 8f, 8f, p)
        p.style = Paint.Style.FILL

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(232, 236, 244)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = max(10f, min(15f, plate.height() * 0.28f))
            textAlign = Paint.Align.CENTER
        }
        val subTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(172, 180, 196)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = max(8.5f, min(12f, plate.height() * 0.21f))
            textAlign = Paint.Align.CENTER
        }
        c.drawText(
            "${profile.manufacturer.uppercase(Locale.US)}",
            plate.centerX(),
            plate.top + plate.height() * 0.40f,
            titleTp,
        )
        c.drawText(
            "MODEL NO. ${profile.modelCode}  ·  ${profile.releaseYear}  ·  ${profile.mediaLabel.uppercase(Locale.US)}",
            plate.centerX(),
            plate.top + plate.height() * 0.76f,
            subTp,
        )
    }

    private fun scaleRgb(argb: Int, factor: Float): Int = AndroidColor.argb(
        255,
        (AndroidColor.red(argb) * factor).roundToInt().coerceIn(0, 255),
        (AndroidColor.green(argb) * factor).roundToInt().coerceIn(0, 255),
        (AndroidColor.blue(argb) * factor).roundToInt().coerceIn(0, 255),
    )
}

/**
 * Interactive 3D Hardware Turntable Canvas for any RetroHero console.
 *
 * Projects the console through a perspective 3D camera with 10-slice contoured volumetric depth
 * extrusion, angle-reactive studio softbox specular sheen, live glowing Power LED, optional
 * Open/Close Lid state, and a sculpted console-authentic Rear I/O Hardware Panel at 180°.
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
    val context = LocalContext.current
    val profile = remember(console) { Console3dProfile.forConsole(console) }
    val pack = remember(profile.consoleId, edition?.id, lidOpen) {
        Console3dTextureCache.getOrBuild(context, profile, edition, lidOpen)
    }
    if (pack == null) {
        ConsolePreview(profile.consoleId, edition, modifier)
        return
    }

    val pulseTransition = rememberInfiniteTransition(label = "console3dLedPulse")
    val ledPulse by pulseTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "ledPulse",
    )

    val bmpPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val slicePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val sheenPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val polyMatrix = remember { Matrix() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w < 8f || h < 8f) return@Canvas

        val cx = w * 0.50f
        val cy = h * 0.47f
        val aspect = (pack.front.width.toFloat() / pack.front.height.coerceAtLeast(1)).coerceIn(0.45f, 2.25f)

        // Fit cleanly inside the viewport regardless of portrait handheld or wide home console
        val maxH = h * 0.74f
        val maxW = w * 0.80f
        val objW: Float
        val objH: Float
        if (maxW / aspect <= maxH) {
            objW = maxW
            objH = maxW / aspect
        } else {
            objH = maxH
            objW = maxH * aspect
        }
        val halfW = objW * 0.5f
        val halfH = objH * 0.5f
        val halfD = max(objW, objH) * profile.depthRatio * 0.5f

        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val cosY = cos(yawRad).toFloat()
        val sinY = sin(yawRad).toFloat()
        val cosP = cos(pitchRad).toFloat()
        val sinP = sin(pitchRad).toFloat()
        val cameraDist = max(objW, objH) * 3.8f

        fun projectPoint(x: Float, y: Float, z: Float): Pair<Float, Float> {
            // Rotate around Y (yaw) then X (pitch)
            val x1 = x * cosY + z * sinY
            val z1 = -x * sinY + z * cosY
            val y2 = y * cosP - z1 * sinP
            val z2 = y * sinP + z1 * cosP
            val persp = cameraDist / (cameraDist - z2).coerceAtLeast(cameraDist * 0.35f)
            return (cx + x1 * persp) to (cy + y2 * persp)
        }

        fun quadAtZ(z: Float, mirrorX: Boolean = false): FloatArray {
            val lx = if (mirrorX) halfW else -halfW
            val rx = if (mirrorX) -halfW else halfW
            val (tlX, tlY) = projectPoint(lx, -halfH, z)
            val (trX, trY) = projectPoint(rx, -halfH, z)
            val (brX, brY) = projectPoint(rx, halfH, z)
            val (blX, blY) = projectPoint(lx, halfH, z)
            return floatArrayOf(tlX, tlY, trX, trY, brX, brY, blX, blY)
        }

        // Grounded museum turntable ring & dynamic contact shadow
        if (floorShadow) {
            val shadowY = cy + halfH + min(26.dp.toPx(), h * 0.11f)
            val spreadX = (objW * (0.48f + 0.14f * abs(cosY)) + halfD * abs(sinY)).coerceAtMost(w * 0.46f)
            val spreadY = min(22.dp.toPx(), h * 0.085f)
            drawOval(
                brush = Brush.radialGradient(
                    0f to Color.Black.copy(alpha = 0.56f),
                    0.58f to Color.Black.copy(alpha = 0.24f),
                    1f to Color.Transparent,
                    center = Offset(cx, shadowY),
                    radius = spreadX.coerceAtLeast(16f),
                ),
                topLeft = Offset(cx - spreadX, shadowY - spreadY),
                size = androidx.compose.ui.geometry.Size(spreadX * 2f, spreadY * 2f),
            )
            // Subtle architectural turntable halo ellipse
            drawOval(
                color = Color.White.copy(alpha = 0.08f),
                topLeft = Offset(cx - spreadX * 1.06f, shadowY - spreadY * 0.92f),
                size = androidx.compose.ui.geometry.Size(spreadX * 2.12f, spreadY * 1.84f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
            )
        }

        val showingFront = cosY >= 0f
        val silSrc = floatArrayOf(
            0f, 0f,
            pack.silhouette.width.toFloat(), 0f,
            pack.silhouette.width.toFloat(), pack.silhouette.height.toFloat(),
            0f, pack.silhouette.height.toFloat(),
        )

        val slices = 10
        val rimR = AndroidColor.red(pack.rimArgb)
        val rimG = AndroidColor.green(pack.rimArgb)
        val rimB = AndroidColor.blue(pack.rimArgb)
        val lightDir = (0.72f + 0.26f * sinY).coerceIn(0.46f, 1.08f)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas

            // 1. Painter's-ordered contoured 3D volumetric chassis extrusion (back -> front)
            for (s in 0 until slices) {
                val frac = s / slices.toFloat() // 0 = far side, ~1 = camera side
                val z = if (showingFront) {
                    -halfD + frac * (halfD * 2f)
                } else {
                    halfD - frac * (halfD * 2f)
                }
                val isPartingSeam = s == slices / 2
                val depthShade = (0.58f + 0.36f * frac) * lightDir * if (isPartingSeam) 0.72f else 1f
                val sr = (rimR * depthShade).roundToInt().coerceIn(8, 255)
                val sg = (rimG * depthShade).roundToInt().coerceIn(8, 255)
                val sb = (rimB * depthShade).roundToInt().coerceIn(8, 255)
                slicePaint.colorFilter = PorterDuffColorFilter(
                    AndroidColor.argb(255, sr, sg, sb),
                    PorterDuff.Mode.SRC_IN,
                )
                val dst = quadAtZ(z, mirrorX = false)
                if (polyMatrix.setPolyToPoly(silSrc, 0, dst, 0, 4)) {
                    native.save()
                    native.concat(polyMatrix)
                    native.drawBitmap(pack.silhouette, 0f, 0f, slicePaint)
                    native.restore()
                }
            }

            // 2. Camera-facing textured hardware face (Photorealistic Front OR Sculpted Rear I/O!)
            val activeBmp = if (showingFront) pack.front else pack.rear
            val activeZ = if (showingFront) halfD else -halfD
            val faceSrc = floatArrayOf(
                0f, 0f,
                activeBmp.width.toFloat(), 0f,
                activeBmp.width.toFloat(), activeBmp.height.toFloat(),
                0f, activeBmp.height.toFloat(),
            )
            val faceDst = quadAtZ(activeZ, mirrorX = !showingFront)

            // Subtle physically-plausible cosine falloff at grazing angles
            val grazing = (0.76f + 0.24f * abs(cosY)).coerceIn(0.76f, 1f)
            val mul = (grazing * 255f).roundToInt().coerceIn(180, 255)
            bmpPaint.colorFilter = if (mul < 252) {
                LightingColorFilter(AndroidColor.rgb(mul, mul, mul), 0)
            } else {
                null
            }

            if (polyMatrix.setPolyToPoly(faceSrc, 0, faceDst, 0, 4)) {
                native.save()
                native.concat(polyMatrix)
                native.drawBitmap(activeBmp, 0f, 0f, bmpPaint)

                // Dynamic angle-reactive studio softbox specular sweep masked cleanly to the console!
                val bw = activeBmp.width.toFloat()
                val bh = activeBmp.height.toFloat()
                val sweepPos = (0.5f + sinY * 0.48f - sinP * 0.22f).coerceIn(0.05f, 0.95f)
                val sheenAlpha = if (showingFront) 44 else 32
                val saveLayer = native.saveLayer(0f, 0f, bw, bh, null)
                native.drawBitmap(activeBmp, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG))
                sheenPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                sheenPaint.shader = LinearGradient(
                    bw * (sweepPos - 0.34f), 0f,
                    bw * (sweepPos + 0.34f), bh * 0.85f,
                    intArrayOf(
                        AndroidColor.argb(0, 255, 255, 255),
                        AndroidColor.argb(sheenAlpha, 255, 255, 255),
                        AndroidColor.argb(0, 255, 255, 255),
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
                native.drawRect(0f, 0f, bw, bh, sheenPaint)
                sheenPaint.shader = null
                sheenPaint.xfermode = null
                native.restoreToCount(saveLayer)
                native.restore()
            }
            bmpPaint.colorFilter = null
        }

        // 3. Live glowing hardware Power LED projected onto the 3D console surface!
        val ledNorm = profile.ledNormalized
        if (showingFront && poweredOn && !lidOpen && ledNorm != null && abs(cosY) > 0.22f) {
            val lx = (ledNorm.x - 0.5f) * objW
            val ly = (ledNorm.y - 0.5f) * objH
            val (px, py) = projectPoint(lx, ly, halfD + 1.5f)
            val glow = ledPulse * abs(cosY).coerceIn(0.3f, 1f)
            val haloR = 13.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    0f to profile.ledColor.copy(alpha = 0.85f * glow),
                    0.35f to profile.ledColor.copy(alpha = 0.34f * glow),
                    1f to Color.Transparent,
                    center = Offset(px, py),
                    radius = haloR,
                ),
                radius = haloR,
                center = Offset(px, py),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.88f * glow),
                radius = 2.1.dp.toPx(),
                center = Offset(px, py),
            )
        }
    }
}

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
    return if (lidOpen && abs(norm) < 95f) "$base · Lid Open" else base
}

/**
 * Fullscreen Interactive 3D Console Showcase & Edition Inspector Dialog.
 *
 * Lets the user orbit any console 360°, pinch-zoom up to 3.2×, flip to inspect the Rear I/O Panel,
 * open/close hinged disc lids or cartridge doors, toggle the power LED, and preview or equip
 * unlocked Console Editions live on the 3D turntable.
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

    val yawAnim = remember(console) { Animatable(22f) }
    var pitchDeg by remember(console) { mutableFloatStateOf(-6f) }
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
            yawAnim.snapTo(normalizeSignedDegrees(yawAnim.value + dtSec * 36f))
        }
    }

    fun snapTo(targetYaw: Float, targetPitch: Float = -6f) {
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
        .coerceIn(-28f, 28f)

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

            // Center 3D Console Turntable Viewport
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
                                if (norm > 95f) snapTo(22f, -6f) else snapTo(180f, 0f)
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
                                    yawAnim.snapTo(normalizeSignedDegrees(yawAnim.value + pan.x * 0.48f))
                                }
                                pitchDeg = (pitchDeg - pan.y * 0.16f).coerceIn(-26f, 26f)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Ambient studio spotlight tinted by the active edition/console accent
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
                    console = profile.consoleId,
                    edition = preview,
                    yawDeg = effectiveYaw,
                    pitchDeg = effectivePitch,
                    lidOpen = lidOpen,
                    poweredOn = poweredOn,
                    floorShadow = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 22.dp)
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

            // Quick Angle, Lid & Power Controls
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
                    active = !autoSpin && normYaw in 10f..55f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(22f, -6f) },
                )
                ConsoleDarkChip(
                    label = "Front",
                    active = !autoSpin && abs(normYaw) < 10f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(0f, 0f) },
                )
                ConsoleDarkChip(
                    label = "Side",
                    active = !autoSpin && abs(normYaw) in 62f..118f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(78f, -4f) },
                )
                ConsoleDarkChip(
                    label = "Back I/O",
                    active = !autoSpin && abs(normYaw) >= 155f,
                    onClick = { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); snapTo(180f, 0f) },
                )
                if (profile.supportsLidToggle) {
                    ConsoleDarkChip(
                        label = if (lidOpen) "Close Lid" else "Open Lid",
                        active = lidOpen,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            lidOpen = !lidOpen
                            if (abs(normalizeSignedDegrees(yawAnim.value)) > 95f) snapTo(18f, -6f)
                        },
                    )
                }
                if (profile.ledNormalized != null) {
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
