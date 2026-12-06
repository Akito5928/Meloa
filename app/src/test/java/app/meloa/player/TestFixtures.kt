package app.meloa.player

import app.meloa.player.core.model.Track

fun testTrack(
    id: Long,
    title: String? = "Song $id",
    artist: String? = "Artist",
    album: String? = "Album",
    genre: String? = null,
    durationMs: Long = 200_000,
    fav: Boolean = false,
    plays: Int = 0,
    lastPlayed: Long? = null,
    added: Long = id * 1000,
    displayName: String = "file$id.mp3",
    size: Long = 1000L + id,
    folder: String? = "Music/",
) = Track(
    id = id, mediaStoreId = id + 100, contentUri = "content://media/external/audio/media/$id",
    displayName = displayName, title = title, artist = artist, album = album, albumArtist = null,
    genre = genre, folderPath = folder, durationMs = durationMs, mimeType = "audio/mpeg", sizeBytes = size,
    dateAdded = added, dateModified = added, trackNumber = 0, discNumber = 0,
    isFavorite = fav, playCount = plays, lastPlayedAt = lastPlayed,
)
