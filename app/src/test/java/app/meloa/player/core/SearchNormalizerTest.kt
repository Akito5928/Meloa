package app.meloa.player.core

import app.meloa.player.core.util.SearchNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizerTest {
    @Test
    fun katakanaMatchesHiragana() {
        assertEquals(SearchNormalizer.normalize("ミュージック"), SearchNormalizer.normalize("みゅーじっく").replace("ー", "ー"))
        assertTrue(SearchNormalizer.matches(SearchNormalizer.normalize("ユーミン"), SearchNormalizer.tokens("ゆーみん")))
    }

    @Test
    fun fullWidthAndHalfWidthAreEquivalent() {
        assertTrue(SearchNormalizer.matches(SearchNormalizer.normalize("ＡＢＣ Song"), SearchNormalizer.tokens("abc")))
        assertTrue(SearchNormalizer.matches(SearchNormalizer.normalize("ｶﾗｵｹ"), SearchNormalizer.tokens("カラオケ")))
    }

    @Test
    fun allTokensMustMatch() {
        val text = SearchNormalizer.normalize("Hello World Artist")
        assertTrue(SearchNormalizer.matches(text, SearchNormalizer.tokens("hello artist")))
        assertFalse(SearchNormalizer.matches(text, SearchNormalizer.tokens("hello missing")))
    }

    @Test
    fun blankQueryMatchesNothing() {
        assertFalse(SearchNormalizer.matches("anything", SearchNormalizer.tokens("   ")))
    }
}
