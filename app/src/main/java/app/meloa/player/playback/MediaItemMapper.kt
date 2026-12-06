package app.meloa.player.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import app.meloa.player.core.model.Track

/** The Track id is the MediaItem id; the content URI is resolved on the service side only. */
fun Track.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(displayTitle)
                .setArtist(displayArtist)
                .setAlbumTitle(displayAlbum)
                .setDurationMs(durationMs)
                .setArtworkUri(Uri.parse(contentUri))
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .build(),
        )
        .build()

fun idOnlyItem(id: Long): MediaItem = MediaItem.Builder().setMediaId(id.toString()).build()
