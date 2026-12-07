package app.meloa.player.feature.player

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import android.os.SystemClock
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import app.meloa.player.core.util.formatDuration
import app.meloa.player.lyrics.LrcParser
import app.meloa.player.lyrics.Lyrics
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.ArtworkImage
import app.meloa.player.ui.components.ScreenHeader
import app.meloa.player.ui.containerViewModel
import app.meloa.player.ui.theme.MeloaColors
import app.meloa.player.ui.theme.MeloaSpacing
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Polls the controller for the current position while this composable is visible. */
@Composable
fun rememberPlaybackPosition(intervalMs: Long = 300): State<Long> {
    val container = LocalContainer.current
    return produceState(0L) {
        while (true) {
            value = container.playback.positionMs()
            delay(intervalMs)
        }
    }
}

@Composable
fun PlayerScreen(onBack: () -> Unit, onOpenQueue: () -> Unit, onOpenEqualizer: () -> Unit, modifier: Modifier = Modifier) {
    val vm = containerViewModel { PlayerViewModel(it) }
    val container = LocalContainer.current
    val playback = container.playback
    val ui by vm.playback.collectAsState()
    val track by vm.currentTrack.collectAsState()
    val lyrics by vm.lyrics.collectAsState()
    val position by rememberPlaybackPosition()

    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var showSleep by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val endsAt by container.sleepTimer.endsAtElapsedMs.collectAsState()

    val duration = ui.durationMs.coerceAtLeast(1L)
    val shown = if (dragging) dragValue else (position.toFloat() / duration).coerceIn(0f, 1f)

    Column(modifier.fillMaxSize()) {
        ScreenHeader(
            title = stringResource(R.string.player_title),
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenQueue) { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = stringResource(R.string.player_open_queue)) }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.common_more)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.sleep_timer)) }, onClick = { menu = false; showSleep = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.eq_title)) }, onClick = { menu = false; onOpenEqualizer() })
                    }
                }
            },
        )

        if (ui.currentId == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.player_nothing), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = MeloaSpacing.L)
                    .pointerInput(ui.currentId) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                if (abs(total) > 160f) { if (total < 0) playback.next() else playback.previous() }
                            },
                            onHorizontalDrag = { _, delta -> total += delta },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (showLyrics) LyricsView(lyrics, position)
                else ArtworkImage(ui.artworkUri, Modifier.fillMaxWidth().aspectRatio(1f), sizePx = 1024, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            }

            Column(Modifier.padding(horizontal = MeloaSpacing.L)) {
                Spacer(Modifier.height(MeloaSpacing.M))
                Text(ui.title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    ui.artist + if (ui.album.isNotBlank()) " • ${ui.album}" else "",
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Slider(
                    value = shown,
                    onValueChange = { dragging = true; dragValue = it },
                    onValueChangeFinished = { playback.seekTo((dragValue * duration).toLong()); dragging = false },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatDuration(if (dragging) (dragValue * duration).toLong() else position), style = MaterialTheme.typography.labelMedium)
                    Text(formatDuration(ui.durationMs), style = MaterialTheme.typography.labelMedium)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = playback::toggleShuffle) {
                        Icon(Icons.Filled.Shuffle, contentDescription = stringResource(if (ui.shuffle) R.string.shuffle_on else R.string.shuffle_off),
                            tint = if (ui.shuffle) MeloaColors.Cyan else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = playback::previous, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.common_previous), modifier = Modifier.size(36.dp))
                    }
                    FilledIconButton(onClick = playback::togglePlay, modifier = Modifier.size(72.dp)) {
                        Icon(if (ui.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(if (ui.isPlaying) R.string.common_pause else R.string.common_play), modifier = Modifier.size(40.dp))
                    }
                    IconButton(onClick = playback::next, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.common_next), modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = playback::cycleRepeat) {
                        val (icon, desc, active) = when (ui.repeatMode) {
                            Player.REPEAT_MODE_ONE -> Triple(Icons.Filled.RepeatOne, stringResource(R.string.repeat_one), true)
                            Player.REPEAT_MODE_ALL -> Triple(Icons.Filled.Repeat, stringResource(R.string.repeat_all), true)
                            else -> Triple(Icons.Filled.Repeat, stringResource(R.string.repeat_off), false)
                        }
                        Icon(icon, contentDescription = desc, tint = if (active) MeloaColors.Cyan else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = MeloaSpacing.S), horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = vm::toggleFavorite) {
                        val fav = track?.isFavorite == true
                        Icon(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(if (fav) R.string.menu_remove_favorite else R.string.menu_add_favorite),
                            tint = if (fav) MeloaColors.Purple else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(Icons.Filled.Lyrics, contentDescription = stringResource(if (showLyrics) R.string.player_show_artwork else R.string.player_show_lyrics),
                            tint = if (showLyrics) MeloaColors.Cyan else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { showSleep = true }) {
                        Icon(Icons.Filled.Bedtime, contentDescription = stringResource(R.string.sleep_timer),
                            tint = if (endsAt != null) MeloaColors.Cyan else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (showSleep) SleepTimerDialog(onDismiss = { showSleep = false })
}

@Composable
private fun LyricsView(lyrics: Lyrics?, positionMs: Long) {
    when (lyrics) {
        null -> CircularProgressIndicator()
        Lyrics.None -> Text(stringResource(R.string.lyrics_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        is Lyrics.Plain -> LazyColumn(Modifier.fillMaxSize()) {
            item { Text(lyrics.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = MeloaSpacing.M)) }
        }
        is Lyrics.Synced -> {
            val index = LrcParser.currentIndex(lyrics.lines, positionMs)
            val listState = rememberLazyListState()
            LaunchedEffect(index) { if (index >= 0) listState.animateScrollToItem((index - 2).coerceAtLeast(0)) }
            LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(vertical = 48.dp)) {
                itemsIndexed(lyrics.lines) { i, line ->
                    Text(
                        line.text.ifBlank { "♪" },
                        style = MaterialTheme.typography.titleLarge,
                        color = if (i == index) MeloaColors.Cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = MeloaSpacing.S),
                    )
                }
            }
        }
    }
}

@Composable
fun SleepTimerDialog(onDismiss: () -> Unit) {
    val timer = LocalContainer.current.sleepTimer
    val endsAt by timer.endsAtElapsedMs.collectAsState()
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(endsAt) { while (endsAt != null) { now = SystemClock.elapsedRealtime(); delay(1000) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sleep_timer)) },
        text = {
            Column {
                endsAt?.let { Text(stringResource(R.string.sleep_pausing_in, formatDuration((it - now).coerceAtLeast(0))), color = MeloaColors.Cyan) }
                listOf(15, 30, 45, 60, 90).forEach { m ->
                    TextButton(onClick = { timer.start(m); onDismiss() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sleep_minutes, m)) }
                }
            }
        },
        confirmButton = { if (endsAt != null) TextButton(onClick = { timer.cancel(); onDismiss() }) { Text(stringResource(R.string.sleep_turn_off)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_close)) } },
    )
}
