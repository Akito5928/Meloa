package app.meloa.player.feature.search

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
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
        ScreenHeader(stringResource(R.string.search_title))
        OutlinedTextField(
            value = query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth().padding(horizontal = MeloaSpacing.M),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.search_clear)) }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        val r = results
        when {
            r == null -> EmptyState(stringResource(R.string.search_hint_title), stringResource(R.string.search_hint_msg))
            r.isEmpty -> EmptyState(stringResource(R.string.search_no_results_title), stringResource(R.string.search_no_results_msg, query))
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (r.artists.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.section_artists)) }
                    items(r.artists, key = { "ar:" + it.key }) { g -> GroupRow(g.name, songCountText(g.trackCount), g.artworkUri, { onOpenDetail(DetailKind.ARTIST, g.key) }) }
                }
                if (r.albums.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.section_albums)) }
                    items(r.albums, key = { "al:" + it.key }) { a -> GroupRow(a.name, "${a.artist} • ${songCountText(a.trackCount)}", a.artworkUri, { onOpenDetail(DetailKind.ALBUM, a.key) }) }
                }
                if (r.songs.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.section_songs)) }
                    trackItems(r.songs, playback.currentId, actions, onPlay = { actions.play(r.songs, it) })
                }
            }
        }
    }
    TrackActionsDialogs(actions)
}
