/*
 * Handoff save archive helper, template version 0.1 (MIT licence).
 * https://github.com/ensapra/handoff-spec
 *
 * Writes and reads a save archive (SPEC.md section 6) with one folder per save folder
 * (0/, 1/, ...), relative paths only, file times kept. Use it from HandoffActivity:
 *
 *     HandoffZip.write(out, listOf(File(filesDir, "saves")))
 *     HandoffZip.read(input, listOf(File(filesDir, "saves")))
 */
package com.example.mygame

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object HandoffZip {
    private const val MOST_FILES = 4000
    private const val MOST_BYTES = 1L shl 30 // 1 GiB uncompressed
    private const val DEEPEST = 24

    /** Returns HandoffActivity.SpecResult.NOTHING when there's no save file at all. */
    fun write(out: OutputStream, places: List<File>): Int {
        var count = 0
        ZipOutputStream(out).use { zip ->
            places.forEachIndexed { i, root ->
                root.walkTopDown().maxDepth(DEEPEST).filter { it.isFile && !isLink(it) }.forEach { f ->
                    if (++count > MOST_FILES) throw IOException("Too many save files")
                    val entry = ZipEntry("$i/" + f.relativeTo(root).invariantSeparatorsPath)
                    entry.time = f.lastModified()
                    zip.putNextEntry(entry)
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        return if (count == 0) HandoffActivity.SpecResult.NOTHING else HandoffActivity.SpecResult.OK
    }

    /** Unpacks into a temporary folder next to each place, then swaps it in. On any error the
     *  old saves stay untouched. Returns SpecResult.INVALID for a bad archive. */
    fun read(input: InputStream, places: List<File>): Int {
        val staging = places.map { File(it.parentFile, it.name + ".handoff-new").apply { deleteRecursively(); mkdirs() } }
        try {
            var files = 0
            var bytes = 0L
            ZipInputStream(input).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (e.isDirectory) continue
                    val parts = e.name.split('/')
                    val i = parts.first().toIntOrNull()
                    if (i == null || i !in places.indices || parts.size < 2 ||
                        parts.drop(1).any { it.isEmpty() || it == "." || it == ".." || '\\' in it }
                    ) return HandoffActivity.SpecResult.INVALID
                    if (++files > MOST_FILES) return HandoffActivity.SpecResult.INVALID
                    val target = File(staging[i], parts.drop(1).joinToString(File.separator))
                    target.parentFile?.mkdirs()
                    target.outputStream().use { o ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = zip.read(buf)
                            if (n < 0) break
                            bytes += n
                            if (bytes > MOST_BYTES) return HandoffActivity.SpecResult.INVALID
                            o.write(buf, 0, n)
                        }
                    }
                    if (e.time > 0) target.setLastModified(e.time)
                }
            }
            // Everything read: swap each place. Keep the old copy until the new one is in.
            places.forEachIndexed { i, place ->
                val old = File(place.parentFile, place.name + ".handoff-old")
                old.deleteRecursively()
                if (place.exists() && !place.renameTo(old)) throw IOException("Couldn't move old saves")
                if (!staging[i].renameTo(place)) {
                    old.renameTo(place)
                    throw IOException("Couldn't put new saves in place")
                }
                old.deleteRecursively()
            }
            return HandoffActivity.SpecResult.OK
        } finally {
            staging.forEach { it.deleteRecursively() }
        }
    }

    private fun isLink(f: File): Boolean = try {
        f.canonicalPath != f.absoluteFile.parentFile!!.canonicalFile.resolve(f.name).path
    } catch (e: IOException) {
        true
    }
}
