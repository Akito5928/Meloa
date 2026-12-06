package app.meloa.player.data.repository

import androidx.room.withTransaction
import app.meloa.player.data.local.MeloaDatabase
import app.meloa.player.data.local.PlaybackStateEntity
import app.meloa.player.data.local.QueueEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PlaybackSnapshot(
    val ids: List<Long>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
)

data class RestorableQueue(
    val ids: List<Long>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
)

class PlaybackStateRepository(
    private val db: MeloaDatabase,
    private val trackRepository: TrackRepository,
) {
    private val dao = db.queueDao()

    /** Saves queue entries and playback state (used when the queue itself changed). */
    suspend fun saveQueue(s: PlaybackSnapshot) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.clear(QUEUE_ID)
            s.ids.chunked(1000).forEachIndexed { chunkIndex, chunk ->
                dao.insertEntries(
                    chunk.mapIndexed { i, id -> QueueEntryEntity(QUEUE_ID, chunkIndex * 1000 + i, id, now) },
                )
            }
            dao.putState(stateOf(s, now))
        }
    }

    /** Cheap update for position / index / modes only. */
    suspend fun saveState(s: PlaybackSnapshot) = withContext(Dispatchers.IO) {
        dao.putState(stateOf(s, System.currentTimeMillis()))
    }

    private fun stateOf(s: PlaybackSnapshot, now: Long) = PlaybackStateEntity(
        currentTrackId = s.ids.getOrNull(s.index),
        positionMs = s.positionMs,
        currentIndex = s.index,
        shuffle = s.shuffle,
        repeatMode = s.repeatMode,
        updatedAt = now,
    )

    /**
     * Loads the saved queue, dropping tracks that no longer exist and re-mapping the current index.
     * Returns null if there is nothing to restore.
     */
    suspend fun loadRestorable(): RestorableQueue? = withContext(Dispatchers.IO) {
        val entries = dao.getEntries(QUEUE_ID)
        if (entries.isEmpty()) return@withContext null
        val state = dao.getState()
        val ids = entries.map { it.trackId }
        val existing = trackRepository.getTracksByIds(ids.distinct()).map { it.id }.toHashSet()
        val kept = ids.filter { it in existing }
        if (kept.isEmpty()) return@withContext null

        val savedIndex = (state?.currentIndex ?: 0).coerceIn(0, ids.lastIndex)
        val newIndex = ids.take(savedIndex).count { it in existing }.coerceIn(0, kept.lastIndex)
        val currentSurvived = ids[savedIndex] in existing
        RestorableQueue(
            ids = kept,
            index = newIndex,
            positionMs = if (currentSurvived) (state?.positionMs ?: 0L) else 0L,
            shuffle = state?.shuffle ?: false,
            repeatMode = state?.repeatMode ?: 0,
        )
    }

    private companion object {
        const val QUEUE_ID = 0
    }
}
