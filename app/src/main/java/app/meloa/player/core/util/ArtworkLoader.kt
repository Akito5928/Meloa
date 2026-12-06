package app.meloa.player.core.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads artwork through the OS (ContentResolver.loadThumbnail), which uses embedded art and, where the
 * platform supports it, album art files next to the audio. No network access and no extra permission.
 */
class ArtworkLoader(private val context: Context) {
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
    private val misses = ConcurrentHashMap.newKeySet<String>()

    suspend fun load(uri: Uri, sizePx: Int): Bitmap? = withContext(Dispatchers.IO) { loadBlocking(uri, sizePx) }

    fun loadBlocking(uri: Uri, sizePx: Int): Bitmap? {
        val key = "$uri@$sizePx"
        cache.get(key)?.let { return it }
        if (key in misses) return null
        return try {
            val bmp = context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
            cache.put(key, bmp)
            bmp
        } catch (_: Exception) {
            misses += key
            null
        }
    }
}
