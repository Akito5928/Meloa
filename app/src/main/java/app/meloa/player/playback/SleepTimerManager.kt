package app.meloa.player.playback

import android.os.SystemClock
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Runs in the app process alongside PlaybackService, so it keeps working with the UI closed
 * (the foreground playback service keeps the process alive). Pauses playback when it fires.
 */
class SleepTimerManager(
    private val scope: CoroutineScope,
    private val playerProvider: () -> Player?,
) {
    private val _endsAt = MutableStateFlow<Long?>(null)

    /** SystemClock.elapsedRealtime() value at which the timer fires, or null. */
    val endsAtElapsedMs: StateFlow<Long?> = _endsAt.asStateFlow()
    private var job: Job? = null

    fun start(minutes: Int) {
        job?.cancel()
        val durationMs = minutes * 60_000L
        _endsAt.value = SystemClock.elapsedRealtime() + durationMs
        job = scope.launch {
            delay(durationMs)
            playerProvider()?.pause()
            _endsAt.value = null
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _endsAt.value = null
    }
}
