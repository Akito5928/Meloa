package app.meloa.player.core

import app.meloa.player.core.model.SortDirection
import app.meloa.player.core.model.SortField
import app.meloa.player.core.util.TrackSorter
import app.meloa.player.testTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class TrackSorterTest {
    @Test
    fun titleAscendingAndDescending() {
        val tracks = listOf(testTrack(1, "banana"), testTrack(2, "apple"), testTrack(3, "cherry"))
        assertEquals(listOf(2L, 1L, 3L), TrackSorter.sort(tracks, SortField.TITLE, SortDirection.ASC).map { it.id })
        assertEquals(listOf(3L, 1L, 2L), TrackSorter.sort(tracks, SortField.TITLE, SortDirection.DESC).map { it.id })
    }

    @Test
    fun lastPlayedPutsNeverPlayedLastInBothDirections() {
        val tracks = listOf(
            testTrack(1, lastPlayed = null), testTrack(2, lastPlayed = 500), testTrack(3, lastPlayed = 900),
        )
        assertEquals(listOf(3L, 2L, 1L), TrackSorter.sort(tracks, SortField.LAST_PLAYED, SortDirection.DESC).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), TrackSorter.sort(tracks, SortField.LAST_PLAYED, SortDirection.ASC).map { it.id })
    }

    @Test
    fun playCountSortIsStableWithTieBreak() {
        val tracks = listOf(testTrack(1, "b", plays = 3), testTrack(2, "a", plays = 3), testTrack(3, "c", plays = 9))
        assertEquals(listOf(3L, 2L, 1L), TrackSorter.sort(tracks, SortField.PLAY_COUNT, SortDirection.DESC).map { it.id })
    }

    @Test
    fun missingTitleFallsBackToFileNameWithoutExtension() {
        val t = testTrack(1, title = null, displayName = "My Song.flac")
        assertEquals("My Song", t.displayTitle)
    }
}
