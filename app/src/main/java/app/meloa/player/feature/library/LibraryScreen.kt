package app.meloa.player.feature.library

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.meloa.player.core.model.DetailKind
import app.meloa.player.core.model.LibraryTab
import app.meloa.player.core.model.NamedGroup
import app.meloa.player.core.model.PlaylistSummary
import app.meloa.player.core.model.PlaylistType
import app.meloa.player.core.model.SortDirection
import app.meloa.player.core.model.SortField
import app.meloa.player.feature.playlist.SmartPlaylistDialog
import app.meloa.player.feature.playlist.smartDescription
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.*
import app.meloa.player.ui.containerViewModel
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun LibraryScreen(onOpenDetail: (DetailKind, String) -> Unit, modifier: Modifier = Modifier) {
    val vm = containerViewModel { LibraryViewModel(it) }
    val container = LocalContainer.current
    val settings by vm.settings.collectAsState()
    val loaded by vm.loaded.collectAsState()
    val scan by vm.scan.collectAsState()
    val playback by container.playback.state.collectAsState()
    val actions = rememberTrackActions()

    var tab by rememberSaveable { mutableIntStateOf(-1) }
    LaunchedEffect(settings.lastTab) { if (tab == -1) tab = settings.lastTab.coerceIn(0, LibraryTab.entries.lastIndex) }
    val selected = tab.coerceIn(0, LibraryTab.entries.lastIndex)

    var sortMenu by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    var showCreateSmart by remember { mutableStateOf(false) }
    var addMenu by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.library_title),
            subtitle = if (scan.running) stringResource(R.string.library_scanning) else scan.lastResult?.asString(),
            actions = {
                if (selected == LibraryTab.SONGS.ordinal) {
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.library_sort_songs)) }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SortField.entries.forEach { f ->
                                val active = settings.songSortField == f
                                DropdownMenuItem(
                                    text = { Text(stringResource(f.labelRes) + if (active) (if (settings.songSortDirection == SortDirection.ASC) "  ↑" else "  ↓") else "") },
                                    onClick = {
                                        val dir = if (active && settings.songSortDirection == SortDirection.ASC) SortDirection.DESC else SortDirection.ASC
                                        vm.setSort(f, dir); sortMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
                if (selected == LibraryTab.PLAYLISTS.ordinal) {
                    Box {
                        IconButton(onClick = { addMenu = true }) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.playlist_new)) }
                        DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.playlist_new)) }, onClick = { addMenu = false; showCreate = true })
                            DropdownMenuItem(text = { Text(stringResource(R.string.smart_new_playlist)) }, onClick = { addMenu = false; showCreateSmart = true })
                        }
                    }
                }
                IconButton(onClick = { if (scan.running) vm.cancelScan() else vm.rescan() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(if (scan.running) R.string.library_cancel_scan else R.string.library_rescan))
                }
            },
        )
        if (scan.running) LinearProgressIndicator(Modifier.fillMaxWidth())
        scan.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = MeloaSpacing.M)) }

        ScrollableTabRow(selectedTabIndex = selected, edgePadding = MeloaSpacing.S) {
            LibraryTab.entries.forEachIndexed { i, t ->
                Tab(selected = selected == i, onClick = { tab = i; vm.setTab(i) }, text = { Text(stringResource(t.labelRes)) })
            }
        }

        if (!loaded) {
            Box(Modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.padding(MeloaSpacing.L)) }
        } else when (LibraryTab.entries[selected]) {
            LibraryTab.SONGS -> {
                val songs by vm.songs.collectAsState()
                if (songs.isEmpty()) EmptyState(stringResource(R.string.songs_empty_title), stringResource(R.string.songs_empty_msg))
                else LazyColumn(Modifier.fillMaxSize()) {
                    item { PlayShuffleRow(
                        onPlay = { actions.play(songs, 0) },
                        onShuffle = { actions.play(songs, songs.indices.random(), shuffle = true) },
                    ) }
                    trackItems(songs, playback.currentId, actions, onPlay = { actions.play(songs, it) })
                }
            }
            LibraryTab.ALBUMS -> {
                val albums by vm.albums.collectAsState()
                LazyColumn(Modifier.fillMaxSize()) {
                    items(albums, key = { it.key }) { a ->
                        GroupRow(a.name, "${a.artist} • ${songCountText(a.trackCount)}", a.artworkUri, { onOpenDetail(DetailKind.ALBUM, a.key) })
                    }
                }
            }
            LibraryTab.ARTISTS -> NamedList(vm.artists.collectAsState().value) { onOpenDetail(DetailKind.ARTIST, it.key) }
            LibraryTab.FOLDERS -> NamedList(vm.folders.collectAsState().value) { onOpenDetail(DetailKind.FOLDER, it.key) }
            LibraryTab.GENRES -> NamedList(vm.genres.collectAsState().value) { onOpenDetail(DetailKind.GENRE, it.key) }
            LibraryTab.PLAYLISTS -> {
                val playlists by vm.playlists.collectAsState()
                PlaylistList(playlists, vm, onOpen = { onOpenDetail(DetailKind.PLAYLIST, it.id.toString()) })
            }
        }
    }
    TrackActionsDialogs(actions)
    if (showCreate) SimpleTextDialog(stringResource(R.string.playlist_new), onDismiss = { showCreate = false }) { vm.createPlaylist(it); showCreate = false }
    if (showCreateSmart) SmartPlaylistDialog(onDismiss = { showCreateSmart = false }) { n, r -> vm.createSmartPlaylist(n, r); showCreateSmart = false }
}

@Composable
private fun NamedList(groups: List<NamedGroup>, onClick: (NamedGroup) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(groups, key = { it.key }) { g -> GroupRow(g.name, songCountText(g.trackCount), g.artworkUri, { onClick(g) }) }
    }
}

@Composable
private fun PlaylistList(playlists: List<PlaylistSummary>, vm: LibraryViewModel, onOpen: (PlaylistSummary) -> Unit) {
    var renaming by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deleting by remember { mutableStateOf<PlaylistSummary?>(null) }
    if (playlists.isEmpty()) {
        EmptyState(stringResource(R.string.playlists_empty_title), stringResource(R.string.playlists_empty_msg))
    } else LazyColumn(Modifier.fillMaxSize()) {
        items(playlists, key = { it.id }) { p ->
            var menu by remember { mutableStateOf(false) }
            val sub = if (p.type == PlaylistType.SMART && p.rule != null) stringResource(R.string.smart_prefix, smartDescription(p.rule)) else songCountText(p.trackCount)
            GroupRow(p.name, sub, null, { onOpen(p) }) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.playlist_options_for, p.name)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_rename)) }, onClick = { menu = false; renaming = p })
                        DropdownMenuItem(text = { Text(stringResource(R.string.common_delete)) }, onClick = { menu = false; deleting = p })
                    }
                }
            }
        }
    }
    renaming?.let { p -> SimpleTextDialog(stringResource(R.string.playlist_rename_title), initial = p.name, onDismiss = { renaming = null }) { vm.renamePlaylist(p.id, it); renaming = null } }
    deleting?.let { p ->
        ConfirmDialog(stringResource(R.string.playlist_delete_title), stringResource(R.string.playlist_delete_message, p.name), stringResource(R.string.common_delete),
            onDismiss = { deleting = null }) { vm.deletePlaylist(p.id); deleting = null }
    }
}
