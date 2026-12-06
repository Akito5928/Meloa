package app.meloa.player.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class PlaylistCount(val playlistId: Long, val count: Int)

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks")
    suspend fun getAll(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<TrackEntity>

    @Insert
    suspend fun insertAll(list: List<TrackEntity>)

    @Update
    suspend fun updateAll(list: List<TrackEntity>)

    @Query("DELETE FROM tracks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE tracks SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :at WHERE id = :id")
    suspend fun recordPlay(id: Long, at: Long)

    @Query("UPDATE tracks SET isFavorite = :fav, playCount = :count, lastPlayedAt = :last WHERE id = :id")
    suspend fun setUserData(id: Long, fav: Boolean, count: Int, last: Long?)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY sortOrder, id")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylist(id: Long): PlaylistEntity?

    @Query("SELECT playlistId, COUNT(*) AS count FROM playlist_tracks GROUP BY playlistId")
    fun observeCounts(): Flow<List<PlaylistCount>>

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :id ORDER BY position")
    fun observeTrackIds(id: Long): Flow<List<Long>>

    @Query("SELECT trackId FROM playlist_tracks WHERE playlistId = :id ORDER BY position")
    suspend fun getTrackIds(id: Long): List<Long>

    @Insert
    suspend fun insertPlaylist(p: PlaylistEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracks(list: List<PlaylistTrackEntity>)

    @Query("UPDATE playlists SET name = :name, updatedAt = :at WHERE id = :id")
    suspend fun rename(id: Long, name: String, at: Long)

    @Query("UPDATE playlists SET updatedAt = :at WHERE id = :id")
    suspend fun touch(id: Long, at: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :pid AND trackId = :tid")
    suspend fun removeTrack(pid: Long, tid: Long)

    @Query("UPDATE playlist_tracks SET position = :pos WHERE playlistId = :pid AND trackId = :tid")
    suspend fun setPosition(pid: Long, tid: Long, pos: Int)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :pid")
    suspend fun maxPosition(pid: Long): Int

    @Query("SELECT name FROM playlists")
    suspend fun allNames(): List<String>

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM playlists")
    suspend fun maxSortOrder(): Int

    @Query("SELECT * FROM playlists ORDER BY sortOrder, id")
    suspend fun getAllPlaylists(): List<PlaylistEntity>
}

@Dao
interface PlayHistoryDao {
    @Insert
    suspend fun insert(entry: PlayHistoryEntity)

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PlayHistoryEntity>>

    /** Keeps the history table from growing without bound. */
    @Query("DELETE FROM play_history WHERE id NOT IN (SELECT id FROM play_history ORDER BY playedAt DESC, id DESC LIMIT 5000)")
    suspend fun trim()
}

@Dao
interface QueueDao {
    @Query("SELECT * FROM queue_entries WHERE queueId = :queueId ORDER BY position")
    suspend fun getEntries(queueId: Int): List<QueueEntryEntity>

    @Query("DELETE FROM queue_entries WHERE queueId = :queueId")
    suspend fun clear(queueId: Int)

    @Insert
    suspend fun insertEntries(list: List<QueueEntryEntity>)

    @Query("SELECT * FROM playback_state WHERE id = 1")
    suspend fun getState(): PlaybackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putState(state: PlaybackStateEntity)
}
