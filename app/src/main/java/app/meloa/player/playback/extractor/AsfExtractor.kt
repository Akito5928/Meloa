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
import app.meloa.player.playback.asf.AsfDataObject
import app.meloa.player.playback.asf.AsfException
import app.meloa.player.playback.asf.AsfGuids
import app.meloa.player.playback.asf.AsfHeader
import app.meloa.player.playback.asf.AsfPacketParser
import app.meloa.player.playback.asf.AsfParser
import app.meloa.player.playback.asf.AsfSeekTable
import app.meloa.player.playback.asf.WmaCodecParams
import java.io.EOFException

/**
 * Media3 extractor for WMA audio in ASF containers (.wma). Media3 has no ASF support of its own.
 * Produces compressed WMA frames that the FFmpeg audio renderer decodes. Read-only; seeks via the ASF
 * Simple Index when present, otherwise a linear estimate.
 */
class AsfExtractor : Extractor {
    private enum class State { HEADER_PREFIX, HEADER_BODY, DATA_OBJECT, SEEK_TO_INDEX, INDEX, SEEK_TO_DATA, PACKETS }

    private var output: ExtractorOutput? = null
    private var track: TrackOutput? = null
    private var state = State.HEADER_PREFIX

    private var headerPrefix = ByteArray(AsfParser.HEADER_PREFIX_SIZE)
    private var headerBytes: ByteArray? = null
    private var header: AsfHeader? = null
    private var dataObject: AsfDataObject? = null
    private var dataStart = 0L
    private var dataEnd = C.INDEX_UNSET.toLong()
    private var indexPosition = C.INDEX_UNSET.toLong()
    private var indexIntervalUs = 0L
    private var indexPackets: IntArray? = null
    private var packetBuffer = ByteArray(0)
    private var packetParser: AsfPacketParser? = null

    override fun sniff(input: ExtractorInput): Boolean {
        val b = ByteArray(16)
        return try {
            input.peekFully(b, 0, 16)
            AsfParser.hasGuid(b, 0, AsfGuids.HEADER)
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
                State.HEADER_PREFIX -> {
                    input.readFully(headerPrefix, 0, headerPrefix.size)
                    val size = AsfParser.headerObjectSize(headerPrefix)
                    headerBytes = ByteArray(size.toInt()).also { System.arraycopy(headerPrefix, 0, it, 0, headerPrefix.size) }
                    state = State.HEADER_BODY
                }
                State.HEADER_BODY -> {
                    val b = headerBytes!!
                    input.readFully(b, headerPrefix.size, b.size - headerPrefix.size)
                    val h = AsfParser.parseHeader(b)
                    if (h.minPacketSize != h.maxPacketSize || h.maxPacketSize <= 0 || h.maxPacketSize > MAX_PACKET_SIZE) {
                        throw AsfException("Variable or invalid ASF packet size")
                    }
                    header = h
                    packetBuffer = ByteArray(h.maxPacketSize)
                    packetParser = AsfPacketParser(h.audio.streamNumber, h.prerollMs)
                    state = State.DATA_OBJECT
                }
                State.DATA_OBJECT -> {
                    val h = header!!
                    val b = ByteArray(AsfDataObject.HEADER_SIZE)
                    input.readFully(b, 0, b.size)
                    val d = AsfParser.parseDataObject(b) ?: throw AsfException("Data object missing")
                    dataObject = d
                    dataStart = input.position
                    val sizeEnd = if (d.size >= AsfDataObject.HEADER_SIZE) h.headerSize + d.size else C.INDEX_UNSET.toLong()
                    val countEnd = if (d.packetCount > 0) dataStart + d.packetCount * h.maxPacketSize else C.INDEX_UNSET.toLong()
                    dataEnd = listOf(sizeEnd, countEnd).filter { it != C.INDEX_UNSET.toLong() }.minOrNull() ?: C.INDEX_UNSET.toLong()
                    val length = input.length
                    // Optional Simple Index Object after the data object (needs one seek forward and one back).
                    if (sizeEnd != C.INDEX_UNSET.toLong() && length != C.LENGTH_UNSET.toLong() && sizeEnd + MIN_INDEX_SIZE <= length) {
                        indexPosition = sizeEnd
                        state = State.SEEK_TO_INDEX
                    } else {
                        finishSetup()
                        state = State.PACKETS
                    }
                }
                State.SEEK_TO_INDEX -> {
                    seekPosition.position = indexPosition
                    state = State.INDEX
                    return Extractor.RESULT_SEEK
                }
                State.INDEX -> {
                    readIndex(input)
                    finishSetup()
                    state = State.SEEK_TO_DATA
                }
                State.SEEK_TO_DATA -> {
                    seekPosition.position = dataStart
                    state = State.PACKETS
                    return Extractor.RESULT_SEEK
                }
                State.PACKETS -> return readPacket(input)
            }
        } catch (e: AsfException) {
            throw ParserException.createForMalformedContainer(e.message, e)
        }
        return Extractor.RESULT_CONTINUE
    }

    /** Reads objects after the data object until a Simple Index is found. Any failure just means "no index". */
    private fun readIndex(input: ExtractorInput) {
        try {
            var guard = 0
            while (guard++ < 16) {
                val head = ByteArray(24)
                input.readFully(head, 0, 24)
                val size = leLong(head, 16)
                if (size < 24) return
                if (AsfParser.hasGuid(head, 0, AsfGuids.SIMPLE_INDEX)) {
                    val bodyLen = size - 24
                    if (bodyLen < 32 || bodyLen > MAX_INDEX_BYTES) return
                    val obj = ByteArray(24 + bodyLen.toInt())
                    System.arraycopy(head, 0, obj, 0, 24)
                    input.readFully(obj, 24, bodyLen.toInt())
                    AsfParser.parseSimpleIndex(obj)?.let { (interval100ns, packets) ->
                        indexIntervalUs = interval100ns / 10
                        indexPackets = packets
                    }
                    return
                }
                input.skipFully((size - 24).toInt())
            }
        } catch (_: EOFException) {
        } catch (_: java.io.IOException) {
        }
    }

    private fun finishSetup() {
        val h = header!!
        val a = h.audio
        val format = Format.Builder()
            .setSampleMimeType(a.codec.mimeType)
            .setChannelCount(a.channels)
            .setSampleRate(a.sampleRate)
            .setAverageBitrate(a.bitRate)
            .setInitializationData(listOf(a.extraData, WmaCodecParams.encode(a.blockAlign, a.bitRate, a.bitsPerSample)))
            .build()
        track!!.format(format)
        val durationUs = if (h.durationMs > 0) h.durationMs * 1000 else C.TIME_UNSET
        val table = AsfSeekTable(
            dataStart, h.maxPacketSize, dataObject!!.packetCount.takeIf { it > 0 } ?: 0L,
            if (durationUs == C.TIME_UNSET) 0 else durationUs, h.prerollMs * 1000, indexIntervalUs, indexPackets,
        )
        output!!.endTracks()
        output!!.seekMap(AsfSeekMap(table, durationUs, seekable = durationUs != C.TIME_UNSET && table.packetCount > 0))
    }

    private fun readPacket(input: ExtractorInput): Int {
        val h = header!!
        if (dataEnd != C.INDEX_UNSET.toLong() && input.position + h.maxPacketSize > dataEnd) return Extractor.RESULT_END_OF_INPUT
        try {
            input.readFully(packetBuffer, 0, packetBuffer.size)
        } catch (_: EOFException) {
            return Extractor.RESULT_END_OF_INPUT
        }
        val out = track!!
        packetParser!!.parse(packetBuffer, packetBuffer.size) { sample ->
            val timeUs = (sample.timeMs * 1000).coerceAtLeast(0)
            out.sampleData(ParsableByteArray(sample.data), sample.data.size)
            out.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, sample.data.size, 0, null)
        }
        return Extractor.RESULT_CONTINUE
    }

    override fun seek(position: Long, timeUs: Long) {
        packetParser?.reset()
        if (position == 0L && state != State.PACKETS) {
            state = State.HEADER_PREFIX
        }
    }

    override fun release() {}

    private class AsfSeekMap(
        private val table: AsfSeekTable,
        private val durationUs: Long,
        private val seekable: Boolean,
    ) : SeekMap {
        override fun isSeekable() = seekable
        override fun getDurationUs() = durationUs
        override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints {
            val p = table.pointFor(timeUs)
            return SeekMap.SeekPoints(SeekPoint(p.timeUs, p.position))
        }
    }

    private fun leLong(b: ByteArray, o: Int): Long {
        var v = 0L
        for (i in 7 downTo 0) v = (v shl 8) or (b[o + i].toLong() and 0xFF)
        return v
    }

    private companion object {
        const val MAX_PACKET_SIZE = 64 * 1024
        const val MIN_INDEX_SIZE = 56L
        const val MAX_INDEX_BYTES = 64L * 1024 * 1024
    }
}
