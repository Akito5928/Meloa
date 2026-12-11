package app.meloa.player.playback

import app.meloa.player.playback.ape.ApeException
import app.meloa.player.playback.ape.ApeParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * No Monkey's Audio encoder is available for generating real fixtures, so this tests the container logic
 * (ported from FFmpeg's ape.c) on a hand-built header. Real-file playback still needs device verification.
 */
class ApeParserTest {
    private fun le(b: ByteArray, o: Int, v: Long, n: Int) { for (i in 0 until n) b[o + i] = (v shr (8 * i)).toByte() }

    private fun header(version: Int = 3990, frames: Int = 3, channels: Int = 2, bps: Int = 16): ByteArray {
        val b = ByteArray(52 + 24 + 4 * frames)
        "MAC ".toByteArray().copyInto(b, 0)
        le(b, 4, version.toLong(), 2)
        le(b, 8, 52, 4); le(b, 12, 24, 4); le(b, 16, 4L * frames, 4)
        le(b, 52, 2000, 2); le(b, 54, 0, 2)
        le(b, 56, 73728, 4); le(b, 60, 1000, 4); le(b, 64, frames.toLong(), 4)
        le(b, 68, bps.toLong(), 2); le(b, 70, channels.toLong(), 2); le(b, 72, 44100, 4)
        // seek table: entry 0 unused, then absolute positions
        if (frames >= 3) { le(b, 76 + 4, 1090, 4); le(b, 76 + 8, 1590, 4) }
        return b
    }

    @Test
    fun parsesHeaderFields() {
        val h = ApeParser.parse(header(), fileLength = 2000)
        assertEquals(3990, h.version); assertEquals(2000, h.compressionType)
        assertEquals(2, h.channels); assertEquals(16, h.bitsPerSample); assertEquals(44100, h.sampleRate)
        assertEquals(73728, h.blocksPerFrame)
        assertEquals(2L * 73728 + 1000, h.totalSamples)
        assertEquals(3, h.frames.size)
        assertEquals(73728 * 1000L / 1000 * 0 + (2L * 73728 + 1000) * 1000 / 44100, h.durationMs)
    }

    @Test
    fun framePositionsAreAlignedBackAndSizesRoundedToFourBytes() {
        val f = ApeParser.parse(header(), fileLength = 2000).frames
        // first frame starts after descriptor(52) + header(24) + seek table(12)
        assertEquals(88L, f[0].position); assertEquals(0, f[0].skip); assertEquals(1004, f[0].size)
        // second frame at 1090: 2 bytes misaligned -> read from 1088, skip 2
        assertEquals(1088L, f[1].position); assertEquals(2, f[1].skip); assertEquals(504, f[1].size)
        // last frame sized from the file length
        assertEquals(1588L, f[2].position); assertEquals(412, f[2].size)
        assertEquals(1000, f[2].blocks); assertEquals(73728, f[0].blocks)
        assertTrue("frames overlap by 4 bytes, which the extractor must handle", f[0].position + f[0].size > f[1].position)
    }

    @Test
    fun lastFrameFallsBackWhenFileLengthIsUnknown() {
        val f = ApeParser.parse(header(), fileLength = -1).frames
        assertEquals(8004, f[2].size) // blocks * 8 = 8000, plus 2 skip bytes, rounded up to 4
    }

    @Test
    fun extraDataMatchesWhatTheFfmpegDecoderExpects() {
        val h = ApeParser.parse(header(), 2000)
        assertArrayEquals(byteArrayOf(0x96.toByte(), 0x0F, 0xD0.toByte(), 0x07, 0, 0), h.extraData()) // 3990, 2000, 0
    }

    @Test
    fun packetHasBlocksAndSkipPrefix() {
        val f = ApeParser.parse(header(), 2000).frames[1]
        val p = ApeParser.buildPacket(f, ByteArray(504) { 7 }, 504)
        assertEquals(8 + 504, p.size)
        assertArrayEquals(byteArrayOf(0x00, 0x20, 0x01, 0x00), p.copyOfRange(0, 4)) // 73728 little-endian
        assertArrayEquals(byteArrayOf(2, 0, 0, 0), p.copyOfRange(4, 8))
        assertEquals(7, p[8].toInt())
    }

    @Test
    fun oldVersionsAndGarbageAreRejected() {
        for (bad in listOf(header(version = 3970), ByteArray(80), header(channels = 6), header(bps = 12))) {
            try {
                ApeParser.parse(bad, 2000)
                fail("expected ApeException")
            } catch (_: ApeException) {
            }
        }
    }

    @Test
    fun sniffMatchesOnlyTheMacSignature() {
        assertTrue(ApeParser.isApe("MAC 1234".toByteArray()))
        assertFalse(ApeParser.isApe("RIFF".toByteArray()))
    }
}
