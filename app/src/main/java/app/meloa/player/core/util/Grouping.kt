package app.meloa.player.core.util

import app.meloa.player.core.model.AlbumGroup
import app.meloa.player.core.model.NamedGroup
import app.meloa.player.core.model.Track
import app.meloa.player.core.model.UNKNOWN_FOLDER

object Grouping {
    fun albumKey(t: Track): String = (t.albumArtist ?: t.artist ?: "") + "\u0001" + (t.album ?: "")
    fun artistKey(t: Track): String = t.displayArtist
    fun folderKey(t: Track): String = t.folderPath ?: ""
    fun genreKey(t: Track): String = t.displayGenre

    fun albums(tracks: List<Track>): List<AlbumGroup> =
        tracks.groupBy { albumKey(it) }.map { (key, list) ->
            val first = list.first()
            AlbumGroup(
                key = key,
                name = first.displayAlbum,
                artist = (first.albumArtist?.takeIf { it.isNotBlank() }) ?: first.displayArtist,
                trackCount = list.size,
                artworkUri = first.contentUri,
            )
        }.sortedWith { a, b -> TrackSorter.compareText(a.name, b.name) }

    fun artists(tracks: List<Track>): List<NamedGroup> = named(tracks, { artistKey(it) }) { it }

    fun genres(tracks: List<Track>): List<NamedGroup> = named(tracks, { genreKey(it) }) { it }

    fun folders(tracks: List<Track>): List<NamedGroup> =
        named(tracks, { folderKey(it) }) { key ->
            key.trimEnd('/').substringAfterLast('/').ifBlank { UNKNOWN_FOLDER }
        }

    private fun named(
        tracks: List<Track>,
        keyOf: (Track) -> String,
        nameOf: (String) -> String,
    ): List<NamedGroup> =
        tracks.groupBy(keyOf).map { (key, list) ->
            NamedGroup(key, nameOf(key), list.size, list.first().contentUri)
        }.sortedWith { a, b -> TrackSorter.compareText(a.name, b.name) }

    fun folderLabel(key: String): String = key.trimEnd('/').substringAfterLast('/').ifBlank { UNKNOWN_FOLDER }
}
