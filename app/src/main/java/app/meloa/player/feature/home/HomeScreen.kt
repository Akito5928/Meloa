package app.meloa.player.feature.home

import app.meloa.player.ui.components.songCountText
import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meloa.player.core.model.DetailKind
import app.meloa.player.core.model.HomeSection
import app.meloa.player.core.model.PlaylistSummary
import app.meloa.player.core.model.Track
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.ArtworkImage
import app.meloa.player.ui.components.EmptyState
import app.meloa.player.ui.components.ScreenHeader
import app.meloa.player.ui.components.SectionTitle
import app.meloa.player.ui.containerViewModel
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun HomeScreen(onOpenDetail: (DetailKind, String) -> Unit, modifier: Modifier = Modifier) {
    val vm = containerViewModel { HomeViewModel(it) }
    val container = LocalContainer.current
    val state by vm.state.collectAsState()
    val playback by container.playback.state.collectAsState()

    Column(modifier.fillMaxSize()) {
        ScreenHeader(title = stringResource(R.string.app_name), subtitle = stringResource(R.string.tagline))
        when {
            !state.loaded -> Box(Modifier.fillMaxSize()) { CircularProgressIndicator(Modifier.padding(MeloaSpacing.L)) }
            state.libraryEmpty -> EmptyState(stringResource(R.string.home_empty_title), stringResource(R.string.home_empty_msg)) {
                Button(onClick = vm::rescan) { Text(stringResource(R.string.home_scan_music)) }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = MeloaSpacing.L)) {
                items(state.sections, key = { it.section.name }) { s ->
                    SectionTitle(
                        stringResource(s.section.labelRes),
                        onSeeAll = seeAllFor(s.section)?.let { (kind, key) -> { onOpenDetail(kind, key) } },
                    )
                    if (s.section == HomeSection.PLAYLISTS) {
                        LazyRow(contentPadding = PaddingValues(horizontal = MeloaSpacing.M), horizontalArrangement = Arrangement.spacedBy(MeloaSpacing.M)) {
                            items(s.playlists, key = { it.id }) { p -> PlaylistCard(p) { onOpenDetail(DetailKind.PLAYLIST, p.id.toString()) } }
                        }
                    } else {
                        LazyRow(contentPadding = PaddingValues(horizontal = MeloaSpacing.M), horizontalArrangement = Arrangement.spacedBy(MeloaSpacing.M)) {
                            itemsIndexed(s.tracks) { i, t ->
                                TrackCard(t, selected = t.id == playback.currentId) { container.playback.playTracks(s.tracks, i) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun seeAllFor(section: HomeSection): Pair<DetailKind, String>? = when (section) {
    HomeSection.RECENTLY_PLAYED -> DetailKind.HISTORY to ""
    HomeSection.FAVORITES -> DetailKind.FAVORITES to ""
    HomeSection.RECENTLY_ADDED -> DetailKind.RECENT_ADDED to ""
    HomeSection.FREQUENTLY_PLAYED -> DetailKind.FREQUENT to ""
    HomeSection.PLAYLISTS -> null
}

@Composable
private fun TrackCard(track: Track, selected: Boolean, onClick: () -> Unit) {
    Column(Modifier.width(132.dp).clickable(onClick = onClick)) {
        ArtworkImage(track.contentUri, Modifier.size(132.dp), sizePx = 320)
        Spacer(Modifier.height(MeloaSpacing.XS))
        Text(track.displayTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground)
        Text(track.displayArtist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlaylistCard(p: PlaylistSummary, onClick: () -> Unit) {
    Card(Modifier.width(150.dp).clickable(onClick = onClick)) {
        Column(Modifier.padding(MeloaSpacing.M)) {
            Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(MeloaSpacing.XS))
            Text(songCountText(p.trackCount), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
