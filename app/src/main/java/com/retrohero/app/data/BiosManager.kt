package com.retrohero.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.FilterInputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Installs and verifies BIOS files. Files are identified by MD5 checksum against known good
 * dumps, so they are saved under the exact name each core expects regardless of how the
 * downloaded or picked file was named.
 */
class BiosManager(private val context: Context, private val paths: AppPaths) {

    enum class Status { Missing, Verified, Unverified }

    data class InstallResult(val name: String, val verified: Boolean)

    private val known: List<BiosFile> = Systems.all.flatMap { it.bios }
    private val knownVersion: String =
        Integer.toHexString((known.joinToString("|") { it.fileName + it.md5 } + "|gc-ipl-crc").hashCode())
    private val byMd5: Map<String, BiosFile> = known.filter { it.md5 != null }.associateBy { it.md5!! }

    fun status(file: BiosFile): Status {
        val f = File(paths.system, file.fileName)
        if (!f.exists()) return Status.Missing
        if (file.md5 == null) return Status.Verified
        return if (md5(f) == file.md5) Status.Verified else Status.Unverified
    }

    fun isPresent(file: BiosFile): Boolean = File(paths.system, file.fileName).exists()

    /** Copies picked files into the system directory. A picked zip is read as a BIOS pack. */
    fun import(uris: List<Uri>): List<InstallResult> = uris.flatMap { uri ->
        val name = displayName(uri) ?: return@flatMap emptyList()
        if (name.endsWith(".zip", ignoreCase = true) && known.none { it.fileName.equals(name, ignoreCase = true) }) {
            return@flatMap context.contentResolver.openInputStream(uri)?.use { installPack(it).installed }.orEmpty()
        }
        val tmp = File(context.cacheDir, "bios_import_${System.nanoTime()}")
        try {
            context.contentResolver.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                ?: return@flatMap emptyList()
            install(tmp, name)
        } finally {
            tmp.delete()
        }
    }

    /**
     * Installs a downloaded or imported file. Zips that aren't arcade BIOS sets are unpacked
     * and every recognised BIOS inside is installed.
     */
    fun install(file: File, originalName: String): List<InstallResult> {
        val isArcadeSet = known.any { it.fileName.equals(originalName, ignoreCase = true) && it.fileName.endsWith(".zip") }
        if (originalName.endsWith(".zip", ignoreCase = true) && !isArcadeSet) {
            val results = ArrayList<InstallResult>()
            ZipInputStream(file.inputStream().buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val entryName = entry.name.substringAfterLast('/')
                        val tmp = File(context.cacheDir, "bios_entry_${System.nanoTime()}")
                        try {
                            tmp.outputStream().use { zip.copyTo(it) }
                            identify(tmp, entryName)?.let { target ->
                                results += place(tmp, target)
                            }
                        } finally {
                            tmp.delete()
                        }
                    }
                    entry = zip.nextEntry
                }
            }
            return results
        }
        val target = identify(file, originalName) ?: BiosFile(sanitize(originalName), "", false)
        return listOf(place(file, target))
    }

    /** A GameCube IPL dump (always named IPL.bin) is recognised by its CRC32. */
    private fun gameCubeIpl(crc: Long, size: Long): BiosFile? =
        if (size != GameCubeIpl.SIZE) null
        else GameCubeIpl.fileForCrc(crc)?.let { n -> known.firstOrNull { it.fileName == n } }

    /** Matches by checksum first, then by file name. */
    private fun identify(file: File, name: String): BiosFile? =
        (if (file.length() == GameCubeIpl.SIZE) gameCubeIpl(GameCubeIpl.crc32(file), file.length()) else null) ?:
        byMd5[md5(file)] ?: known.firstOrNull { it.fileName.equals(name, ignoreCase = true) }

    private fun place(src: File, target: BiosFile): InstallResult {
        val dest = File(paths.system, target.fileName)
        src.copyTo(dest, overwrite = true)
        // FinalBurn Neo also looks for BIOS romsets (e.g. neogeo.zip) in system/fbneo.
        if (target.fileName.endsWith(".zip", ignoreCase = true)) {
            src.copyTo(File(File(paths.system, "fbneo").apply { mkdirs() }, target.fileName), overwrite = true)
        }
        // LRPS2 (PCSX2) looks for PS2 BIOS dumps inside system/pcsx2/bios/.
        if (target.fileName.startsWith("scph3", ignoreCase = true) ||
            target.fileName.startsWith("scph50", ignoreCase = true) ||
            target.fileName.startsWith("scph7", ignoreCase = true) ||
            target.fileName.contains("ps2", ignoreCase = true)
        ) {
            src.copyTo(File(File(paths.system, "pcsx2/bios").apply { mkdirs() }, target.fileName), overwrite = true)
        }
        // Flycast looks for Dreamcast BIOS inside system/dc/.
        if (target.fileName.equals("dc_boot.bin", ignoreCase = true) ||
            target.fileName.equals("dc_flash.bin", ignoreCase = true)
        ) {
            src.copyTo(File(File(paths.system, "dc").apply { mkdirs() }, target.fileName), overwrite = true)
        }
        // Dolphin reads the GameCube IPL from saves/User/GC/<region>/IPL.bin.
        val isIpl = target.fileName == GameCubeIpl.NTSC_FILE || target.fileName == GameCubeIpl.PAL_FILE
        if (isIpl) GameCubeIpl.sync(paths.system, paths.saves)
        val verified = if (isIpl) GameCubeIpl.isKnownDump(dest) else target.md5 != null && md5(dest) == target.md5
        return InstallResult(target.fileName, verified)
    }

    // ---- BIOS packs and folder scans -------------------------------------------------------

    /** What a pack or folder scan found. */
    data class ScanReport(val installed: List<InstallResult>, val alreadyInstalled: Int, val filesChecked: Int)

    private inner class Scan(val progress: ((String) -> Unit)?) {
        val installed = ArrayList<InstallResult>()
        var alreadyInstalled = 0
        var checked = 0
        /** Names placed in this scan: the first good match for a name wins. */
        val placed = HashSet<String>()
        fun report() = ScanReport(installed, alreadyInstalled, checked)
    }

    /**
     * Installs every recognised BIOS in a picked folder, its subfolders and any zips in them
     * (such as a BIOS pack, zips inside zips included). Files already checked on an earlier scan
     * are skipped unless [full], so a scan on every launch only reads new or changed files.
     */
    fun scanFolder(tree: Uri, full: Boolean, progress: ((String) -> Unit)? = null): ScanReport {
        val scan = Scan(progress)
        // The list of known BIOS files is part of the name, so files skipped by an older version
        // (such as GameCube IPLs) are read again once after an update adds support for them.
        val seenDir = paths.system.parentFile ?: paths.system
        val seenFile = File(seenDir, "bios_scan_seen_$knownVersion.txt")
        seenDir.listFiles { f -> f.name.startsWith("bios_scan_seen") && f.name != seenFile.name }?.forEach { it.delete() }
        val seen = if (full) HashSet() else runCatching { seenFile.readLines().toHashSet() }.getOrDefault(HashSet())
        val nowSeen = HashSet<String>()
        val resolver = context.contentResolver
        fun walk(docId: String, depth: Int) {
            if (depth > 8) return
            for (doc in Saf.children(resolver, tree, docId)) {
                if (doc.isDir) { walk(doc.docId, depth + 1); continue }
                val key = "${doc.docId}|${doc.size}"
                nowSeen += key
                if (key in seen) continue
                val isZip = doc.name.endsWith(".zip", ignoreCase = true)
                val knownName = known.any { it.fileName.equals(doc.name, ignoreCase = true) }
                if (!isZip && doc.size > MAX_BIOS_BYTES && !knownName) continue
                progress?.invoke(doc.name)
                runCatching {
                    resolver.openInputStream(Saf.documentUri(tree, doc.docId))?.use { input ->
                        if (isZip && !knownName) scanZip(input, scan, 0) else consider(input, doc.name, scan)
                    }
                }
            }
        }
        walk(Saf.rootDocId(tree), 0)
        runCatching { seenFile.writeText(nowSeen.joinToString("\n")) }
        return scan.report()
    }

    /** Installs every recognised BIOS in a zip BIOS pack (folders and zips inside it included). */
    fun installPack(zip: InputStream): ScanReport = Scan(null).also { scanZip(zip, it, 0) }.report()

    /** Reads a zip as a BIOS pack: every recognised file inside, in any folder, is installed. */
    private fun scanZip(input: InputStream, scan: Scan, depth: Int) {
        val zip = ZipInputStream(input.buffered())
        // Nested zips read the outer stream; they must not close it when they finish.
        val keepOpen = object : FilterInputStream(zip) { override fun close() {} }
        var entry = zip.nextEntry
        while (entry != null) {
            if (!entry.isDirectory) {
                val name = entry.name.substringAfterLast('/')
                val knownName = known.any { it.fileName.equals(name, ignoreCase = true) }
                if (name.endsWith(".zip", ignoreCase = true) && !knownName && depth < 3) {
                    scan.progress?.invoke(name)
                    runCatching { scanZip(keepOpen, scan, depth + 1) }
                } else if (!name.startsWith(".")) {
                    consider(keepOpen, name, scan)
                }
            }
            entry = zip.nextEntry
        }
    }

    /**
     * Checks one file from a pack or folder and installs it if it is a BIOS RetroHero knows. A
     * checksum match always counts (and replaces a wrong file). A file that only shares a known name
     * is installed only when nothing is installed under that name yet.
     */
    private fun consider(input: InputStream, name: String, scan: Scan) {
        val tmp = File(context.cacheDir, "bios_scan_${System.nanoTime()}")
        try {
            val digest = MessageDigest.getInstance("MD5")
            val crc = java.util.zip.CRC32()
            var total = 0L
            tmp.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_BIOS_BYTES) return // too big to be a BIOS; the rest is skipped by the caller
                    digest.update(buf, 0, n)
                    crc.update(buf, 0, n)
                    out.write(buf, 0, n)
                }
            }
            scan.checked++
            val sum = digest.digest().joinToString("") { "%02x".format(it) }
            val byChecksum = byMd5[sum] ?: gameCubeIpl(crc.value, total)
            val target = byChecksum ?: known.firstOrNull { it.fileName.equals(name, ignoreCase = true) } ?: return
            val key = target.fileName.lowercase()
            val dest = File(paths.system, target.fileName)
            val iplAlreadyGood = target.fileName.let { it == GameCubeIpl.NTSC_FILE || it == GameCubeIpl.PAL_FILE } &&
                dest.exists() && GameCubeIpl.isKnownDump(dest)
            if (dest.exists() && (dest.length() == total && md5(dest) == sum) || iplAlreadyGood) {
                if (key !in scan.placed) { scan.alreadyInstalled++; scan.placed += key }
                return
            }
            if (byChecksum == null) {
                // Name only: never replace a verified file or one placed earlier in this scan.
                if (key in scan.placed || dest.exists()) return
            } else if (key in scan.placed && status(target) == Status.Verified) {
                return
            }
            scan.installed.removeAll { it.name.equals(target.fileName, ignoreCase = true) }
            scan.installed += place(tmp, target)
            scan.placed += key
        } finally {
            tmp.delete()
        }
    }

    fun delete(name: String) {
        File(paths.system, name).delete()
        File(File(paths.system, "fbneo"), name).delete()
        File(File(paths.system, "pcsx2/bios"), name).delete()
        File(File(paths.system, "dc"), name).delete()
        GameCubeIpl.removeCopies(name, paths.saves)
    }

    private fun displayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private fun sanitize(name: String) = name.replace(Regex("[\\\\/]"), "_")

    companion object {
        /** Larger than any BIOS or firmware file RetroHero knows (PS2 and GameCube dumps are 4 MB and 2 MB). */
        const val MAX_BIOS_BYTES = 64L * 1024 * 1024

        fun md5(file: File): String = file.inputStream().use { md5(it) }

        fun md5(input: InputStream): String {
            val digest = MessageDigest.getInstance("MD5")
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                digest.update(buf, 0, n)
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
