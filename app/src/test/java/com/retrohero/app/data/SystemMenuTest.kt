package com.retrohero.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SystemMenuTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun everyPlanPointsAtARealSystemAndCore() {
        for (plan in SystemMenu.plans) {
            val system = Systems.get(plan.systemId)
            assertNotNull(plan.systemId, system)
            plan.cores.forEach { id -> assertTrue("$id on ${plan.systemId}", system!!.cores.any { it.id == id }) }
            assertTrue(plan.needs.isNotEmpty())
        }
        assertNull(SystemMenu.planFor("gc"))
        assertNotNull(SystemMenu.unsupportedReason("gc"))
    }

    @Test fun dsNeedsAllThreeFilesAndUsesTheChosenCoreOnlyIfItCan() {
        val ds = SystemMenu.planFor("nds")!!
        assertEquals(3, SystemMenu.missing(ds) { false }.size)
        assertEquals(listOf(listOf("firmware.bin")), SystemMenu.missing(ds) { it != "firmware.bin" })
        assertEquals("melondsds", SystemMenu.coreFor(ds, "desmume"))
        val saturn = SystemMenu.planFor("saturn")!!
        assertEquals("mednafen_saturn", SystemMenu.coreFor(saturn, "mednafen_saturn"))
        assertTrue(saturn.experimental && !ds.experimental)
    }

    @Test fun contentMatchesEachRoute() {
        val system = tmp.newFolder("system"); val work = tmp.newFolder("work")
        val marker = SystemMenu.content(SystemMenu.planFor("nds")!!, system, work)
        assertTrue(marker.name.endsWith(SystemMenu.NO_CONTENT_SUFFIX))

        java.io.File(system, "bios_CD_E.bin").writeBytes(ByteArray(16))
        assertEquals("bios_CD_E.bin", SystemMenu.content(SystemMenu.planFor("segacd")!!, system, work).name)

        val cue = SystemMenu.content(SystemMenu.planFor("psx")!!, system, work)
        assertEquals("cue", cue.extension)
        assertTrue(cue.readText().contains("TRACK 01 AUDIO"))
        val bin = java.io.File(work, "blank-audio-cd.bin")
        assertEquals(SystemMenu.BLANK_SECTORS.toLong() * SystemMenu.SECTOR, bin.length())
    }

    @Test fun menuGameStaysApartFromRealGames() {
        val game = SystemMenu.menuGame(Systems.get("psx")!!, java.io.File("x.cue"))
        assertTrue(SystemMenu.isMenuGame(game.id))
        assertTrue(game.isLocal)
        assertEquals("psx", game.systemId)
        assertFalse(SystemMenu.isMenuGame("content://foo"))
    }
}
