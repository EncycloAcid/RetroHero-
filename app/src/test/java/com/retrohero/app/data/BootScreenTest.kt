package com.retrohero.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BootScreenTest {
    private fun with(vararg files: String): (String) -> Boolean = { it in files }

    @Test fun ps2TurnsOffFastBoot() {
        assertEquals("disabled", BootScreen.options("pcsx2", with())["pcsx2_fastboot"])
    }

    @Test fun dsNativeBootOnlyWithAllSystemFiles() {
        assertTrue(BootScreen.options("melondsds", with("bios7.bin", "bios9.bin")).isEmpty())
        val o = BootScreen.options("melondsds", with("bios7.bin", "bios9.bin", "firmware.bin"))
        assertEquals("native", o["melonds_boot_mode"])
        assertEquals("native", o["melonds_sysfile_mode"])
    }

    @Test fun ps1LogoNeedsARealBios() {
        assertTrue(BootScreen.options("pcsx_rearmed", with()).isEmpty())
        assertEquals("enabled", BootScreen.options("pcsx_rearmed", with("scph5501.bin"))["pcsx_rearmed_show_bios_bootlogo"])
    }

    @Test fun dreamcastUsesRealBiosOnlyWhenInstalled() {
        assertTrue(BootScreen.options("flycast", with()).isEmpty())
        assertEquals("disabled", BootScreen.options("flycast", with("dc/dc_boot.bin"))["reicast_hle_bios"])
    }

    @Test fun overridesBeatSpeedDefaults() {
        // Boot options are applied after CoreTuning, so they must flip the skip-boot defaults.
        for (core in listOf("pcsx2", "melondsds")) {
            val tuned = CoreTuning.defaultsFor(core)
            val boot = BootScreen.options(core, with("bios7.bin", "bios9.bin", "firmware.bin"))
            assertTrue(boot.any { (k, v) -> tuned[k] != null && tuned[k] != v })
        }
    }

    @Test fun unsupportedCoreIsUntouched() {
        assertTrue(BootScreen.options("snes9x", with("anything")).isEmpty())
        BootScreen.supportedCores.forEach { assertTrue(it, BootScreen.options(it, { true }, gameCubeIplReady = true).isNotEmpty()) }
    }
}
