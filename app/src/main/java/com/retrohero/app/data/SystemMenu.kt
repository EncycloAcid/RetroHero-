package com.retrohero.app.data

import java.io.File

/**
 * Powering a console on with no game in it, so it lands on its own menu: the DS menu,
 * the PlayStation memory card / CD player screen, the Dreamcast clock and VMU screen, and so on.
 *
 * Each console gets there a different way, because cores differ in what they accept:
 * - [Kind.NO_CONTENT]: the core boots its BIOS when it's given no game at all.
 * - [Kind.BIOS_AS_ROM]: the BIOS itself is loaded like a cartridge (Sega CD, PC Engine CD).
 * - [Kind.BLANK_AUDIO_CD]: a silent one-track audio CD is put in; the BIOS sees music, not a game,
 *   and stays on its menu (the CD player), just like the real machine.
 *
 * Every route needs the user's own BIOS files. None are downloaded.
 */
object SystemMenu {
    enum class Kind { NO_CONTENT, BIOS_AS_ROM, BLANK_AUDIO_CD }

    data class Plan(
        val systemId: String,
        /** Cores that can do it, best first. The user's chosen core wins if it's in the list. */
        val cores: List<String>,
        val kind: Kind,
        /** BIOS groups, all needed: each inner list is "any one of these" (paths under system/). */
        val needs: List<List<String>>,
        /** What the user will see. */
        val label: String,
        /** Not confirmed against the core's source; it may refuse or show a black screen. */
        val experimental: Boolean = false,
        /** Core options forcing the real BIOS and its full boot. */
        val options: Map<String, String> = emptyMap(),
    )

    /** File name ending that tells the native side to load no game at all. */
    const val NO_CONTENT_SUFFIX = ".rhmenu"

    private val PS1 = listOf("scph5501.bin", "scph5500.bin", "scph5502.bin", "scph1001.bin", "scph7001.bin", "scph101.bin")
    private val PS2 = listOf("pcsx2/bios/scph39001.bin", "pcsx2/bios/scph70012.bin", "pcsx2/bios/scph50004.bin")

    val plans: List<Plan> = listOf(
        Plan(
            "nds", listOf("melondsds"), Kind.NO_CONTENT,
            listOf(listOf("bios7.bin"), listOf("bios9.bin"), listOf("firmware.bin")),
            "DS menu",
            options = mapOf("melonds_sysfile_mode" to "native", "melonds_boot_mode" to "native"),
        ),
        Plan(
            "psx", listOf("pcsx_rearmed"), Kind.BLANK_AUDIO_CD,
            listOf(PS1),
            "Memory card & CD player menu",
            options = mapOf("pcsx_rearmed_show_bios_bootlogo" to "enabled"),
        ),
        Plan(
            "dreamcast", listOf("flycast"), Kind.NO_CONTENT,
            listOf(listOf("dc/dc_boot.bin", "dc_boot.bin")),
            "Dreamcast menu",
            options = mapOf("reicast_hle_bios" to "disabled"),
        ),
        Plan(
            "segacd", listOf("genesis_plus_gx"), Kind.BIOS_AS_ROM,
            listOf(listOf("bios_CD_U.bin", "bios_CD_E.bin", "bios_CD_J.bin")),
            "Sega CD menu",
        ),
        Plan(
            "pcecd", listOf("mednafen_pce_fast"), Kind.BIOS_AS_ROM,
            listOf(listOf("syscard3.pce")),
            "System Card screen",
        ),
        Plan(
            "3do", listOf("opera"), Kind.NO_CONTENT,
            listOf(listOf("panafz10.bin")),
            "3DO start screen",
        ),
        Plan(
            "saturn", listOf("yabasanshiro", "mednafen_saturn"), Kind.BLANK_AUDIO_CD,
            listOf(listOf("mpr-17933.bin", "sega_101.bin")),
            "Saturn CD player menu",
            experimental = true,
            options = mapOf("yabasanshiro_force_hle_bios" to "disabled"),
        ),
        Plan(
            "ps2", listOf("pcsx2"), Kind.BLANK_AUDIO_CD,
            listOf(PS2),
            "PS2 browser",
            experimental = true,
            options = mapOf("pcsx2_fastboot" to "disabled"),
        ),
    )

    fun planFor(systemId: String): Plan? = plans.firstOrNull { it.systemId == systemId }

    /** Why a console can't do this, for consoles people will ask about. */
    fun unsupportedReason(systemId: String): String? = when (systemId) {
        "gc" -> "The GameCube emulator can't start without a disc, so its menu can't be reached here."
        "gba", "gb", "gbc" -> "Handhelds before the DS have no menu. They show the logo and wait for a cartridge."
        "psp" -> "The PSP emulator doesn't include the PSP's own menu."
        else -> null
    }

    /** The BIOS groups that aren't there yet: each entry names the files that would fill it. */
    fun missing(plan: Plan, has: (String) -> Boolean): List<List<String>> =
        plan.needs.filter { group -> group.none(has) }

    /** The core to use: the user's choice if it can do it, else the plan's first. */
    fun coreFor(plan: Plan, preferred: String?): String =
        preferred?.takeIf { it in plan.cores } ?: plan.cores.first()

    /** Game identity for the menu session; saves and settings for it stay apart from real games. */
    fun gameId(systemId: String) = "sysmenu:$systemId"

    fun isMenuGame(id: String) = id.startsWith("sysmenu:")

    /** The stand-in "game" the emulator runs for a console's menu. */
    fun menuGame(system: GameSystem, content: File) = Game(
        id = gameId(system.id),
        fileName = "${system.shortName} System Menu.${content.extension.ifEmpty { "bin" }}",
        systemId = system.id,
        treeUri = Game.LOCAL,
        parentDocId = "",
        size = 0L,
    )

    /**
     * The file to hand the core.
     * NO_CONTENT: an empty marker the native side skips. BIOS_AS_ROM: the BIOS file itself.
     * BLANK_AUDIO_CD: a generated silent audio CD.
     */
    fun content(plan: Plan, systemDir: File, workDir: File): File {
        workDir.mkdirs()
        return when (plan.kind) {
            Kind.NO_CONTENT -> File(workDir, plan.systemId + NO_CONTENT_SUFFIX).apply { if (!exists()) writeText("") }
            Kind.BIOS_AS_ROM -> plan.needs.first().map { File(systemDir, it) }.firstOrNull { it.isFile }
                ?: error("BIOS missing")
            Kind.BLANK_AUDIO_CD -> blankAudioCd(workDir)
        }
    }

    /** Six seconds of silence on one audio track (2352-byte raw sectors), with its cue sheet. */
    const val BLANK_SECTORS = 450
    const val SECTOR = 2352

    fun blankAudioCd(dir: File): File {
        dir.mkdirs()
        val bin = File(dir, "blank-audio-cd.bin")
        val size = BLANK_SECTORS.toLong() * SECTOR
        if (bin.length() != size) {
            bin.outputStream().use { out ->
                val chunk = ByteArray(SECTOR * 50)
                repeat(BLANK_SECTORS / 50) { out.write(chunk) }
            }
        }
        val cue = File(dir, "blank-audio-cd.cue")
        cue.writeText(cueSheet(bin.name))
        return cue
    }

    fun cueSheet(binName: String) =
        "FILE \"$binName\" BINARY\r\n  TRACK 01 AUDIO\r\n    INDEX 01 00:00:00\r\n"
}
