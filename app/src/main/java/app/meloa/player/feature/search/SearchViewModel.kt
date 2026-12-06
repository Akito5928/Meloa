package app.meloa.player.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.core.model.AlbumGroup
import app.meloa.player.core.model.NamedGroup
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.Grouping
import app.meloa.player.core.util.SearchNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SearchResults(
    val songs: List<Track>,
    val albums: List<AlbumGroup>,
    val artists: List<NamedGroup>,
) {
    val isEmpty get() = songs.isEmpty() && albums.isEmpty() && artists.isEmpty()
}

private class Indexed(val track: Track, val all: String, val album: String, val artist: String)

@OptIn(FlowPreview::class)
class SearchViewModel(c: AppContainer) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val index = c.trackRepository.tracks.map { list ->
        list.map {
            Indexed(
                it,
                SearchNormalizer.normalize("${it.displayTitle} ${it.displayArtist} ${it.displayAlbum} ${it.displayName}"),
                SearchNormalizer.normalize(it.displayAlbum),
                SearchNormalizer.normalize(it.displayArtist),
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** null = nothing typed yet. */
    val results: StateFlow<SearchResults?> = combine(index, _query.debounce(120)) { idx, q ->
        val tokens = SearchNormalizer.tokens(q)
        if (tokens.isEmpty()) null
        else {
            val songs = idx.filter { SearchNormalizer.matches(it.all, tokens) }.map { it.track }
            SearchResults(
                songs = songs.take(100),
                albums = Grouping.albums(idx.filter { SearchNormalizer.matches(it.album, tokens) }.map { it.track }).take(30),
                artists = Grouping.artists(idx.filter { SearchNormalizer.matches(it.artist, tokens) }.map { it.track }).take(30),
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setQuery(q: String) { _query.value = q.take(200) }
}
