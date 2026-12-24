package com.nuvio.tv.core.fonts

import com.nuvio.tv.core.subtitlelibrary.ByteArrayFontBytes
import com.nuvio.tv.core.subtitlelibrary.FileFontBytes
import com.nuvio.tv.core.subtitlelibrary.FontBytes
import java.io.File
import java.io.RandomAccessFile

/** What a font file says of itself: its family, how bold it is, and whether it holds every weight. */
internal data class FontLook(val family: String?, val weight: Int, val italic: Boolean, val variable: Boolean) {
    companion object {
        private const val MAX_TABLES = 512
        private const val MAX_NAMES = 512 * 1024L

        fun read(bytes: ByteArray): FontLook? = read(ByteArrayFontBytes(bytes))

        fun read(file: File): FontLook? =
            runCatching { RandomAccessFile(file, "r").use { read(FileFontBytes(it)) } }.getOrNull()

        /** Null when it is not a font that can be read. Only the tables it needs are touched. */
        fun read(font: FontBytes): FontLook? = runCatching {
            val header = font.read(0, 12)
            val count = u16(header, 4)
            if (count !in 1..MAX_TABLES) return null
            val directory = font.read(12, count * 16)
            val tables = (0 until count).associate { index ->
                val at = index * 16
                String(directory, at, 4, Charsets.ISO_8859_1) to (u32(directory, at + 8) to u32(directory, at + 12))
            }
            val os2 = tables["OS/2"]?.takeIf { it.second >= 64 }?.let { font.read(it.first, 64) }
            FontLook(
                family = tables["name"]?.takeIf { it.second in 6..MAX_NAMES }?.let { family(font.read(it.first, it.second.toInt())) },
                weight = os2?.let { u16(it, 4) }?.takeIf { it in 1..1000 } ?: 400,
                italic = os2 != null && u16(os2, 62) and 1 != 0,
                variable = tables["fvar"]?.takeIf { it.second in 16..MAX_NAMES }?.let { hasWeights(font.read(it.first, it.second.toInt())) } == true
            )
        }.getOrNull()

        /** The family all the weights share (16), or the name of this one (1); in English when it has it. */
        private fun family(table: ByteArray): String? {
            val strings = u16(table, 4)
            val found = (0 until u16(table, 2)).mapNotNull { index ->
                val at = 6 + index * 12
                if (at + 12 > table.size) return@mapNotNull null
                val platform = u16(table, at)
                val id = u16(table, at + 6)
                if (id != 16 && id != 1 || platform != 3 && platform != 0 && platform != 1) return@mapNotNull null
                val start = strings + u16(table, at + 10)
                val length = u16(table, at + 8)
                if (start + length > table.size) return@mapNotNull null
                val text = String(table, start, length, if (platform == 1) Charsets.ISO_8859_1 else Charsets.UTF_16BE)
                    .filterNot { it.isISOControl() }.trim()
                if (text.isEmpty()) return@mapNotNull null
                val english = platform == 3 && u16(table, at + 4) == 0x0409
                Triple(if (id == 16) 0 else 1, if (english) 0 else 1, text)
            }
            return found.minWithOrNull(compareBy({ it.first }, { it.second }))?.third?.take(60)
        }

        private fun hasWeights(fvar: ByteArray): Boolean {
            val first = u16(fvar, 4)
            val size = u16(fvar, 10)
            return (0 until u16(fvar, 8)).any { axis ->
                val at = first + axis * size
                at + 4 <= fvar.size && String(fvar, at, 4, Charsets.ISO_8859_1) == "wght"
            }
        }

        private fun u16(bytes: ByteArray, at: Int): Int =
            ((bytes[at].toInt() and 0xFF) shl 8) or (bytes[at + 1].toInt() and 0xFF)

        private fun u32(bytes: ByteArray, at: Int): Long = (u16(bytes, at).toLong() shl 16) or u16(bytes, at + 2).toLong()
    }
}
