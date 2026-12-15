package com.retrohero.app.data

/**
 * "Real boot screen": core options that make each emulator run the console's own start-up
 * sequence (PlayStation logo, Nintendo DS health screen, GBA chime, SEGA TMSS screen…) from the
 * BIOS files the user installed, instead of jumping straight into the game.
 *
 * Nothing here is bundled: every logo and sound comes from the user's own BIOS dumps. Where a
 * core can't start without the file once its boot option is flipped, the override is only used
 * when that file is installed, so turning the switch on never stops a game from launching.
 *
 * Option names come from each core's libretro option definitions.
 */
object BootScreen {

    private val PS1_BIOS = listOf("scph5501.bin", "scph5500.bin", "scph5502.bin", "scph1001.bin", "scph7001.bin", "scph101.bin")
    private val DS_FILES = listOf("bios7.bin", "bios9.bin", "firmware.bin")

    /**
     * Overrides for [coreId]. [has] says whether a file exists in the system folder.
     * Applied after the app's speed defaults and before the user's own per-core option edits.
     */
    fun options(coreId: String, has: (String) -> Boolean, gameCubeIplReady: Boolean = false): Map<String, String> = when (coreId) {
        // PlayStation 2: LRPS2 needs a BIOS to run at all; fast boot skips the PS2 towers intro.
        "pcsx2" -> mapOf("pcsx2_fastboot" to "disabled")
        // PlayStation: PCSX ReARMed falls back to its HLE BIOS when none is installed.
        "pcsx_rearmed" -> if (PS1_BIOS.any(has)) mapOf("pcsx_rearmed_show_bios_bootlogo" to "enabled") else emptyMap()
        "mednafen_psx_hw", "mednafen_psx" -> mapOf("beetle_psx_hw_skip_bios" to "disabled", "beetle_psx_skip_bios" to "disabled")
        // Nintendo DS: native boot needs all three of the real system files.
        "melondsds" -> if (DS_FILES.all(has)) mapOf("melonds_sysfile_mode" to "native", "melonds_boot_mode" to "native") else emptyMap()
        "melonds" -> if (DS_FILES.all(has)) mapOf("melonds_boot_directly" to "disabled") else emptyMap()
        // Game Boy Advance (and GB/GBC through mGBA): the BIOS plays when found unless skipped.
        "mgba" -> mapOf("mgba_use_bios" to "ON", "mgba_skip_bios" to "OFF")
        "gpsp" -> if (has("gba_bios.bin")) mapOf("gpsp_bios" to "official", "gpsp_boot_mode" to "bios") else emptyMap()
        // Game Boy / Game Boy Color: needs gb_bios.bin / gbc_bios.bin, ignored when missing.
        "gambatte" -> mapOf("gambatte_gb_bootloader" to "enabled")
        // Genesis TMSS "PRODUCED BY OR UNDER LICENSE FROM SEGA", Master System / Game Gear boot ROMs.
        "genesis_plus_gx", "genesis_plus_gx_wide" -> mapOf(
            "genesis_plus_gx_bios" to "enabled",
            "genesis_plus_gx_wide_bios" to "enabled",
        )
        // Dreamcast: the swirl only plays from a real dc_boot.bin, not the HLE BIOS.
        "flycast" -> if (has("dc_boot.bin") || has("dc/dc_boot.bin")) mapOf("reicast_hle_bios" to "disabled") else emptyMap()
        // GameCube: Dolphin won't start a disc at all when this is off and the game's region has no
        // IPL, so the caller checks the disc region against the installed dumps (GameCubeIpl).
        "dolphin" -> if (gameCubeIplReady) mapOf("dolphin_skip_gc_bios" to "disabled") else emptyMap()
        // Saturn: YabaSanshiro, Beetle Saturn and Ymir always run the real BIOS, Saturn logo and
        // all; only YabaSanshiro's debug HLE BIOS (which skips it) needs turning off.
        "yabasanshiro" -> mapOf("yabasanshiro_force_hle_bios" to "disabled")
        else -> emptyMap()
    }

    /** Core ids that get a boot screen from this switch, for the settings explanation and tests. */
    val supportedCores: Set<String> = setOf(
        "pcsx2", "pcsx_rearmed", "mednafen_psx_hw", "mednafen_psx", "melondsds", "melonds",
        "mgba", "gpsp", "gambatte", "genesis_plus_gx", "genesis_plus_gx_wide", "flycast",
        "dolphin", "yabasanshiro",
    )
}
