package app.meloa.player.data.repository

import androidx.annotation.StringRes
import app.meloa.player.R
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.SearchNormalizer
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

const val BACKUP_FORMAT_VERSION = 1

@Serializable
data class BackupManifest(val formatVersion: Int, val appVersion: String, val createdAt: Long)

@Serializable
data class BackupTrackRef(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val durationMs: Long = 0,
    val displayName: String = "",
    val sizeBytes: Long = 0,
)

@Serializable
data class BackupPlaylist(
    val name: String,
    val type: String = "NORMAL",
    val smartRuleJson: String? = null,
    val tracks: List<BackupTrackRef> = emptyList(),
)

@Serializable
data class BackupPlaylists(val playlists: List<BackupPlaylist> = emptyList())

@Serializable
data class BackupTrackMeta(
    val ref: BackupTrackRef,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long? = null,
)

@Serializable
data class BackupMetadata(val items: List<BackupTrackMeta> = emptyList())

class BackupException(@StringRes val resId: Int, val args: List<Any> = emptyList()) : Exception("Backup error (resId=$resId)")

/** Pure validation of an untrusted backup ZIP. Nothing is ever written to disk from the archive. */
object BackupValidator {
    val allowedEntries = setOf("manifest.json", "playlists.json", "settings.json", "metadata.json")
    const val MAX_ENTRIES = 16
    const val MAX_ENTRY_BYTES = 8 * 1024 * 1024
    const val MAX_TOTAL_BYTES = 24 * 1024 * 1024

    fun readEntries(input: InputStream): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        var total = 0L
        var count = 0
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                count++
                if (count > MAX_ENTRIES) throw BackupException(R.string.backup_err_too_many)
                val name = entry.name
                if (entry.isDirectory || name !in allowedEntries) {
                    throw BackupException(R.string.backup_err_unexpected_entry, listOf(name.take(60)))
                }
                if (result.containsKey(name)) throw BackupException(R.string.backup_err_duplicate)
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var size = 0
                while (true) {
                    val n = zip.read(buf)
                    if (n < 0) break
                    size += n
                    total += n
                    if (size > MAX_ENTRY_BYTES || total > MAX_TOTAL_BYTES) {
                        throw BackupException(R.string.backup_err_too_large)
                    }
                    out.write(buf, 0, n)
                }
                result[name] = out.toByteArray()
            }
        }
        if ("manifest.json" !in result) throw BackupException(R.string.backup_err_no_manifest)
        return result
    }

    fun checkManifest(m: BackupManifest) {
        if (m.formatVersion < 1 || m.formatVersion > BACKUP_FORMAT_VERSION) {
            throw BackupException(R.string.backup_err_version, listOf(m.formatVersion))
        }
    }
}

/** Matches backup track references to tracks in the local library (different device ids are expected). */
class TrackMatcher(tracks: List<Track>) {
    private val byTitleArtist: Map<String, List<Track>> =
        tracks.groupBy { key(it.displayTitle, it.artist) }
    private val byFile: Map<String, List<Track>> =
        tracks.groupBy { "${it.displayName}|${it.sizeBytes}" }

    private fun key(title: String?, artist: String?): String =
        SearchNormalizer.normalize(title.orEmpty()) + "|" + SearchNormalizer.normalize(artist.orEmpty())

    fun match(ref: BackupTrackRef): Track? {
        byFile["${ref.displayName}|${ref.sizeBytes}"]?.firstOrNull()?.let { return it }
        val title = ref.title?.takeIf { it.isNotBlank() } ?: ref.displayName.substringBeforeLast('.', ref.displayName)
        val candidates = byTitleArtist[key(title, ref.artist)] ?: return null
        val close = candidates.filter { kotlin.math.abs(it.durationMs - ref.durationMs) <= 3000 }
        val pool = close.ifEmpty { return null }
        return pool.firstOrNull { it.album == ref.album } ?: pool.first()
    }
}
