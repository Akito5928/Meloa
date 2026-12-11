package app.meloa.player.data.repository

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.room.withTransaction
import app.meloa.player.R
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.UiText
import app.meloa.player.data.local.MeloaDatabase
import app.meloa.player.data.local.PlayHistoryEntity
import app.meloa.player.data.local.TrackEntity
import app.meloa.player.data.local.toModel
import app.meloa.player.core.util.SupportedFormats
import app.meloa.player.data.media_store.ContainerProbe
import app.meloa.player.data.media_store.MediaStoreScanner
import app.meloa.player.data.media_store.ScannedTrack
import app.meloa.player.permissions.AudioPermission
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScanUiState(
    val running: Boolean = false,
    val error: UiText? = null,
    val lastResult: UiText? = null,
)

data class SyncResult(val added: Int, val updated: Int, val removed: Int)

class TrackRepository(
    private val context: Context,
    private val db: MeloaDatabase,
    private val scanner: MediaStoreScanner,
    private val probe: ContainerProbe,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val dao = db.trackDao()
    private val historyDao = db.playHistoryDao()

    private val _loaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _loaded.asStateFlow()

    val tracks: StateFlow<List<Track>> = dao.observeAll()
        .map { list -> list.map { it.toModel() } }
        .flowOn(Dispatchers.Default)
        .onEach { _loaded.value = true }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _scan = MutableStateFlow(ScanUiState())
    val scanState: StateFlow<ScanUiState> = _scan.asStateFlow()
    private var scanJob: Job? = null

    /** Starts a scan unless one is already running (no concurrent scans). */
    fun startScan(force: Boolean) {
        if (scanJob?.isActive == true) return
        scanJob = scope.launch { runScan(force) }
    }

    fun cancelScan() {
        scanJob?.cancel()
    }

    private suspend fun runScan(force: Boolean) {
        _scan.value = ScanUiState(running = true)
        try {
            if (!AudioPermission.isGranted(context)) {
                _scan.value = ScanUiState(error = UiText(R.string.scan_error_permission))
                return
            }
            val generation = currentGeneration()
            if (!force && generation != null && _loaded.value && tracks.value.isNotEmpty() &&
                generation == settings.current().lastGeneration
            ) {
                _scan.value = ScanUiState()
                return
            }
            val result = withContext(Dispatchers.IO) { syncOnce() }
            settings.setLastScan(System.currentTimeMillis(), generation ?: -1L)
            _scan.value = ScanUiState(
                lastResult = UiText(R.string.scan_result, listOf(result.added, result.updated, result.removed)),
            )
        } catch (e: CancellationException) {
            _scan.value = ScanUiState()
            throw e
        } catch (e: Exception) {
            // A failed scan never wipes the existing library.
            _scan.value = ScanUiState(error = UiText(R.string.scan_failed, listOf(e.message ?: "")))
        }
    }

    private fun currentGeneration(): Long? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL)
            } catch (_: Exception) {
                null
            }
        } else null

    private fun rematchKey(name: String, size: Long, duration: Long) = "$name|$size|$duration"

    private suspend fun syncOnce(): SyncResult {
        val now = System.currentTimeMillis()
        val existing = dao.getAll()
        val byMediaStoreId = existing.associateBy { it.mediaStoreId }
        val scanned = scanner.query().map { enrich(it, byMediaStoreId[it.mediaStoreId]) }
        val scannedIds = HashSet<Long>(scanned.size * 2)
        scanned.forEach { scannedIds += it.mediaStoreId }

        val missing = existing.filter { it.mediaStoreId !in scannedIds }
        // If a MediaStore id changed but it is evidently the same file, carry favorites/history over.
        val missingByKey = missing
            .groupBy { rematchKey(it.displayName, it.sizeBytes, it.durationMs) }
            .mapValues { it.value.toMutableList() }
        val rematched = HashSet<Long>()

        val inserts = ArrayList<TrackEntity>()
        val updates = ArrayList<TrackEntity>()
        for (s in scanned) {
            val e = byMediaStoreId[s.mediaStoreId]
            if (e != null) {
                val fresh = s.toEntity(e.id, e.isFavorite, e.playCount, e.lastPlayedAt, e.lastScannedAt)
                if (fresh != e) updates += fresh.copy(lastScannedAt = now)
            } else {
                val candidate = missingByKey[rematchKey(s.displayName, s.sizeBytes, s.durationMs)]?.removeFirstOrNull()
                if (candidate != null) {
                    rematched += candidate.id
                    updates += s.toEntity(candidate.id, candidate.isFavorite, candidate.playCount, candidate.lastPlayedAt, now)
                } else {
                    inserts += s.toEntity(0, false, 0, null, now)
                }
            }
        }
        val deleteIds = missing.filter { it.id !in rematched }.map { it.id }

        db.withTransaction {
            deleteIds.chunked(500).forEach { dao.deleteByIds(it) }
            updates.chunked(500).forEach { dao.updateAll(it) }
            inserts.chunked(500).forEach { dao.insertAll(it) }
        }
        return SyncResult(inserts.size, updates.size, deleteIds.size)
    }

    /**
     * WMA / AIFF files: Android's scanner usually has no duration or tags for them. For new or changed files
     * Meloa reads the container header itself; for unchanged files the previously stored values are reused,
     * so a rescan does not re-read every file.
     */
    private fun enrich(s: ScannedTrack, existing: TrackEntity?): ScannedTrack {
        if (!SupportedFormats.needsContainerProbe(s.displayName)) return s
        if (existing != null && existing.sizeBytes == s.sizeBytes && existing.dateModified == s.dateModified) {
            return s.copy(
                durationMs = if (existing.durationMs > 0) existing.durationMs else s.durationMs,
                title = existing.title, artist = existing.artist, album = existing.album,
                albumArtist = existing.albumArtist, genre = existing.genre,
                trackNumber = existing.trackNumber, discNumber = existing.discNumber,
            )
        }
        val info = probe.probe(s.displayName, Uri.parse(s.contentUri)) ?: return s
        val hasMediaStoreTags = !s.artist.isNullOrBlank() || !s.album.isNullOrBlank()
        return s.copy(
            durationMs = if (s.durationMs > 0) s.durationMs else info.durationMs ?: 0L,
            title = if (hasMediaStoreTags) s.title else info.title ?: s.title,
            artist = s.artist ?: info.artist,
            album = s.album ?: info.album,
            albumArtist = s.albumArtist ?: info.albumArtist,
            genre = s.genre ?: info.genre,
            trackNumber = if (s.trackNumber > 0) s.trackNumber else info.trackNumber ?: 0,
        )
    }

    private fun ScannedTrack.toEntity(
        id: Long, fav: Boolean, count: Int, lastPlayed: Long?, scannedAt: Long,
    ) = TrackEntity(
        id = id, mediaStoreId = mediaStoreId, contentUri = contentUri, displayName = displayName,
        title = title, artist = artist, album = album, albumArtist = albumArtist, genre = genre,
        folderPath = folderPath, durationMs = durationMs, mimeType = mimeType, sizeBytes = sizeBytes,
        dateAdded = dateAdded, dateModified = dateModified, trackNumber = trackNumber, discNumber = discNumber,
        isFavorite = fav, playCount = count, lastPlayedAt = lastPlayed, lastScannedAt = scannedAt,
    )

    /** Preserves the requested order (including duplicates) and drops ids that no longer exist. */
    suspend fun getTracksByIds(ids: List<Long>): List<Track> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val map = HashMap<Long, Track>()
        ids.distinct().chunked(500).forEach { chunk -> dao.getByIds(chunk).forEach { map[it.id] = it.toModel() } }
        ids.mapNotNull { map[it] }
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = withContext(Dispatchers.IO) { dao.setFavorite(id, favorite) }

    suspend fun recordPlay(id: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.recordPlay(id, now)
            historyDao.insert(PlayHistoryEntity(trackId = id, playedAt = now, completed = completed))
            historyDao.trim()
        }
    }

    fun observeHistory(limit: Int = 200): Flow<List<Track>> =
        combine(historyDao.observeRecent(limit), tracks) { rows, all ->
            val map = all.associateBy { it.id }
            rows.mapNotNull { map[it.trackId] }
        }.flowOn(Dispatchers.Default)
}
