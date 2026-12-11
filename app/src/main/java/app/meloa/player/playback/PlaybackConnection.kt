package app.meloa.player.playback

import app.meloa.player.R
import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.meloa.player.core.model.Track
import app.meloa.player.data.repository.PlaybackStateRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val connected: Boolean = false,
    val currentId: Long? = null,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val currentIndex: Int = -1,
    val queueSize: Int = 0,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
)

data class QueueItem(
    val index: Int,
    val mediaId: String,
    val title: String,
    val artist: String,
    val artworkUri: String?,
)

/**
 * UI-side handle to the MediaSession owned by PlaybackService. The UI never creates a Player.
 * All methods must be called on the main thread.
 */
class PlaybackConnection(
    private val context: Context,
    private val scope: CoroutineScope,
    private val stateRepository: PlaybackStateRepository,
) {
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) refreshQueue()
            refreshState()
        }

        override fun onPlayerError(error: PlaybackException) {
            _messages.tryEmit(
                when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                    PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> R.string.msg_file_not_found
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                        if (!FfmpegSupport.isAvailable) R.string.msg_ffmpeg_unavailable else R.string.msg_unsupported_format
                    PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED -> R.string.msg_unsupported_format
                    else -> R.string.msg_playback_error
                },
            )
        }
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val f = MediaController.Builder(context, token).buildAsync()
        future = f
        f.addListener({
            try {
                val c = f.get()
                controller = c
                c.addListener(listener)
                refreshQueue()
                refreshState()
                scope.launch { restoreIfEmpty(c) }
            } catch (e: Exception) {
                future = null
                _messages.tryEmit(R.string.msg_connect_failed)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private suspend fun restoreIfEmpty(c: MediaController) {
        if (c.mediaItemCount > 0) return
        val r = stateRepository.loadRestorable() ?: return
        if (c.mediaItemCount > 0) return
        c.shuffleModeEnabled = r.shuffle
        c.repeatMode = r.repeatMode
        c.setMediaItems(r.ids.map { idOnlyItem(it) }, r.index, r.positionMs)
        c.prepare() // stays paused: restoring never starts playback by itself
    }

    private fun refreshState() {
        val c = controller ?: return
        val item = c.currentMediaItem
        val md = item?.mediaMetadata
        _state.value = PlaybackUiState(
            connected = true,
            currentId = item?.mediaId?.toLongOrNull(),
            title = md?.title?.toString().orEmpty(),
            artist = md?.artist?.toString().orEmpty(),
            album = md?.albumTitle?.toString().orEmpty(),
            artworkUri = md?.artworkUri?.toString(),
            isPlaying = c.isPlaying,
            durationMs = md?.durationMs ?: c.duration.takeIf { it != C.TIME_UNSET } ?: 0L,
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            currentIndex = c.currentMediaItemIndex,
            queueSize = c.mediaItemCount,
            hasNext = c.hasNextMediaItem(),
            hasPrevious = c.hasPreviousMediaItem(),
        )
    }

    private fun refreshQueue() {
        val c = controller ?: return
        _queue.value = (0 until c.mediaItemCount).map { i ->
            val item = c.getMediaItemAt(i)
            val md = item.mediaMetadata
            QueueItem(i, item.mediaId, md.title?.toString().orEmpty(), md.artist?.toString().orEmpty(), md.artworkUri?.toString())
        }
    }

    fun positionMs(): Long = controller?.currentPosition ?: 0L

    // ---- commands ----

    /** Replaces the queue with [tracks] and starts at [startIndex]. [shuffle] = null keeps the current mode. */
    fun playTracks(tracks: List<Track>, startIndex: Int, shuffle: Boolean? = null) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        if (shuffle != null) c.shuffleModeEnabled = shuffle
        c.setMediaItems(tracks.map { idOnlyItem(it.id) }, startIndex.coerceIn(0, tracks.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    fun addNext(tracks: List<Track>) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        val wasEmpty = c.mediaItemCount == 0
        val index = if (wasEmpty) 0 else (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
        c.addMediaItems(index, tracks.map { idOnlyItem(it.id) })
        if (wasEmpty) { c.prepare(); c.play() }
    }

    fun addToEnd(tracks: List<Track>) {
        val c = controller ?: return
        if (tracks.isEmpty()) return
        val wasEmpty = c.mediaItemCount == 0
        c.addMediaItems(tracks.map { idOnlyItem(it.id) })
        if (wasEmpty) { c.prepare(); c.play() }
    }

    fun removeAt(index: Int) { controller?.let { if (index in 0 until it.mediaItemCount) it.removeMediaItem(index) } }

    fun move(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount && from != to) c.moveMediaItem(from, to)
    }

    fun clearQueue() { controller?.let { it.stop(); it.clearMediaItems() } }

    fun skipTo(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) { c.seekToDefaultPosition(index); c.prepare(); c.play() }
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else { if (c.playbackState == Player.STATE_IDLE) c.prepare(); c.play() }
    }

    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seekTo(ms: Long) { controller?.seekTo(ms) }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }

    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
}
