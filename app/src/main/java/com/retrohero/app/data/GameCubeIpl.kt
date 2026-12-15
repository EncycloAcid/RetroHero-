package com.retrohero.app.data

import java.io.File
import java.io.RandomAccessFile
import java.util.zip.CRC32

/**
 * GameCube IPL (BIOS) support for Dolphin.
 *
 * Every region's dump is called IPL.bin, so a dump is recognised by its CRC32 (Dolphin's list of
 * good Redump dumps) and kept in the system folder as gc-ntsc-ipl.bin or gc-pal-ipl.bin. Dolphin
 * reads it from `<saves>/User/GC/<USA|JAP|EUR>/IPL.bin`, picking the folder by the disc's region,
 * and refuses to start a game when "skip BIOS" is off and that folder has no IPL. So the boot
 * screen is only turned on for a game whose region has a matching dump.
 */
object GameCubeIpl {
    const val NTSC_FILE = "gc-ntsc-ipl.bin"
    const val PAL_FILE = "gc-pal-ipl.bin"

    /** Official IPLs are 2 MiB. */
    const val SIZE = 2L * 1024 * 1024

    // CRC32s from Dolphin's Core/Boot/Boot.cpp (obtained there from Redump).
    private val NTSC = setOf(
        0x6DAC1F2AL, // NTSC Revision 1.0 (DOL-001 USA/JPN)
        0xD5E6FEEAL, // NTSC Revision 1.1
        0xD235E3F9L, // NTSC Revision 1.2 (DOL-001)
        0x86573808L, // NTSC Revision 1.2 (DOL-101)
        0x667D0B64L, // MPAL Revision 1.1 (Brazil, an NTSC system)
    )
    private val PAL = setOf(
        0x4F319F43L, // PAL Revision 1.0
        0xAD1B7F16L, // PAL Revision 1.2
    )

    /** NTSC IPLs are shared by US and Japanese consoles, so they serve both folders. */
    private fun dirsFor(file: String): List<String> = if (file == NTSC_FILE) listOf("USA", "JAP") else listOf("EUR")

    /** The system-folder name for a dump with this CRC32, or null when it isn't a known good IPL. */
    fun fileForCrc(crc: Long): String? = when (crc) {
        in NTSC -> NTSC_FILE
        in PAL -> PAL_FILE
        else -> null
    }

    fun crc32(file: File): Long = CRC32().apply {
        file.inputStream().buffered().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                update(buf, 0, n)
            }
        }
    }.value

    fun isKnownDump(file: File): Boolean = file.length() == SIZE && fileForCrc(crc32(file)) != null

    private fun iplPath(saves: File, regionDir: String) = File(saves, "User/GC/$regionDir/IPL.bin")

    /** Copies installed dumps to where Dolphin looks for them. Cheap when already in place. */
    fun sync(system: File, saves: File) {
        for (name in listOf(NTSC_FILE, PAL_FILE)) {
            val src = File(system, name)
            for (dir in dirsFor(name)) {
                val dest = iplPath(saves, dir)
                if (!src.exists()) continue
                if (dest.exists() && dest.length() == src.length() && dest.lastModified() >= src.lastModified()) continue
                runCatching { src.copyTo(dest, overwrite = true) }
            }
        }
    }

    /** Removes Dolphin's copies of an IPL that was deleted from the BIOS page. */
    fun removeCopies(name: String, saves: File) {
        if (name != NTSC_FILE && name != PAL_FILE) return
        dirsFor(name).forEach { iplPath(saves, it).delete() }
    }

    /** True when a dump for [rom]'s region is installed where Dolphin will find it. */
    fun readyFor(rom: File, system: File, saves: File): Boolean {
        val dir = regionDir(rom) ?: return false
        sync(system, saves)
        return iplPath(saves, dir).exists()
    }

    /**
     * Dolphin's IPL folder (USA, JAP or EUR) for a GameCube disc image, from the game ID in its
     * header (plain ISO/GCM, CISO, RVZ and WIA), or from a "(USA)"-style file name tag.
     */
    fun regionDir(rom: File): String? {
        val id = runCatching { gameId(rom) }.getOrNull()
        if (id != null) return regionForCountry(id[3])
        val name = rom.name
        return when {
            Regex("""\((USA|Canada|Brazil)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> "USA"
            Regex("""\((Japan|Korea)\b""", RegexOption.IGNORE_CASE).containsMatchIn(name) -> "JAP"
            Regex("""\((Europe|Germany|France|Spain|Italy|UK|Australia|Netherlands|Sweden)\b""", RegexOption.IGNORE_CASE)
                .containsMatchIn(name) -> "EUR"
            else -> null
        }
    }

    /** Disc country code (fourth game ID character) to Dolphin's IPL folder. */
    fun regionForCountry(c: Char): String = when (c) {
        'E', 'N' -> "USA"
        'J', 'K', 'W' -> "JAP"
        else -> "EUR"
    }

    private fun gameId(rom: File): String? = RandomAccessFile(rom, "r").use { f ->
        val magic = ByteArray(4)
        if (f.length() < 0x60) return null
        f.readFully(magic)
        val m = String(magic, Charsets.ISO_8859_1)
        val offset = when {
            m == "RVZ\u0001" || m == "WIA\u0001" -> 0x58L // disc header copy inside the WIA/RVZ header
            m == "CISO" -> 0x8000L // block map, then the disc starts
            magic.contentEquals(byteArrayOf(0x01, 0xC0.toByte(), 0x0B, 0xB1.toByte())) -> return null // GCZ: compressed
            else -> 0L
        }
        if (f.length() < offset + 0x20) return null
        val header = ByteArray(0x20)
        f.seek(offset)
        f.readFully(header)
        // GameCube discs carry the magic word 0xC2339F3D at 0x1C of the disc header.
        val magicWord = byteArrayOf(0xC2.toByte(), 0x33, 0x9F.toByte(), 0x3D)
        if (!header.copyOfRange(0x1C, 0x20).contentEquals(magicWord)) return null
        val s = String(header, 0, 6, Charsets.ISO_8859_1)
        if (!s.all { it.isDigit() || it in 'A'..'Z' }) return null
        s
    }
}
