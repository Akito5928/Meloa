package app.meloa.player.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {
    @Test
    fun parsesBasicLines() {
        val lines = LrcParser.parse("[00:01.50]Hello\n[00:05.00]World")
        assertEquals(listOf(1500L, 5000L), lines.map { it.timeMs })
        assertEquals(listOf("Hello", "World"), lines.map { it.text })
    }

    @Test
    fun handlesMultipleTimestampsAndSortsThem() {
        val lines = LrcParser.parse("[00:10.00][00:02.00]Chorus\n[00:05.00]Verse")
        assertEquals(listOf(2000L, 5000L, 10000L), lines.map { it.timeMs })
        assertEquals("Chorus", lines.first().text)
    }

    @Test
    fun appliesOffsetAndNeverGoesNegative() {
        val lines = LrcParser.parse("[offset:500]\n[00:00.20]a\n[00:01.00]b")
        assertEquals(listOf(0L, 500L), lines.map { it.timeMs })
    }

    @Test
    fun supportsThreeDigitAndNoFractions() {
        val lines = LrcParser.parse("[01:02.345]x\n[00:03]y")
        assertEquals(listOf(3000L, 62345L), lines.map { it.timeMs })
    }

    @Test
    fun ignoresMetadataAndGarbageAndBom() {
        val lines = LrcParser.parse("\uFEFF[ti:Title]\n[ar:Someone]\nnot a lyric line\n[00:01.00]ok\n[xx:yy]bad")
        assertEquals(1, lines.size)
        assertEquals("ok", lines[0].text)
    }

    @Test
    fun plainTextHasNoTimestamps() {
        assertTrue(LrcParser.parse("just\nplain\nlyrics").isEmpty())
    }

    @Test
    fun currentIndexFindsActiveLine() {
        val lines = LrcParser.parse("[00:01.00]a\n[00:05.00]b\n[00:09.00]c")
        assertEquals(-1, LrcParser.currentIndex(lines, 500))
        assertEquals(0, LrcParser.currentIndex(lines, 1000))
        assertEquals(1, LrcParser.currentIndex(lines, 8999))
        assertEquals(2, LrcParser.currentIndex(lines, 60_000))
    }
}
