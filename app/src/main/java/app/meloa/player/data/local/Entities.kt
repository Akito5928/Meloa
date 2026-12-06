package app.meloa.player.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import app.meloa.player.core.model.Track

@Entity(
    tableName = "tracks",
    indices = [
        Index(value = ["mediaStoreId"], unique = true),
        Index("title"), Index("artist"), Index("album"),
        Index("dateAdded"), Index("lastPlayedAt"), Index("playCount"),
    ],
)
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaStoreId: Long,
    val contentUri: String,
    val displayName: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val genre: String?,
    val folderPath: String?,
    val durationMs: Long,
    val mimeType: String?,
    val sizeBytes: Long,
    val dateAdded: Long,
    val dateModified: Long,
    val trackNumber: Int,
    val discNumber: Int,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null,
    val lastScannedAt: Long = 0,
)

fun TrackEntity.toModel() = Track(
    id = id, mediaStoreId = mediaStoreId, contentUri = contentUri, displayName = displayName,
    title = title, artist = artist, album = album, albumArtist = albumArtist, genre = genre,
    folderPath = folderPath, durationMs = durationMs, mimeType = mimeType, sizeBytes = sizeBytes,
    dateAdded = dateAdded, dateModified = dateModified, trackNumber = trackNumber,
    discNumber = discNumber, isFavorite = isFavorite, playCount = playCount, lastPlayedAt = lastPlayedAt,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val createdAt: Long,
    val updatedAt: Long,
    val smartRuleJson: String? = null,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"], childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"], childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trackId"), Index(value = ["playlistId", "position"])],
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
)

@Entity(
    tableName = "play_history",
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"], childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trackId"), Index("playedAt")],
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val playedAt: Long,
    val completed: Boolean,
)

/** The queue lives separately from playlists. The same track may appear many times. */
@Entity(tableName = "queue_entries", primaryKeys = ["queueId", "position"])
data class QueueEntryEntity(
    val queueId: Int,
    val position: Int,
    val trackId: Long,
    val addedAt: Long,
)

@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey val id: Int = 1,
    val currentTrackId: Long?,
    val positionMs: Long,
    val currentIndex: Int,
    val shuffle: Boolean,
    val repeatMode: Int,
    val updatedAt: Long,
)
