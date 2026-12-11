package app.meloa.player.playback

import app.meloa.player.playback.aiff.AiffException
import app.meloa.player.playback.aiff.AiffParser
import app.meloa.player.playback.aiff.AiffProbe
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AiffParserTest {
    private fun resource(name: String): ByteArray =
        javaClass.getResourceAsStream("/fixtures/$name")!!.use { it.readBytes() }

    @Test
    fun extendedFloatDecodesCommonSampleRates() {
        // 44100 Hz = 0x400E AC44 0000 0000 0000
        val b44 = byteArrayOf(0x40, 0x0E, 0xAC.toByte(), 0x44, 0, 0, 0, 0, 0, 0)
        assertEquals(44100.0, AiffParser.extendedToDouble(b44, 0), 0.0001)
        // 48000 Hz = 0x400E BB80 0000 0000 0000
        val b48 = byteArrayOf(0x40, 0x0E, 0xBB.toByte(), 0x80.toByte(), 0, 0, 0, 0, 0, 0)
        assertEquals(48000.0, AiffParser.extendedToDouble(b48, 0), 0.0001)
        assertEquals(0.0, AiffParser.extendedToDouble(ByteArray(10), 0), 0.0)
    }

    @Test
    fun parsesRealFilesGeneratedByFfmpeg() {
        val mono = AiffProbe.findFormat(resource("aiff16_mono.aiff"))!!
        assertEquals(1, mono.channels); assertEquals(22050, mono.sampleRate); assertEquals(16, mono.bitsPerSample)
        assertEquals(11025L, mono.numFrames); assertFalse(mono.littleEndian)
        assertEquals(500L, AiffProbe.durationMs(mono))
        val st = AiffProbe.findFormat(resource("aiff24_stereo.aiff"))!!
        assertEquals(2, st.channels); assertEquals(8000, st.sampleRate); assertEquals(24, st.bitsPerSample)
        assertEquals(6, st.frameSize)
        assertEquals(250L, AiffProbe.durationMs(st))
    }

    @Test
    fun sniffAcceptsAiffOnly() {
        assertTrue(AiffParser.isForm(resource("aiff16_mono.aiff")))
        assertFalse(AiffParser.isForm(resource("wma_v1_mono.wma")))
        assertFalse(AiffParser.isForm(ByteArray(4)))
    }

    @Test
    fun bigEndianSamplesAreSwappedToLittleEndian() {
        val b16 = byteArrayOf(0x12, 0x34, 0x56, 0x78)
        AiffParser.toAndroidPcm(b16, 4, 2, alreadyLittleEndian = false)
        assertArrayEquals(byteArrayOf(0x34, 0x12, 0x78, 0x56), b16)
        val b24 = byteArrayOf(1, 2, 3, 4, 5, 6)
        AiffParser.toAndroidPcm(b24, 6, 3, alreadyLittleEndian = false)
        assertArrayEquals(byteArrayOf(3, 2, 1, 6, 5, 4), b24)
        val b32 = byteArrayOf(1, 2, 3, 4)
        AiffParser.toAndroidPcm(b32, 4, 4, alreadyLittleEndian = false)
        assertArrayEquals(byteArrayOf(4, 3, 2, 1), b32)
    }

    @Test
    fun littleEndianAiffCIsLeftUntouchedAnd8BitBecomesUnsigned() {
        val le = byteArrayOf(0x12, 0x34)
        AiffParser.toAndroidPcm(le, 2, 2, alreadyLittleEndian = true)
        assertArrayEquals(byteArrayOf(0x12, 0x34), le)
        val b8 = byteArrayOf(0x00, 0x7F, 0x80.toByte(), 0xFF.toByte())
        AiffParser.toAndroidPcm(b8, 4, 1, alreadyLittleEndian = false)
        assertArrayEquals(byteArrayOf(0x80.toByte(), 0xFF.toByte(), 0x00, 0x7F), b8)
    }

    @Test
    fun unsupportedCompressionIsRejected() {
        val comm = ByteArray(26)
        comm[1] = 2; comm[7] = 16
        System.arraycopy(byteArrayOf(0x40, 0x0E, 0xAC.toByte(), 0x44), 0, comm, 8, 4)
        "ima4".toByteArray().copyInto(comm, 18)
        try {
            AiffParser.parseComm(comm, aifc = true)
            fail("expected AiffException")
        } catch (_: AiffException) {
        }
        "sowt".toByteArray().copyInto(comm, 18)
        assertTrue(AiffParser.parseComm(comm, aifc = true).littleEndian)
    }

    @Test
    fun garbageNeverCrashesTheProbe() {
        assertNull(AiffProbe.findFormat(ByteArray(100)))
        val truncated = resource("aiff16_mono.aiff").copyOf(20)
        assertNull(AiffProbe.findFormat(truncated))
        assertNotNull(AiffProbe.findFormat(resource("aiff16_mono.aiff").copyOf(60)))
    }
}
