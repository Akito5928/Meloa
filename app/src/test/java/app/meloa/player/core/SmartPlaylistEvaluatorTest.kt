package app.meloa.player.core

import app.meloa.player.core.model.SmartKind
import app.meloa.player.core.model.SmartRule
import app.meloa.player.core.util.SmartPlaylistEvaluator
import app.meloa.player.testTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartPlaylistEvaluatorTest {
    private val tracks = listOf(
        testTrack(1, fav = true, plays = 5, lastPlayed = 100, artist = "Aimer", genre = "Pop"),
        testTrack(2, fav = false, plays = 0, lastPlayed = null, artist = "Other", genre = "Rock"),
        testTrack(3, fav = true, plays = 9, lastPlayed = 300, artist = "aimer", genre = "Pop"),
    )

    @Test fun favorites() =
        assertEquals(setOf(1L, 3L), SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.FAVORITES), tracks).map { it.id }.toSet())

    @Test fun mostPlayedExcludesZeroAndOrdersDescending() =
        assertEquals(listOf(3L, 1L), SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.MOST_PLAYED), tracks).map { it.id })

    @Test fun recentlyPlayedExcludesNeverPlayed() =
        assertEquals(listOf(3L, 1L), SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.RECENTLY_PLAYED), tracks).map { it.id })

    @Test fun recentlyAddedHonoursLimit() =
        assertEquals(listOf(3L), SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.RECENTLY_ADDED, limit = 1), tracks).map { it.id })

    @Test fun artistIsCaseInsensitive() =
        assertEquals(setOf(1L, 3L), SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.ARTIST, "AIMER"), tracks).map { it.id }.toSet())

    @Test fun blankValueMatchesNothing() =
        assertEquals(emptyList<Long>(), SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.GENRE, " "), tracks).map { it.id })
}
