package app.meloa.player.core

import app.meloa.player.core.model.HomeSection
import app.meloa.player.core.model.HomeSectionCodec
import app.meloa.player.core.model.DetailKind
import app.meloa.player.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun homeSectionsRoundTrip() {
        val list = HomeSectionCodec.defaults().reversed().mapIndexed { i, c -> c.copy(visible = i % 2 == 0) }
        assertEquals(list, HomeSectionCodec.decode(HomeSectionCodec.encode(list)))
    }

    @Test
    fun homeSectionsDecodeIgnoresUnknownAndAppendsMissing() {
        val decoded = HomeSectionCodec.decode("BOGUS:1,FAVORITES:0")
        assertEquals(HomeSection.FAVORITES, decoded.first().section)
        assertFalse(decoded.first().visible)
        assertEquals(HomeSection.entries.size, decoded.size)
        assertTrue(decoded.drop(1).all { it.visible })
    }

    @Test
    fun routeKeysSurviveSlashesAndControlCharacters() {
        val key = "Music/Some Folder/\u0001 日本語?&="
        val route = Routes.detail(DetailKind.FOLDER, key)
        assertFalse(route.removePrefix("detail/FOLDER/").contains('/'))
        assertEquals(key, Routes.decodeKey(route.substringAfterLast('/')))
        assertEquals("", Routes.decodeKey(Routes.encodeKey("")))
    }
}
