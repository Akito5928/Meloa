package app.meloa.player.data.media_store

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Build
import android.provider.MediaStore
import app.meloa.player.core.util.SupportedFormats

data class ScannedTrack(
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
)

/** Read-only MediaStore query. Never writes to, renames or deletes any audio file. */
class MediaStoreScanner(private val context: Context) {

    fun query(): List<ScannedTrack> {
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.RELATIVE_PATH,
        )
        val hasExtra = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        if (hasExtra) {
            projection += MediaStore.Audio.AudioColumns.ALBUM_ARTIST
            projection += MediaStore.Audio.AudioColumns.GENRE
        }
        // MIME type based (IS_MUSIC alone would miss some audio). Excludes ringtones, alarms,
        // notifications, pending/incomplete files, empty files and zero-length items.
        val selection = buildString {
            append("${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'")
            append(" AND ${MediaStore.Audio.Media.IS_PENDING} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_RINGTONE} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0")
            append(" AND ${MediaStore.Audio.Media.IS_ALARM} = 0")
            append(" AND ${MediaStore.Audio.Media.SIZE} > 0")
            // Android often cannot read the duration of WMA / AIFF files (it reports 0), but Meloa can play them
            // and reads the duration itself, so those extensions are kept even when DURATION is 0.
            append(" AND (${MediaStore.Audio.Media.DURATION} > 0 OR ")
            append("(${SupportedFormats.probedExtensionsSqlClause(MediaStore.Audio.Media.DISPLAY_NAME)}))")
        }

        val result = ArrayList<ScannedTrack>()
        val cursor = context.contentResolver.query(collection, projection.toTypedArray(), selection, null, null)
            ?: throw IllegalStateException("MediaStore returned no cursor")
        cursor.use { cur ->
            val iId = cur.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iName = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val iTitle = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iDuration = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iMime = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val iSize = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val iAdded = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val iModified = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
            val iTrack = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val iPath = cur.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val iAlbumArtist = if (hasExtra) cur.getColumnIndex(MediaStore.Audio.AudioColumns.ALBUM_ARTIST) else -1
            val iGenre = if (hasExtra) cur.getColumnIndex(MediaStore.Audio.AudioColumns.GENRE) else -1

            while (cur.moveToNext()) {
                val id = cur.getLong(iId)
                val rawTrack = cur.getInt(iTrack)
                result += ScannedTrack(
                    mediaStoreId = id,
                    contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString(),
                    displayName = cur.str(iName) ?: "audio_$id",
                    title = cur.tag(iTitle),
                    artist = cur.tag(iArtist),
                    album = cur.tag(iAlbum),
                    albumArtist = cur.tag(iAlbumArtist),
                    genre = cur.tag(iGenre),
                    folderPath = cur.str(iPath),
                    durationMs = cur.getLong(iDuration),
                    mimeType = cur.str(iMime),
                    sizeBytes = cur.getLong(iSize),
                    dateAdded = cur.getLong(iAdded) * 1000L,
                    dateModified = cur.getLong(iModified) * 1000L,
                    trackNumber = rawTrack % 1000,
                    discNumber = rawTrack / 1000,
                )
            }
        }
        return result
    }

    private fun Cursor.str(i: Int): String? = if (i < 0 || isNull(i)) null else getString(i)

    /** Treats MediaStore's "<unknown>" placeholder and blanks as missing metadata. */
    private fun Cursor.tag(i: Int): String? =
        str(i)?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
}
