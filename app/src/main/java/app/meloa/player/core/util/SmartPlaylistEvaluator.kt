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
                    tracks.filter { value.isNotEmpty() && (it.artist ?: "").trim().equals(value, ignoreCase = true) },
                    SortField.TITLE, SortDirection.ASC,
                ).take(limit)
            SmartKind.GENRE ->
                TrackSorter.sort(
                    tracks.filter { value.isNotEmpty() && (it.genre ?: "").trim().equals(value, ignoreCase = true) },
                    SortField.TITLE, SortDirection.ASC,
                ).take(limit)
        }
    }
}
