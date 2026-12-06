package app.meloa.player.data

import app.meloa.player.data.repository.BackupException
import app.meloa.player.data.repository.BackupManifest
import app.meloa.player.data.repository.BackupTrackRef
import app.meloa.player.data.repository.BackupValidator
import app.meloa.player.data.repository.TrackMatcher
import app.meloa.player.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupTest {
    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            entries.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() }
        }
        return bos.toByteArray()
    }

    private fun assertRejected(bytes: ByteArray) {
        try {
            BackupValidator.readEntries(ByteArrayInputStream(bytes))
            fail("expected BackupException")
        } catch (_: BackupException) {
        }
    }

    @Test
    fun acceptsValidArchive() {
        val result = BackupValidator.readEntries(ByteArrayInputStream(zip("manifest.json" to "{}".toByteArray(), "playlists.json" to "{}".toByteArray())))
        assertEquals(setOf("manifest.json", "playlists.json"), result.keys)
    }

    @Test fun rejectsPathTraversal() = assertRejected(zip("manifest.json" to ByteArray(1), "../evil.txt" to ByteArray(1)))

    @Test fun rejectsUnexpectedEntryNames() = assertRejected(zip("manifest.json" to ByteArray(1), "music/song.mp3" to ByteArray(1)))

    @Test fun rejectsMissingManifest() = assertRejected(zip("playlists.json" to "{}".toByteArray()))

    @Test fun rejectsOversizedEntry() =
        assertRejected(zip("manifest.json" to ByteArray(BackupValidator.MAX_ENTRY_BYTES + 1)))

    @Test fun rejectsNonZipData() = assertRejected("this is not a zip".toByteArray())

    @Test
    fun manifestVersionIsChecked() {
        BackupValidator.checkManifest(BackupManifest(1, "1.0", 0))
        try {
            BackupValidator.checkManifest(BackupManifest(99, "9.9", 0))
            fail("expected BackupException")
        } catch (_: BackupException) {
        }
    }

    @Test
    fun matcherFindsTracksAcrossDevices() {
        val tracks = listOf(
            testTrack(1, "Song A", "Artist", "Album", durationMs = 200_000, displayName = "a.mp3", size = 111),
            testTrack(2, "Song B", "Artist", "Album", durationMs = 180_000, displayName = "b.mp3", size = 222),
        )
        val m = TrackMatcher(tracks)
        // same file name + size
        assertEquals(1L, m.match(BackupTrackRef(displayName = "a.mp3", sizeBytes = 111))?.id)
        // different file, same tags, duration within tolerance (full-width title still matches)
        assertEquals(2L, m.match(BackupTrackRef("Ｓｏｎｇ Ｂ", "Artist", "Album", 181_500, "other.flac", 5))?.id)
        // duration far off -> unresolved
        assertNull(m.match(BackupTrackRef("Song B", "Artist", "Album", 400_000, "x.mp3", 1)))
        assertNull(m.match(BackupTrackRef("Unknown", "Nobody", null, 1000, "zzz.mp3", 1)))
    }
}
