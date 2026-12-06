package app.meloa.player.lyrics

import android.content.Context
import android.net.Uri
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.nio.charset.Charset

/**
 * Minimal read-only readers for embedded unsynchronised lyrics:
 *  - MP3 / ID3v2.3 / v2.4  (USLT frame)
 *  - FLAC                  (Vorbis comment LYRICS / UNSYNCEDLYRICS)
 *  - M4A / MP4             (©lyr atom)
 * Other formats return null (a sidecar .lrc can still be used). Never throws.
 */
object EmbeddedLyricsReader {
    private const val MAX_TAG_BYTES = 4 * 1024 * 1024

    fun read(context: Context, uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.use { raw ->
            val input = DataInputStream(BufferedInputStream(raw, 64 * 1024))
            input.mark(16)
            val head = ByteArray(8)
            val n = input.read(head)
            input.reset()
            if (n < 8) null else readByMagic(input, head)
        }
    } catch (_: Exception) {
        null
    }

    private fun readByMagic(input: DataInputStream, head: ByteArray): String? = when {
        head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte() -> readId3(input)
        head[0] == 'f'.code.toByte() && head[1] == 'L'.code.toByte() && head[2] == 'a'.code.toByte() && head[3] == 'C'.code.toByte() -> readFlac(input)
        head[4] == 'f'.code.toByte() && head[5] == 't'.code.toByte() && head[6] == 'y'.code.toByte() && head[7] == 'p'.code.toByte() -> readMp4(input)
        else -> null
    }

    // ---------- ID3v2 ----------
    private fun readId3(input: DataInputStream): String? {
        val header = ByteArray(10)
        input.readFully(header)
        val version = header[3].toInt()
        if (version != 3 && version != 4) return null
        val flags = header[5].toInt()
        val size = synchsafe(header, 6)
        if (size <= 0 || size > MAX_TAG_BYTES) return null
        val tag = ByteArray(size)
        input.readFully(tag)
        var pos = 0
        if (flags and 0x40 != 0 && tag.size >= 4) {
            val ext = if (version == 4) synchsafe(tag, 0) else int32(tag, 0) + 4
            pos = ext.coerceAtLeast(0)
        }
        while (pos + 10 <= tag.size) {
            val id = String(tag, pos, 4, Charsets.ISO_8859_1)
            if (tag[pos].toInt() == 0) break
            val frameSize = if (version == 4) synchsafe(tag, pos + 4) else int32(tag, pos + 4)
            val start = pos + 10
            if (frameSize < 0 || start + frameSize > tag.size) break
            if (id == "USLT") return parseUslt(tag, start, frameSize)
            pos = start + frameSize
        }
        return null
    }

    private fun parseUslt(b: ByteArray, start: Int, size: Int): String? {
        if (size < 5) return null
        val enc = b[start].toInt()
        var p = start + 4 // encoding + 3-byte language
        val end = start + size
        // skip content descriptor (null terminated in the frame's encoding)
        val wide = enc == 1 || enc == 2
        while (p < end) {
            if (!wide && b[p].toInt() == 0) { p += 1; break }
            if (wide && p + 1 < end && b[p].toInt() == 0 && b[p + 1].toInt() == 0 && (p - (start + 4)) % 2 == 0) { p += 2; break }
            p++
        }
        if (p > end) return null
        val charset: Charset = when (enc) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return String(b, p, end - p, charset).trim('\u0000', ' ', '\r', '\n').ifBlank { null }
    }

    private fun synchsafe(b: ByteArray, o: Int): Int =
        ((b[o].toInt() and 0x7F) shl 21) or ((b[o + 1].toInt() and 0x7F) shl 14) or
            ((b[o + 2].toInt() and 0x7F) shl 7) or (b[o + 3].toInt() and 0x7F)

    private fun int32(b: ByteArray, o: Int): Int =
        ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
            ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)

    // ---------- FLAC ----------
    private fun readFlac(input: DataInputStream): String? {
        input.skipFully(4)
        while (true) {
            val h = input.readUnsignedByte()
            val last = h and 0x80 != 0
            val type = h and 0x7F
            val len = (input.readUnsignedByte() shl 16) or (input.readUnsignedByte() shl 8) or input.readUnsignedByte()
            if (type == 4) {
                if (len > MAX_TAG_BYTES) return null
                val body = ByteArray(len)
                input.readFully(body)
                return parseVorbisComments(body)
            }
            input.skipFully(len.toLong())
            if (last) return null
        }
    }

    private fun parseVorbisComments(b: ByteArray): String? {
        var p = 0
        fun le32(): Int {
            if (p + 4 > b.size) throw EOFException()
            val v = (b[p].toInt() and 0xFF) or ((b[p + 1].toInt() and 0xFF) shl 8) or
                ((b[p + 2].toInt() and 0xFF) shl 16) or ((b[p + 3].toInt() and 0xFF) shl 24)
            p += 4
            return v
        }
        val vendor = le32()
        if (vendor < 0 || p + vendor > b.size) return null
        p += vendor
        val count = le32()
        repeat(count.coerceAtMost(10_000)) {
            val len = le32()
            if (len < 0 || p + len > b.size) return null
            val entry = String(b, p, len, Charsets.UTF_8)
            p += len
            val eq = entry.indexOf('=')
            if (eq > 0) {
                val key = entry.substring(0, eq).uppercase()
                if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS") {
                    return entry.substring(eq + 1).ifBlank { null }
                }
            }
        }
        return null
    }

    // ---------- MP4 / M4A ----------
    private fun readMp4(input: DataInputStream): String? = try {
        walkBoxes(input, Long.MAX_VALUE / 4)
    } catch (_: EOFException) {
        null
    }

    private fun walkBoxes(input: DataInputStream, limit: Long): String? {
        var left = limit
        while (left >= 8) {
            val size32 = input.readInt().toLong() and 0xFFFFFFFFL
            val typeBytes = ByteArray(4)
            input.readFully(typeBytes)
            val name = String(typeBytes, Charsets.ISO_8859_1)
            var header = 8L
            var body = size32 - 8
            if (size32 == 1L) {
                body = input.readLong() - 16
                header = 16
            } else if (size32 == 0L) {
                body = left - 8
            }
            if (body < 0) return null
            when (name) {
                "moov", "udta", "ilst" -> {
                    walkBoxes(input, body)?.let { return it }
                }
                "meta" -> {
                    input.skipFully(4)
                    walkBoxes(input, body - 4)?.let { return it }
                }
                "\u00A9lyr" -> return readLyrData(input, body)
                else -> input.skipFully(body)
            }
            left -= header + body
        }
        return null
    }

    private fun readLyrData(input: DataInputStream, bodySize: Long): String? {
        if (bodySize < 16) return null
        val dataSize = input.readInt().toLong() and 0xFFFFFFFFL
        input.skipFully(4) // 'data'
        input.skipFully(8) // version/flags + reserved
        val textLen = dataSize - 16
        if (textLen <= 0 || textLen > 1_000_000) return null
        val bytes = ByteArray(textLen.toInt())
        input.readFully(bytes)
        return String(bytes, Charsets.UTF_8).ifBlank { null }
    }

    private fun InputStream.skipFully(n: Long) {
        var remaining = n
        while (remaining > 0) {
            val skipped = skip(remaining)
            if (skipped <= 0) {
                if (read() < 0) throw EOFException()
                remaining--
            } else remaining -= skipped
        }
    }
}
