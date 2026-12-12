package com.retrohero.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsoleEditionsTest {
    private fun game(id: String, system: String) = Game(id, "$id.bin", system, "tree", "doc", 1L)

    @Test fun aliasesShareOneConsole() {
        assertEquals("genesis", ConsoleEditions.consoleOf("megadrive"))
        assertEquals("psx", ConsoleEditions.consoleOf("PS1"))
        assertEquals("pce", ConsoleEditions.consoleOf("tg16"))
        assertEquals("snes", ConsoleEditions.consoleOf("snes"))
    }

    @Test fun everyConsoleStartsWithOneStockEdition() {
        for (c in listOf("ps2", "n64", "gc", "vb", "lynx", "unknown")) {
            val list = ConsoleEditions.editionsFor(c)
            assertEquals(c, 1, list.count { it.isStock })
            assertTrue(c, list.first().isStock)
            assertTrue(c, list.size >= 3)
            assertEquals(c, list.size, list.map { it.id }.toSet().size)
        }
    }

    @Test fun ps2AquaTranslucentIsTheLongUnlock() {
        val aqua = ConsoleEditions.editionsFor("ps2").first { it.translucent }
        assertEquals(EditionRarity.LEGENDARY, aqua.rarity)
        assertFalse(ConsoleEditions.isUnlocked(aqua, aqua.unlockSeconds - 1))
        assertTrue(ConsoleEditions.isUnlocked(aqua, aqua.unlockSeconds))
        assertEquals(aqua, ConsoleEditions.find(aqua.id))
    }

    @Test fun playTimeAddsUpAcrossAliases() {
        val games = listOf(game("a", "md"), game("b", "genesis"), game("c", "snes"), game("d", "n64"))
        val stats = mapOf(
            "a" to PlayStat(3600, 1, 0),
            "b" to PlayStat(1800, 1, 0),
            "c" to PlayStat(0, 0, 0),
        )
        val secs = ConsoleEditions.secondsByConsole(games, stats)
        assertEquals(5400L, secs["genesis"])
        assertFalse(secs.containsKey("snes"))
        assertFalse(secs.containsKey("n64"))
    }

    @Test fun unlockedIdsGrowWithPlayTime() {
        val none = ConsoleEditions.unlockedIds(mapOf("ps2" to 0L))
        assertTrue(none.isEmpty())
        val all = ConsoleEditions.unlockedIds(mapOf("ps2" to 10_000L * 3600))
        assertEquals(ConsoleEditions.editionsFor("ps2").count { !it.isStock }, all.size)
    }
}
