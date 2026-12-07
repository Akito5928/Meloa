package app.meloa.player.data.repository

import androidx.room.withTransaction
import app.meloa.player.core.model.PlaylistSummary
import app.meloa.player.core.model.PlaylistType
import app.meloa.player.core.model.SmartRule
import app.meloa.player.core.model.UnknownLabels
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.SmartPlaylistEvaluator
import app.meloa.player.data.local.MeloaDatabase
import app.meloa.player.data.local.PlaylistEntity
import app.meloa.player.data.local.PlaylistTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistRepository(
    private val db: MeloaDatabase,
    private val trackRepository: TrackRepository,
) {
    private val dao = db.playlistDao()
    private val json = Json { ignoreUnknownKeys = true }

    fun decodeRule(raw: String?): SmartRule? =
        raw?.let { runCatching { json.decodeFromString(SmartRule.serializer(), it) }.getOrNull() }

    fun encodeRule(rule: SmartRule): String = json.encodeToString(SmartRule.serializer(), rule)

    val playlists: Flow<List<PlaylistSummary>> = combine(
        dao.observePlaylists(), dao.observeCounts(), trackRepository.tracks,
    ) { lists, counts, tracks ->
        val countMap = counts.associate { it.playlistId to it.count }
        lists.map { p ->
            val type = if (p.type == PlaylistType.SMART.name) PlaylistType.SMART else PlaylistType.NORMAL
            val rule = if (type == PlaylistType.SMART) decodeRule(p.smartRuleJson) else null
            val count = if (rule != null) SmartPlaylistEvaluator.evaluate(rule, tracks).size else countMap[p.id] ?: 0
            PlaylistSummary(p.id, p.name, type, count, rule)
        }
    }.flowOn(Dispatchers.Default)

    fun observePlaylistName(id: Long): Flow<String?> = dao.observePlaylist(id).map { it?.name }

    fun observePlaylistType(id: Long): Flow<PlaylistType?> = dao.observePlaylist(id).map { p ->
        p?.let { if (it.type == PlaylistType.SMART.name) PlaylistType.SMART else PlaylistType.NORMAL }
    }

    fun observePlaylistTracks(id: Long): Flow<List<Track>> =
        dao.observePlaylist(id).flatMapLatest { p ->
            when {
                p == null -> flowOf(emptyList())
                p.type == PlaylistType.SMART.name -> {
                    val rule = decodeRule(p.smartRuleJson)
                    trackRepository.tracks.map { all -> if (rule == null) emptyList() else SmartPlaylistEvaluator.evaluate(rule, all) }
                }
                else -> combine(dao.observeTrackIds(id), trackRepository.tracks) { ids, all ->
                    val map = all.associateBy { it.id }
                    ids.mapNotNull { map[it] }
                }
            }
        }.flowOn(Dispatchers.Default)

    suspend fun create(name: String): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim().ifBlank { UnknownLabels.playlist }, type = PlaylistType.NORMAL.name,
                createdAt = now, updatedAt = now, sortOrder = dao.maxSortOrder() + 1,
            ),
        )
    }

    suspend fun createSmart(name: String, rule: SmartRule): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.insertPlaylist(
            PlaylistEntity(
                name = name.trim().ifBlank { UnknownLabels.smartPlaylist }, type = PlaylistType.SMART.name,
                createdAt = now, updatedAt = now, smartRuleJson = encodeRule(rule),
                sortOrder = dao.maxSortOrder() + 1,
            ),
        )
    }

    suspend fun rename(id: Long, name: String) = withContext(Dispatchers.IO) {
        if (name.isNotBlank()) dao.rename(id, name.trim(), System.currentTimeMillis())
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) { dao.delete(id) }

    /** Adds tracks to the end; tracks already in the playlist are skipped (no duplicates). Returns how many were added. */
    suspend fun addTracks(playlistId: Long, trackIds: List<Long>): Int = withContext(Dispatchers.IO) {
        db.withTransaction {
            val p = dao.getPlaylist(playlistId) ?: return@withTransaction 0
            if (p.type != PlaylistType.NORMAL.name) return@withTransaction 0
            val existing = dao.getTrackIds(playlistId).toHashSet()
            val fresh = trackIds.distinct().filter { it !in existing }
            var pos = dao.maxPosition(playlistId) + 1
            dao.insertTracks(fresh.map { PlaylistTrackEntity(playlistId, it, pos++) })
            dao.touch(playlistId, System.currentTimeMillis())
            fresh.size
        }
    }

    suspend fun removeTrack(playlistId: Long, trackId: Long) = withContext(Dispatchers.IO) {
        db.withTransaction {
            dao.removeTrack(playlistId, trackId)
            normalizePositions(playlistId)
        }
    }

    suspend fun moveTrack(playlistId: Long, from: Int, to: Int) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val ids = dao.getTrackIds(playlistId).toMutableList()
            if (from !in ids.indices || to !in ids.indices || from == to) return@withTransaction
            ids.add(to, ids.removeAt(from))
            ids.forEachIndexed { i, id -> dao.setPosition(playlistId, id, i) }
            dao.touch(playlistId, System.currentTimeMillis())
        }
    }

    private suspend fun normalizePositions(playlistId: Long) {
        dao.getTrackIds(playlistId).forEachIndexed { i, id -> dao.setPosition(playlistId, id, i) }
    }
}
