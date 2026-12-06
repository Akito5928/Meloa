package app.meloa.player.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.core.model.AlbumGroup
import app.meloa.player.core.model.AppSettings
import app.meloa.player.core.model.NamedGroup
import app.meloa.player.core.model.PlaylistSummary
import app.meloa.player.core.model.SmartRule
import app.meloa.player.core.model.SortDirection
import app.meloa.player.core.model.SortField
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.Grouping
import app.meloa.player.core.util.TrackSorter
import app.meloa.player.data.repository.ScanUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(private val c: AppContainer) : ViewModel() {
    private val whileSubscribed = SharingStarted.WhileSubscribed(5000)

    val settings: StateFlow<AppSettings> = c.settingsRepository.settings.stateIn(viewModelScope, whileSubscribed, AppSettings())
    val loaded: StateFlow<Boolean> = c.trackRepository.isLoaded
    val scan: StateFlow<ScanUiState> = c.trackRepository.scanState

    val songs: StateFlow<List<Track>> = combine(
        c.trackRepository.tracks,
        settings.map { it.songSortField to it.songSortDirection }.distinctUntilChanged(),
    ) { tracks, sort -> TrackSorter.sort(tracks, sort.first, sort.second) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, whileSubscribed, emptyList())

    val albums: StateFlow<List<AlbumGroup>> = c.trackRepository.tracks.map { Grouping.albums(it) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, whileSubscribed, emptyList())
    val artists: StateFlow<List<NamedGroup>> = c.trackRepository.tracks.map { Grouping.artists(it) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, whileSubscribed, emptyList())
    val folders: StateFlow<List<NamedGroup>> = c.trackRepository.tracks.map { Grouping.folders(it) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, whileSubscribed, emptyList())
    val genres: StateFlow<List<NamedGroup>> = c.trackRepository.tracks.map { Grouping.genres(it) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, whileSubscribed, emptyList())
    val playlists: StateFlow<List<PlaylistSummary>> = c.playlistRepository.playlists
        .stateIn(viewModelScope, whileSubscribed, emptyList())

    fun setTab(index: Int) { viewModelScope.launch { c.settingsRepository.setLastTab(index) } }
    fun setSort(field: SortField, direction: SortDirection) { viewModelScope.launch { c.settingsRepository.setSongSort(field, direction) } }
    fun rescan() = c.trackRepository.startScan(force = true)
    fun cancelScan() = c.trackRepository.cancelScan()

    fun createPlaylist(name: String) { viewModelScope.launch { c.playlistRepository.create(name) } }
    fun createSmartPlaylist(name: String, rule: SmartRule) { viewModelScope.launch { c.playlistRepository.createSmart(name, rule) } }
    fun renamePlaylist(id: Long, name: String) { viewModelScope.launch { c.playlistRepository.rename(id, name) } }
    fun deletePlaylist(id: Long) { viewModelScope.launch { c.playlistRepository.delete(id) } }
}
