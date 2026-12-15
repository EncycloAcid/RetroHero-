package com.retrohero.app.data

import androidx.test.core.app.ApplicationProvider
import com.retrohero.app.RetroHeroApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameCubeIplTest {
    @get:Rule val tmp = TemporaryFolder()
    private val app = ApplicationProvider.getApplicationContext<RetroHeroApp>()

    /** A 2 MiB stand-in whose last four bytes are chosen so its CRC32 equals [target]. */
    private fun fakeIpl(target: Long, fill: Byte): ByteArray {
        val table = IntArray(256) { i -> var c = i; repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }; c }
        val inv = IntArray(256).also { inv -> table.forEachIndexed { i, t -> inv[t ushr 24] = i } }
        val data = ByteArray(GameCubeIpl.SIZE.toInt()) { fill }
        val body = CRC32().apply { update(data, 0, data.size - 4) }.value
        var reg = (target xor 0xFFFFFFFFL).toInt()
        repeat(4) { val idx = inv[reg ushr 24]; reg = ((reg xor table[idx]) shl 8) or idx }
        val patch = reg xor (body xor 0xFFFFFFFFL).toInt()
        for (i in 0 until 4) data[data.size - 4 + i] = (patch ushr (8 * i)).toByte()
        assertEquals(target, CRC32().apply { update(data) }.value)
        return data
    }

    private fun disc(name: String, id: String, prefix: ByteArray = ByteArray(0)): File {
        val header = ByteArray(0x440)
        id.toByteArray().copyInto(header)
        byteArrayOf(0xC2.toByte(), 0x33, 0x9F.toByte(), 0x3D).copyInto(header, 0x1C)
        return tmp.newFile(name).apply { writeBytes(prefix + header) }
    }

    @Test fun regionComesFromTheDiscHeader() {
        assertEquals("USA", GameCubeIpl.regionDir(disc("a.iso", "GALE01")))
        assertEquals("JAP", GameCubeIpl.regionDir(disc("b.gcm", "GALJ01")))
        assertEquals("EUR", GameCubeIpl.regionDir(disc("c (USA).iso", "GALP01")))
        val rvz = ByteArray(0x58).also { "RVZ\u0001".toByteArray(Charsets.ISO_8859_1).copyInto(it) }
        assertEquals("USA", GameCubeIpl.regionDir(disc("d.rvz", "GM4E01", rvz)))
    }

    @Test fun fileNameIsTheFallback() {
        val gcz = tmp.newFile("Zelda (Europe).gcz").apply { writeBytes(byteArrayOf(0x01, 0xC0.toByte(), 0x0B, 0xB1.toByte()) + ByteArray(200)) }
        assertEquals("EUR", GameCubeIpl.regionDir(gcz))
        assertNull(GameCubeIpl.regionDir(tmp.newFile("homebrew.dol").apply { writeBytes(ByteArray(200)) }))
    }

    @Test fun packIplIsRecognisedByChecksumAndPlacedForDolphin() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((path, data) in listOf(
                "BIOS/gc/USA/IPL.bin" to fakeIpl(0x6DAC1F2AL, 1),
                "BIOS/gc/EUR/IPL.bin" to fakeIpl(0x4F319F43L, 2),
                "BIOS/gc/bad/IPL.bin" to ByteArray(GameCubeIpl.SIZE.toInt()) { 3 },
            )) { z.putNextEntry(ZipEntry(path)); z.write(data); z.closeEntry() }
        }
        val report = app.bios.installPack(out.toByteArray().inputStream())
        assertEquals(setOf(GameCubeIpl.NTSC_FILE, GameCubeIpl.PAL_FILE), report.installed.map { it.name }.toSet())
        assertTrue(report.installed.all { it.verified })

        val system = File(app.filesDir, "system")
        val saves = File(app.filesDir, "saves")
        for (dir in listOf("USA", "JAP", "EUR")) assertTrue(dir, File(saves, "User/GC/$dir/IPL.bin").exists())
        assertTrue(GameCubeIpl.readyFor(disc("e.iso", "GALJ01"), system, saves))

        app.bios.delete(GameCubeIpl.PAL_FILE)
        assertFalse(File(saves, "User/GC/EUR/IPL.bin").exists())
        assertFalse(GameCubeIpl.readyFor(disc("f.iso", "GALP01"), system, saves))
        assertTrue(GameCubeIpl.readyFor(disc("g.iso", "GALE01"), system, saves))
    }

    @Test fun dolphinBootIsOnlyTurnedOnWhenTheRegionHasAnIpl() {
        assertTrue(BootScreen.options("dolphin", { true }).isEmpty())
        assertEquals("disabled", BootScreen.options("dolphin", { false }, gameCubeIplReady = true)["dolphin_skip_gc_bios"])
        assertEquals("disabled", BootScreen.options("yabasanshiro", { false })["yabasanshiro_force_hle_bios"])
    }
}
