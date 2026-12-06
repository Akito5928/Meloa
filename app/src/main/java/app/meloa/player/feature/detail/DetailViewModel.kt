package app.meloa.player.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.core.model.DetailKind
import app.meloa.player.core.model.PlaylistType
import app.meloa.player.core.model.SmartKind
import app.meloa.player.core.model.SmartRule
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.Grouping
import app.meloa.player.core.util.SmartPlaylistEvaluator
import app.meloa.player.core.util.TrackSorter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(
    private val c: AppContainer,
    val kind: DetailKind,
    private val key: String,
) : ViewModel() {
    private val tracksFlow = c.trackRepository.tracks
    private val playlistId: Long? = if (kind == DetailKind.PLAYLIST) key.toLongOrNull() else null

    val title: StateFlow<String> = when (kind) {
        DetailKind.ALBUM -> flowOf(key.substringAfter('\u0001', "").ifBlank { app.meloa.player.core.model.UNKNOWN_ALBUM })
        DetailKind.ARTIST, DetailKind.GENRE -> flowOf(key)
        DetailKind.FOLDER -> flowOf(Grouping.folderLabel(key))
        DetailKind.PLAYLIST -> c.playlistRepository.observePlaylistName(playlistId ?: -1).map { it ?: "Playlist" }
        DetailKind.FAVORITES -> flowOf("Favorites")
        DetailKind.RECENT_ADDED -> flowOf("Recently Added")
        DetailKind.RECENT_PLAYED -> flowOf("Recently Played")
        DetailKind.FREQUENT -> flowOf("Frequently Played")
        DetailKind.HISTORY -> flowOf("Play History")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val isNormalPlaylist: StateFlow<Boolean> =
        (playlistId?.let { c.playlistRepository.observePlaylistType(it).map { t -> t == PlaylistType.NORMAL } } ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private fun smart(k: SmartKind): Flow<List<Track>> =
        tracksFlow.map { SmartPlaylistEvaluator.evaluate(SmartRule(k, limit = 100), it) }

    val tracks: StateFlow<List<Track>> = when (kind) {
        DetailKind.ALBUM -> tracksFlow.map { l -> l.filter { Grouping.albumKey(it) == key }.sortedWith(TrackSorter.albumOrder) }
        DetailKind.ARTIST -> tracksFlow.map { l -> l.filter { Grouping.artistKey(it) == key }.sortedWith(TrackSorter.albumOrder.thenBy { it.album }) }
        DetailKind.FOLDER -> tracksFlow.map { l -> l.filter { Grouping.folderKey(it) == key }.sortedWith(compareBy { it.displayName }) }
        DetailKind.GENRE -> tracksFlow.map { l -> l.filter { Grouping.genreKey(it) == key } }
        DetailKind.PLAYLIST -> c.playlistRepository.observePlaylistTracks(playlistId ?: -1)
        DetailKind.FAVORITES -> smart(SmartKind.FAVORITES)
        DetailKind.RECENT_ADDED -> smart(SmartKind.RECENTLY_ADDED)
        DetailKind.RECENT_PLAYED -> smart(SmartKind.RECENTLY_PLAYED)
        DetailKind.FREQUENT -> smart(SmartKind.MOST_PLAYED)
        DetailKind.HISTORY -> c.trackRepository.observeHistory()
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeFromPlaylist(trackId: Long) {
        val id = playlistId ?: return
        viewModelScope.launch { c.playlistRepository.removeTrack(id, trackId) }
    }

    fun moveInPlaylist(from: Int, to: Int) {
        val id = playlistId ?: return
        viewModelScope.launch { c.playlistRepository.moveTrack(id, from, to) }
    }
}
