package app.meloa.player.feature.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.core.model.Track
import app.meloa.player.lyrics.Lyrics
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** null = lyrics are still loading. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(private val c: AppContainer) : ViewModel() {
    val playback = c.playback.state

    val currentTrack: StateFlow<Track?> = combine(
        playback.map { it.currentId }.distinctUntilChanged(),
        c.trackRepository.tracks,
    ) { id, tracks -> if (id == null) null else tracks.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lyrics: StateFlow<Lyrics?> = currentTrack
        .filterNotNull()
        .distinctUntilChangedBy { it.id }
        .flatMapLatest { t -> flow<Lyrics?> { emit(null); emit(c.lyricsRepository.load(t)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Lyrics.None)

    fun toggleFavorite() {
        val t = currentTrack.value ?: return
        viewModelScope.launch { c.trackRepository.setFavorite(t.id, !t.isFavorite) }
    }
}
