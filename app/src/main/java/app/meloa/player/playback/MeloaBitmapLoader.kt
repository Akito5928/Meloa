package app.meloa.player.playback

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.media3.common.util.BitmapLoader
import app.meloa.player.R
import app.meloa.player.core.util.ArtworkLoader
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Supplies artwork for the notification / lock screen. The artwork URI is the track's MediaStore
 * content URI, resolved through the OS thumbnail API; falls back to the Meloa logo.
 */
class MeloaBitmapLoader(
    private val artwork: ArtworkLoader,
    private val context: Context,
) : BitmapLoader {
    private val executor = MoreExecutors.listeningDecorator(Executors.newFixedThreadPool(2))

    override fun supportsMimeType(mimeType: String): Boolean = true

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> =
        executor.submit(Callable<Bitmap> {
            BitmapFactory.decodeByteArray(data, 0, data.size) ?: placeholder()
        })

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> =
        executor.submit(Callable<Bitmap> {
            artwork.loadBlocking(uri, 512) ?: placeholder()
        })

    private fun placeholder(): Bitmap =
        BitmapFactory.decodeResource(context.resources, R.drawable.meloa_logo)
}
