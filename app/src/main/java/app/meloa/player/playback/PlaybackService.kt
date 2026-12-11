package app.meloa.player.playback

import android.content.Context
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import app.meloa.player.core.util.AppLog
import app.meloa.player.playback.extractor.MeloaExtractorsFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.meloa.player.AppContainer
import app.meloa.player.MeloaApplication
import app.meloa.player.core.locale.AppLanguage
import app.meloa.player.core.model.UnknownLabels
import app.meloa.player.data.repository.PlaybackSnapshot
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns ExoPlayer and the MediaSession. The UI connects through a MediaController, so playback
 * survives Activity destruction. Notification, lock screen and Bluetooth buttons come from the session.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private lateinit var container: AppContainer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var saveJob: Job? = null
    private var pendingFullSave = false
    private var consecutiveErrors = 0

    // play-count tracking for the current item
    private var trackedId: Long? = null
    private var maxPositionMs = 0L
    private var trackedDurationMs = 0L

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        UnknownLabels.update(this)
        container = (application as MeloaApplication).container

        val player = ExoPlayer.Builder(
            this,
            MeloaRenderersFactory(this),
            DefaultMediaSourceFactory(this, MeloaExtractorsFactory()),
        )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true) // pause when headphones are unplugged / BT disconnects
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(PlayerListener())
        container.servicePlayer = player

        mediaSession = MediaSession.Builder(this, player)
            .setCallback(SessionCallback())
            .setBitmapLoader(MeloaBitmapLoader(container.artworkLoader, applicationContext))
            .build()

        container.equalizer.attach(player.audioSessionId)
        scope.launch { tickLoop(player) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        // Keep playing in the background if something is actively playing; otherwise shut down.
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        val player = mediaSession?.player
        if (player != null) {
            finalizeTracking(completed = false)
            snapshotOf(player)?.let { snap ->
                container.appScope.launch(Dispatchers.IO) {
                    runCatching { container.playbackStateRepository.saveQueue(snap) }
                }
            }
        }
        container.equalizer.release()
        container.servicePlayer = null
        mediaSession?.run {
            this.player.release()
            release()
        }
        mediaSession = null
        scope.cancel()
        super.onDestroy()
    }

    // ---------------- session callback ----------------

    private inner class SessionCallback : MediaSession.Callback {
        /** Controllers send id-only items; resolve them to playable items from our database. */
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = scope.future {
            val ids = mediaItems.mapNotNull { if (it.localConfiguration == null) it.mediaId.toLongOrNull() else null }
            val byId = container.trackRepository.getTracksByIds(ids).associateBy { it.id }
            mediaItems.mapNotNull { item ->
                if (item.localConfiguration != null) item
                else item.mediaId.toLongOrNull()?.let { byId[it]?.toMediaItem() }
            }.toMutableList()
        }

        /** Called by the system (e.g. a Bluetooth play button) when the player has no items. */
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = scope.future {
            val r = container.playbackStateRepository.loadRestorable()
                ?: throw UnsupportedOperationException("Nothing to resume")
            val items = container.trackRepository.getTracksByIds(r.ids).map { it.toMediaItem() }
            if (items.isEmpty()) throw UnsupportedOperationException("Nothing to resume")
            mediaSession.player.shuffleModeEnabled = r.shuffle
            mediaSession.player.repeatMode = r.repeatMode
            MediaSession.MediaItemsWithStartPosition(items, r.index.coerceIn(0, items.lastIndex), r.positionMs)
        }
    }

    // ---------------- player listener ----------------

    private inner class PlayerListener : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val queueChanged = events.contains(Player.EVENT_TIMELINE_CHANGED)
            if (queueChanged ||
                events.containsAny(
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                )
            ) scheduleSave(full = queueChanged)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val completed = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            finalizeTracking(completed)
            trackedId = mediaItem?.mediaId?.toLongOrNull()
            maxPositionMs = 0L
            trackedDurationMs = mediaItem?.mediaMetadata?.durationMs ?: 0L
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) finalizeTracking(completed = true)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) consecutiveErrors = 0
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            container.equalizer.attach(audioSessionId)
        }

        /** One broken file must never take down the service: skip it, but stop if everything fails. */
        override fun onPlayerError(error: PlaybackException) {
            val p = container.servicePlayer ?: return
            // Keep enough detail in the on-device log to diagnose decoder / file problems.
            val item = p.currentMediaItem
            AppLog.w(
                "Playback error ${error.errorCodeName} (${error.errorCode}) id=${item?.mediaId} " +
                    "mime=${p.currentTracks.groups.firstOrNull()?.getTrackFormat(0)?.sampleMimeType} " +
                    "ffmpeg=${FfmpegSupport.isAvailable}",
                error,
            )
            consecutiveErrors++
            if (p.hasNextMediaItem() && consecutiveErrors < p.mediaItemCount.coerceAtLeast(1)) {
                p.seekToNextMediaItem()
                p.prepare()
                p.play()
            } else {
                consecutiveErrors = 0
            }
        }
    }

    private fun finalizeTracking(completed: Boolean) {
        val id = trackedId ?: return
        trackedId = null
        if (PlayCountRule.shouldCount(completed, maxPositionMs, trackedDurationMs)) {
            scope.launch { runCatching { container.trackRepository.recordPlay(id, completed) } }
        }
    }

    // ---------------- persistence ----------------

    private fun snapshotOf(p: Player): PlaybackSnapshot? {
        val count = p.mediaItemCount
        val ids = ArrayList<Long>(count)
        for (i in 0 until count) p.getMediaItemAt(i).mediaId.toLongOrNull()?.let { ids += it }
        if (ids.size != count) return null
        return PlaybackSnapshot(
            ids = ids,
            index = p.currentMediaItemIndex.coerceAtLeast(0),
            positionMs = p.currentPosition.coerceAtLeast(0L),
            shuffle = p.shuffleModeEnabled,
            repeatMode = p.repeatMode,
        )
    }

    /** Debounced save. Writes the whole queue only when it changed; otherwise just the cheap state row. */
    private fun scheduleSave(full: Boolean) {
        if (full) pendingFullSave = true
        if (saveJob?.isActive == true) return
        saveJob = scope.launch {
            delay(500)
            val player = container.servicePlayer ?: return@launch
            val wasFull = pendingFullSave
            if (player.mediaItemCount == 0 && !wasFull) return@launch
            val snap = snapshotOf(player)
            pendingFullSave = false
            if (snap == null) return@launch
            withContext(Dispatchers.IO) {
                runCatching {
                    if (wasFull) container.playbackStateRepository.saveQueue(snap)
                    else container.playbackStateRepository.saveState(snap)
                }
            }
        }
    }

    /** 1s ticker: tracks furthest position for play counts and persists position every ~10s while playing. */
    private suspend fun tickLoop(player: Player) {
        var ticks = 0
        while (scope.isActive) {
            delay(1000)
            if (player.isPlaying) {
                maxPositionMs = maxOf(maxPositionMs, player.currentPosition)
                ticks++
                if (ticks % 10 == 0) scheduleSave(full = false)
            }
        }
    }
}
