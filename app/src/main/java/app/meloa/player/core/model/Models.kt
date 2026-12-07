package app.meloa.player.core.model

import androidx.annotation.StringRes
import app.meloa.player.R
import kotlinx.serialization.Serializable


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
        get() = artist?.takeIf { it.isNotBlank() } ?: UnknownLabels.artist
    val displayAlbum: String
        get() = album?.takeIf { it.isNotBlank() } ?: UnknownLabels.album
    val displayGenre: String
        get() = genre?.takeIf { it.isNotBlank() } ?: UnknownLabels.genre
}

enum class SortField(@StringRes val labelRes: Int) {
    TITLE(R.string.sort_title),
    ARTIST(R.string.sort_artist),
    ALBUM(R.string.sort_album),
    DATE_ADDED(R.string.sort_date_added),
    LAST_PLAYED(R.string.sort_last_played),
    PLAY_COUNT(R.string.sort_play_count),
    DURATION(R.string.sort_duration),
    FILE_NAME(R.string.sort_file_name),
}

enum class SortDirection { ASC, DESC }

enum class LibraryTab(@StringRes val labelRes: Int) {
    SONGS(R.string.tab_songs),
    ALBUMS(R.string.tab_albums),
    ARTISTS(R.string.tab_artists),
    FOLDERS(R.string.tab_folders),
    GENRES(R.string.tab_genres),
    PLAYLISTS(R.string.tab_playlists),
}

enum class HomeSection(@StringRes val labelRes: Int) {
    RECENTLY_PLAYED(R.string.home_section_recently_played),
    FAVORITES(R.string.home_section_favorites),
    RECENTLY_ADDED(R.string.home_section_recently_added),
    PLAYLISTS(R.string.home_section_playlists),
    FREQUENTLY_PLAYED(R.string.home_section_frequently_played),
}

data class HomeSectionConfig(val section: HomeSection, val visible: Boolean)

enum class PlaylistType { NORMAL, SMART }

enum class SmartKind(@StringRes val labelRes: Int, val needsValue: Boolean) {
    FAVORITES(R.string.smart_kind_favorites, false),
    RECENTLY_ADDED(R.string.smart_kind_recently_added, false),
    MOST_PLAYED(R.string.smart_kind_most_played, false),
    RECENTLY_PLAYED(R.string.smart_kind_recently_played, false),
    ARTIST(R.string.smart_kind_artist, true),
    GENRE(R.string.smart_kind_genre, true),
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

enum class EqPreset(@StringRes val labelRes: Int, val gainsDb: List<Float>) {
    FLAT(R.string.eq_preset_flat, listOf(0f, 0f, 0f, 0f, 0f)),
    ROCK(R.string.eq_preset_rock, listOf(5f, 3f, -1f, 3f, 5f)),
    POP(R.string.eq_preset_pop, listOf(-1f, 2f, 4f, 2f, -1f)),
    CLASSICAL(R.string.eq_preset_classical, listOf(4f, 3f, -2f, 3f, 4f)),
    JAZZ(R.string.eq_preset_jazz, listOf(4f, 2f, -2f, 2f, 4f)),
    BASS_BOOST(R.string.eq_preset_bass_boost, listOf(6f, 4f, 0f, 0f, 0f)),
    VOCAL(R.string.eq_preset_vocal, listOf(-2f, 0f, 4f, 3f, 0f)),
    CUSTOM(R.string.eq_preset_custom, listOf(0f, 0f, 0f, 0f, 0f)),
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

/**
 * Localized fallbacks for missing metadata and default names. Updated whenever a localized context is
 * available (Application / Activity / Service). Kept as plain strings so the model stays UI-free and testable.
 */
object UnknownLabels {
    @Volatile var artist: String = "Unknown artist"
    @Volatile var album: String = "Unknown album"
    @Volatile var genre: String = "Unknown genre"
    @Volatile var folder: String = "Unknown folder"
    @Volatile var playlist: String = "Playlist"
    @Volatile var smartPlaylist: String = "Smart playlist"
    @Volatile var importedSuffix: String = "imported"

    fun update(context: android.content.Context) {
        artist = context.getString(R.string.unknown_artist)
        album = context.getString(R.string.unknown_album)
        genre = context.getString(R.string.unknown_genre)
        folder = context.getString(R.string.unknown_folder)
        playlist = context.getString(R.string.playlist_default_name)
        smartPlaylist = context.getString(R.string.smart_default_name)
        importedSuffix = context.getString(R.string.playlist_imported_suffix)
    }
}
