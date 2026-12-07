package app.meloa.player.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import app.meloa.player.BuildConfig
import app.meloa.player.R
import app.meloa.player.core.model.UnknownLabels
import app.meloa.player.core.model.PlaylistType
import app.meloa.player.core.model.Track
import app.meloa.player.data.local.MeloaDatabase
import app.meloa.player.data.local.PlaylistEntity
import app.meloa.player.data.local.PlaylistTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ImportResult(
    val playlistsImported: Int,
    val tracksResolved: Int,
    val tracksUnresolved: Int,
)

/**
 * Backup ZIP contains only Meloa-managed data (playlists, settings, favorites/play counts).
 * Music files, the MediaStore DB and caches are never included.
 */
class BackupRepository(
    private val context: Context,
    private val db: MeloaDatabase,
    private val trackRepository: TrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val settings: SettingsRepository,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun ref(t: Track) = BackupTrackRef(t.title, t.artist, t.album, t.durationMs, t.displayName, t.sizeBytes)

    suspend fun export(target: Uri): Unit = withContext(Dispatchers.IO) {
        val tracks = trackRepository.tracks.value
        val byId = tracks.associateBy { it.id }
        val playlistDao = db.playlistDao()
        val playlists = playlistDao.getAllPlaylists().map { p ->
            val refs = if (p.type == PlaylistType.NORMAL.name) {
                playlistDao.getTrackIds(p.id).mapNotNull { byId[it]?.let(::ref) }
            } else emptyList()
            BackupPlaylist(p.name, p.type, p.smartRuleJson, refs)
        }
        val meta = tracks.filter { it.isFavorite || it.playCount > 0 || it.lastPlayedAt != null }
            .map { BackupTrackMeta(ref(it), it.isFavorite, it.playCount, it.lastPlayedAt) }

        val out = context.contentResolver.openOutputStream(target, "w")
            ?: throw BackupException(R.string.backup_err_open_destination)
        ZipOutputStream(out.buffered()).use { zip ->
            fun put(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("manifest.json", json.encodeToString(BackupManifest.serializer(),
                BackupManifest(BACKUP_FORMAT_VERSION, BuildConfig.VERSION_NAME, System.currentTimeMillis())))
            put("playlists.json", json.encodeToString(BackupPlaylists.serializer(), BackupPlaylists(playlists)))
            put("settings.json", json.encodeToString(SettingsBackup.serializer(), settings.exportBackup()))
            put("metadata.json", json.encodeToString(BackupMetadata.serializer(), BackupMetadata(meta)))
        }
    }

    /**
     * Merges playlists/metadata into the current data inside ONE database transaction:
     * any failure rolls everything back. Existing playlists are never deleted.
     */
    suspend fun import(source: Uri): ImportResult = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(source)?.use { BackupValidator.readEntries(it) }
            ?: throw BackupException(R.string.backup_err_open_source)
        val manifest = decode(BackupManifest.serializer(), bytes["manifest.json"])
        BackupValidator.checkManifest(manifest)
        val playlists = bytes["playlists.json"]?.let { decode(BackupPlaylists.serializer(), it) } ?: BackupPlaylists()
        val metadata = bytes["metadata.json"]?.let { decode(BackupMetadata.serializer(), it) } ?: BackupMetadata()
        val settingsBackup = bytes["settings.json"]?.let { decode(SettingsBackup.serializer(), it) }

        val tracks = trackRepository.tracks.value
        val matcher = TrackMatcher(tracks)
        val playlistDao = db.playlistDao()
        val trackDao = db.trackDao()
        var resolved = 0
        var unresolved = 0
        var imported = 0

        db.withTransaction {
            val names = playlistDao.allNames().toMutableSet()
            var order = playlistDao.maxSortOrder()
            val now = System.currentTimeMillis()
            for (p in playlists.playlists.take(500)) {
                val isSmart = p.type == PlaylistType.SMART.name
                if (isSmart && playlistRepository.decodeRule(p.smartRuleJson) == null) continue
                var name = p.name.trim().ifBlank { UnknownLabels.playlist }.take(120)
                if (name in names) name = "$name (${UnknownLabels.importedSuffix})"
                var n = 2
                while (name in names) name = "${p.name.trim().take(110)} (${UnknownLabels.importedSuffix} $n)".also { n++ }
                names += name
                val id = playlistDao.insertPlaylist(
                    PlaylistEntity(
                        name = name, type = if (isSmart) PlaylistType.SMART.name else PlaylistType.NORMAL.name,
                        createdAt = now, updatedAt = now,
                        smartRuleJson = if (isSmart) p.smartRuleJson else null, sortOrder = ++order,
                    ),
                )
                imported++
                if (!isSmart) {
                    val ids = LinkedHashSet<Long>()
                    for (r in p.tracks.take(50_000)) {
                        val t = matcher.match(r)
                        if (t == null) unresolved++ else { resolved++; ids += t.id }
                    }
                    playlistDao.insertTracks(ids.mapIndexed { i, tid -> PlaylistTrackEntity(id, tid, i) })
                }
            }
            for (m in metadata.items.take(200_000)) {
                val t = matcher.match(m.ref) ?: continue
                trackDao.setUserData(
                    t.id,
                    t.isFavorite || m.isFavorite,
                    maxOf(t.playCount, m.playCount.coerceAtLeast(0)),
                    listOfNotNull(t.lastPlayedAt, m.lastPlayedAt).maxOrNull(),
                )
            }
        }
        settingsBackup?.let { settings.importBackup(it) }
        ImportResult(imported, resolved, unresolved)
    }

    private fun <T> decode(s: kotlinx.serialization.KSerializer<T>, data: ByteArray?): T {
        if (data == null) throw BackupException(R.string.backup_err_incomplete)
        return try {
            json.decodeFromString(s, data.toString(Charsets.UTF_8))
        } catch (e: Exception) {
            throw BackupException(R.string.backup_err_invalid)
        }
    }
}
