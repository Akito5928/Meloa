package app.meloa.player.core.util

import app.meloa.player.core.model.SortDirection
import app.meloa.player.core.model.SortField
import app.meloa.player.core.model.Track
import java.text.Collator
import java.util.Locale

/** Sorting with a locale-aware collator (Japanese-friendly). Tracks without a value always sort last. */
object TrackSorter {
    private val collator: Collator by lazy { Collator.getInstance(Locale.JAPANESE) }

    fun compareText(a: String, b: String): Int = collator.compare(a, b)

    private fun byText(selector: (Track) -> String) = Comparator<Track> { a, b ->
        collator.compare(selector(a), selector(b))
    }

    private val tieBreak: Comparator<Track> =
        byText { it.displayTitle }.then(compareBy { it.id })

    fun sort(tracks: List<Track>, field: SortField, direction: SortDirection): List<Track> {
        if (field == SortField.LAST_PLAYED) {
            val (played, never) = tracks.partition { it.lastPlayedAt != null }
            var cmp: Comparator<Track> = compareBy { it.lastPlayedAt ?: 0L }
            if (direction == SortDirection.DESC) cmp = cmp.reversed()
            return played.sortedWith(cmp.then(tieBreak)) + never.sortedWith(tieBreak)
        }
        var cmp: Comparator<Track> = when (field) {
            SortField.TITLE -> byText { it.displayTitle }
            SortField.ARTIST -> byText { it.displayArtist }
            SortField.ALBUM -> byText { it.displayAlbum }
            SortField.DATE_ADDED -> compareBy { it.dateAdded }
            SortField.PLAY_COUNT -> compareBy { it.playCount }
            SortField.DURATION -> compareBy { it.durationMs }
            SortField.FILE_NAME -> byText { it.displayName }
            SortField.LAST_PLAYED -> tieBreak
        }
        if (direction == SortDirection.DESC) cmp = cmp.reversed()
        return tracks.sortedWith(cmp.then(tieBreak))
    }

    /** Album / disc / track order used on album detail screens. */
    val albumOrder: Comparator<Track> =
        compareBy<Track> { it.discNumber }.thenBy { it.trackNumber }.then(byText { it.displayTitle })
}
