package app.meloa.player

import android.app.Application
import androidx.media3.common.Player
import androidx.room.Room
import app.meloa.player.core.util.ArtworkLoader
import app.meloa.player.data.local.MeloaDatabase
import app.meloa.player.data.media_store.ContainerProbe
import app.meloa.player.data.media_store.MediaStoreScanner
import app.meloa.player.data.repository.BackupRepository
import app.meloa.player.data.repository.LyricsRepository
import app.meloa.player.data.repository.PlaybackStateRepository
import app.meloa.player.data.repository.PlaylistRepository
import app.meloa.player.data.repository.SettingsRepository
import app.meloa.player.data.repository.TrackRepository
import app.meloa.player.playback.EqualizerManager
import app.meloa.player.playback.PlaybackConnection
import app.meloa.player.playback.SleepTimerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency graph (single process). */
class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // No destructive migration fallback: user data must never be dropped silently.
    val database: MeloaDatabase = Room.databaseBuilder(app, MeloaDatabase::class.java, "meloa.db").build()

    val settingsRepository = SettingsRepository(app)
    val artworkLoader = ArtworkLoader(app)
    val trackRepository = TrackRepository(app, database, MediaStoreScanner(app), ContainerProbe(app), settingsRepository, appScope)
    val playlistRepository = PlaylistRepository(database, trackRepository)
    val playbackStateRepository = PlaybackStateRepository(database, trackRepository)
    val lyricsRepository = LyricsRepository(app, settingsRepository)
    val backupRepository = BackupRepository(app, database, trackRepository, playlistRepository, settingsRepository)

    val playback = PlaybackConnection(app, appScope, playbackStateRepository)

    /** The ExoPlayer is owned by PlaybackService; this reference is set/cleared by the service only. */
    @Volatile
    var servicePlayer: Player? = null

    val sleepTimer = SleepTimerManager(appScope) { servicePlayer }
    val equalizer = EqualizerManager(settingsRepository, appScope)
}
