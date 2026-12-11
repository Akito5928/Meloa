package app.meloa.player.playback.extractor

import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.SeekPoint
import androidx.media3.extractor.TrackOutput
import app.meloa.player.playback.ape.ApeException
import app.meloa.player.playback.ape.ApeHeader
import app.meloa.player.playback.ape.ApeParser
import app.meloa.player.playback.asf.WmaCodecParams
import java.io.EOFException

/**
 * Monkey's Audio (.ape, version 3.98+) extractor. Frames are handed to the FFmpeg "ape" decoder.
 * Consecutive frames can overlap by up to 4 bytes in the file; because input is forward-only, the tail of
 * the previous frame is kept and prepended instead of seeking back.
 */
class ApeExtractor : Extractor {
    private enum class State { DESCRIPTOR, TABLES, FRAMES }

    private var output: ExtractorOutput? = null
    private var track: TrackOutput? = null
    private var state = State.DESCRIPTOR
    private var descriptor = ByteArray(ApeParser.DESCRIPTOR_SIZE)
    private var header: ApeHeader? = null
    private var nextFrame = 0
    private var tail = ByteArray(0)         // last bytes of the previous frame (for the overlap)
    private var tailPosition = -1L          // file position right after those bytes

    override fun sniff(input: ExtractorInput): Boolean {
        val b = ByteArray(4)
        return try {
            input.peekFully(b, 0, 4)
            ApeParser.isApe(b)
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
                State.DESCRIPTOR -> {
                    input.readFully(descriptor, 0, descriptor.size)
                    ApeParser.bytesAfterDescriptor(descriptor)
                    state = State.TABLES
                }
                State.TABLES -> {
                    val after = ApeParser.bytesAfterDescriptor(descriptor)
                    val head = ByteArray(descriptor.size + after)
                    System.arraycopy(descriptor, 0, head, 0, descriptor.size)
                    input.readFully(head, descriptor.size, after)
                    val h = ApeParser.parse(head, input.length.let { if (it == C.LENGTH_UNSET.toLong()) -1L else it })
                    header = h
                    setup(h)
                    state = State.FRAMES
                }
                State.FRAMES -> return readFrame(input)
            }
        } catch (e: ApeException) {
            throw ParserException.createForUnsupportedContainerFeature(e.message)
        }
        return Extractor.RESULT_CONTINUE
    }

    private fun setup(h: ApeHeader) {
        track!!.format(
            Format.Builder()
                .setSampleMimeType(MIME)
                .setChannelCount(h.channels)
                .setSampleRate(h.sampleRate)
                .setInitializationData(listOf(h.extraData(), WmaCodecParams.encode(0, 0, h.bitsPerSample)))
                .build(),
        )
        output!!.endTracks()
        val duration = h.totalSamples * 1_000_000L / h.sampleRate
        output!!.seekMap(object : SeekMap {
            override fun isSeekable() = true
            override fun getDurationUs() = duration
            override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
                val frame = (timeUs.coerceAtLeast(0) * h.sampleRate / 1_000_000L / h.blocksPerFrame).toInt()
                    .coerceIn(0, h.frames.lastIndex)
                val f = h.frames[frame]
                return SeekMap.SeekPoints(SeekPoint(frame.toLong() * h.blocksPerFrame * 1_000_000L / h.sampleRate, f.position))
            }
        })
    }

    private fun readFrame(input: ExtractorInput): Int {
        val h = header!!
        if (nextFrame >= h.frames.size) return Extractor.RESULT_END_OF_INPUT
        val f = h.frames[nextFrame]
        val position = input.position
        val data = ByteArray(f.size)
        var filled = 0
        try {
            when {
                position < f.position -> input.skipFully((f.position - position).toInt())
                position > f.position -> {
                    // Overlap with the previous frame: take the bytes from the saved tail.
                    val overlap = (position - f.position).toInt()
                    if (tailPosition != position || overlap > tail.size || overlap > f.size) throw ApeException("APE frame overlap")
                    System.arraycopy(tail, tail.size - overlap, data, 0, overlap)
                    filled = overlap
                }
            }
            input.readFully(data, filled, f.size - filled)
        } catch (_: EOFException) {
            return Extractor.RESULT_END_OF_INPUT
        } catch (e: ApeException) {
            throw ParserException.createForMalformedContainer(e.message, e)
        }
        tail = data.copyOfRange(maxOf(0, data.size - 4), data.size)
        tailPosition = input.position
        val packet = ApeParser.buildPacket(f, data, data.size)
        val timeUs = nextFrame.toLong() * h.blocksPerFrame * 1_000_000L / h.sampleRate
        track!!.sampleData(ParsableByteArray(packet), packet.size)
        track!!.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, packet.size, 0, null)
        nextFrame++
        return Extractor.RESULT_CONTINUE
    }

    override fun seek(position: Long, timeUs: Long) {
        val h = header
        if (h == null) {
            if (position == 0L) state = State.DESCRIPTOR
            return
        }
        tail = ByteArray(0)
        tailPosition = -1
        val idx = h.frames.indexOfFirst { it.position >= position }
        nextFrame = if (idx < 0) h.frames.size else idx
    }

    override fun release() {}

    companion object {
        const val MIME = "audio/x-ape"
    }
}
