package app.meloa.player.playback.asf

/**
 * Pure-Kotlin ASF (Windows Media container) parsing used for WMA playback.
 *
 * This file deliberately has no Android / Media3 dependency so it can be unit-tested on the JVM.
 * The packet/payload handling follows the ASF specification and mirrors FFmpeg's asfdec_f.c.
 * Only the first supported audio stream is demuxed; other streams are ignored.
 */
class AsfException(message: String) : Exception(message)

object AsfGuids {
    /** Converts a canonical GUID string to the byte order used inside ASF files (first 3 groups little-endian). */
    fun bytes(canonical: String): ByteArray {
        val p = canonical.split('-')
        require(p.size == 5)
        fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }
        return (hex(p[0]).reversed() + hex(p[1]).reversed() + hex(p[2]).reversed() + hex(p[3]) + hex(p[4])).toByteArray()
    }

    val HEADER = bytes("75B22630-668E-11CF-A6D9-00AA0062CE6C")
    val FILE_PROPERTIES = bytes("8CABDCA1-A947-11CF-8EE4-00C00C205365")
    val STREAM_PROPERTIES = bytes("B7DC0791-A9B7-11CF-8EE6-00C00C205365")
    val AUDIO_MEDIA = bytes("F8699E40-5B4D-11CF-A8FD-00805F5C442B")
    val DATA = bytes("75B22636-668E-11CF-A6D9-00AA0062CE6C")
    val CONTENT_DESCRIPTION = bytes("75B22633-668E-11CF-A6D9-00AA0062CE6C")
    val EXTENDED_CONTENT_DESCRIPTION = bytes("D2D0A440-E307-11D2-97F0-00A0C95EA850")
    val SIMPLE_INDEX = bytes("33000890-E5B1-11CF-89F4-00A0C90349CB")
}

/** WMA codec identified by the WAVEFORMATEX format tag. */
enum class WmaCodec(val formatTag: Int, val mimeType: String, val ffmpegName: String) {
    WMA_V1(0x0160, "audio/x-ms-wma-v1", "wmav1"),
    WMA_V2(0x0161, "audio/x-ms-wma", "wmav2"),
    WMA_PRO(0x0162, "audio/x-ms-wma-pro", "wmapro"),
    WMA_LOSSLESS(0x0163, "audio/x-ms-wma-lossless", "wmalossless");

    companion object {
        fun fromTag(tag: Int): WmaCodec? = entries.firstOrNull { it.formatTag == tag }
        fun fromMimeType(mime: String): WmaCodec? = entries.firstOrNull { it.mimeType == mime }
    }
}

class AsfAudioStream(
    val streamNumber: Int,
    val codec: WmaCodec,
    val channels: Int,
    val sampleRate: Int,
    val avgBytesPerSecond: Int,
    val blockAlign: Int,
    val bitsPerSample: Int,
    val extraData: ByteArray,
) {
    val bitRate: Int get() = (avgBytesPerSecond.toLong() * 8L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
}

/** Text tags found in the ASF header (all optional). */
class AsfTags(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val trackNumber: Int? = null,
)

class AsfHeader(
    /** Size in bytes of the Header Object (the Data Object starts right after it). */
    val headerSize: Long,
    /** Playable duration in milliseconds (preroll already subtracted), or -1 if unknown. */
    val durationMs: Long,
    val prerollMs: Long,
    val packetCount: Long,
    val minPacketSize: Int,
    val maxPacketSize: Int,
    val audio: AsfAudioStream,
    val tags: AsfTags = AsfTags(),
)

/** Describes the Data Object that follows the header. */
class AsfDataObject(val size: Long, val packetCount: Long) {
    companion object {
        const val HEADER_SIZE = 50
    }
}

object AsfParser {
    private const val OBJECT_HEADER_SIZE = 24
    const val HEADER_PREFIX_SIZE = 30
    const val MAX_HEADER_SIZE = 8 * 1024 * 1024

    fun hasGuid(b: ByteArray, offset: Int, guid: ByteArray): Boolean {
        if (offset < 0 || offset + 16 > b.size) return false
        for (i in 0 until 16) if (b[offset + i] != guid[i]) return false
        return true
    }

    private fun u16(b: ByteArray, o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)
    private fun u32(b: ByteArray, o: Int): Long =
        (u16(b, o).toLong()) or (u16(b, o + 2).toLong() shl 16)
    private fun s64(b: ByteArray, o: Int): Long = u32(b, o) or (u32(b, o + 4) shl 32)

    /** Reads the header object size from the first 30 bytes, validating the GUID. */
    fun headerObjectSize(prefix: ByteArray): Long {
        if (prefix.size < HEADER_PREFIX_SIZE || !hasGuid(prefix, 0, AsfGuids.HEADER)) throw AsfException("Not an ASF header")
        val size = s64(prefix, 16)
        if (size < HEADER_PREFIX_SIZE || size > MAX_HEADER_SIZE) throw AsfException("Unreasonable ASF header size: $size")
        return size
    }

    /** [header] is the complete Header Object including its 30-byte prefix. */
    fun parseHeader(header: ByteArray): AsfHeader {
        val headerSize = headerObjectSize(header)
        if (header.size < headerSize) throw AsfException("Truncated ASF header")
        var pos = HEADER_PREFIX_SIZE
        var duration100ns = -1L
        var preroll = 0L
        var packets = 0L
        var minPacket = 0
        var maxPacket = 0
        var audio: AsfAudioStream? = null
        var sawFileProps = false
        var title: String? = null
        var author: String? = null
        var album: String? = null
        var albumArtist: String? = null
        var genre: String? = null
        var track: Int? = null

        while (pos + OBJECT_HEADER_SIZE <= headerSize) {
            val size = s64(header, pos + 16)
            if (size < OBJECT_HEADER_SIZE || pos + size > headerSize) break
            val body = pos + OBJECT_HEADER_SIZE
            when {
                hasGuid(header, pos, AsfGuids.FILE_PROPERTIES) -> {
                    // file id(16) file size(8) creation(8) data packets(8) play duration(8) send duration(8)
                    // preroll(8) flags(4) min packet(4) max packet(4) max bitrate(4)
                    if (size >= OBJECT_HEADER_SIZE + 80) {
                        packets = s64(header, body + 32)
                        duration100ns = s64(header, body + 40)
                        preroll = s64(header, body + 56)
                        minPacket = u32(header, body + 68).toInt()
                        maxPacket = u32(header, body + 72).toInt()
                        sawFileProps = true
                    }
                }
                hasGuid(header, pos, AsfGuids.STREAM_PROPERTIES) -> if (audio == null) audio = parseStream(header, body, (size - OBJECT_HEADER_SIZE).toInt())
                hasGuid(header, pos, AsfGuids.CONTENT_DESCRIPTION) -> {
                    // 5 WORD lengths (title, author, copyright, description, rating) then the UTF-16LE strings
                    val end = body + (size - OBJECT_HEADER_SIZE).toInt()
                    if (body + 10 <= end) {
                        val tl = u16(header, body); val al = u16(header, body + 2)
                        var o = body + 10
                        if (o + tl <= end) { title = utf16(header, o, tl); o += tl }
                        if (o + al <= end) author = utf16(header, o, al)
                    }
                }
                hasGuid(header, pos, AsfGuids.EXTENDED_CONTENT_DESCRIPTION) -> {
                    val end = body + (size - OBJECT_HEADER_SIZE).toInt()
                    var o = body
                    if (o + 2 <= end) {
                        val count = u16(header, o); o += 2
                        for (i in 0 until count) {
                            if (o + 2 > end) break
                            val nameLen = u16(header, o); o += 2
                            if (o + nameLen + 4 > end) break
                            val name = utf16(header, o, nameLen); o += nameLen
                            val type = u16(header, o); val valueLen = u16(header, o + 2); o += 4
                            if (o + valueLen > end) break
                            val text: String? = when (type) {
                                0 -> utf16(header, o, valueLen)
                                3 -> if (valueLen >= 4) u32(header, o).toString() else null
                                5 -> if (valueLen >= 2) u16(header, o).toString() else null
                                4 -> if (valueLen >= 8) s64(header, o).toString() else null
                                else -> null
                            }
                            o += valueLen
                            if (text.isNullOrBlank()) continue
                            when (name) {
                                "WM/AlbumTitle" -> album = text
                                "WM/AlbumArtist" -> albumArtist = text
                                "WM/Genre" -> genre = genre ?: text
                                "WM/TrackNumber", "WM/Track" -> if (type != 0 || track == null) track = text.trim().takeWhile { it.isDigit() }.toIntOrNull() ?: track
                                "Title" -> if (title.isNullOrBlank()) title = text
                                "Author" -> if (author.isNullOrBlank()) author = text
                            }
                        }
                    }
                }
            }
            pos += size.toInt()
        }
        if (!sawFileProps) throw AsfException("ASF file properties missing")
        val stream = audio ?: throw AsfException("No supported WMA audio stream")
        val durationMs = if (duration100ns > 0) duration100ns / 10_000L - preroll else -1L
        val tags = AsfTags(title.clean(), author.clean(), album.clean(), albumArtist.clean(), genre.clean(), track?.takeIf { it > 0 })
        return AsfHeader(headerSize, durationMs, preroll, packets, minPacket, maxPacket, stream, tags)
    }

    private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

    private fun utf16(b: ByteArray, o: Int, len: Int): String =
        if (len <= 0) "" else String(b, o, len and 1.inv(), Charsets.UTF_16LE).trimEnd('\u0000')

    private fun parseStream(b: ByteArray, body: Int, bodySize: Int): AsfAudioStream? {
        // stream type(16) error-correction type(16) time offset(8) type-specific len(4) ec len(4) flags(2) reserved(4)
        if (bodySize < 54) return null
        if (!hasGuid(b, body, AsfGuids.AUDIO_MEDIA)) return null
        val typeLen = u32(b, body + 40).toInt()
        val streamNumber = u16(b, body + 48) and 0x7F
        val fmt = body + 54
        if (typeLen < 18 || fmt + typeLen > b.size || 54 + typeLen > bodySize) return null
        val tag = u16(b, fmt)
        val codec = WmaCodec.fromTag(tag) ?: return null
        val channels = u16(b, fmt + 2)
        val sampleRate = u32(b, fmt + 4).toInt()
        val avgBytes = u32(b, fmt + 8).toInt()
        val blockAlign = u16(b, fmt + 12)
        val bits = u16(b, fmt + 14)
        val cbSize = minOf(u16(b, fmt + 16), typeLen - 18)
        if (channels <= 0 || sampleRate <= 0 || blockAlign <= 0) return null
        val extra = b.copyOfRange(fmt + 18, fmt + 18 + cbSize)
        return AsfAudioStream(streamNumber, codec, channels, sampleRate, avgBytes, blockAlign, bits, extra)
    }

    /** Parses the 50-byte Data Object header. Returns null if the bytes are not a Data Object. */
    fun parseDataObject(b: ByteArray): AsfDataObject? {
        if (b.size < AsfDataObject.HEADER_SIZE || !hasGuid(b, 0, AsfGuids.DATA)) return null
        return AsfDataObject(size = s64(b, 16), packetCount = s64(b, 40))
    }

    /** Simple Index Object: returns (interval in 100ns units, packet number per entry), or null. */
    fun parseSimpleIndex(b: ByteArray): Pair<Long, IntArray>? {
        if (b.size < 56 || !hasGuid(b, 0, AsfGuids.SIMPLE_INDEX)) return null
        val interval = s64(b, 40)
        val count = u32(b, 52).toInt()
        if (interval <= 0 || count <= 0 || count > 10_000_000) return null
        val available = (b.size - 56) / 6
        val n = minOf(count, available)
        if (n <= 0) return null
        val packets = IntArray(n) { i -> u32(b, 56 + i * 6).toInt() }
        return interval to packets
    }
}

/** A complete WMA frame ("media object") reassembled from one or more payload fragments. */
class AsfSample(val timeMs: Long, val data: ByteArray)

/**
 * Splits fixed-size ASF data packets into complete audio samples of one stream.
 * Handles error correction data, single / multiple payloads, fragmented media objects and compressed payloads.
 * Incomplete objects (e.g. right after a seek) are dropped rather than emitted corrupted.
 */
class AsfPacketParser(private val streamNumber: Int, private val prerollMs: Long) {
    private var objNumber = -1
    private var objSize = 0
    private var objTime = 0L
    private var filled = 0
    private var objData: ByteArray? = null

    fun reset() {
        objNumber = -1
        objData = null
        filled = 0
    }

    private class Cursor(val b: ByteArray, var pos: Int, val end: Int) {
        fun has(n: Int) = pos + n <= end
        fun u8(): Int = b[pos++].toInt() and 0xFF
        fun u16(): Int { val v = (b[pos].toInt() and 0xFF) or ((b[pos + 1].toInt() and 0xFF) shl 8); pos += 2; return v }
        fun u32(): Long { val v = (u16().toLong()) or (u16().toLong() shl 16); return v }
        /** Variable length field: 0=absent, 1=BYTE, 2=WORD, 3=DWORD. */
        fun typed(type: Int, default: Long = 0): Long = when (type and 3) {
            3 -> u32()
            2 -> u16().toLong()
            1 -> u8().toLong()
            else -> default
        }
        fun need(n: Int) { if (!has(n)) throw AsfException("Truncated ASF packet") }
    }

    /** [packet] holds exactly one data packet of [length] bytes. Emits samples via [sink]. */
    fun parse(packet: ByteArray, length: Int, sink: (AsfSample) -> Unit) {
        try {
            parseInternal(packet, length, sink)
        } catch (_: AsfException) {
            // A malformed packet must not abort playback; drop any partial object and continue.
            reset()
        } catch (_: IndexOutOfBoundsException) {
            reset()
        }
    }

    private fun parseInternal(packet: ByteArray, length: Int, sink: (AsfSample) -> Unit) {
        val c = Cursor(packet, 0, length)
        c.need(1)
        var first = c.u8()
        if (first and 0x80 != 0) {
            // Error correction data present: flags byte (low nibble = data length) already read.
            val ecLen = first and 0x0F
            c.need(ecLen + 1)
            c.pos += ecLen
            first = c.u8()
        }
        c.need(1)
        val lengthFlags = first
        val propertyFlags = c.u8()
        val multiple = lengthFlags and 0x01 != 0
        val packetLength = c.typed(lengthFlags shr 5, length.toLong()).toInt()
        c.typed(lengthFlags shr 1)                       // sequence (ignored)
        val padding = c.typed(lengthFlags shr 3).toInt()
        c.need(6)
        c.u32()                                          // send time
        c.u16()                                          // duration
        val dataEnd = minOf(length, if (packetLength in 1..length) packetLength else length) - padding
        if (dataEnd <= c.pos) return

        var payloadCount = 1
        var payloadLengthType = 0
        if (multiple) {
            c.need(1)
            val pf = c.u8()
            payloadCount = pf and 0x3F
            payloadLengthType = pf shr 6
        }
        val body = Cursor(packet, c.pos, dataEnd)
        for (i in 0 until payloadCount) {
            if (!body.has(1)) break
            val num = body.u8()
            val stream = num and 0x7F
            body.need(0)
            val seq = body.typed(propertyFlags shr 4)
            val fragOffset = body.typed(propertyFlags shr 2)
            val replicatedLen = body.typed(propertyFlags).toInt()
            body.need(replicatedLen)
            val replicatedStart = body.pos
            body.pos += replicatedLen
            val payloadLen = if (multiple) body.typed(payloadLengthType).toInt() else body.end - body.pos
            if (payloadLen < 0 || body.pos + payloadLen > body.end) throw AsfException("Invalid payload length")
            val payloadStart = body.pos
            body.pos += payloadLen
            if (stream != streamNumber) continue

            if (replicatedLen == 1) {
                // Compressed payload: sub-payloads, each prefixed by a 1-byte length.
                val delta = packet[replicatedStart].toInt() and 0xFF
                var t = fragOffset
                val sub = Cursor(packet, payloadStart, payloadStart + payloadLen)
                while (sub.has(1)) {
                    val n = sub.u8()
                    if (!sub.has(n)) break
                    sink(AsfSample(t - prerollMs, packet.copyOfRange(sub.pos, sub.pos + n)))
                    sub.pos += n
                    t += delta
                }
                continue
            }
            if (replicatedLen < 8) continue
            val rc = Cursor(packet, replicatedStart, replicatedStart + replicatedLen)
            val size = rc.u32()
            val time = rc.u32()
            handleFragment(seq.toInt(), fragOffset.toInt(), size, time, packet, payloadStart, payloadLen, sink)
        }
    }

    private fun handleFragment(
        mediaObject: Int, offset: Int, size: Long, timeMs: Long,
        src: ByteArray, start: Int, len: Int, sink: (AsfSample) -> Unit,
    ) {
        if (size <= 0 || size >= (1 shl 24)) { reset(); return }
        if (offset == 0) {
            objNumber = mediaObject
            objSize = size.toInt()
            objTime = timeMs
            objData = ByteArray(objSize)
            filled = 0
        } else if (objData == null || mediaObject != objNumber || size.toInt() != objSize || offset != filled) {
            // Fragment of an object whose beginning we never saw (or out of order): drop it.
            reset()
            return
        }
        val data = objData ?: return
        if (len > objSize - filled) { reset(); return }
        System.arraycopy(src, start, data, filled, len)
        filled += len
        if (filled == objSize) {
            sink(AsfSample(objTime - prerollMs, data))
            reset()
        }
    }
}

/**
 * Codec parameters FFmpeg's WMA decoders need besides the extradata (block_align, bit_rate and bits per
 * sample). Carried in Format.initializationData[1] as three big-endian ints.
 */
object WmaCodecParams {
    const val SIZE = 12

    fun encode(blockAlign: Int, bitRate: Int, bitsPerSample: Int): ByteArray {
        val out = ByteArray(SIZE)
        fun put(i: Int, v: Int) {
            out[i] = (v ushr 24).toByte(); out[i + 1] = (v ushr 16).toByte()
            out[i + 2] = (v ushr 8).toByte(); out[i + 3] = v.toByte()
        }
        put(0, blockAlign); put(4, bitRate); put(8, bitsPerSample)
        return out
    }

    /** Returns [blockAlign, bitRate, bitsPerSample] or zeros if absent/invalid. */
    fun decode(b: ByteArray?): IntArray {
        if (b == null || b.size < SIZE) return intArrayOf(0, 0, 0)
        fun get(i: Int) = ((b[i].toInt() and 0xFF) shl 24) or ((b[i + 1].toInt() and 0xFF) shl 16) or
            ((b[i + 2].toInt() and 0xFF) shl 8) or (b[i + 3].toInt() and 0xFF)
        return intArrayOf(get(0), get(4), get(8))
    }
}

/** Seek table derived from the optional ASF Simple Index Object (or a linear estimate without one). */
class AsfSeekTable(
    val dataStart: Long,
    val packetSize: Int,
    val packetCount: Long,
    val durationUs: Long,
    val prerollUs: Long,
    /** Index interval in microseconds, or 0 when there is no index. */
    val indexIntervalUs: Long,
    val indexPackets: IntArray?,
) {
    class Point(val timeUs: Long, val position: Long)

    fun pointFor(timeUs: Long): Point {
        val t = timeUs.coerceAtLeast(0)
        val idx = indexPackets
        if (idx != null && indexIntervalUs > 0) {
            val entry = ((t + prerollUs) / indexIntervalUs).toInt().coerceIn(0, idx.lastIndex)
            val packet = idx[entry].toLong().coerceIn(0, maxOf(packetCount - 1, 0))
            return Point((entry * indexIntervalUs - prerollUs).coerceAtLeast(0), dataStart + packet * packetSize)
        }
        if (packetCount <= 0 || durationUs <= 0) return Point(0, dataStart)
        val packet = ((t.toDouble() / durationUs) * packetCount).toLong().coerceIn(0, packetCount - 1)
        return Point((packet.toDouble() / packetCount * durationUs).toLong(), dataStart + packet * packetSize)
    }
}
