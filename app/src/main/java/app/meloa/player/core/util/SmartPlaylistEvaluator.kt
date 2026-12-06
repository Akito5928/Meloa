package app.meloa.player.core.util

import app.meloa.player.core.model.SmartKind
import app.meloa.player.core.model.SmartRule
import app.meloa.player.core.model.SortDirection
import app.meloa.player.core.model.SortField
import app.meloa.player.core.model.Track

object SmartPlaylistEvaluator {
    fun evaluate(rule: SmartRule, tracks: List<Track>): List<Track> {
        val limit = rule.limit.coerceIn(1, 5000)
        val value = rule.value?.trim().orEmpty()
        return when (rule.kind) {
            SmartKind.FAVORITES ->
                TrackSorter.sort(tracks.filter { it.isFavorite }, SortField.TITLE, SortDirection.ASC).take(limit)
            SmartKind.RECENTLY_ADDED ->
                tracks.sortedByDescending { it.dateAdded }.take(limit)
            SmartKind.MOST_PLAYED ->
                tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(limit)
            SmartKind.RECENTLY_PLAYED ->
                tracks.filter { it.lastPlayedAt != null }.sortedByDescending { it.lastPlayedAt }.take(limit)
            SmartKind.ARTIST ->
                TrackSorter.sort(
                    tracks.filter { value.isNotEmpty() && it.displayArtist.equals(value, ignoreCase = true) },
                    SortField.TITLE, SortDirection.ASC,
                ).take(limit)
            SmartKind.GENRE ->
                TrackSorter.sort(
                    tracks.filter { value.isNotEmpty() && it.displayGenre.equals(value, ignoreCase = true) },
                    SortField.TITLE, SortDirection.ASC,
                ).take(limit)
        }
    }

    fun describe(rule: SmartRule): String = when (rule.kind) {
        SmartKind.FAVORITES -> "All favorite songs"
        SmartKind.RECENTLY_ADDED -> "Latest ${rule.limit} added songs"
        SmartKind.MOST_PLAYED -> "Top ${rule.limit} most played songs"
        SmartKind.RECENTLY_PLAYED -> "Latest ${rule.limit} played songs"
        SmartKind.ARTIST -> "Songs by ${rule.value.orEmpty()}"
        SmartKind.GENRE -> "Songs in genre ${rule.value.orEmpty()}"
    }
}
