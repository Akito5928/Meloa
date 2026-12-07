package app.meloa.player.ui.components

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meloa.player.AppContainer
import app.meloa.player.core.model.PlaylistType
import app.meloa.player.core.model.Track
import app.meloa.player.core.util.formatDuration
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.theme.MeloaColors
import app.meloa.player.ui.theme.MeloaSpacing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Shared actions for the track context menu. */
class TrackActions(private val container: AppContainer, private val scope: CoroutineScope) {
    var playlistDialogTrack by mutableStateOf<Track?>(null)

    fun play(tracks: List<Track>, index: Int, shuffle: Boolean? = null) = container.playback.playTracks(tracks, index, shuffle)
    fun playNext(t: Track) = container.playback.addNext(listOf(t))
    fun addToQueue(t: Track) = container.playback.addToEnd(listOf(t))
    fun toggleFavorite(t: Track) { scope.launch { container.trackRepository.setFavorite(t.id, !t.isFavorite) } }
}

@Composable
fun rememberTrackActions(): TrackActions {
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    return remember { TrackActions(container, scope) }
}

@Composable
fun TrackActionsDialogs(actions: TrackActions) {
    actions.playlistDialogTrack?.let { AddToPlaylistDialog(it) { actions.playlistDialogTrack = null } }
}

@Composable
fun AddToPlaylistDialog(track: Track, onDismiss: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playlists by container.playlistRepository.playlists.collectAsState(initial = emptyList())
    var creating by remember { mutableStateOf(false) }

    if (creating) {
        SimpleTextDialog(stringResource(R.string.playlist_new), onDismiss = { creating = false }) { name ->
            scope.launch {
                val id = container.playlistRepository.create(name)
                container.playlistRepository.addTracks(id, listOf(track.id))
                Toast.makeText(context, context.getString(R.string.playlist_added_to, name), Toast.LENGTH_SHORT).show()
                onDismiss()
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.menu_add_to_playlist)) },
        text = {
            LazyColumn {
                item { TextButton(onClick = { creating = true }) { Text(stringResource(R.string.playlist_new_plus)) } }
                items(playlists.filter { it.type == PlaylistType.NORMAL }) { p ->
                    TextButton(
                        onClick = {
                            scope.launch {
                                val added = container.playlistRepository.addTracks(p.id, listOf(track.id))
                                Toast.makeText(
                                    context, context.getString(if (added > 0) R.string.playlist_added_to else R.string.playlist_already_in, p.name), Toast.LENGTH_SHORT,
                                ).show()
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("${p.name} (${p.trackCount})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } },
    )
}

data class ExtraMenuItem(val label: String, val onClick: () -> Unit)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    actions: TrackActions,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extraMenu: List<ExtraMenuItem> = emptyList(),
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { menu = true })
            .heightIn(min = 64.dp)
            .padding(start = MeloaSpacing.M, end = MeloaSpacing.XS, top = MeloaSpacing.XS, bottom = MeloaSpacing.XS),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkImage(track.contentUri, Modifier.size(48.dp), sizePx = 128)
        Spacer(Modifier.width(MeloaSpacing.M))
        Column(Modifier.weight(1f)) {
            Text(
                track.displayTitle,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) MeloaColors.Cyan else MaterialTheme.colorScheme.onBackground,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${track.displayArtist} • ${track.displayAlbum}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            Icon(Icons.Filled.GraphicEq, contentDescription = stringResource(R.string.now_playing), tint = MeloaColors.Cyan, modifier = Modifier.padding(end = 4.dp))
        }
        Text(formatDuration(track.durationMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options_for, track.displayTitle)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.menu_play_next)) }, onClick = { menu = false; actions.playNext(track) })
                DropdownMenuItem(text = { Text(stringResource(R.string.menu_add_to_queue)) }, onClick = { menu = false; actions.addToQueue(track) })
                DropdownMenuItem(
                    text = { Text(stringResource(if (track.isFavorite) R.string.menu_remove_favorite else R.string.menu_add_favorite)) },
                    onClick = { menu = false; actions.toggleFavorite(track) },
                )
                DropdownMenuItem(text = { Text(stringResource(R.string.menu_add_to_playlist)) }, onClick = { menu = false; actions.playlistDialogTrack = track })
                extraMenu.forEach { item -> DropdownMenuItem(text = { Text(item.label) }, onClick = { menu = false; item.onClick() }) }
            }
        }
    }
}

/** Adds rows for [tracks]; [onPlay] receives the tapped index. */
fun LazyListScope.trackItems(
    tracks: List<Track>,
    currentId: Long?,
    actions: TrackActions,
    onPlay: (Int) -> Unit,
    extraMenuFor: (Int, Track) -> List<ExtraMenuItem> = { _, _ -> emptyList() },
) {
    items(tracks.size) { i ->
        val t = tracks[i]
        TrackRow(t, t.id == currentId, actions, onClick = { onPlay(i) }, extraMenu = extraMenuFor(i, t))
    }
}

@Composable
fun PlayShuffleRow(onPlay: () -> Unit, onShuffle: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = MeloaSpacing.M, vertical = MeloaSpacing.S), horizontalArrangement = Arrangement.spacedBy(MeloaSpacing.S)) {
        Button(onClick = onPlay, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.common_play)) }
        OutlinedButton(onClick = onShuffle, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.common_shuffle)) }
    }
}
