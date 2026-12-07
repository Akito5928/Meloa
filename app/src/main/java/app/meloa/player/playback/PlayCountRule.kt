package app.meloa.player.playback

/**
 * A play counts when the track finished, or when the furthest position reached is at least
 * min(30 s, half the duration). Merely loading a track into the player never counts.
 */
object PlayCountRule {
    const val THRESHOLD_MS = 30_000L

    fun shouldCount(completed: Boolean, maxPositionMs: Long, durationMs: Long): Boolean {
        if (completed) return true
        val threshold = if (durationMs > 0) minOf(THRESHOLD_MS, durationMs / 2) else THRESHOLD_MS
        return maxPositionMs >= threshold
    }
}
