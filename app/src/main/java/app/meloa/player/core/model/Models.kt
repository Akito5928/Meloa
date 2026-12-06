package app.meloa.player.core.model

import kotlinx.serialization.Serializable

const val UNKNOWN_ARTIST = "不明なアーティスト"
const val UNKNOWN_ALBUM = "不明なアルバム"
const val UNKNOWN_GENRE = "不明なジャンル"
const val UNKNOWN_FOLDER = "不明なフォルダ"

data class Track(
    val id: Long,
    val mediaStoreId: Long,
    val contentUri: String,
    val displayName: String,
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val genre: String?,
    val folderPath: String?,
    val durationMs: Long,
    val mimeType: String?,
    val sizeBytes: Long,
    val dateAdded: Long,
    val dateModified: Long,
    val trackNumber: Int,
    val discNumber: Int,
    val isFavorite: Boolean,
    val playCount: Int,
    val lastPlayedAt: Long?,
) {
    val displayTitle: String
        get() = title?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast('.', displayName)
    val displayArtist: String
        get() = artist?.takeIf { it.isNotBlank() } ?: UNKNOWN_ARTIST
    val displayAlbum: String
        get() = album?.takeIf { it.isNotBlank() } ?: UNKNOWN_ALBUM
    val displayGenre: String
        get() = genre?.takeIf { it.isNotBlank() } ?: UNKNOWN_GENRE
}

enum class SortField(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DATE_ADDED("Date added"),
    LAST_PLAYED("Last played"),
    PLAY_COUNT("Play count"),
    DURATION("Duration"),
    FILE_NAME("File name"),
}

enum class SortDirection { ASC, DESC }

enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    GENRES("Genres"),
    PLAYLISTS("Playlists"),
}

enum class HomeSection(val label: String) {
    RECENTLY_PLAYED("Recently Played"),
    FAVORITES("Favorites"),
    RECENTLY_ADDED("Recently Added"),
    PLAYLISTS("Playlists"),
    FREQUENTLY_PLAYED("Frequently Played"),
}

data class HomeSectionConfig(val section: HomeSection, val visible: Boolean)

enum class PlaylistType { NORMAL, SMART }

enum class SmartKind(val label: String, val needsValue: Boolean) {
    FAVORITES("Favorites", false),
    RECENTLY_ADDED("Recently added", false),
    MOST_PLAYED("Most played", false),
    RECENTLY_PLAYED("Recently played", false),
    ARTIST("By artist", true),
    GENRE("By genre", true),
}

@Serializable
data class SmartRule(val kind: SmartKind, val value: String? = null, val limit: Int = 100)

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val type: PlaylistType,
    val trackCount: Int,
    val rule: SmartRule?,
)

data class AlbumGroup(
    val key: String,
    val name: String,
    val artist: String,
    val trackCount: Int,
    val artworkUri: String?,
)

data class NamedGroup(
    val key: String,
    val name: String,
    val trackCount: Int,
    val artworkUri: String?,
)

enum class DetailKind { ALBUM, ARTIST, FOLDER, GENRE, PLAYLIST, FAVORITES, RECENT_ADDED, RECENT_PLAYED, FREQUENT, HISTORY }

enum class EqPreset(val label: String, val gainsDb: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    ROCK("Rock", listOf(5f, 3f, -1f, 3f, 5f)),
    POP("Pop", listOf(-1f, 2f, 4f, 2f, -1f)),
    CLASSICAL("Classical", listOf(4f, 3f, -2f, 3f, 4f)),
    JAZZ("Jazz", listOf(4f, 2f, -2f, 2f, 4f)),
    BASS_BOOST("Bass Boost", listOf(6f, 4f, 0f, 0f, 0f)),
    VOCAL("Vocal", listOf(-2f, 0f, 4f, 3f, 0f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f)),
}

data class AppSettings(
    val songSortField: SortField = SortField.TITLE,
    val songSortDirection: SortDirection = SortDirection.ASC,
    val lastTab: Int = 0,
    val homeSections: List<HomeSectionConfig> = HomeSectionCodec.defaults(),
    val lastScanAt: Long = 0L,
    val lastGeneration: Long = -1L,
    val lyricsTreeUri: String? = null,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqLevelsMb: List<Int> = emptyList(),
    val notificationPermissionAsked: Boolean = false,
)

object HomeSectionCodec {
    fun defaults(): List<HomeSectionConfig> = HomeSection.entries.map { HomeSectionConfig(it, true) }

    fun encode(list: List<HomeSectionConfig>): String =
        list.joinToString(",") { "${it.section.name}:${if (it.visible) 1 else 0}" }

    /** Unknown names are ignored; missing sections are appended (visible) so new sections never vanish. */
    fun decode(raw: String?): List<HomeSectionConfig> {
        if (raw.isNullOrBlank()) return defaults()
        val parsed = raw.split(',').mapNotNull { part ->
            val bits = part.split(':')
            val section = HomeSection.entries.firstOrNull { it.name == bits.getOrNull(0) } ?: return@mapNotNull null
            HomeSectionConfig(section, bits.getOrNull(1) != "0")
        }.distinctBy { it.section }
        val missing = HomeSection.entries.filter { s -> parsed.none { it.section == s } }
            .map { HomeSectionConfig(it, true) }
        return parsed + missing
    }
}
