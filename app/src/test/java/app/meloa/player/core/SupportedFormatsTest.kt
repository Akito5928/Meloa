package app.meloa.player.core

import app.meloa.player.core.util.SupportedFormats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportedFormatsTest {
    @Test fun extensionIsLowerCasedAndHandlesOddNames() {
        assertEquals("wma", SupportedFormats.extensionOf("Song.WMA"))
        assertEquals("wma", SupportedFormats.extensionOf("a.b.c.wma"))
        assertEquals("", SupportedFormats.extensionOf("noextension"))
    }

    @Test fun probedFormatsAreWmaAndAiff() {
        listOf("a.wma", "b.WMA", "c.aif", "d.aiff", "e.AIFC").forEach { assertTrue(it, SupportedFormats.needsContainerProbe(it)) }
        listOf("a.mp3", "b.flac", "c.m4a", "d.ogg", "e").forEach { assertFalse(it, SupportedFormats.needsContainerProbe(it)) }
    }

    @Test fun sqlClauseCoversEveryProbedExtension() {
        val clause = SupportedFormats.probedExtensionsSqlClause("_display_name")
        SupportedFormats.probedExtensions.forEach { assertTrue(clause.contains("'%.$it'")) }
        assertTrue(clause.contains(" OR "))
    }
}
