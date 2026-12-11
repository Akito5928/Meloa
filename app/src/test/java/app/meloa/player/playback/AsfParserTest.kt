package app.meloa.player.playback

import app.meloa.player.playback.asf.AsfException
import app.meloa.player.playback.asf.AsfGuids
import app.meloa.player.playback.asf.AsfPacketParser
import app.meloa.player.playback.asf.AsfParser
import app.meloa.player.playback.asf.AsfSeekTable
import app.meloa.player.playback.asf.WmaCodec
import app.meloa.player.playback.asf.WmaCodecParams
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.zip.Adler32

/**
 * Parses real WMA files (generated with FFmpeg's WMA encoder from a synthetic sine wave) and checks the
 * extracted frames against the packets FFmpeg's own ASF demuxer produced for the same files
 * (size, timestamp and checksum of every frame, stored in the *.ref.txt files).
 */
class AsfParserTest {
    private fun resource(name: String): ByteArray =
        javaClass.getResourceAsStream("/fixtures/$name")!!.use { it.readBytes() }

    private class Parsed(val header: app.meloa.player.playback.asf.AsfHeader, val frames: List<Triple<Long, Int, String>>)

    private fun parse(name: String): Parsed {
        val file = resource(name)
        val size = AsfParser.headerObjectSize(file).toInt()
        val header = AsfParser.parseHeader(file.copyOfRange(0, size))
        val dobj = AsfParser.parseDataObject(file.copyOfRange(size, size + 50))!!
        val packetSize = header.maxPacketSize
        val parser = AsfPacketParser(header.audio.streamNumber, header.prerollMs)
        val frames = ArrayList<Triple<Long, Int, String>>()
        for (i in 0 until dobj.packetCount.toInt()) {
            val off = size + 50 + i * packetSize
            parser.parse(file.copyOfRange(off, off + packetSize), packetSize) { s ->
                val ad = Adler32().apply { update(s.data) }
                frames += Triple(maxOf(s.timeMs, 0), s.data.size, "%08x".format(ad.value))
            }
        }
        return Parsed(header, frames)
    }

    private fun reference(name: String): List<Triple<Long, Int, String>> =
        String(resource(name), Charsets.UTF_8).lines().filter { it.startsWith("P ") }.map {
            val p = it.split(' ')
            Triple(p[1].toLong(), p[2].toInt(), p[3])
        }

    private fun assertMatchesFfmpeg(file: String) {
        val parsed = parse("$file.wma")
        val ref = reference("$file.ref.txt")
        assertEquals("frame count", ref.size, parsed.frames.size)
        assertEquals(ref, parsed.frames)
    }

    @Test fun stereoWma2MatchesFfmpegDemuxer() = assertMatchesFfmpeg("wma_v2_stereo_tags")
    @Test fun smallPacketsWithMultiplePayloadsMatchFfmpegDemuxer() = assertMatchesFfmpeg("wma_v2_small_packets")
    @Test fun wma1MonoMatchesFfmpegDemuxer() = assertMatchesFfmpeg("wma_v1_mono")

    @Test
    fun headerDescribesTheAudioStream() {
        val a = parse("wma_v2_stereo_tags.wma").header.audio
        assertEquals(WmaCodec.WMA_V2, a.codec)
        assertEquals(2, a.channels)
        assertEquals(44100, a.sampleRate)
        assertEquals(743, a.blockAlign)
        assertEquals(128000, a.bitRate)
        assertEquals(10, a.extraData.size)
        val m = parse("wma_v1_mono.wma").header.audio
        assertEquals(WmaCodec.WMA_V1, m.codec)
        assertEquals(1, m.channels)
        assertEquals(4, m.extraData.size)
    }

    @Test
    fun durationExcludesPreroll() {
        val h = parse("wma_v2_stereo_tags.wma").header
        assertTrue("duration ${h.durationMs}", h.durationMs in 1900..2100)
    }

    @Test
    fun readsJapaneseAndExtendedTags() {
        val t = parse("wma_v2_stereo_tags.wma").header.tags
        assertEquals("テスト曲", t.title)
        assertEquals("アーティスト", t.artist)
        assertEquals("Album Name", t.album)
        assertEquals("Various", t.albumArtist)
        assertEquals("TestGenre", t.genre)
        assertEquals(3, t.trackNumber)
    }

    @Test
    fun fileWithoutTagsHasNullTags() {
        val t = parse("wma_v1_mono.wma").header.tags
        assertNull(t.title); assertNull(t.artist); assertNull(t.album)
    }

    @Test
    fun rejectsNonAsfData() {
        try {
            AsfParser.headerObjectSize(ByteArray(64))
            fail("expected AsfException")
        } catch (_: AsfException) {
        }
    }

    @Test
    fun rejectsTruncatedHeader() {
        val file = resource("wma_v2_small_packets.wma")
        try {
            AsfParser.parseHeader(file.copyOfRange(0, 200))
            fail("expected AsfException")
        } catch (_: AsfException) {
        }
    }

    @Test
    fun corruptPacketsAreDroppedWithoutThrowing() {
        val file = resource("wma_v2_small_packets.wma")
        val size = AsfParser.headerObjectSize(file).toInt()
        val header = AsfParser.parseHeader(file.copyOfRange(0, size))
        val parser = AsfPacketParser(header.audio.streamNumber, header.prerollMs)
        val garbage = ByteArray(header.maxPacketSize) { (it * 31 + 7).toByte() }
        var emitted = 0
        repeat(20) { parser.parse(garbage, garbage.size) { emitted++ } }
        parser.parse(ByteArray(0), 0) { emitted++ }
        parser.parse(ByteArray(3) { 0x80.toByte() }, 3) { emitted++ }
        assertEquals(0, emitted) // and, above all, no exception
    }

    @Test
    fun startingMidStreamDropsIncompleteLeadingFrameButKeepsTheRest() {
        // Simulates a seek: parsing begins at a later packet, so the first object may be a partial fragment.
        val file = resource("wma_v2_stereo_tags.wma")
        val size = AsfParser.headerObjectSize(file).toInt()
        val header = AsfParser.parseHeader(file.copyOfRange(0, size))
        val dobj = AsfParser.parseDataObject(file.copyOfRange(size, size + 50))!!
        val ref = reference("wma_v2_stereo_tags.ref.txt").map { it.third }.toSet()
        val parser = AsfPacketParser(header.audio.streamNumber, header.prerollMs)
        var count = 0
        for (i in 5 until dobj.packetCount.toInt()) {
            val off = size + 50 + i * header.maxPacketSize
            parser.parse(file.copyOfRange(off, off + header.maxPacketSize), header.maxPacketSize) { s ->
                val ad = Adler32().apply { update(s.data) }
                assertTrue("frame must be an intact original frame", "%08x".format(ad.value) in ref)
                count++
            }
        }
        assertTrue(count > 20)
    }

    @Test
    fun codecParamsRoundTrip() {
        val enc = WmaCodecParams.encode(743, 128000, 16)
        assertArrayEquals(intArrayOf(743, 128000, 16), WmaCodecParams.decode(enc))
        assertArrayEquals(intArrayOf(0, 0, 0), WmaCodecParams.decode(null))
        assertArrayEquals(intArrayOf(0, 0, 0), WmaCodecParams.decode(ByteArray(3)))
    }

    @Test
    fun codecTagAndMimeMapping() {
        assertEquals(WmaCodec.WMA_PRO, WmaCodec.fromTag(0x162))
        assertEquals(WmaCodec.WMA_LOSSLESS, WmaCodec.fromTag(0x163))
        assertEquals("wmalossless", WmaCodec.fromMimeType("audio/x-ms-wma-lossless")!!.ffmpegName)
        assertNull(WmaCodec.fromTag(0x0055))
    }

    @Test
    fun guidsUseAsfByteOrder() {
        // 75B22630-668E-11CF-A6D9-00AA0062CE6C
        val expected = byteArrayOf(0x30, 0x26, 0xB2.toByte(), 0x75, 0x8E.toByte(), 0x66, 0xCF.toByte(), 0x11,
            0xA6.toByte(), 0xD9.toByte(), 0x00, 0xAA.toByte(), 0x00, 0x62, 0xCE.toByte(), 0x6C)
        assertArrayEquals(expected, AsfGuids.HEADER)
    }

    @Test
    fun simpleIndexIsParsedAndUsedForSeeking() {
        val entries = 5
        val obj = ByteArray(56 + entries * 6)
        System.arraycopy(AsfGuids.SIMPLE_INDEX, 0, obj, 0, 16)
        fun le(o: Int, v: Long, n: Int) { for (i in 0 until n) obj[o + i] = (v shr (8 * i)).toByte() }
        le(16, obj.size.toLong(), 8)
        le(40, 10_000_000L, 8)         // 1 second
        le(52, entries.toLong(), 4)
        val packets = intArrayOf(0, 2, 5, 9, 12)
        packets.forEachIndexed { i, p -> le(56 + i * 6, p.toLong(), 4); le(60 + i * 6, 1, 2) }
        val (interval, parsed) = AsfParser.parseSimpleIndex(obj)!!
        assertEquals(10_000_000L, interval)
        assertArrayEquals(packets, parsed)

        val table = AsfSeekTable(dataStart = 1000, packetSize = 3200, packetCount = 13, durationUs = 5_000_000,
            prerollUs = 0, indexIntervalUs = interval / 10, indexPackets = parsed)
        assertEquals(1000L + 5 * 3200L, table.pointFor(2_400_000).position)
        assertEquals(2_000_000L, table.pointFor(2_400_000).timeUs)
        assertEquals(1000L + 12 * 3200L, table.pointFor(60_000_000).position) // clamps to the last entry
        assertEquals(1000L, table.pointFor(-5).position)
    }

    @Test
    fun seekWithoutIndexIsLinearAndPacketAligned() {
        val table = AsfSeekTable(dataStart = 500, packetSize = 100, packetCount = 10, durationUs = 10_000_000,
            prerollUs = 0, indexIntervalUs = 0, indexPackets = null)
        val p = table.pointFor(5_000_000)
        assertEquals(500L + 5 * 100, p.position)
        assertEquals(0L, (p.position - 500) % 100)
        assertNotNull(table.pointFor(99_000_000))
        assertEquals(500L + 9 * 100, table.pointFor(99_000_000).position)
    }

    @Test
    fun indexParserRejectsGarbage() {
        assertNull(AsfParser.parseSimpleIndex(ByteArray(100)))
        assertNull(AsfParser.parseSimpleIndex(ByteArray(10)))
    }
}
