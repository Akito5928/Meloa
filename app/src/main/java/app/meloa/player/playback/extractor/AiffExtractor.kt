package app.meloa.player.playback.extractor

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput
import app.meloa.player.playback.aiff.AiffException
import app.meloa.player.playback.aiff.AiffFormat
import app.meloa.player.playback.aiff.AiffParser
import java.io.EOFException

/**
 * Media3 has no AIFF support. Uncompressed AIFF / AIFF-C ('NONE', 'twos', 'sowt') PCM is converted to
 * little-endian PCM here and played through the normal platform audio path (no FFmpeg needed).
 */
class AiffExtractor : Extractor {
    private enum class State { FORM, CHUNKS, DATA }

    private var output: ExtractorOutput? = null
    private var track: TrackOutput? = null
    private var state = State.FORM
    private var aifc = false
    private var format: AiffFormat? = null
    private var dataStart = 0L
    private var dataEnd = 0L
    private var framesDone = 0L
    private var buffer = ByteArray(0)

    override fun sniff(input: ExtractorInput): Boolean {
        val b = ByteArray(12)
        return try {
            input.peekFully(b, 0, 12)
            AiffParser.isForm(b)
        } catch (_: EOFException) {
            false
        }
    }

    override fun init(output: ExtractorOutput) {
        this.output = output
        this.track = output.track(0, C.TRACK_TYPE_AUDIO)
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        try {
            when (state) {
                State.FORM -> {
                    val b = ByteArray(12)
                    input.readFully(b, 0, 12)
                    if (!AiffParser.isForm(b)) throw AiffException("Not an AIFF file")
                    aifc = AiffParser.isAifc(b)
                    state = State.CHUNKS
                }
                State.CHUNKS -> readChunk(input)
                State.DATA -> return readData(input)
            }
        } catch (e: AiffException) {
            throw ParserException.createForUnsupportedContainerFeature(e.message)
        }
        return Extractor.RESULT_CONTINUE
    }

    private fun readChunk(input: ExtractorInput) {
        val head = ByteArray(8)
        input.readFully(head, 0, 8)
        val id = String(head, 0, 4, Charsets.ISO_8859_1)
        val size = ((head[4].toLong() and 0xFF) shl 24) or ((head[5].toLong() and 0xFF) shl 16) or
            ((head[6].toLong() and 0xFF) shl 8) or (head[7].toLong() and 0xFF)
        val padded = size + (size and 1L)
        when (id) {
            "COMM" -> {
                if (size > 4096) throw AiffException("COMM chunk too large")
                val body = ByteArray(size.toInt())
                input.readFully(body, 0, body.size)
                if (padded > size) input.skipFully(1)
                format = AiffParser.parseComm(body, aifc)
            }
            "SSND" -> {
                val f = format ?: throw AiffException("SSND before COMM is not supported")
                val sub = ByteArray(8)
                input.readFully(sub, 0, 8)
                val offset = ((sub[0].toLong() and 0xFF) shl 24) or ((sub[1].toLong() and 0xFF) shl 16) or
                    ((sub[2].toLong() and 0xFF) shl 8) or (sub[3].toLong() and 0xFF)
                if (offset > 0) input.skipFully(offset.toInt())
                dataStart = input.position
                val available = size - 8 - offset
                val declared = f.numFrames * f.frameSize
                var length = if (declared in 1..available) declared else available
                val fileLength = input.length
                if (fileLength != C.LENGTH_UNSET.toLong() && dataStart + length > fileLength) length = fileLength - dataStart
                length -= length % f.frameSize
                if (length <= 0) throw AiffException("Empty AIFF data")
                dataEnd = dataStart + length
                buffer = ByteArray((32 * 1024 / f.frameSize).coerceAtLeast(1) * f.frameSize)
                setup(f, length / f.frameSize)
                state = State.DATA
            }
            else -> input.skipFully(padded.toInt().coerceAtMost(Int.MAX_VALUE))
        }
    }

    private fun setup(f: AiffFormat, totalFrames: Long) {
        val encoding = when (f.bytesPerSample) {
            1 -> C.ENCODING_PCM_8BIT
            2 -> C.ENCODING_PCM_16BIT
            3 -> C.ENCODING_PCM_24BIT
            else -> C.ENCODING_PCM_32BIT
        }
        track!!.format(
            Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_RAW)
                .setChannelCount(f.channels)
                .setSampleRate(f.sampleRate)
                .setPcmEncoding(encoding)
                .setAverageBitrate(f.sampleRate * f.frameSize * 8)
                .build(),
        )
        output!!.endTracks()
        output!!.seekMap(PcmSeekMap(dataStart, f.frameSize, f.sampleRate, totalFrames))
    }

    private fun readData(input: ExtractorInput): Int {
        val f = format!!
        val remaining = dataEnd - input.position
        if (remaining <= 0) return Extractor.RESULT_END_OF_INPUT
        val n = minOf(remaining, buffer.size.toLong()).toInt() / f.frameSize * f.frameSize
        if (n <= 0) return Extractor.RESULT_END_OF_INPUT
        try {
            input.readFully(buffer, 0, n)
        } catch (_: EOFException) {
            return Extractor.RESULT_END_OF_INPUT
        }
        AiffParser.toAndroidPcm(buffer, n, f.bytesPerSample, f.littleEndian)
        val out = track!!
        out.sampleData(ParsableByteArray(buffer.copyOf(n)), n)
        val timeUs = framesDone * 1_000_000L / f.sampleRate
        out.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, n, 0, null)
        framesDone += n / f.frameSize
        return Extractor.RESULT_CONTINUE
    }

    override fun seek(position: Long, timeUs: Long) {
        val f = format
        if (state == State.DATA && f != null) {
            framesDone = ((position - dataStart).coerceAtLeast(0)) / f.frameSize
        } else if (position == 0L) {
            state = State.FORM
        }
    }

    override fun release() {}

    private class PcmSeekMap(
        private val dataStart: Long, private val frameSize: Int, private val sampleRate: Int, private val totalFrames: Long,
    ) : SeekMap {
        override fun isSeekable() = true
        override fun getDurationUs() = totalFrames * 1_000_000L / sampleRate
        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            val frame = (timeUs.coerceAtLeast(0) * sampleRate / 1_000_000L).coerceIn(0, totalFrames - 1)
            return SeekMap.SeekPoints(SeekPoint(frame * 1_000_000L / sampleRate, dataStart + frame * frameSize))
        }
    }
}
