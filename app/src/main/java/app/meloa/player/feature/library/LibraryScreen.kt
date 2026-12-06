package app.meloa.player.feature.library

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
import app.meloa.player.core.util.SmartPlaylistEvaluator
import app.meloa.player.feature.playlist.SmartPlaylistDialog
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
            title = "Library",
            subtitle = if (scan.running) "Scanning…" else scan.lastResult,
            actions = {
                if (selected == LibraryTab.SONGS.ordinal) {
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.Filled.SwapVert, contentDescription = "Sort songs") }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SortField.entries.forEach { f ->
                                val active = settings.songSortField == f
                                DropdownMenuItem(
                                    text = { Text(f.label + if (active) (if (settings.songSortDirection == SortDirection.ASC) "  ↑" else "  ↓") else "") },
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
                        IconButton(onClick = { addMenu = true }) { Icon(Icons.Filled.Add, contentDescription = "New playlist") }
                        DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                            DropdownMenuItem(text = { Text("New playlist") }, onClick = { addMenu = false; showCreate = true })
                            DropdownMenuItem(text = { Text("New smart playlist") }, onClick = { addMenu = false; showCreateSmart = true })
                        }
                    }
                }
                IconButton(onClick = { if (scan.running) vm.cancelScan() else vm.rescan() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = if (scan.running) "Cancel scan" else "Rescan library")
                }
            },
        )
        if (scan.running) LinearProgressIndicator(Modifier.fillMaxWidth())
        scan.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = MeloaSpacing.M)) }

        ScrollableTabRow(selectedTabIndex = selected, edgePadding = MeloaSpacing.S) {
            LibraryTab.entries.forEachIndexed { i, t ->
                Tab(selected = selected == i, onClick = { tab = i; vm.setTab(i) }, text = { Text(t.label) })
            }
        }

        if (!loaded) {
            Box(Modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.padding(MeloaSpacing.L)) }
        } else when (LibraryTab.entries[selected]) {
            LibraryTab.SONGS -> {
                val songs by vm.songs.collectAsState()
                if (songs.isEmpty()) EmptyState("No songs", "Pull a rescan from the refresh button once you've added music.")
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
                        GroupRow(a.name, "${a.artist} • ${a.trackCount} songs", a.artworkUri, { onOpenDetail(DetailKind.ALBUM, a.key) })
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
    if (showCreate) SimpleTextDialog("New playlist", onDismiss = { showCreate = false }) { vm.createPlaylist(it); showCreate = false }
    if (showCreateSmart) SmartPlaylistDialog(onDismiss = { showCreateSmart = false }) { n, r -> vm.createSmartPlaylist(n, r); showCreateSmart = false }
}

@Composable
private fun NamedList(groups: List<NamedGroup>, onClick: (NamedGroup) -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(groups, key = { it.key }) { g -> GroupRow(g.name, "${g.trackCount} songs", g.artworkUri, { onClick(g) }) }
    }
}

@Composable
private fun PlaylistList(playlists: List<PlaylistSummary>, vm: LibraryViewModel, onOpen: (PlaylistSummary) -> Unit) {
    var renaming by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deleting by remember { mutableStateOf<PlaylistSummary?>(null) }
    if (playlists.isEmpty()) {
        EmptyState("No playlists", "Create one with the + button above.")
    } else LazyColumn(Modifier.fillMaxSize()) {
        items(playlists, key = { it.id }) { p ->
            var menu by remember { mutableStateOf(false) }
            val sub = if (p.type == PlaylistType.SMART && p.rule != null) "Smart • ${SmartPlaylistEvaluator.describe(p.rule)}" else "${p.trackCount} songs"
            GroupRow(p.name, sub, null, { onOpen(p) }) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Options for ${p.name}") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; renaming = p })
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; deleting = p })
                    }
                }
            }
        }
    }
    renaming?.let { p -> SimpleTextDialog("Rename playlist", initial = p.name, onDismiss = { renaming = null }) { vm.renamePlaylist(p.id, it); renaming = null } }
    deleting?.let { p ->
        ConfirmDialog("Delete playlist?", "\"\${p.name}\" will be deleted. Your music files are not affected.", "Delete",
            onDismiss = { deleting = null }) { vm.deletePlaylist(p.id); deleting = null }
    }
}
