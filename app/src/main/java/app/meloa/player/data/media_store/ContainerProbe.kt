package app.meloa.player.data.media_store

import android.content.Context
import android.net.Uri
import app.meloa.player.core.util.SupportedFormats
import app.meloa.player.playback.aiff.AiffProbe
import app.meloa.player.playback.ape.ApeException
import app.meloa.player.playback.ape.ApeParser
import app.meloa.player.playback.asf.AsfException
import app.meloa.player.playback.asf.AsfParser
import java.io.BufferedInputStream
import java.io.EOFException
import java.io.InputStream

/** Details Android's media scanner could not read from WMA / AIFF files. */
data class ProbedMedia(
    val durationMs: Long?,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val trackNumber: Int? = null,
)

/**
 * Reads only the beginning of the file (read-only) to obtain duration and tags for containers that the
 * platform's MediaStore scanner cannot parse. Never throws: any problem means "no extra information".
 */
class ContainerProbe(private val context: Context) {

    fun probe(fileName: String, uri: Uri): ProbedMedia? = try {
        context.contentResolver.openInputStream(uri)?.use { raw ->
            val input = BufferedInputStream(raw, 64 * 1024)
            when {
                SupportedFormats.isAsf(fileName) -> probeAsf(input)
                SupportedFormats.isAiff(fileName) -> probeAiff(input)
                SupportedFormats.isApe(fileName) -> probeApe(input)
                else -> null
            }
        }
    } catch (_: Exception) {
        null
    }

    private fun probeAsf(input: InputStream): ProbedMedia? {
        val prefix = readExactly(input, AsfParser.HEADER_PREFIX_SIZE) ?: return null
        val size = try { AsfParser.headerObjectSize(prefix) } catch (_: AsfException) { return null }
        val rest = readExactly(input, (size - prefix.size).toInt()) ?: return null
        val header = try { AsfParser.parseHeader(prefix + rest) } catch (_: AsfException) { return null }
        val t = header.tags
        return ProbedMedia(
            durationMs = header.durationMs.takeIf { it > 0 },
            title = t.title, artist = t.artist, album = t.album,
            albumArtist = t.albumArtist, genre = t.genre, trackNumber = t.trackNumber,
        )
    }

    private fun probeAiff(input: InputStream): ProbedMedia? {
        val head = ByteArray(8192)
        var n = 0
        while (n < head.size) {
            val r = input.read(head, n, head.size - n)
            if (r < 0) break
            n += r
        }
        val format = AiffProbe.findFormat(head.copyOf(n)) ?: return null
        return ProbedMedia(durationMs = AiffProbe.durationMs(format).takeIf { it > 0 })
    }

    private fun probeApe(input: InputStream): ProbedMedia? {
        val descriptor = readExactly(input, ApeParser.DESCRIPTOR_SIZE) ?: return null
        val after = try { ApeParser.bytesAfterDescriptor(descriptor) } catch (_: ApeException) { return null }
        val rest = readExactly(input, after) ?: return null
        val header = try { ApeParser.parse(descriptor + rest, -1) } catch (_: ApeException) { return null }
        return ProbedMedia(durationMs = header.durationMs.takeIf { it > 0 })
    }

    private fun readExactly(input: InputStream, n: Int): ByteArray? {
        if (n < 0 || n > AsfParser.MAX_HEADER_SIZE) return null
        val b = ByteArray(n)
        var off = 0
        try {
            while (off < n) {
                val r = input.read(b, off, n - off)
                if (r < 0) throw EOFException()
                off += r
            }
        } catch (_: EOFException) {
            return null
        }
        return b
    }
}
