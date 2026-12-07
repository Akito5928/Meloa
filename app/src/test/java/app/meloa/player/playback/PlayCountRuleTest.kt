package app.meloa.player.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayCountRuleTest {
    @Test fun loadingATrackWithoutPlayingDoesNotCount() =
        assertFalse(PlayCountRule.shouldCount(completed = false, maxPositionMs = 0, durationMs = 200_000))

    @Test fun thirtySecondsOfALongTrackCounts() {
        assertFalse(PlayCountRule.shouldCount(false, 29_999, 300_000))
        assertTrue(PlayCountRule.shouldCount(false, 30_000, 300_000))
    }

    @Test fun shortTracksCountAtHalfDuration() {
        assertFalse(PlayCountRule.shouldCount(false, 9_000, 20_000))
        assertTrue(PlayCountRule.shouldCount(false, 10_000, 20_000))
    }

    @Test fun completedAlwaysCounts() =
        assertTrue(PlayCountRule.shouldCount(completed = true, maxPositionMs = 0, durationMs = 5_000))

    @Test fun unknownDurationFallsBackToThirtySeconds() {
        assertFalse(PlayCountRule.shouldCount(false, 29_000, 0))
        assertTrue(PlayCountRule.shouldCount(false, 30_000, 0))
    }
}
