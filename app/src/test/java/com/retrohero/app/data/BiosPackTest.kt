package com.retrohero.app.data

import androidx.test.core.app.ApplicationProvider
import com.retrohero.app.RetroHeroApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BiosPackTest {
    private val app = ApplicationProvider.getApplicationContext<RetroHeroApp>()

    private fun zip(vararg files: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            files.forEach { (name, data) -> z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry() }
        }
        return out.toByteArray()
    }

    @Test
    fun packWithFoldersAndNestedZipsInstallsOnlyKnownBios() {
        val inner = zip("gba/gba_bios.bin" to ByteArray(16384) { 7 })
        val pack = zip(
            "RomM BIOS Pack/psx/scph5501.bin" to ByteArray(512 * 1024) { 1 },
            "RomM BIOS Pack/nds/firmware.bin" to ByteArray(256 * 1024) { 2 },
            "RomM BIOS Pack/more/extra.zip" to inner,
            "RomM BIOS Pack/readme.txt" to "hello".toByteArray(),
            "RomM BIOS Pack/unknown/mystery.bin" to ByteArray(1024) { 3 },
        )
        val report = app.bios.installPack(pack.inputStream())
        val names = report.installed.map { it.name }.toSet()
        assertEquals(setOf("scph5501.bin", "firmware.bin", "gba_bios.bin"), names)
        val system = File(app.filesDir, "system")
        assertTrue(File(system, "gba_bios.bin").exists())
        assertFalse(File(system, "mystery.bin").exists())
        assertFalse(File(system, "readme.txt").exists())

        // The same pack again: nothing new, everything already there.
        val again = app.bios.installPack(pack.inputStream())
        assertTrue(again.installed.isEmpty())
        assertEquals(3, again.alreadyInstalled)
    }

    @Test
    fun nameOnlyMatchNeverReplacesAnInstalledFile() {
        val system = File(app.filesDir, "system")
        File(system, "scph5501.bin").writeBytes(ByteArray(1000) { 9 })
        val report = app.bios.installPack(zip("psx/scph5501.bin" to ByteArray(1000) { 4 }).inputStream())
        assertTrue(report.installed.isEmpty())
        assertEquals(9, File(system, "scph5501.bin").readBytes()[0].toInt())
    }
}
