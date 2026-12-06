package app.meloa.player.feature.detail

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
    val title by vm.title.collectAsState()
    val tracks by vm.tracks.collectAsState()
    val isNormalPlaylist by vm.isNormalPlaylist.collectAsState()
    val playback by container.playback.state.collectAsState()
    val actions = rememberTrackActions()

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title, subtitle = "${tracks.size} songs", onBack = onBack)
        if (tracks.isEmpty()) {
            EmptyState("Nothing here yet", "Songs will appear here.")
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
                        add(ExtraMenuItem("Remove from playlist") { vm.removeFromPlaylist(t.id) })
                        if (index > 0) add(ExtraMenuItem("Move up") { vm.moveInPlaylist(index, index - 1) })
                        if (index < tracks.lastIndex) add(ExtraMenuItem("Move down") { vm.moveInPlaylist(index, index + 1) })
                    } else emptyList()
                },
            )
        }
    }
    TrackActionsDialogs(actions)
}
