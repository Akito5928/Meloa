package app.meloa.player.feature.queue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.*
import app.meloa.player.ui.theme.MeloaColors
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun QueueScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val playback = LocalContainer.current.playback
    val queue by playback.queue.collectAsState()
    val ui by playback.state.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { if (ui.currentIndex > 0) listState.scrollToItem(ui.currentIndex.coerceAtMost(queue.lastIndex.coerceAtLeast(0))) }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            "Queue", subtitle = "${queue.size} songs", onBack = onBack,
            actions = {
                IconButton(onClick = { confirmClear = true }, enabled = queue.isNotEmpty()) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear queue")
                }
            },
        )
        if (queue.isEmpty()) EmptyState("Queue is empty", "Use \"Play next\" or \"Add to queue\" on any song.")
        else LazyColumn(Modifier.fillMaxSize(), state = listState) {
            itemsIndexed(queue, key = { i, q -> "$i:${q.mediaId}" }) { i, q ->
                val current = i == ui.currentIndex
                Row(
                    Modifier.fillMaxWidth().clickable { playback.skipTo(i) }.heightIn(min = 60.dp)
                        .padding(start = MeloaSpacing.M, end = MeloaSpacing.XS, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkImage(q.artworkUri, Modifier.size(44.dp), sizePx = 128)
                    Spacer(Modifier.width(MeloaSpacing.M))
                    Column(Modifier.weight(1f)) {
                        Text(q.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (current) MeloaColors.Cyan else MaterialTheme.colorScheme.onBackground)
                        Text(q.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { playback.move(i, i - 1) }, enabled = i > 0) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up")
                    }
                    IconButton(onClick = { playback.move(i, i + 1) }, enabled = i < queue.lastIndex) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down")
                    }
                    IconButton(onClick = { playback.removeAt(i) }) { Icon(Icons.Filled.Close, contentDescription = "Remove from queue") }
                }
            }
        }
    }
    if (confirmClear) {
        ConfirmDialog("Clear queue?", "Playback will stop. Your playlists are not affected.", "Clear",
            onDismiss = { confirmClear = false }) { playback.clearQueue(); confirmClear = false }
    }
}
