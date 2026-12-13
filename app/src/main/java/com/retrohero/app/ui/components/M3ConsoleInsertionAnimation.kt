package com.retrohero.app.ui.components

import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.runtime.CompositionLocalProvider
import com.retrohero.app.data.ConsoleEdition
import com.retrohero.app.data.ConsoleEditions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.retrohero.app.R
import com.retrohero.app.data.Game
import com.retrohero.app.data.PhysicalMediaSpec
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Authentic physical loading mechanism for each console family. */
enum class ConsoleLoaderKind {
    /** Classic top-loading home console cartridge slot (SNES, N64, Genesis). */
    CARTRIDGE_TOP_SLOT,
    /** Iconic NES front-loading flip-door + horizontal slide-in + ZIF press-down deck. */
    CARTRIDGE_FRONT_DECK,
    /** Real handheld top-rear Slot-1 / Game Pak bay (NDS, 3DS, GB, GBC, GBA). */
    HANDHELD_REAR_SLOT,
    /** Nintendo Switch top-right hinged Game Card flap with Neon Blue/Red Joy-Cons. */
    SWITCH_TOP_FLAP,
    /** Classic hinged top-lid optical disc console (PS1, Dreamcast, GameCube, Saturn, Sega CD). */
    DISC_TOP_LID,
    /** PlayStation 2 motorized extending front disc tray. */
    DISC_SLIDE_TRAY,
    /** PlayStation Portable rear hinged UMD clamshell hatch with silver chrome ring. */
    DISC_REAR_UMD,
    /** Upright Nintendo Wii / Wii U vertical glowing electric-blue slot-in optical drive. */
    DISC_SLOT_IN,
}

/** Console-authentic hardware styling for the 3D media insertion ceremony. */
data class ConsoleHardwareSpec(
    val systemId: String,
    val consoleLabel: String,
    val loaderKind: ConsoleLoaderKind,
    val bodyTop: Color,
    val bodyMid: Color,
    val bodyDark: Color,
    val trimColor: Color,
    val accentColor: Color,
    val ledColor: Color,
    val insertVerb: String,
    /** Repaints the drawn console's body for the edition being shown. */
    val tone: ShellTone = ShellTone.None,
) {
    /** This console in [edition]'s colours; the drawn parts follow through [tone]. */
    fun withEdition(edition: ConsoleEdition?): ConsoleHardwareSpec {
        val shell = edition?.shell ?: return this
        val ref = 0.299f * bodyMid.red + 0.587f * bodyMid.green + 0.114f * bodyMid.blue
        return copy(tone = ShellTone(Color(shell.toInt()), ref, edition.translucent))
    }

    companion object {
        fun forSystem(systemId: String, mediaSpec: PhysicalMediaSpec): ConsoleHardwareSpec {
            val id = systemId.lowercase(Locale.US)
            return when (id) {
                "nes" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Nintendo Entertainment System",
                    loaderKind = ConsoleLoaderKind.CARTRIDGE_FRONT_DECK,
                    bodyTop = Color(0xFFDFDDD6),
                    bodyMid = Color(0xFFBDBBB3),
                    bodyDark = Color(0xFF424349),
                    trimColor = Color(0xFF1A1B1F),
                    accentColor = Color(0xFFD62828),
                    ledColor = Color(0xFFFF2430),
                    insertVerb = "Sliding Game Pak into NES",
                )
                "snes" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Super Nintendo",
                    loaderKind = ConsoleLoaderKind.CARTRIDGE_TOP_SLOT,
                    bodyTop = Color(0xFFE2E0E5),
                    bodyMid = Color(0xFFB3AFBE),
                    bodyDark = Color(0xFF6B6878),
                    trimColor = Color(0xFF8C7AE6),
                    accentColor = Color(0xFF6D5AC2),
                    ledColor = Color(0xFFFF2A3A),
                    insertVerb = "Inserting SNES Game Pak",
                )
                "n64" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Nintendo 64",
                    loaderKind = ConsoleLoaderKind.CARTRIDGE_TOP_SLOT,
                    bodyTop = Color(0xFF474B55),
                    bodyMid = Color(0xFF282B33),
                    bodyDark = Color(0xFF14161B),
                    trimColor = Color(0xFF545864),
                    accentColor = Color(0xFFE53935),
                    ledColor = Color(0xFFFF2436),
                    insertVerb = "Inserting N64 Game Pak",
                )
                "gb" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Game Boy",
                    loaderKind = ConsoleLoaderKind.HANDHELD_REAR_SLOT,
                    bodyTop = Color(0xFFDDDAD0),
                    bodyMid = Color(0xFFC2BEB2),
                    bodyDark = Color(0xFF8F8B80),
                    trimColor = Color(0xFF7B1F5B),
                    accentColor = Color(0xFF9C2766),
                    ledColor = Color(0xFFFF3038),
                    insertVerb = "Sliding Game Boy Pak",
                )
                "gbc" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Game Boy Color",
                    loaderKind = ConsoleLoaderKind.HANDHELD_REAR_SLOT,
                    bodyTop = Color(0xFF7456D4),
                    bodyMid = Color(0xFF5339A8),
                    bodyDark = Color(0xFF342270),
                    trimColor = Color(0xFF232530),
                    accentColor = Color(0xFF8F74F0),
                    ledColor = Color(0xFFFF3846),
                    insertVerb = "Inserting GBC Cartridge",
                )
                "gba" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Game Boy Advance",
                    loaderKind = ConsoleLoaderKind.HANDHELD_REAR_SLOT,
                    bodyTop = Color(0xFF5D6BC4),
                    bodyMid = Color(0xFF414E9E),
                    bodyDark = Color(0xFF2A326B),
                    trimColor = Color(0xFFD0D4E0),
                    accentColor = Color(0xFF7986CB),
                    ledColor = Color(0xFF38E56B),
                    insertVerb = "Inserting GBA Game Pak",
                )
                "nds" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Nintendo DS Lite",
                    loaderKind = ConsoleLoaderKind.HANDHELD_REAR_SLOT,
                    bodyTop = Color(0xFFF0F2F6),
                    bodyMid = Color(0xFFD6DBE4),
                    bodyDark = Color(0xFF9EA5B4),
                    trimColor = Color(0xFF3D434F),
                    accentColor = Color(0xFF5294FF),
                    ledColor = Color(0xFF2EE87A),
                    insertVerb = "Clicking DS Card into Slot-1",
                )
                "3ds" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Nintendo 3DS",
                    loaderKind = ConsoleLoaderKind.HANDHELD_REAR_SLOT,
                    bodyTop = Color(0xFF2D6CA3),
                    bodyMid = Color(0xFF1D4975),
                    bodyDark = Color(0xFF102A48),
                    trimColor = Color(0xFF0E131B),
                    accentColor = Color(0xFF35B8FF),
                    ledColor = Color(0xFF2EE0FF),
                    insertVerb = "Clicking 3DS Card into Slot-1",
                )
                "switch" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Nintendo Switch",
                    loaderKind = ConsoleLoaderKind.SWITCH_TOP_FLAP,
                    bodyTop = Color(0xFF363A42),
                    bodyMid = Color(0xFF23262C),
                    bodyDark = Color(0xFF14161A),
                    trimColor = Color(0xFFE60012),
                    accentColor = Color(0xFF0AB9E6),
                    ledColor = Color(0xFF38E86C),
                    insertVerb = "Clicking Switch Game Card",
                )
                "genesis", "md", "megadrive", "sms", "gg", "32x" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = when (id) {
                        "sms" -> "Master System"
                        "gg" -> "Game Gear"
                        "32x" -> "Sega 32X"
                        else -> "Sega Genesis"
                    },
                    loaderKind = ConsoleLoaderKind.CARTRIDGE_TOP_SLOT,
                    bodyTop = Color(0xFF2F323B),
                    bodyMid = Color(0xFF1B1D23),
                    bodyDark = Color(0xFF0E1014),
                    trimColor = Color(0xFF505562),
                    accentColor = Color(0xFFD62828),
                    ledColor = Color(0xFFFF2424),
                    insertVerb = "Inserting Sega Cartridge",
                )
                "psx", "ps1" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "PlayStation",
                    loaderKind = ConsoleLoaderKind.DISC_TOP_LID,
                    bodyTop = Color(0xFFD0D3D8),
                    bodyMid = Color(0xFFB1B5BC),
                    bodyDark = Color(0xFF71757E),
                    trimColor = Color(0xFF343840),
                    accentColor = Color(0xFF3D68D8),
                    ledColor = Color(0xFF30F06E),
                    insertVerb = "Placing PlayStation Disc",
                )
                "ps2" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "PlayStation 2",
                    loaderKind = ConsoleLoaderKind.DISC_SLIDE_TRAY,
                    bodyTop = Color(0xFF2B2E36),
                    bodyMid = Color(0xFF1A1C22),
                    bodyDark = Color(0xFF0C0E12),
                    trimColor = Color(0xFF2A66FF),
                    accentColor = Color(0xFF3B82F6),
                    ledColor = Color(0xFF2EE86C),
                    insertVerb = "Loading PS2 Disc Tray",
                )
                "psp" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "PlayStation Portable",
                    loaderKind = ConsoleLoaderKind.DISC_REAR_UMD,
                    bodyTop = Color(0xFF2E313A),
                    bodyMid = Color(0xFF17191F),
                    bodyDark = Color(0xFF0C0D12),
                    trimColor = Color(0xFFB8C0D0),
                    accentColor = Color(0xFF8AA4FF),
                    ledColor = Color(0xFF34EB6E),
                    insertVerb = "Sliding UMD into Rear Hatch",
                )
                "dc", "dreamcast" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Sega Dreamcast",
                    loaderKind = ConsoleLoaderKind.DISC_TOP_LID,
                    bodyTop = Color(0xFFF0F1F4),
                    bodyMid = Color(0xFFD5D8E0),
                    bodyDark = Color(0xFFA7ACB8),
                    trimColor = Color(0xFF8A909E),
                    accentColor = Color(0xFFFF6D28),
                    ledColor = Color(0xFFFF6D1F),
                    insertVerb = "Placing Dreamcast GD-ROM",
                )
                "gc", "gamecube" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = "Nintendo GameCube",
                    loaderKind = ConsoleLoaderKind.DISC_TOP_LID,
                    bodyTop = Color(0xFF6B5AC4),
                    bodyMid = Color(0xFF4E3EA6),
                    bodyDark = Color(0xFF332678),
                    trimColor = Color(0xFFDBDCE2),
                    accentColor = Color(0xFF8B7CE8),
                    ledColor = Color(0xFFFF8C1A),
                    insertVerb = "Placing GameCube Disc",
                )
                "wii", "wiiu" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = if (id == "wiiu") "Nintendo Wii U" else "Nintendo Wii",
                    loaderKind = ConsoleLoaderKind.DISC_SLOT_IN,
                    bodyTop = Color(0xFFF6F8FC),
                    bodyMid = Color(0xFFE3E7F0),
                    bodyDark = Color(0xFFC5CCD8),
                    trimColor = Color(0xFF282D36),
                    accentColor = Color(0xFF1EC8FF),
                    ledColor = Color(0xFF26C6FF),
                    insertVerb = "Feeding Disc into Optical Slot",
                )
                "saturn", "segacd", "3do", "neogeocd" -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = when (id) {
                        "saturn" -> "Sega Saturn"
                        "segacd" -> "Sega CD"
                        "3do" -> "3DO Interactive"
                        else -> "Neo Geo CD"
                    },
                    loaderKind = ConsoleLoaderKind.DISC_TOP_LID,
                    bodyTop = Color(0xFF363A44),
                    bodyMid = Color(0xFF22252D),
                    bodyDark = Color(0xFF13151B),
                    trimColor = Color(0xFF565C6B),
                    accentColor = Color(0xFF3B82F6),
                    ledColor = Color(0xFF34E86C),
                    insertVerb = "Placing Optical Disc",
                )
                else -> ConsoleHardwareSpec(
                    systemId = id,
                    consoleLabel = when (ConsoleEditions.consoleOf(id)) {
                        "vb" -> "Virtual Boy"
                        "lynx" -> "Atari Lynx"
                        "ngp", "ngpc" -> "Neo Geo Pocket"
                        "ws", "wsc" -> "WonderSwan"
                        "pce" -> "PC Engine"
                        "neogeo" -> "Neo Geo AES"
                        "atari2600" -> "Atari 2600"
                        "atari7800" -> "Atari 7800"
                        "coleco" -> "ColecoVision"
                        "jaguar" -> "Atari Jaguar"
                        "arcade" -> "Arcade"
                        else -> systemId.uppercase(Locale.US)
                    },
                    loaderKind = if (mediaSpec.mediaKind.isOpticalDisc) {
                        ConsoleLoaderKind.DISC_TOP_LID
                    } else {
                        ConsoleLoaderKind.CARTRIDGE_TOP_SLOT
                    },
                    bodyTop = Color(0xFF3A3D47),
                    bodyMid = Color(0xFF242730),
                    bodyDark = Color(0xFF14161C),
                    trimColor = Color(0xFF545866),
                    accentColor = mediaSpec.spineHeaderColor,
                    ledColor = Color(0xFF38E86C),
                    insertVerb = if (mediaSpec.mediaKind.isOpticalDisc) "Loading Disc" else "Inserting Cartridge",
                )
            }
        }
    }
}

/** Deterministic frame state computed from normalized timeline progress `0f..1f`. */
data class ConsoleInsertionFrame(
    /** Normalized insertion progress (`0f` hovering outside console, `1f` fully seated inside). */
    val insertDepth: Float,
    /** Media 3D yaw in degrees. */
    val mediaYawDeg: Float,
    /** Media 3D pitch in degrees. */
    val mediaPitchDeg: Float,
    /** Continuous optical disc spin rotation in degrees once seated. */
    val discSpinDeg: Float,
    /** Console lid/door/flap open fraction (`1f` fully open, `0f` shut). */
    val lidOpen: Float,
    /** Motorized sliding tray extension fraction (`1f` extended out, `0f` retracted flush). */
    val trayOut: Float,
    /** NES ZIF press-down drop (`0f..1f`) or DS/3DS/Switch spring-click over-travel bounce (`0f..1f`). */
    val latchMotion: Float,
    /** Subtle downward console recoil in dp when cartridge/disc clicks into place. */
    val consoleBounceDp: Float,
    /** Console power LED glow intensity (`0f` off, `1f` bright powered on). */
    val ledGlow: Float,
    /** Brief CRT/LCD power-on white bloom at the end of the sequence (`0f..1f`). */
    val bootFlash: Float,
    /** True at the moment media physically seats in the slot/spindle (for haptic click). */
    val seated: Boolean,
    /** Human-readable status caption for the current phase. */
    val statusText: String,
)

object ConsoleInsertionMath {
    private fun clamp01(v: Float): Float = v.coerceIn(0f, 1f)
    private fun smoothStep(t: Float): Float {
        val x = clamp01(t)
        return x * x * (3f - 2f * x)
    }
    private fun easeOutCubic(t: Float): Float {
        val x = clamp01(t)
        val inv = 1f - x
        return 1f - inv * inv * inv
    }
    private fun easeInOutCubic(t: Float): Float {
        val x = clamp01(t)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f) / 2f
    }

    fun evaluate(progress: Float, spec: ConsoleHardwareSpec): ConsoleInsertionFrame {
        val p = clamp01(progress)
        return when (spec.loaderKind) {
            ConsoleLoaderKind.CARTRIDGE_FRONT_DECK -> {
                // Authentic 4-phase NES front-loader:
                // 1) Door open -> 2) Slide cart flat horizontally in -> 3) Press ZIF tray DOWN -> 4) Close door!
                val doorOpenT = smoothStep(p / 0.14f)
                val slideInT = easeInOutCubic((p - 0.14f) / 0.38f)
                val zifDropT = easeInOutCubic((p - 0.52f) / 0.18f)
                val doorCloseT = smoothStep((p - 0.70f) / 0.16f)
                val seated = p >= 0.66f
                val bouncePhase = clamp01((p - 0.62f) / 0.14f)
                val bounceDp = if (bouncePhase > 0f && bouncePhase < 1f) sin(bouncePhase * PI).toFloat() * 5.0f else 0f
                val ledGlow = smoothStep((p - 0.78f) / 0.14f)
                val bootFlash = smoothStep((p - 0.90f) / 0.10f)
                val status = when {
                    p < 0.16f -> "Opening NES cartridge door…"
                    p < 0.52f -> "Sliding Game Pak in…"
                    p < 0.72f -> "Pressing down into ZIF deck…"
                    else -> "Powering on ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = slideInT,
                    mediaYawDeg = 8f * (1f - easeOutCubic(p / 0.22f)),
                    mediaPitchDeg = -58f, // Paired with rotationZ = 180f so pins enter first & label faces UP!
                    discSpinDeg = 0f,
                    lidOpen = (doorOpenT * (1f - doorCloseT)).coerceIn(0f, 1f),
                    trayOut = 0f,
                    latchMotion = zifDropT,
                    consoleBounceDp = bounceDp,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.CARTRIDGE_TOP_SLOT -> {
                val alignT = easeOutCubic(p / 0.24f)
                val plungeT = easeInOutCubic((p - 0.22f) / 0.44f)
                val seated = p >= 0.65f
                val bouncePhase = clamp01((p - 0.63f) / 0.15f)
                val bounceDp = if (bouncePhase > 0f && bouncePhase < 1f) sin(bouncePhase * PI).toFloat() * 5.5f else 0f
                val ledGlow = smoothStep((p - 0.70f) / 0.18f)
                val bootFlash = smoothStep((p - 0.88f) / 0.12f)
                val status = when {
                    p < 0.26f -> spec.insertVerb + "…"
                    p < 0.70f -> "Seating into ${spec.consoleLabel}…"
                    else -> "Powering on ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = plungeT,
                    mediaYawDeg = 16f * (1f - alignT),
                    mediaPitchDeg = -4f + 12f * alignT,
                    discSpinDeg = 0f,
                    lidOpen = plungeT,
                    trayOut = 0f,
                    latchMotion = 0f,
                    consoleBounceDp = bounceDp,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.HANDHELD_REAR_SLOT -> {
                val isForwardHorizontalSlot = spec.systemId == "nds" || spec.systemId == "3ds"
                val alignT = easeOutCubic(p / 0.20f)
                val slideT = easeInOutCubic((p - 0.18f) / 0.44f)
                // Authentic DS/3DS spring-loaded click over-travel & rebound flush into Slot-1!
                val springPhase = clamp01((p - 0.60f) / 0.14f)
                val springClick = if (springPhase > 0f && springPhase < 1f) sin(springPhase * PI).toFloat() else 0f
                val seated = p >= 0.64f
                val bounceDp = springClick * 4.2f
                val ledGlow = smoothStep((p - 0.70f) / 0.18f)
                val bootFlash = smoothStep((p - 0.88f) / 0.12f)
                val status = when {
                    p < 0.24f -> spec.insertVerb + "…"
                    p < 0.70f -> "Clicking flush into ${spec.consoleLabel}…"
                    else -> "Powering on ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = slideT,
                    mediaYawDeg = if (isForwardHorizontalSlot) 8f * (1f - alignT) else 14f * (1f - alignT),
                    mediaPitchDeg = if (isForwardHorizontalSlot) -58f else -4f + 10f * alignT,
                    discSpinDeg = 0f,
                    lidOpen = 1f,
                    trayOut = 0f,
                    latchMotion = springClick,
                    consoleBounceDp = bounceDp,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.SWITCH_TOP_FLAP -> {
                val flapOpenT = smoothStep(p / 0.16f)
                val dropT = easeInOutCubic((p - 0.16f) / 0.44f)
                val springPhase = clamp01((p - 0.58f) / 0.12f)
                val springClick = if (springPhase > 0f && springPhase < 1f) sin(springPhase * PI).toFloat() else 0f
                val flapCloseT = smoothStep((p - 0.70f) / 0.15f)
                val seated = p >= 0.60f
                val ledGlow = smoothStep((p - 0.74f) / 0.16f)
                val bootFlash = smoothStep((p - 0.89f) / 0.11f)
                val status = when {
                    p < 0.18f -> "Opening Game Card flap…"
                    p < 0.68f -> "Clicking Switch Game Card…"
                    else -> "Powering on ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = dropT,
                    mediaYawDeg = 10f * (1f - easeOutCubic(p / 0.24f)),
                    mediaPitchDeg = 6f,
                    discSpinDeg = 0f,
                    lidOpen = (flapOpenT * (1f - flapCloseT)).coerceIn(0f, 1f),
                    trayOut = 0f,
                    latchMotion = springClick,
                    consoleBounceDp = springClick * 3.5f,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.DISC_TOP_LID -> {
                val dropT = easeInOutCubic((p - 0.08f) / 0.38f)
                val seated = p >= 0.46f
                val lidCloseT = smoothStep((p - 0.52f) / 0.26f)
                val spinT = clamp01((p - 0.44f) / 0.56f)
                val spinDeg = spinT * spinT * 980f
                val bouncePhase = clamp01((p - 0.44f) / 0.14f)
                val bounceDp = if (bouncePhase > 0f && bouncePhase < 1f) sin(bouncePhase * PI).toFloat() * 4.0f else 0f
                val ledGlow = smoothStep((p - 0.72f) / 0.18f)
                val bootFlash = smoothStep((p - 0.88f) / 0.12f)
                val status = when {
                    p < 0.46f -> spec.insertVerb + "…"
                    p < 0.76f -> "Closing lid & spinning up…"
                    else -> "Powering on ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = dropT,
                    mediaYawDeg = 0f,
                    mediaPitchDeg = 0f,
                    discSpinDeg = spinDeg,
                    lidOpen = 1f - lidCloseT,
                    trayOut = 0f,
                    latchMotion = 0f,
                    consoleBounceDp = bounceDp,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.DISC_SLIDE_TRAY -> {
                val trayOpenT = easeOutCubic(p / 0.16f)
                val dropT = easeInOutCubic((p - 0.12f) / 0.30f)
                val seated = p >= 0.42f
                val retractT = easeInOutCubic((p - 0.44f) / 0.34f)
                val spinT = clamp01((p - 0.42f) / 0.58f)
                val ledGlow = smoothStep((p - 0.74f) / 0.16f)
                val bootFlash = smoothStep((p - 0.88f) / 0.12f)
                val status = when {
                    p < 0.16f -> "Opening motorized disc tray…"
                    p < 0.44f -> spec.insertVerb + "…"
                    p < 0.78f -> "Closing motorized disc tray…"
                    else -> "Booting ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = dropT,
                    mediaYawDeg = 0f,
                    mediaPitchDeg = 0f,
                    discSpinDeg = spinT * spinT * 760f,
                    lidOpen = 0f,
                    trayOut = (trayOpenT * (1f - retractT)).coerceIn(0f, 1f),
                    latchMotion = 0f,
                    consoleBounceDp = 0f,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.DISC_REAR_UMD -> {
                val slideT = easeInOutCubic((p - 0.10f) / 0.38f)
                val seated = p >= 0.48f
                val hatchCloseT = smoothStep((p - 0.52f) / 0.26f)
                val bouncePhase = clamp01((p - 0.74f) / 0.12f)
                val bounceDp = if (bouncePhase > 0f && bouncePhase < 1f) sin(bouncePhase * PI).toFloat() * 3.5f else 0f
                val ledGlow = smoothStep((p - 0.74f) / 0.16f)
                val bootFlash = smoothStep((p - 0.89f) / 0.11f)
                val status = when {
                    p < 0.48f -> spec.insertVerb + "…"
                    p < 0.78f -> "Closing UMD hatch…"
                    else -> "Powering on ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = slideT,
                    mediaYawDeg = 8f * (1f - easeOutCubic(p / 0.22f)),
                    mediaPitchDeg = 4f,
                    discSpinDeg = 0f,
                    lidOpen = 1f - hatchCloseT,
                    trayOut = 0f,
                    latchMotion = 0f,
                    consoleBounceDp = bounceDp,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }

            ConsoleLoaderKind.DISC_SLOT_IN -> {
                val alignT = easeOutCubic(p / 0.18f)
                val feedT = easeInOutCubic((p - 0.16f) / 0.56f)
                val seated = p >= 0.70f
                val ledGlow = smoothStep((p - 0.12f) / 0.55f)
                val bootFlash = smoothStep((p - 0.88f) / 0.12f)
                val status = when {
                    p < 0.70f -> spec.insertVerb + "…"
                    else -> "Reading disc · ${spec.consoleLabel}…"
                }
                ConsoleInsertionFrame(
                    insertDepth = feedT,
                    mediaYawDeg = -34f * alignT,
                    mediaPitchDeg = 6f,
                    discSpinDeg = feedT * 220f,
                    lidOpen = 1f,
                    trayOut = 0f,
                    latchMotion = 0f,
                    consoleBounceDp = 0f,
                    ledGlow = ledGlow,
                    bootFlash = bootFlash,
                    seated = seated,
                    statusText = status,
                )
            }
        }
    }
}

/** Decode & memoize a photorealistic console studio WebP drawable as a Compose [ImageBitmap]. */
@Composable
private fun rememberConsolePhoto(@DrawableRes resId: Int): ImageBitmap? {
    val context = LocalContext.current
    val edition = LocalConsoleEdition.current
    return remember(resId, edition?.id) { ConsoleArt.photo(context, resId, edition)?.asImageBitmap() }
}

private fun DrawScope.drawPhotoCentered(
    photo: ImageBitmap,
    destLeft: Float,
    destTop: Float,
    destW: Float,
    destH: Float,
    alpha: Float = 1f,
) {
    drawImage(
        image = photo,
        dstOffset = IntOffset(destLeft.roundToInt(), destTop.roundToInt()),
        dstSize = IntSize(destW.roundToInt().coerceAtLeast(1), destH.roundToInt().coerceAtLeast(1)),
        alpha = alpha,
    )
}

/** Lid frames rendered from a 3D model, stacked in one sprite strip, from open (top) to shut (bottom). */
private class RenderedLidFrames(val count: Int, val x: Float, val y: Float, val w: Float, val h: Float)

// Placement of console_ps1_lid's frames in console_ps1's 720px-wide pixel space.
private val PS1_LID_FRAMES = RenderedLidFrames(count = 7, x = 151f, y = 3f, w = 419f, h = 578f)

// console_gc_lid's frames (-100..0 degrees) in console_gc's 720px-wide pixel space.
private val GC_LID_FRAMES = RenderedLidFrames(count = 7, x = 77f, y = 6f, w = 566f, h = 972f)

private fun DrawScope.drawRenderedLidFrames(
    strip: ImageBitmap,
    left: Float,
    top: Float,
    scale: Float,
    lidOpen: Float,
    f: RenderedLidFrames,
) {
    val t = ((1f - lidOpen).coerceIn(0f, 1f)) * (f.count - 1)
    val i0 = t.toInt().coerceIn(0, f.count - 1)
    val i1 = (i0 + 1).coerceAtMost(f.count - 1)
    val frac = t - i0
    val fh = strip.height / f.count
    val dst = IntOffset((left + f.x * scale).roundToInt(), (top + f.y * scale).roundToInt())
    val dstSize = IntSize((f.w * scale).roundToInt(), (f.h * scale).roundToInt())
    fun frame(i: Int, a: Float) = drawImage(
        image = strip,
        srcOffset = IntOffset(0, i * fh),
        srcSize = IntSize(strip.width, fh),
        dstOffset = dst,
        dstSize = dstSize,
        alpha = a,
    )
    frame(i0, 1f)
    if (i1 != i0 && frac > 0.01f) frame(i1, frac)
}

/** Additive glowing LED bloom for real photographed consoles (never draws a fake black dot when off). */
private fun DrawScope.drawPhotoLedBloom(
    center: Offset,
    color: Color,
    glow: Float,
    radiusPx: Float = 3.4.dp.toPx(),
    haloPx: Float = 20.dp.toPx(),
) {
    if (glow <= 0.04f) return
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = 0.92f * glow),
            0.42f to color.copy(alpha = 0.36f * glow),
            1f to Color.Transparent,
            center = center,
            radius = haloPx,
        ),
        radius = haloPx,
        center = center,
    )
    drawCircle(
        color = color.copy(alpha = (0.45f + glow * 0.55f).coerceIn(0f, 1f)),
        radius = radiusPx,
        center = center,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f * glow),
        radius = radiusPx * 0.44f,
        center = center,
    )
}

/**
 * Tactile fullscreen Console Media Insertion Ceremony triggered when pressing Play from a 3D model!
 * Animates the game's actual 3D Cartridge / Game Card / UMD / Optical Disc inserting the exact
 * physical way into the real matching console hardware, clicks with haptics, illuminates the Power
 * LED, and launches the emulator.
 */
@Composable
internal fun M3ConsoleInsertionDialog(
    game: Game,
    spec: PhysicalMediaSpec,
    textures: ResolvedPhysicalTextures,
    onLaunchNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val hwSpec = remember(game.systemId, spec) { ConsoleHardwareSpec.forSystem(game.systemId, spec) }
    val progress = remember { Animatable(0f) }
    var launched by remember { mutableStateOf(false) }
    var hapticFired by remember { mutableStateOf(false) }

    fun finishAndLaunch() {
        if (launched) return
        launched = true
        onDismiss()
        onLaunchNow()
    }

    LaunchedEffect(game.id, reducedMotion) {
        if (reducedMotion) {
            finishAndLaunch()
            return@LaunchedEffect
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1560, easing = LinearEasing),
        )
        finishAndLaunch()
    }

    val frame = ConsoleInsertionMath.evaluate(progress.value, hwSpec)

    LaunchedEffect(frame.seated) {
        if (frame.seated && !hapticFired) {
            hapticFired = true
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    Dialog(
        onDismissRequest = { finishAndLaunch() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ConsoleInsertionStageContent(
            game = game,
            spec = spec,
            hwSpec = hwSpec,
            textures = textures,
            frame = frame,
            onSkip = { finishAndLaunch() },
        )
    }
}

/** Pure stateless renderer for the Console Media Insertion stage (shared by dialog & screenshot tests). */
@Composable
internal fun ConsoleInsertionStageContent(
    game: Game,
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    edition: ConsoleEdition? = null,
) {
    val equipped = LocalEquippedEditions.current
    val shownEdition = edition ?: equipped[ConsoleEditions.consoleOf(hwSpec.systemId)]?.let { ConsoleEditions.find(it) }
    CompositionLocalProvider(LocalConsoleEdition provides shownEdition) {
        ConsoleInsertionStageBody(game, spec, hwSpec.withEdition(shownEdition), textures, frame, onSkip, modifier)
    }
}

@Composable
private fun ConsoleInsertionStageBody(
    game: Game,
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    onSkip: () -> Unit,
    modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isDisc = spec.mediaKind.isOpticalDisc

    Box(
        modifier = modifier
            .fillMaxSize()
            // Opaque base so whatever is behind the dialog can't shine through the soft centre.
            .background(Color(0xFF0B0C12))
            .background(
                Brush.radialGradient(
                    0.0f to hwSpec.accentColor.copy(alpha = 0.18f + frame.ledGlow * 0.14f),
                    0.55f to Color(0xF511121A),
                    1.0f to Color(0xFA06070B),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top badge showing the hardware system
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = if (isDisc) Icons.Rounded.Album else Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = if (frame.ledGlow > 0.2f) hwSpec.ledColor else hwSpec.accentColor,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = hwSpec.consoleLabel.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
            }

            // Main 3D Media + Real Photorealistic Console Hardware Stage (360dp tall)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .offset(y = frame.consoleBounceDp.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Cartridges and cards go in through the 3D rig of the console's own render.
                val rigKey = mediaRigKey(hwSpec.systemId)
                val rig = if (spec.mediaKind.isOpticalDisc) null else MediaRigs.of(rigKey)
                // Discs go onto the spindle of the console's lid-up render, and the rendered lid swings shut.
                val discRig = if (spec.mediaKind.isOpticalDisc && hwSpec.loaderKind == ConsoleLoaderKind.DISC_TOP_LID) DiscRigs.of(rigKey) else null
                if (rig != null) {
                    RiggedMediaStage(rig, rigKey, spec, hwSpec, textures, frame, Modifier.fillMaxSize())
                } else if (discRig != null) {
                    RiggedDiscStage(discRig, spec, hwSpec, textures, frame, Modifier.fillMaxSize())
                } else when (hwSpec.loaderKind) {
                    ConsoleLoaderKind.CARTRIDGE_FRONT_DECK -> NesPhotoFrontDeckStage(
                        spec = spec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ConsoleLoaderKind.CARTRIDGE_TOP_SLOT -> HomeConsolePhotoTopSlotStage(
                        spec = spec,
                        hwSpec = hwSpec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ConsoleLoaderKind.HANDHELD_REAR_SLOT -> {
                        if (hwSpec.systemId == "nds" || hwSpec.systemId == "3ds") {
                            Ds3dsPhotoSlot1Stage(
                                spec = spec,
                                hwSpec = hwSpec,
                                textures = textures,
                                frame = frame,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            GameBoyGbaPhotoRearSlotStage(
                                spec = spec,
                                hwSpec = hwSpec,
                                textures = textures,
                                frame = frame,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    ConsoleLoaderKind.SWITCH_TOP_FLAP -> SwitchPhotoTopFlapStage(
                        spec = spec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ConsoleLoaderKind.DISC_TOP_LID -> photoLidFor(ConsoleEditions.consoleOf(hwSpec.systemId))?.let { lid ->
                        PhotoTopLidStage(spec, hwSpec, textures, frame, lid, Modifier.fillMaxSize())
                    } ?: DiscTopLidStage(
                        spec = spec,
                        hwSpec = hwSpec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ConsoleLoaderKind.DISC_SLIDE_TRAY -> if (ConsoleEditions.consoleOf(hwSpec.systemId) == "ps2") PhotoPs2TrayStage(spec, hwSpec, textures, frame, Modifier.fillMaxSize()) else Ps2SlideTrayInsertionStage(
                        spec = spec,
                        hwSpec = hwSpec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ConsoleLoaderKind.DISC_REAR_UMD -> PspPhotoRearUmdStage(
                        spec = spec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ConsoleLoaderKind.DISC_SLOT_IN -> WiiVerticalSlotInsertionStage(
                        spec = spec,
                        hwSpec = hwSpec,
                        textures = textures,
                        frame = frame,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Title & live phase status readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                if (frame.ledGlow > 0.1f) {
                                    hwSpec.ledColor.copy(alpha = (0.35f + frame.ledGlow * 0.65f).coerceIn(0f, 1f))
                                } else {
                                    Color.White.copy(alpha = 0.28f)
                                },
                            ),
                    )
                    Text(
                        text = frame.statusText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tap anywhere to skip",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.42f),
                )
            }
        }

        // Authentic console-to-game-screen power-on beam & CRT/LCD boot transition!
        if (frame.bootFlash > 0.01f) {
            val t = frame.bootFlash.coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.Black.copy(alpha = (t * 0.85f).coerceIn(0f, 0.85f)))
                val beamH = (4.dp.toPx() + size.height * t * t * 1.15f).coerceAtMost(size.height)
                val beamW = (size.width * (0.35f + t * 0.65f)).coerceAtMost(size.width)
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.32f to hwSpec.accentColor.copy(alpha = 0.45f * t),
                        0.50f to Color.White.copy(alpha = (0.88f * t).coerceIn(0f, 0.92f)),
                        0.68f to hwSpec.accentColor.copy(alpha = 0.45f * t),
                        1f to Color.Transparent,
                        startY = size.height * 0.5f - beamH * 0.5f,
                        endY = size.height * 0.5f + beamH * 0.5f,
                    ),
                    topLeft = Offset((size.width - beamW) * 0.5f, size.height * 0.5f - beamH * 0.5f),
                    size = Size(beamW, beamH),
                )
            }
        }
    }
}

// =================================================================================================
// 1. REAL NINTENDO DS LITE & NINTENDO 3DS — Photorealistic Rear-Top Clamshell + Horizontal Slot-1!
// =================================================================================================

@Composable
private fun Ds3dsPhotoSlot1Stage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val is3ds = hwSpec.systemId == "3ds"
    val photo = rememberConsolePhoto(if (is3ds) R.drawable.console_3ds else R.drawable.console_nds)

    // 3D model renders of the open consoles: 3DS Aqua Blue (720x677) and DS Lite (720x674, lid
    // opened to ~150 degrees). The game-card slot is on the back edge, under the hinge, so from the
    // front the card drops in behind the upper screen and is hidden once it's in.
    val consoleW = if (is3ds) 280f else 276f
    val consoleH = consoleW * (if (is3ds) 677f else 674f) / 720f
    val consoleTopY = if (is3ds) 88f else 86f
    val slotCxFrac = if (is3ds) 0.47f else 0.52f
    val slotOffsetX = (slotCxFrac - 0.5f) * consoleW
    // Power LEDs: the 3DS one is on the front edge under POWER, the DS Lite's on the hinge's right end.
    val ledXFrac = if (is3ds) 0.686f else 0.825f
    val ledYFrac = if (is3ds) 0.970f else 0.578f

    val cardBox = DS_CARD_BOX
    val cardTopInset = cardBox * (1f - DS_CARD_FILL) * 0.5f
    val startY = 4f
    // Seated: the card's top sits a little below the top of the upper screen, out of sight.
    val endY = consoleTopY + 40f - cardTopInset
    val yDp = startY + (endY - startY) * frame.insertDepth - frame.latchMotion * 4f
    val clipH = consoleTopY + consoleH * 0.45f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            drawConsoleShadow(size.width * 0.5f, top + ch + 2.dp.toPx(), cw * 0.96f, 24.dp.toPx())
            if (photo == null) drawNdsOr3dsConsoleBack(hwSpec, frame)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(clipH.dp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Physical3dStageCanvas(
                subject = PhysicalViewerSubject.GAME_MEDIA,
                spec = spec,
                textures = textures,
                boxAspect = spec.mediaKind.defaultAspect,
                // Upright, label to the viewer, tipping back a little as it goes in.
                yawDeg = frame.mediaYawDeg * 0.5f,
                pitchDeg = 6f + 10f * frame.insertDepth,
                floorShadow = false,
                modifier = Modifier
                    .offset(x = slotOffsetX.dp, y = yDp.dp)
                    .size(cardBox.dp),
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            if (photo != null) {
                drawPhotoCentered(photo, left, top, cw, ch)
            } else {
                drawNdsOr3dsConsoleFront(hwSpec, frame)
            }
            drawPhotoLedBloom(
                center = Offset(left + cw * ledXFrac, top + ch * ledYFrac),
                color = hwSpec.ledColor,
                glow = frame.ledGlow,
                radiusPx = 2.6.dp.toPx(),
                haloPx = 14.dp.toPx(),
            )
        }
    }
}

// DS/3DS stage: the card's square box (dp) and the share of it the card fills.
private const val DS_CARD_BOX = 120f
private const val DS_CARD_FILL = 0.66f

// =================================================================================================
// 2. REAL 1985 NES-001 — Photorealistic Open Flip-Door + Horizontal Slide + ZIF Click + Door Shut!
// =================================================================================================

@Composable
private fun NesPhotoFrontDeckStage(
    spec: PhysicalMediaSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val photo = rememberConsolePhoto(R.drawable.console_nes)
    val doorSprite = rememberConsolePhoto(R.drawable.console_nes_door)

    // 3D render of a real NES-001 (720x469) with the cartridge door swung up into the bay.
    // console_nes_door is the same view with the door shut (transparent elsewhere).
    val consoleW = 336f
    val consoleH = consoleW * (469f / 720f)
    val consoleTopY = 52f
    val slotCxFrac = 0.428f
    val slotTopY = consoleTopY + consoleH * 0.607f // lower edge of the dark bay mouth
    val slotOffsetX = (slotCxFrac - 0.5f) * consoleW // -26.9dp

    val cartW = 296f // fills the real bay mouth (58% of the console width)
    val cartH = 261f
    val startY = slotTopY + 52f
    val endY = slotTopY - cartH * 0.46f
    val yDp = startY + (endY - startY) * frame.insertDepth + frame.latchMotion * 13f
    val scale = 1.04f - frame.insertDepth * 0.24f
    val cartAlpha = if (frame.seated) (frame.lidOpen * 1.55f).coerceIn(0f, 1f) else 1f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            drawConsoleShadow(size.width * 0.5f, top + ch + 8.dp.toPx(), cw * 1.04f, 30.dp.toPx())
            if (photo != null) {
                drawPhotoCentered(photo, left, top, cw, ch)
            } else {
                drawNesConsoleBack(frame)
            }
            // Subtle contact shadow cast by the gliding NES Game Pak on the front apron
            val shadowAlpha = (0.50f * cartAlpha * (1f - frame.insertDepth * 0.60f)).coerceIn(0f, 0.5f)
            if (shadowAlpha > 0.04f) {
                val scx = size.width * 0.5f + slotOffsetX.dp.toPx()
                val scy = (yDp + cartH * 0.56f).dp.toPx()
                val sw = (cartW * 0.70f * scale).dp.toPx()
                val sh = (cartH * 0.20f * scale).dp.toPx()
                drawOval(
                    brush = Brush.radialGradient(
                        0f to Color.Black.copy(alpha = shadowAlpha),
                        1f to Color.Transparent,
                        center = Offset(scx, scy),
                        radius = (sw * 0.60f).coerceAtLeast(14f),
                    ),
                    topLeft = Offset(scx - sw * 0.5f, scy - sh * 0.5f),
                    size = Size(sw, sh),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(top = slotTopY.dp.toPx()) {
                        this@drawWithContent.drawContent()
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(cartW.dp)
                    .height(cartH.dp)
                    .offset(x = slotOffsetX.dp, y = yDp.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = 180f // Pairs with pitchDeg = -58f: pins go IN first, label faces UP!
                        alpha = cartAlpha
                    },
            ) {
                Physical3dStageCanvas(
                    subject = PhysicalViewerSubject.GAME_MEDIA,
                    spec = spec,
                    textures = textures,
                    boxAspect = spec.mediaKind.defaultAspect,
                    yawDeg = frame.mediaYawDeg,
                    pitchDeg = frame.mediaPitchDeg,
                    floorShadow = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            val clipY = slotTopY.dp.toPx()
            if (photo != null) {
                clipRect(bottom = clipY) {
                    drawPhotoCentered(photo, left, top, cw, ch)
                }
                if (frame.seated && frame.lidOpen < 0.96f && doorSprite != null) {
                    val closed = (1f - frame.lidOpen).coerceIn(0f, 1f)
                    drawPhotoCentered(doorSprite, left, top, cw, ch, alpha = closed)
                } else if (frame.seated && frame.lidOpen < 0.96f) {
                    val closed = (1f - frame.lidOpen).coerceIn(0f, 1f)
                    val bayL = left + cw * 0.195f
                    val bayW = cw * 0.455f
                    val bayTop = top + ch * 0.460f
                    val bayH = ch * 0.225f * closed
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0f to Color(0xFFDCDAD3),
                            1f to Color(0xFFBDBBB3),
                            startY = bayTop,
                            endY = bayTop + bayH,
                        ),
                        topLeft = Offset(bayL, bayTop),
                        size = Size(bayW, bayH),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFF706E68).copy(alpha = 0.55f),
                        topLeft = Offset(bayL, bayTop),
                        size = Size(bayW, bayH),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(1.2.dp.toPx()),
                    )
                    if (closed > 0.35f) {
                        drawLine(
                            color = Color(0xFFD62828),
                            start = Offset(bayL + 10.dp.toPx(), bayTop + bayH - 10.dp.toPx()),
                            end = Offset(bayL + bayW * 0.65f, bayTop + bayH - 10.dp.toPx()),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                drawPhotoLedBloom(
                    center = Offset(left + cw * 0.151f, top + ch * 0.893f),
                    color = Color(0xFFFF2430),
                    glow = frame.ledGlow,
                    radiusPx = 3.2.dp.toPx(),
                    haloPx = 18.dp.toPx(),
                )
            } else {
                drawNesConsoleFront(frame)
            }
        }
    }
}

// =================================================================================================
// 3. REAL HOME TOP-LOADING CONSOLES: SNES, NINTENDO 64, SEGA GENESIS (Photorealistic Studio Photos!)
// =================================================================================================

@Composable
private fun HomeConsolePhotoTopSlotStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val id = hwSpec.systemId
    val resId = when (id) {
        "snes" -> R.drawable.console_snes
        "n64" -> R.drawable.console_n64
        else -> R.drawable.console_genesis
    }
    // Consoles without a photo are drawn (see ConsoleDrawings), in the edition's colours.
    val drawnId = ConsoleEditions.consoleOf(id).takeIf { it in ConsoleDrawings.consoles }
    val drawnLayout = drawnId?.let { ConsoleDrawings.layout(it) }
    val edition = LocalConsoleEdition.current
    val context = LocalContext.current
    val photo = if (drawnId != null) {
        remember(drawnId, edition?.id) {
            ConsoleDrawings.appContext = context.applicationContext
            ConsoleArt.drawn(drawnId, edition)?.asImageBitmap()
        }
    } else {
        rememberConsolePhoto(resId)
    }

    val consoleW = when {
        drawnLayout != null -> if (drawnLayout.heightPx > 560) 240f else 322f
        id == "snes" -> 280f
        id == "n64" -> 332f
        else -> 322f
    }
    val consoleH = when {
        drawnLayout != null -> consoleW * (drawnLayout.heightPx / 720f)
        // SNES (US), 3D laser scan of a real console (720x628); flaps meet at 24%, slot front edge ~27.5%.
        id == "snes" -> consoleW * (628f / 720f)
        // N64, 3D render (720x422) with the logo window lifted from a real photo; slot lip 25%, x 0.49.
        id == "n64" -> consoleW * (422f / 720f)
        // Genesis Model 2, 3D render (720x483); slot centred, near lip at 28.8%.
        else -> consoleW * (483f / 720f)
    }
    val consoleTopY = when {
        drawnLayout != null -> (340f - consoleH).coerceAtLeast(20f)
        id == "snes" -> 100f
        id == "n64" -> 138f
        else -> 114f
    }
    val slotCxFrac = drawnLayout?.slotCx ?: if (id == "n64") 0.49f else 0.50f
    val slotLipFrac = drawnLayout?.slotLip ?: when (id) {
        "snes" -> 0.275f
        "n64" -> 0.250f
        else -> 0.288f
    }
    val slotLipY = consoleTopY + consoleH * slotLipFrac
    val slotOffsetX = (slotCxFrac - 0.5f) * consoleW

    val cartScale = consoleW / 322f
    val cartW = drawnLayout?.cartW?.times(cartScale) ?: when (id) {
        "snes" -> 270f
        "n64" -> 227f
        else -> 246f
    }
    val cartH = drawnLayout?.cartH?.times(cartScale) ?: when (id) {
        "snes" -> 224f
        "n64" -> 204f
        else -> 221f
    }
    val startY = 4f
    val endY = slotLipY - cartH * 0.56f
    val yDp = startY + (endY - startY) * frame.insertDepth

    val (ledXFrac, ledYFrac) = when {
        drawnLayout != null -> drawnLayout.ledX to drawnLayout.ledY
        id == "snes" -> 0.099f to 0.878f
        id == "n64" -> 0.500f to 0.971f
        // The Model 2's red LED sits in the vent between POWER and RESET.
        else -> 0.500f to 0.690f
    }

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            drawConsoleShadow(size.width * 0.5f, top + ch + 6.dp.toPx(), cw * 1.04f, 28.dp.toPx())
            if (photo != null) {
                drawPhotoCentered(photo, left, top, cw, ch)
            } else {
                when (id) {
                    "snes" -> drawSnesConsoleBack(frame)
                    "n64" -> drawN64ConsoleBack(frame)
                    else -> drawGenesisConsoleBack(frame)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(slotLipY.dp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Physical3dStageCanvas(
                subject = PhysicalViewerSubject.GAME_MEDIA,
                spec = spec,
                textures = textures,
                boxAspect = spec.mediaKind.defaultAspect,
                yawDeg = frame.mediaYawDeg,
                pitchDeg = frame.mediaPitchDeg,
                floorShadow = false,
                modifier = Modifier
                    .width(cartW.dp)
                    .height(cartH.dp)
                    .offset(x = slotOffsetX.dp, y = yDp.dp),
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            val clipY = slotLipY.dp.toPx()
            if (photo != null) {
                clipRect(top = clipY) {
                    drawPhotoCentered(photo, left, top, cw, ch)
                }
                if (frame.insertDepth > 0.35f) {
                    val slotW = cartW.dp.toPx() * 0.72f
                    val scx = size.width * 0.5f + slotOffsetX.dp.toPx()
                    drawLine(
                        color = Color.Black.copy(alpha = 0.45f * frame.insertDepth),
                        start = Offset(scx - slotW * 0.5f, clipY),
                        end = Offset(scx + slotW * 0.5f, clipY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawPhotoLedBloom(
                    center = Offset(left + cw * ledXFrac, top + ch * ledYFrac),
                    color = hwSpec.ledColor,
                    glow = frame.ledGlow,
                    radiusPx = 3.6.dp.toPx(),
                    haloPx = 20.dp.toPx(),
                )
            } else {
                when (id) {
                    "snes" -> drawSnesConsoleFront(frame)
                    "n64" -> drawN64ConsoleFront(frame)
                    else -> drawGenesisConsoleFront(frame)
                }
            }
        }
    }
}

// =================================================================================================
// 4. REAL GAME BOY (DMG-01), GAME BOY COLOR, GAME BOY ADVANCE — Photorealistic Rear-Top Shells!
// =================================================================================================

@Composable
private fun GameBoyGbaPhotoRearSlotStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val id = hwSpec.systemId
    val isGba = id == "gba"
    val resId = when (id) {
        "gba" -> R.drawable.console_gba
        "gbc" -> R.drawable.console_gbc
        else -> R.drawable.console_gb
    }
    val photo = rememberConsolePhoto(resId)

    // 3D renders of real models, seen from the front-right and a little above. The cart slot is on
    // the top at the back, so the cart slides down behind the console and stays poking out above
    // it, as it does on the real thing. The render is drawn over the cart. The slot's centre and
    // its top (as fractions of the render) are the model's slot projected through the camera.
    val isGbc = id == "gbc"
    val aspect = when { isGba -> 508f / 720f; isGbc -> 1194f / 720f; else -> 1195f / 720f }
    val consoleW = when { isGba -> 300f; isGbc -> 136f; else -> 142f }
    val consoleH = consoleW * aspect
    val consoleTopY = when { isGba -> 124f; isGbc -> 112f; else -> 112f }
    val slotCxFrac = when { isGba -> 0.497f; isGbc -> 0.54f; else -> 0.546f }
    val slotTopFrac = when { isGba -> 0.055f; isGbc -> 0.006f; else -> 0.012f }
    val slotOffsetX = (slotCxFrac - 0.5f) * consoleW
    // How far the seated cart sticks out above the top edge (real: DMG/GBC ~22 mm, GBA ~12 mm).
    val protrude = when { isGba -> GB_FRONT_GBA_PROTRUDE; isGbc -> GB_FRONT_GBC_PROTRUDE; else -> GB_FRONT_GB_PROTRUDE }
    val cartW = when { isGba -> GB_FRONT_GBA_CART_W; isGbc -> GB_FRONT_GBC_CART_W; else -> GB_FRONT_GB_CART_W }
    val cartH = cartW
    // The cart is drawn centred in its square box at ~65% of the box width; real carts are
    // 57 x 65 mm (DMG/GBC) and 57.5 x 35 mm (GBA), which gives the gap above the cart's top.
    val cartAspect = if (isGba) 35f / 57.5f else 65f / 57f
    val cartTopInset = cartH * (1f - GB_FRONT_CART_FILL * cartAspect) * 0.5f
    val startY = 8f
    val endY = consoleTopY + consoleH * slotTopFrac - protrude - cartTopInset
    val yDp = startY + (endY - startY) * frame.insertDepth
    val clipH = consoleTopY + consoleH * 0.5f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            drawConsoleShadow(size.width * 0.5f, top + ch + 4.dp.toPx(), cw * 0.96f, 22.dp.toPx())
            if (photo == null) {
                if (isGba) drawGbaConsoleBack(hwSpec, frame) else drawGameBoyConsoleBack(hwSpec, frame)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(clipH.dp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Physical3dStageCanvas(
                subject = PhysicalViewerSubject.GAME_MEDIA,
                spec = spec,
                textures = textures,
                boxAspect = spec.mediaKind.defaultAspect,
                yawDeg = frame.mediaYawDeg,
                pitchDeg = frame.mediaPitchDeg,
                floorShadow = false,
                modifier = Modifier
                    .offset(x = slotOffsetX.dp, y = yDp.dp)
                    .width(cartW.dp)
                    .height(cartH.dp),
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            if (photo != null) {
                drawPhotoCentered(photo, left, top, cw, ch)
                // Power LEDs: DMG "BATTERY" lamp left of the screen, GBC "POWER" lamp, GBA top-right.
                val led = when {
                    isGba -> Offset(GB_FRONT_GBA_LED_X, GB_FRONT_GBA_LED_Y)
                    isGbc -> Offset(GB_FRONT_GBC_LED_X, GB_FRONT_GBC_LED_Y)
                    else -> Offset(GB_FRONT_GB_LED_X, GB_FRONT_GB_LED_Y)
                }
                drawPhotoLedBloom(Offset(left + cw * led.x, top + ch * led.y), hwSpec.ledColor, frame.ledGlow, 2.6.dp.toPx(), 14.dp.toPx())
            } else if (isGba) {
                drawGbaConsoleFront(hwSpec, frame)
            } else {
                drawGameBoyConsoleFront(hwSpec, frame)
            }
        }
    }
}

// Game Boy family front-photo stage: cart box sizes (dp), how far the seated cart pokes out (dp),
// and power-LED spots as fractions of the photo.
private const val GB_FRONT_CART_FILL = 0.65f
private const val GB_FRONT_GB_CART_W = 128f
private const val GB_FRONT_GBC_CART_W = 142f
private const val GB_FRONT_GBA_CART_W = 175f
private const val GB_FRONT_GB_PROTRUDE = 35f
private const val GB_FRONT_GBC_PROTRUDE = 37f
private const val GB_FRONT_GBA_PROTRUDE = 26f
private const val GB_FRONT_GB_LED_X = 0.113f
private const val GB_FRONT_GB_LED_Y = 0.249f
private const val GB_FRONT_GBC_LED_X = 0.100f
private const val GB_FRONT_GBC_LED_Y = 0.183f
private const val GB_FRONT_GBA_LED_X = 0.800f
private const val GB_FRONT_GBA_LED_Y = 0.290f

// =================================================================================================
// 5. REAL NINTENDO SWITCH — Photorealistic Joy-Cons + Real Top-Right Open Game Card Slot!
// =================================================================================================

@Composable
private fun SwitchPhotoTopFlapStage(
    spec: PhysicalMediaSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val photo = rememberConsolePhoto(R.drawable.console_switch)

    // 3D render of a laser scan of a real Switch (720x317), Joy-Cons tinted neon. The game-card flap
    // stands open at x 0.714..0.808 (centre 0.761); the card drops in front of it, behind the top's
    // front edge at 12.3% of the image height.
    val consoleW = 320f
    val consoleH = consoleW * (317f / 720f)
    val consoleTopY = 160f
    val slotCxFrac = 0.761f
    val slotLipFrac = 0.123f
    val slotLipY = consoleTopY + consoleH * slotLipFrac // 203.2dp
    val slotOffsetX = (slotCxFrac - 0.5f) * consoleW // +70.5dp

    val cardW = 46f
    val cardH = 60f
    val startY = 26f
    val endY = slotLipY - 10f + SWITCH_CARD_SINK
    val yDp = startY + (endY - startY) * frame.insertDepth + frame.latchMotion * 5f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            drawConsoleShadow(size.width * 0.5f, top + ch + 6.dp.toPx(), cw * 0.98f, 24.dp.toPx())
            if (photo != null) {
                drawPhotoCentered(photo, left, top, cw, ch)
            } else {
                drawSwitchConsoleBack(frame)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(slotLipY.dp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Physical3dStageCanvas(
                subject = PhysicalViewerSubject.GAME_MEDIA,
                spec = spec,
                textures = textures,
                boxAspect = spec.mediaKind.defaultAspect,
                yawDeg = frame.mediaYawDeg,
                pitchDeg = frame.mediaPitchDeg,
                floorShadow = false,
                modifier = Modifier
                    .width(cardW.dp)
                    .height(cardH.dp)
                    .offset(x = slotOffsetX.dp, y = yDp.dp),
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            val clipY = slotLipY.dp.toPx()
            if (photo != null) {
                clipRect(top = clipY) {
                    drawPhotoCentered(photo, left, top, cw, ch)
                }
                if (frame.ledGlow > 0.04f) {
                    val scrL = left + cw * 0.220f
                    val scrT = top + ch * 0.233f
                    val scrW = cw * 0.564f
                    val scrH = ch * 0.637f
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            0f to Color(0xFFE60012).copy(alpha = 0.55f * frame.ledGlow),
                            1f to Color.Transparent,
                            center = Offset(scrL + scrW * 0.5f, scrT + scrH * 0.5f),
                            radius = scrW * 0.55f,
                        ),
                        topLeft = Offset(scrL, scrT),
                        size = Size(scrW, scrH),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
            } else {
                drawSwitchConsoleFront(frame)
            }
        }
    }
}

private const val SWITCH_CARD_SINK = 0f

// =================================================================================================
// 6. REAL PLAYSTATION 1 & GAMECUBE (Photorealistic Open-Lid Photos!) + DREAMCAST / SATURN
// =================================================================================================

@Composable
private fun DiscTopLidStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val id = hwSpec.systemId
    val isPs1 = id == "psx" || id == "ps1"
    val isGc = id == "gc" || id == "gamecube"

    if (isPs1 || isGc) {
        val photo = rememberConsolePhoto(if (isPs1) R.drawable.console_ps1 else R.drawable.console_gc)
        // The same console with its lid taken off, plus the lid on its own, so the lid can swing shut.
        val body = rememberConsolePhoto(if (isPs1) R.drawable.console_ps1_body else R.drawable.console_gc_body)
        val lidSprite = rememberConsolePhoto(if (isPs1) R.drawable.console_ps1_lid else R.drawable.console_gc_lid)
        // 3D renders of a real SCPH-1001 (720x684) and DOL-001 (720x1408), lid up. Each disc ellipse is
        // the model's own disc seat projected through the render camera; the _lid strips hold 7
        // rendered lid angles. The GameCube is drawn at its true size next to the PS1 (150 vs 260 mm).
        val consoleW = if (isPs1) 300f else 180f
        val consoleH = if (isPs1) consoleW * (684f / 720f) else consoleW * (1408f / 720f)
        val consoleTopY = if (isPs1) 52f else 6f
        val bayCyFrac = if (isPs1) 0.645f else 0.625f
        val bayRxFrac = if (isPs1) 0.212f else 0.276f
        val bayRyFrac = if (isPs1) 0.136f else 0.090f
        val bayCyDp = consoleTopY + consoleH * bayCyFrac
        val bayRxDp = consoleW * bayRxFrac
        val bayRyDp = consoleH * bayRyFrac
        val targetForeshorten = (bayRyDp / bayRxDp).coerceIn(0.48f, 0.65f)

        // Disc fills the real circular bay snugly; Physical3dStageCanvas centers disc at 0.48 * size!
        val discSizeDp = (bayRxDp * 2f * 0.94f) / 0.78f
        val startY = 4f
        val endY = bayCyDp - discSizeDp * 0.48f
        val yDp = startY + (endY - startY) * frame.insertDepth
        val foreshortenY = (0.82f - frame.insertDepth * (0.82f - targetForeshorten)).coerceIn(targetForeshorten, 0.90f)
        // The lid is solid now and covers the disc itself, so the disc never fades.
        val discAlpha = 1f
        val lidClosing = frame.lidOpen < 0.999f && body != null && lidSprite != null

        Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
            Canvas(Modifier.fillMaxSize()) {
                val left = (size.width - consoleW.dp.toPx()) * 0.5f
                val top = consoleTopY.dp.toPx()
                val cw = consoleW.dp.toPx()
                val ch = consoleH.dp.toPx()
                drawConsoleShadow(size.width * 0.5f, top + ch + 6.dp.toPx(), cw * 1.04f, 28.dp.toPx())
                val shown = if (lidClosing) body else photo
                if (shown != null) {
                    drawPhotoCentered(shown, left, top, cw, ch)
                } else {
                    drawTopLidConsoleBack(hwSpec, frame)
                }
                if (discAlpha > 0.05f && frame.insertDepth > 0.05f) {
                    val cx = size.width * 0.5f
                    val cy = bayCyDp.dp.toPx()
                    val rx = bayRxDp.dp.toPx() * (1.06f - frame.insertDepth * 0.14f)
                    val ry = bayRyDp.dp.toPx() * (1.06f - frame.insertDepth * 0.14f)
                    val shadowAlpha = (0.14f + frame.insertDepth * 0.24f) * discAlpha
                    drawOval(
                        brush = Brush.radialGradient(
                            0f to Color.Black.copy(alpha = shadowAlpha),
                            0.72f to Color.Black.copy(alpha = shadowAlpha * 0.55f),
                            1f to Color.Transparent,
                            center = Offset(cx, cy + 3.dp.toPx()),
                            radius = rx.coerceAtLeast(1f),
                        ),
                        topLeft = Offset(cx - rx, cy - ry + 3.dp.toPx()),
                        size = Size(rx * 2f, ry * 2f),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(discSizeDp.dp)
                    .offset(y = yDp.dp)
                    .graphicsLayer {
                        scaleX = 0.98f
                        scaleY = 0.98f * foreshortenY
                        alpha = discAlpha
                    },
                contentAlignment = Alignment.Center,
            ) {
                Physical3dStageCanvas(
                    subject = PhysicalViewerSubject.GAME_MEDIA,
                    spec = spec,
                    textures = textures,
                    boxAspect = 1.0f,
                    yawDeg = 0f,
                    pitchDeg = 0f,
                    floorShadow = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = frame.discSpinDeg },
                )
            }

            Canvas(Modifier.fillMaxSize()) {
                val left = (size.width - consoleW.dp.toPx()) * 0.5f
                val top = consoleTopY.dp.toPx()
                val cw = consoleW.dp.toPx()
                val ch = consoleH.dp.toPx()
                val cx = size.width * 0.5f
                val cy = bayCyDp.dp.toPx()
                val rx = bayRxDp.dp.toPx()
                val ry = bayRyDp.dp.toPx()

                // Real metallic 3-ball spindle hub snapping UP through the disc's center hole when seated!
                if (frame.insertDepth > 0.86f && frame.lidOpen > 0.35f) {
                    val hubAlpha = ((frame.insertDepth - 0.86f) / 0.14f).coerceIn(0f, 1f) * discAlpha
                    drawOval(
                        color = Color(0xFF1E2128).copy(alpha = 0.92f * hubAlpha),
                        topLeft = Offset(cx - 8.dp.toPx(), cy - 5.dp.toPx()),
                        size = Size(16.dp.toPx(), 10.dp.toPx()),
                    )
                    drawOval(
                        color = Color(0xFFD5DCE6).copy(alpha = 0.95f * hubAlpha),
                        topLeft = Offset(cx - 5.dp.toPx(), cy - 3.dp.toPx()),
                        size = Size(10.dp.toPx(), 6.dp.toPx()),
                    )
                    drawCircle(Color.White.copy(alpha = hubAlpha), 1.3.dp.toPx(), Offset(cx - 3.5.dp.toPx(), cy))
                    drawCircle(Color.White.copy(alpha = hubAlpha), 1.3.dp.toPx(), Offset(cx + 3.5.dp.toPx(), cy))
                    drawCircle(Color.White.copy(alpha = hubAlpha), 1.3.dp.toPx(), Offset(cx, cy - 2.dp.toPx()))
                }

                // The lid swings shut on its rear hinge: first its underside tips toward us, then it
                // passes edge-on and its top settles over the spinning disc.
                if (lidClosing) {
                    drawRenderedLidFrames(lidSprite!!, left, top, cw / 720f, frame.lidOpen, if (isPs1) PS1_LID_FRAMES else GC_LID_FRAMES)
                }

                // Additive bloom strictly on the real photographed LED lens when powered on!
                val ledPt = if (isPs1) {
                    Offset(left + cw * 0.134f, top + ch * 0.851f)
                } else {
                    Offset(left + cw * 0.139f, top + ch * 0.507f)   // amber lamp beside POWER
                }
                drawPhotoLedBloom(ledPt, hwSpec.ledColor, frame.ledGlow, 4.dp.toPx(), 22.dp.toPx())
            }
        }
        return
    }

    // Dreamcast / Saturn / Sega CD high-craft studio hardware stage
    val isDreamcast = id == "dc" || id == "dreamcast"
    val discSizeDp = if (isDreamcast) 218f else 226f
    val bayCyDp = if (isDreamcast) 360f * 0.60f else 360f * 0.61f
    val startY = 4f
    val endY = bayCyDp - discSizeDp * 0.48f
    val yDp = startY + (endY - startY) * frame.insertDepth
    val foreshortenY = (0.82f - frame.insertDepth * 0.32f).coerceIn(0.50f, 0.90f)
    val discAlpha = if (frame.lidOpen < 0.42f) (frame.lidOpen / 0.42f).coerceIn(0f, 1f) else 1f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) { drawTopLidConsoleBack(hwSpec, frame) }

        Box(
            modifier = Modifier
                .size(discSizeDp.dp)
                .offset(y = yDp.dp)
                .graphicsLayer {
                    scaleX = 0.96f - frame.insertDepth * 0.03f
                    scaleY = (0.96f - frame.insertDepth * 0.03f) * foreshortenY
                    alpha = discAlpha
                },
            contentAlignment = Alignment.Center,
        ) {
            Physical3dStageCanvas(
                subject = PhysicalViewerSubject.GAME_MEDIA,
                spec = spec,
                textures = textures,
                boxAspect = 1.0f,
                yawDeg = 0f,
                pitchDeg = 0f,
                floorShadow = false,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = frame.discSpinDeg },
            )
        }

        Canvas(Modifier.fillMaxSize()) { drawTopLidConsoleFront(hwSpec, frame) }
    }
}

// =================================================================================================
// 7. REAL SONY PSP-1000 — Photorealistic Rear Shell + Sliding UMD + Real Closing Chrome-Ring Door!
// =================================================================================================

@Composable
private fun PspPhotoRearUmdStage(
    spec: PhysicalMediaSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val photo = rememberConsolePhoto(R.drawable.console_psp_rear_open)

    val consoleW = 340f
    val consoleH = consoleW * (426f / 720f) // 201.2dp
    val consoleTopY = 122f
    val bayCyDp = consoleTopY + consoleH * 0.385f
    val doorTopFrac = 0.555f
    val doorTopY = consoleTopY + consoleH * doorTopFrac

    val umdSizeDp = 128f
    val startY = 12f
    val endY = bayCyDp - umdSizeDp * 0.48f + 6f
    val yDp = startY + (endY - startY) * frame.insertDepth
    val umdAlpha = if (frame.lidOpen < 0.38f) (frame.lidOpen / 0.38f).coerceIn(0f, 1f) else 1f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        // Layer 1: Real Sony PSP-1000 rear shell with brushed stainless-steel UMD drive bay
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            val closed = (1f - frame.lidOpen).coerceIn(0f, 1f)
            drawConsoleShadow(size.width * 0.5f, top + ch + 4.dp.toPx(), cw * 0.96f, 26.dp.toPx())
            if (photo != null) {
                // Once the animated chrome-ring door begins swinging shut, cleanly clip out the static
                // hanging lower flap from the base photo so only ONE door exists with zero backdrop patch!
                if (closed > 0.02f) {
                    clipRect(
                        left = left + cw * 0.252f,
                        top = top + ch * doorTopFrac,
                        right = left + cw * 0.748f,
                        bottom = top + ch + 8.dp.toPx(),
                        clipOp = ClipOp.Difference,
                    ) {
                        drawPhotoCentered(photo, left, top, cw, ch)
                    }
                } else {
                    drawPhotoCentered(photo, left, top, cw, ch)
                }
            } else {
                drawPspConsoleBack(frame)
            }
        }

        // Layer 2: Real encased 3D PSP UMD sliding down into the steel drive basket BEHIND the open chrome door
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((doorTopY + 30f).dp)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .size(umdSizeDp.dp)
                    .offset(y = yDp.dp)
                    .graphicsLayer { alpha = umdAlpha },
                contentAlignment = Alignment.Center,
            ) {
                Physical3dStageCanvas(
                    subject = PhysicalViewerSubject.GAME_MEDIA,
                    spec = spec,
                    textures = textures,
                    boxAspect = 1.0f,
                    yawDeg = frame.mediaYawDeg,
                    pitchDeg = frame.mediaPitchDeg,
                    floorShadow = false,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Layer 3: Real photographed SONY PSP chrome-ring door closing smoothly flush over the UMD bay!
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            if (photo != null) {
                val closed = (1f - frame.lidOpen).coerceIn(0f, 1f)

                val srcX = (photo.width * 0.26f).roundToInt()
                val srcY = (photo.height * doorTopFrac).roundToInt()
                val srcW = (photo.width * 0.48f).roundToInt()
                val srcH = (photo.height * (0.98f - doorTopFrac)).roundToInt()

                val dstL = left + cw * 0.26f
                val dstW = cw * 0.48f
                val openTop = top + ch * doorTopFrac
                val openH = ch * (0.98f - doorTopFrac)
                val closedTop = top + ch * 0.085f
                val closedH = ch * 0.605f
                val curTop = openTop + (closedTop - openTop) * closed
                val curH = openH + (closedH - openH) * closed

                drawImage(
                    image = photo,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstOffset = IntOffset(dstL.roundToInt(), curTop.roundToInt()),
                    dstSize = IntSize(dstW.roundToInt(), curH.roundToInt().coerceAtLeast(1)),
                )
                drawPhotoLedBloom(
                    center = Offset(left + cw * 0.91f, top + ch * 0.52f),
                    color = Color(0xFF34EB6E),
                    glow = frame.ledGlow,
                    radiusPx = 3.5.dp.toPx(),
                    haloPx = 18.dp.toPx(),
                )
            } else {
                drawPspConsoleFront(frame)
            }
        }
    }
}

// PSP stage: the UMD's square box (dp) and the share of it the disc fills.
private const val PSP_UMD_BOX = 172f
private const val PSP_UMD_FILL = 0.66f

// =================================================================================================
// 8. PlayStation 2: Motorized Front Disc Tray extending out & retracting straight into the Monolith!
// =================================================================================================

@Composable
private fun Ps2SlideTrayInsertionStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val discSizeDp = 194f
    val trayBackY = 360f * 0.47f + 14f
    val trayTipY = 360f * 0.47f + 28f + frame.trayOut * 84f
    val trayCenterY = trayBackY + (trayTipY - trayBackY) * 0.54f
    val seatedTopY = trayCenterY - discSizeDp * 0.48f
    val yDp = 8f + (seatedTopY - 8f) * frame.insertDepth
    val foreshortenY = (0.80f - frame.insertDepth * 0.34f).coerceIn(0.42f, 0.88f)
    val discAlpha = (frame.trayOut * 1.4f).coerceIn(0f, 1f)

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) { drawPs2ConsoleBack(frame, hwSpec.tone) }

        val clipModifier = if (frame.seated) {
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(top = size.height * 0.475f) {
                        this@drawWithContent.drawContent()
                    }
                }
        } else {
            Modifier.fillMaxSize()
        }

        Box(modifier = clipModifier, contentAlignment = Alignment.TopCenter) {
            Box(
                modifier = Modifier
                    .size(discSizeDp.dp)
                    .offset(x = (-56).dp, y = yDp.dp)
                    .graphicsLayer {
                        scaleX = 0.94f
                        scaleY = 0.94f * foreshortenY
                        alpha = discAlpha
                    },
                contentAlignment = Alignment.Center,
            ) {
                Physical3dStageCanvas(
                    subject = PhysicalViewerSubject.GAME_MEDIA,
                    spec = spec,
                    textures = textures,
                    boxAspect = 1.0f,
                    yawDeg = 0f,
                    pitchDeg = 0f,
                    floorShadow = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = frame.discSpinDeg },
                )
            }
        }

        Canvas(Modifier.fillMaxSize()) { drawPs2ConsoleFront(frame, hwSpec.tone) }
    }
}

// =================================================================================================
// 9. Nintendo Wii / Wii U: Upright Glossy Tower with Horizontal Feed into Vertical Electric-Blue Slot!
// =================================================================================================

@Composable
private fun WiiVerticalSlotInsertionStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val photo = rememberConsolePhoto(R.drawable.console_wii)
    if (photo == null) {
        val discSizeDp = 178f
        val offsetX = 96f + (-162f) * frame.insertDepth
        val discAlpha = (1f - ((frame.insertDepth - 0.85f) / 0.15f).coerceIn(0f, 1f))
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { drawWiiConsoleBack(hwSpec, frame) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        clipRect(left = size.width * 0.5f - 21.dp.toPx()) {
                            this@drawWithContent.drawContent()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(discSizeDp.dp)
                        .offset(x = offsetX.dp, y = (-6).dp)
                        .graphicsLayer { alpha = discAlpha },
                    contentAlignment = Alignment.Center,
                ) {
                    Physical3dStageCanvas(
                        subject = PhysicalViewerSubject.GAME_MEDIA,
                        spec = spec,
                        textures = textures,
                        boxAspect = 1.0f,
                        yawDeg = frame.mediaYawDeg,
                        pitchDeg = frame.mediaPitchDeg,
                        floorShadow = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = frame.discSpinDeg },
                    )
                }
            }
            Canvas(Modifier.fillMaxSize()) { drawWiiConsoleFront(hwSpec, frame) }
        }
        return
    }

    // Photorealistic 3D Nintendo Wii (370x720) — disc feeds horizontally from the LEFT straight INTO the glowing blue vertical slot!
    val consoleH = 304f
    val consoleW = consoleH * (370f / 720f) // ~156.2dp
    val consoleShiftX = 46f // Shift right so the full round disc has unclipped approach room from the left!
    val consoleTopY = 34f
    val discSizeDp = 166f
    val discStartX = -92f
    val discEndX = 56f
    val discX = discStartX + (discEndX - discStartX) * frame.insertDepth
    val discCenterY = consoleTopY + consoleH * 0.470f - discSizeDp * 0.48f
    val discAlpha = (1f - ((frame.insertDepth - 0.86f) / 0.14f).coerceIn(0f, 1f))

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        // Layer 1: Full photorealistic 3D Nintendo Wii on its silver stand
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f + consoleShiftX.dp.toPx()
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            drawConsoleShadow(left + cw * 0.52f, top + ch + 4.dp.toPx(), cw * 1.18f, 22.dp.toPx())
            drawPhotoCentered(photo, left, top, cw, ch)
        }

        // Layer 2: 3D Wii disc feeding horizontally into the vertical optical slot, clipped cleanly along the exact slanted slot mouth!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val left = (size.width - consoleW.dp.toPx()) * 0.5f + consoleShiftX.dp.toPx()
                    val top = consoleTopY.dp.toPx()
                    val cw = consoleW.dp.toPx()
                    val ch = consoleH.dp.toPx()
                    // Slanted vertical optical slot line measured from console_wii.webp: (0.355w, 0.195h) -> (0.312w, 0.745h)
                    val topSlotX = left + cw * 0.355f
                    val botSlotX = left + cw * 0.312f
                    val slotPath = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(topSlotX, 0f)
                        lineTo(topSlotX, top + ch * 0.195f)
                        lineTo(botSlotX, top + ch * 0.745f)
                        lineTo(botSlotX, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    clipPath(slotPath) {
                        this@drawWithContent.drawContent()
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .size(discSizeDp.dp)
                    .offset(x = discX.dp, y = discCenterY.dp)
                    .graphicsLayer { alpha = discAlpha },
                contentAlignment = Alignment.Center,
            ) {
                Physical3dStageCanvas(
                    subject = PhysicalViewerSubject.GAME_MEDIA,
                    spec = spec,
                    textures = textures,
                    boxAspect = 1.0f,
                    yawDeg = -36f,
                    pitchDeg = 4f,
                    floorShadow = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = frame.discSpinDeg },
                )
            }
        }

        // Layer 3: Iconic electric-blue vertical slot LED flare + crisp green POWER LED as the Wii pulls the disc inside!
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f + consoleShiftX.dp.toPx()
            val top = consoleTopY.dp.toPx()
            val cw = consoleW.dp.toPx()
            val ch = consoleH.dp.toPx()
            val slotTop = Offset(left + cw * 0.355f, top + ch * 0.198f)
            val slotBot = Offset(left + cw * 0.312f, top + ch * 0.742f)
            val glow = frame.ledGlow.coerceIn(0f, 1f)
            if (glow > 0.04f) {
                drawLine(
                    color = Color(0xFF39C6FF).copy(alpha = 0.32f * glow),
                    start = slotTop,
                    end = slotBot,
                    strokeWidth = 14.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFF8CE2FF).copy(alpha = 0.78f * glow),
                    start = slotTop,
                    end = slotBot,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawPhotoLedBloom(
                center = Offset(left + cw * 0.165f, top + ch * 0.198f),
                color = Color(0xFF34EB6E),
                glow = glow,
                radiusPx = 2.6.dp.toPx(),
                haloPx = 14.dp.toPx(),
            )
        }
    }
}

// =================================================================================================
// Real photos for the disc consoles (Evan-Amos, public domain, via Wikimedia Commons).
// =================================================================================================

/**
 * Where a top-loading console's lid sits on its photo, in photo pixels (the photo is 720 px
 * wide, [photoH] tall). The lid hinges along its back edge ([t]); the disc well sits under it.
 */
internal data class PhotoLidSpec(
    @DrawableRes val res: Int,
    val photoH: Float,
    val l: Float,
    val t: Float,
    val r: Float,
    val b: Float,
    val oval: Boolean,
    val corner: Float,
    val led: Offset,
)

internal fun photoLidFor(systemId: String): PhotoLidSpec? = when (systemId) {
    "saturn" -> PhotoLidSpec(R.drawable.console_saturn, 521f, 172f, 86f, 562f, 324f, false, 84f, Offset(165f, 298f))
    "segacd" -> PhotoLidSpec(R.drawable.console_segacd, 315f, 422f, 36f, 692f, 196f, false, 26f, Offset(422f, 251f))
    "dc", "dreamcast" -> PhotoLidSpec(R.drawable.console_dc, 578f, 133f, 96f, 575f, 368f, true, 0f, Offset(238f, 338f))
    else -> null
}

private fun lidShape(left: Float, top: Float, w: Float, h: Float, oval: Boolean, corner: Float): Path = Path().apply {
    if (oval) {
        addOval(Rect(left, top, left + w, top + h))
    } else {
        val cy = corner.coerceAtMost(h / 2f)
        addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(left, top, left + w, top + h), CornerRadius(corner.coerceAtMost(w / 2f), cy)))
    }
}

/**
 * The real lid, cut from the photo, swinging on its back hinge. Tipped back past upright it
 * stands behind the bay ([overBay] false draws only that); swinging shut it lies over the bay
 * ([overBay] true draws only that), so the disc passes between the two.
 */
private fun DrawScope.drawPhotoLid(photo: ImageBitmap, lid: PhotoLidSpec, left: Float, top: Float, s: Float, lidOpen: Float, overBay: Boolean) {
    val scaleBmp = photo.width / 720f
    val closedH = lid.b - lid.t
    val ext = hingedExtent(lidOpen, closedH, closedH * 0.62f)
    if ((ext >= 0f) != overBay) return
    val hingeY = top + lid.t * s
    val wl = left + lid.l * s
    val ww = (lid.r - lid.l) * s
    val src = IntOffset((lid.l * scaleBmp).roundToInt(), (lid.t * scaleBmp).roundToInt())
    val srcSize = IntSize(((lid.r - lid.l) * scaleBmp).roundToInt(), (closedH * scaleBmp).roundToInt())
    if (ext >= 0f) {
        val h = (ext * s).coerceAtLeast(1f)
        val shade = ((1f - ext / closedH) * 0.45f).coerceIn(0f, 0.45f)
        clipPath(lidShape(wl, hingeY, ww, h, lid.oval, (lid.corner * s).coerceAtMost(h / 2f))) {
            drawImage(
                image = photo,
                srcOffset = src,
                srcSize = srcSize,
                dstOffset = IntOffset(wl.roundToInt(), hingeY.roundToInt()),
                dstSize = IntSize(ww.roundToInt(), h.roundToInt().coerceAtLeast(1)),
                colorFilter = if (shade > 0.01f) ColorFilter.tint(Color.Black.copy(alpha = shade), BlendMode.SrcAtop) else null,
            )
        }
    } else {
        // Tipped past upright: the lid's underside shows above the hinge.
        val h = (-ext * s).coerceAtLeast(1f)
        val shape = lidShape(wl, hingeY - h, ww, h, lid.oval, (lid.corner * s).coerceAtMost(h / 2f))
        clipPath(shape) {
            drawImage(
                image = photo,
                srcOffset = src,
                srcSize = srcSize,
                dstOffset = IntOffset(wl.roundToInt(), (hingeY - h).roundToInt()),
                dstSize = IntSize(ww.roundToInt(), h.roundToInt().coerceAtLeast(1)),
                colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.62f), BlendMode.SrcAtop),
            )
        }
        drawPath(shape, Color.White.copy(alpha = 0.16f), style = Stroke(1.2.dp.toPx()))
        // The disc clamp on the underside.
        drawOval(Color(0xFF3E4452), Offset(wl + ww / 2f - 16.dp.toPx(), hingeY - h * 0.55f - 6.dp.toPx()), Size(32.dp.toPx(), 12.dp.toPx()))
    }
}

/** A top-loader from its photo: the real lid swings up on its hinge, the disc drops in, the lid shuts. */
@Composable
private fun PhotoTopLidStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    lid: PhotoLidSpec,
    modifier: Modifier = Modifier,
) {
    val photo = rememberConsolePhoto(lid.res)
    if (photo == null) {
        Box(modifier) { Canvas(Modifier.fillMaxSize()) { drawTopLidConsoleBack(hwSpec, frame); drawTopLidConsoleFront(hwSpec, frame) } }
        return
    }
    val consoleW = 322f
    val k = consoleW / 720f
    val consoleH = lid.photoH * k
    val consoleTopY = (334f - consoleH).coerceAtLeast(40f)
    // The well under the lid, a little inside the lid's edge.
    val bayCxPx = (lid.l + lid.r) / 2f
    val bayCyPx = (lid.t + lid.b) / 2f
    val bayRxDp = (lid.r - lid.l) / 2f * 0.84f * k
    val bayRyDp = (lid.b - lid.t) / 2f * 0.84f * k
    val bayCyDp = consoleTopY + bayCyPx * k
    val bayDxDp = (bayCxPx - 360f) * k
    val targetForeshorten = (bayRyDp / bayRxDp).coerceIn(0.40f, 0.70f)
    val discSizeDp = (bayRxDp * 2f * 0.92f) / 0.78f
    val endY = bayCyDp - discSizeDp * 0.48f
    val yDp = 4f + (endY - 4f) * frame.insertDepth
    val foreshortenY = (0.82f - frame.insertDepth * (0.82f - targetForeshorten)).coerceIn(targetForeshorten, 0.90f)
    val discAlpha = if (frame.lidOpen < 0.42f) (frame.lidOpen / 0.42f).coerceIn(0f, 1f) else 1f
    val wellShown = frame.lidOpen > 0.002f || frame.insertDepth > 0.002f

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val s = consoleW.dp.toPx() / 720f
            drawConsoleShadow(size.width * 0.5f, top + consoleH.dp.toPx() + 4.dp.toPx(), consoleW.dp.toPx() * 1.02f, 26.dp.toPx())
            drawPhotoCentered(photo, left, top, consoleW.dp.toPx(), consoleH.dp.toPx())
            if (wellShown) {
                // The open bay: a dark well where the lid was, with the spindle and laser rail.
                val wl = left + lid.l * s
                val wt = top + lid.t * s
                val ww = (lid.r - lid.l) * s
                val wh = (lid.b - lid.t) * s
                val shape = lidShape(wl, wt, ww, wh, lid.oval, lid.corner * s)
                val cx = wl + ww / 2f
                val cy = wt + wh / 2f
                drawPath(shape, Brush.radialGradient(0f to Color(0xFF2A2D36), 0.7f to Color(0xFF15171D), 1f to Color(0xFF07080B), center = Offset(cx, cy), radius = ww / 2f))
                drawPath(shape, Color.Black.copy(alpha = 0.55f), style = Stroke(3.dp.toPx()))
                drawOval(Color.White.copy(alpha = 0.10f), Offset(cx - bayRxDp.dp.toPx(), cy - bayRyDp.dp.toPx()), Size(bayRxDp.dp.toPx() * 2f, bayRyDp.dp.toPx() * 2f), style = Stroke(1.2.dp.toPx()))
                drawLine(Color(0xFF3B404E), Offset(cx + 10.dp.toPx(), cy + 4.dp.toPx()), Offset(cx + bayRxDp.dp.toPx() * 0.62f, cy + bayRyDp.dp.toPx() * 0.56f), 5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color(0xFF4BA3FF).copy(alpha = 0.7f), 2.8.dp.toPx(), Offset(cx + bayRxDp.dp.toPx() * 0.34f, cy + bayRyDp.dp.toPx() * 0.28f))
                drawOval(Color(0xFF383C46), Offset(cx - 14.dp.toPx(), cy - 7.dp.toPx()), Size(28.dp.toPx(), 14.dp.toPx()))
                drawOval(Color(0xFFB5BCC9), Offset(cx - 6.dp.toPx(), cy - 3.5.dp.toPx()), Size(12.dp.toPx(), 7.dp.toPx()))
                drawPhotoLid(photo, lid, left, top, s, frame.lidOpen, overBay = false)
                if (frame.insertDepth > 0.05f) {
                    val rx = bayRxDp.dp.toPx() * (1.06f - frame.insertDepth * 0.14f)
                    val ry = bayRyDp.dp.toPx() * (1.06f - frame.insertDepth * 0.14f)
                    val a = 0.14f + frame.insertDepth * 0.24f
                    drawOval(
                        brush = Brush.radialGradient(0f to Color.Black.copy(alpha = a), 1f to Color.Transparent, center = Offset(cx, cy + 3.dp.toPx()), radius = rx.coerceAtLeast(1f)),
                        topLeft = Offset(cx - rx, cy - ry + 3.dp.toPx()),
                        size = Size(rx * 2f, ry * 2f),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(discSizeDp.dp)
                .offset(x = bayDxDp.dp, y = yDp.dp)
                .graphicsLayer {
                    scaleX = 0.98f
                    scaleY = 0.98f * foreshortenY
                    alpha = discAlpha
                },
            contentAlignment = Alignment.Center,
        ) {
            Physical3dStageCanvas(
                subject = PhysicalViewerSubject.GAME_MEDIA,
                spec = spec,
                textures = textures,
                boxAspect = 1.0f,
                yawDeg = 0f,
                pitchDeg = 0f,
                floorShadow = false,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = frame.discSpinDeg },
            )
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val s = consoleW.dp.toPx() / 720f
            val cx = left + bayCxPx * s
            val cy = top + bayCyPx * s
            if (frame.insertDepth > 0.86f && frame.lidOpen > 0.35f) {
                val hub = ((frame.insertDepth - 0.86f) / 0.14f).coerceIn(0f, 1f) * discAlpha
                drawOval(Color(0xFF1E2128).copy(alpha = 0.92f * hub), Offset(cx - 8.dp.toPx(), cy - 5.dp.toPx()), Size(16.dp.toPx(), 10.dp.toPx()))
                drawOval(Color(0xFFD5DCE6).copy(alpha = 0.95f * hub), Offset(cx - 5.dp.toPx(), cy - 3.dp.toPx()), Size(10.dp.toPx(), 6.dp.toPx()))
            }
            if (wellShown) drawPhotoLid(photo, lid, left, top, s, frame.lidOpen, overBay = true)
            drawPhotoLedBloom(Offset(left + lid.led.x * s, top + lid.led.y * s), hwSpec.ledColor, frame.ledGlow, 3.5.dp.toPx(), 20.dp.toPx())
        }
    }
}

/** The fat PS2 (3D model render): the tray slides out of the real front, takes the disc, and pulls it in. */
@Composable
private fun PhotoPs2TrayStage(
    spec: PhysicalMediaSpec,
    hwSpec: ConsoleHardwareSpec,
    textures: ResolvedPhysicalTextures,
    frame: ConsoleInsertionFrame,
    modifier: Modifier = Modifier,
) {
    val photo = rememberConsolePhoto(R.drawable.console_ps2)
    if (photo == null) {
        Ps2SlideTrayInsertionStage(spec, hwSpec, textures, frame, modifier)
        return
    }
    val consoleW = 330f
    val k = consoleW / 720f
    val consoleH = 427f * k
    val consoleTopY = 150f
    // The tray's mouth along the front (render px, projected from the model) and its 12 cm slide
    // out toward the viewer.
    val a = Offset(248f, 258f)
    val b = Offset(501f, 344f)
    val outDir = Offset(-148f, 152f)
    val out = frame.trayOut.coerceIn(0f, 1f)
    val trayCenterPx = Offset((a.x + b.x) / 2f + outDir.x * out * 0.55f, (a.y + b.y) / 2f + outDir.y * out * 0.55f)
    val discSizeDp = 150f
    val seatedTopY = consoleTopY + trayCenterPx.y * k - discSizeDp * 0.48f
    val yDp = -30f + (seatedTopY + 30f) * frame.insertDepth
    val xDp = (trayCenterPx.x - 360f) * k
    val foreshortenY = (0.80f - frame.insertDepth * 0.38f).coerceIn(0.42f, 0.88f)
    val discAlpha = (out * 1.4f).coerceIn(0f, 1f)

    // Everything on the tray is cut off along the mouth, so it vanishes into the console.
    fun DrawScope.frontOfMouth(): Path {
        val left = (size.width - consoleW.dp.toPx()) * 0.5f
        val top = consoleTopY.dp.toPx()
        val s = consoleW.dp.toPx() / 720f
        fun p(o: Offset) = Offset(left + o.x * s, top + o.y * s)
        val pa = p(a)
        val pb = p(b)
        val far = Offset(outDir.x * 6f * s, outDir.y * 6f * s)
        val along = Offset((pb.x - pa.x) * 2f, (pb.y - pa.y) * 2f)
        return Path().apply {
            moveTo(pa.x - along.x, pa.y - along.y)
            lineTo(pb.x + along.x, pb.y + along.y)
            lineTo(pb.x + along.x + far.x, pb.y + along.y + far.y)
            lineTo(pa.x - along.x + far.x, pa.y - along.y + far.y)
            close()
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val s = consoleW.dp.toPx() / 720f
            drawConsoleShadow(size.width * 0.5f, top + consoleH.dp.toPx() + 2.dp.toPx(), consoleW.dp.toPx() * 1.02f, 26.dp.toPx())
            drawPhotoCentered(photo, left, top, consoleW.dp.toPx(), consoleH.dp.toPx())
            if (out > 0.01f) {
                fun p(o: Offset) = Offset(left + o.x * s, top + o.y * s)
                val d = Offset(outDir.x * out, outDir.y * out)
                val pa = p(a)
                val pb = p(b)
                val pc = p(b + d)
                val pd = p(a + d)
                clipPath(frontOfMouth()) {
                    val tray = Path().apply { moveTo(pa.x, pa.y); lineTo(pb.x, pb.y); lineTo(pc.x, pc.y); lineTo(pd.x, pd.y); close() }
                    drawPath(tray, Brush.linearGradient(0f to Color(0xFF111216), 1f to Color(0xFF2A2C33), start = pa, end = pd))
                    drawPath(tray, Color.White.copy(alpha = 0.14f), style = Stroke(1.dp.toPx()))
                    // Disc recess on the tray.
                    val cc = p(trayCenterPx)
                    val rx = discSizeDp.dp.toPx() * 0.40f
                    drawOval(Color(0xFF0B0C10), Offset(cc.x - rx, cc.y - rx * 0.44f), Size(rx * 2f, rx * 0.88f))
                    drawOval(Color.White.copy(alpha = 0.10f), Offset(cc.x - rx, cc.y - rx * 0.44f), Size(rx * 2f, rx * 0.88f), style = Stroke(1.dp.toPx()))
                    // Tray front lip.
                    drawLine(Color(0xFF34363E), pd, pc, 7.dp.toPx() * out.coerceAtLeast(0.3f), cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.2f), pd, pc, 1.dp.toPx())
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent { if (frame.seated) clipPath(frontOfMouth()) { this@drawWithContent.drawContent() } else drawContent() },
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .size(discSizeDp.dp)
                    .offset(x = xDp.dp, y = yDp.dp)
                    .graphicsLayer {
                        scaleX = 0.94f
                        scaleY = 0.94f * foreshortenY
                        alpha = discAlpha
                    },
                contentAlignment = Alignment.Center,
            ) {
                Physical3dStageCanvas(
                    subject = PhysicalViewerSubject.GAME_MEDIA,
                    spec = spec,
                    textures = textures,
                    boxAspect = 1.0f,
                    yawDeg = 0f,
                    pitchDeg = 0f,
                    floorShadow = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = frame.discSpinDeg },
                )
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val left = (size.width - consoleW.dp.toPx()) * 0.5f
            val top = consoleTopY.dp.toPx()
            val s = consoleW.dp.toPx() / 720f
            // Power light beside the reset button.
            drawPhotoLedBloom(Offset(left + 523f * s, top + 341f * s), Color(0xFF2EE86C), frame.ledGlow, 3.dp.toPx(), 18.dp.toPx())
        }
    }
}
