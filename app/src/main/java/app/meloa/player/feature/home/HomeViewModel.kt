package app.meloa.player.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.core.model.HomeSection
import app.meloa.player.core.model.PlaylistSummary
import app.meloa.player.core.model.SmartKind
import app.meloa.player.core.model.SmartRule
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.SmartPlaylistEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class HomeSectionData(
    val section: HomeSection,
    val tracks: List<Track>,
    val playlists: List<PlaylistSummary>,
)

data class HomeUiState(
    val loaded: Boolean = false,
    val libraryEmpty: Boolean = true,
    val sections: List<HomeSectionData> = emptyList(),
)

class HomeViewModel(private val c: AppContainer) : ViewModel() {
    val state: StateFlow<HomeUiState> = combine(
        c.trackRepository.tracks,
        c.trackRepository.isLoaded,
        c.settingsRepository.settings,
        c.playlistRepository.playlists,
    ) { tracks, loaded, settings, playlists ->
        val sections = settings.homeSections.filter { it.visible }.mapNotNull { cfg ->
            val data = when (cfg.section) {
                HomeSection.RECENTLY_PLAYED -> HomeSectionData(cfg.section, SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.RECENTLY_PLAYED, limit = 20), tracks), emptyList())
                HomeSection.FAVORITES -> HomeSectionData(cfg.section, SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.FAVORITES, limit = 20), tracks), emptyList())
                HomeSection.RECENTLY_ADDED -> HomeSectionData(cfg.section, SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.RECENTLY_ADDED, limit = 20), tracks), emptyList())
                HomeSection.FREQUENTLY_PLAYED -> HomeSectionData(cfg.section, SmartPlaylistEvaluator.evaluate(SmartRule(SmartKind.MOST_PLAYED, limit = 20), tracks), emptyList())
                HomeSection.PLAYLISTS -> HomeSectionData(cfg.section, emptyList(), playlists)
            }
            if (data.tracks.isEmpty() && data.playlists.isEmpty()) null else data
        }
        HomeUiState(loaded, tracks.isEmpty(), sections)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun rescan() = c.trackRepository.startScan(force = true)
}
