package app.meloa.player.feature.detail

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import app.meloa.player.core.model.DetailKind
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.*
import app.meloa.player.ui.containerViewModel

@Composable
fun DetailScreen(kind: DetailKind, key: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm = containerViewModel<DetailViewModel>(key = "detail:$kind:$key") { DetailViewModel(it, kind, key) }
    val container = LocalContainer.current
    val name by vm.name.collectAsState()
    val tracks by vm.tracks.collectAsState()
    val isNormalPlaylist by vm.isNormalPlaylist.collectAsState()
    val playback by container.playback.state.collectAsState()
    val actions = rememberTrackActions()
    val title = when (kind) {
        DetailKind.FAVORITES -> stringResource(R.string.detail_favorites)
        DetailKind.RECENT_ADDED -> stringResource(R.string.detail_recently_added)
        DetailKind.RECENT_PLAYED -> stringResource(R.string.detail_recently_played)
        DetailKind.FREQUENT -> stringResource(R.string.detail_frequently_played)
        DetailKind.HISTORY -> stringResource(R.string.detail_history)
        DetailKind.PLAYLIST -> name ?: stringResource(R.string.playlist_default_name)
        else -> name.orEmpty()
    }
    val removeLabel = stringResource(R.string.menu_remove_from_playlist)
    val upLabel = stringResource(R.string.menu_move_up)
    val downLabel = stringResource(R.string.menu_move_down)

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title, subtitle = songCountText(tracks.size), onBack = onBack)
        if (tracks.isEmpty()) {
            EmptyState(stringResource(R.string.empty_nothing_title), stringResource(R.string.empty_nothing_msg))
        } else LazyColumn(Modifier.fillMaxSize()) {
            item {
                PlayShuffleRow(
                    onPlay = { actions.play(tracks, 0) },
                    onShuffle = { actions.play(tracks, tracks.indices.random(), shuffle = true) },
                )
            }
            trackItems(
                tracks, playback.currentId, actions,
                onPlay = { actions.play(tracks, it) },
                extraMenuFor = { index, t ->
                    if (isNormalPlaylist) buildList {
                        add(ExtraMenuItem(removeLabel) { vm.removeFromPlaylist(t.id) })
                        if (index > 0) add(ExtraMenuItem(upLabel) { vm.moveInPlaylist(index, index - 1) })
                        if (index < tracks.lastIndex) add(ExtraMenuItem(downLabel) { vm.moveInPlaylist(index, index + 1) })
                    } else emptyList()
                },
            )
        }
    }
    TrackActionsDialogs(actions)
}
