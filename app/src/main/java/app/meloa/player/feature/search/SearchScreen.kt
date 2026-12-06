package app.meloa.player.feature.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import app.meloa.player.core.model.DetailKind
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.*
import app.meloa.player.ui.containerViewModel
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun SearchScreen(onOpenDetail: (DetailKind, String) -> Unit, modifier: Modifier = Modifier) {
    val vm = containerViewModel { SearchViewModel(it) }
    val container = LocalContainer.current
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val playback by container.playback.state.collectAsState()
    val actions = rememberTrackActions()

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Search")
        OutlinedTextField(
            value = query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = MeloaSpacing.M),
            singleLine = true,
            placeholder = { Text("Songs, artists, albums") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Clear, contentDescription = "Clear search") }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        val r = results
        when {
            r == null -> EmptyState("Search your library", "Works with hiragana / katakana and full / half width characters.")
            r.isEmpty -> EmptyState("No results", "Nothing matched \"$query\".")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (r.artists.isNotEmpty()) {
                    item { SectionTitle("Artists") }
                    items(r.artists, key = { "ar:" + it.key }) { g -> GroupRow(g.name, "${g.trackCount} songs", g.artworkUri, { onOpenDetail(DetailKind.ARTIST, g.key) }) }
                }
                if (r.albums.isNotEmpty()) {
                    item { SectionTitle("Albums") }
                    items(r.albums, key = { "al:" + it.key }) { a -> GroupRow(a.name, "${a.artist} • ${a.trackCount} songs", a.artworkUri, { onOpenDetail(DetailKind.ALBUM, a.key) }) }
                }
                if (r.songs.isNotEmpty()) {
                    item { SectionTitle("Songs") }
                    trackItems(r.songs, playback.currentId, actions, onPlay = { actions.play(r.songs, it) })
                }
            }
        }
    }
    TrackActionsDialogs(actions)
}
