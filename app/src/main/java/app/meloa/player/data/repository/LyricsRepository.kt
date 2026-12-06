package app.meloa.player.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import app.meloa.player.core.model.Track
import app.meloa.player.lyrics.EmbeddedLyricsReader
import app.meloa.player.lyrics.LrcParser
import app.meloa.player.lyrics.Lyrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local-only lyrics lookup. Order:
 *  1. Same-base-name .lrc reachable through MediaStore
 *  2. Same-base-name .lrc inside the folder the user picked in Settings (SAF)
 *  3. Embedded lyrics
 * No network access.
 */
class LyricsRepository(
    private val context: Context,
    private val settings: SettingsRepository,
) {
    suspend fun load(track: Track): Lyrics = withContext(Dispatchers.IO) {
        try {
            val base = track.displayName.substringBeforeLast('.', track.displayName)
            val sidecar = findSidecar(track, base)
            if (sidecar != null) {
                val lines = LrcParser.parse(sidecar)
                if (lines.isNotEmpty()) return@withContext Lyrics.Synced(lines)
                if (sidecar.isNotBlank()) return@withContext Lyrics.Plain(sidecar.trim())
            }
            val embedded = EmbeddedLyricsReader.read(context, Uri.parse(track.contentUri))
            if (embedded.isNullOrBlank()) return@withContext Lyrics.None
            val lines = LrcParser.parse(embedded)
            if (lines.isNotEmpty()) Lyrics.Synced(lines) else Lyrics.Plain(embedded.trim())
        } catch (_: Exception) {
            Lyrics.None
        }
    }

    private suspend fun findSidecar(track: Track, base: String): String? {
        val lrcName = "$base.lrc"
        fromMediaStore(track, lrcName)?.let { return it }
        val tree = settings.current().lyricsTreeUri ?: return null
        return fromTree(Uri.parse(tree), lrcName)
    }

    private fun fromMediaStore(track: Track, lrcName: String): String? = try {
        val filesUri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        val path = track.folderPath
        val selection = if (path != null) {
            "${MediaStore.Files.FileColumns.DISPLAY_NAME} = ? AND ${MediaStore.Files.FileColumns.RELATIVE_PATH} = ?"
        } else "${MediaStore.Files.FileColumns.DISPLAY_NAME} = ?"
        val args = if (path != null) arrayOf(lrcName, path) else arrayOf(lrcName)
        context.contentResolver.query(filesUri, arrayOf(MediaStore.Files.FileColumns._ID), selection, args, null)?.use { c ->
            if (c.moveToFirst()) readText(ContentUris.withAppendedId(filesUri, c.getLong(0))) else null
        }
    } catch (_: Exception) {
        null
    }

    private fun fromTree(tree: Uri, lrcName: String): String? = try {
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        findInTree(tree, rootId, lrcName, depth = 0, budget = intArrayOf(5000))?.let { readText(it) }
    } catch (_: Exception) {
        null
    }

    private fun findInTree(tree: Uri, parentId: String, name: String, depth: Int, budget: IntArray): Uri? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val dirs = ArrayList<String>()
        context.contentResolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
            ),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext() && budget[0] > 0) {
                budget[0]--
                val id = c.getString(0)
                val display = c.getString(1) ?: continue
                val mime = c.getString(2)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) dirs += id
                else if (display.equals(name, ignoreCase = true)) {
                    return DocumentsContract.buildDocumentUriUsingTree(tree, id)
                }
            }
        }
        if (depth < 3) {
            for (d in dirs) findInTree(tree, d, name, depth + 1, budget)?.let { return it }
        }
        return null
    }

    private fun readText(uri: Uri): String? = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = ByteArray(512 * 1024)
            var n = 0
            while (n < buf.size) {
                val r = input.read(buf, n, buf.size - n)
                if (r < 0) break
                n += r
            }
            String(buf, 0, n, Charsets.UTF_8).removePrefix("\uFEFF")
        }
    } catch (_: Exception) {
        null
    }
}
