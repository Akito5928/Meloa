package app.meloa.player.feature.player

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.ArtworkImage
import app.meloa.player.ui.theme.MeloaColors
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun MiniPlayer(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val playback = LocalContainer.current.playback
    val ui by playback.state.collectAsState()
    val position by rememberPlaybackPosition(intervalMs = 500)
    if (ui.currentId == null) return

    Surface(modifier.fillMaxWidth().clickable(onClick = onOpen), color = MeloaColors.SurfaceVariant) {
        Column {
            val progress = if (ui.durationMs > 0) (position.toFloat() / ui.durationMs).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(2.dp))
            Row(
                Modifier.padding(horizontal = MeloaSpacing.M, vertical = MeloaSpacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtworkImage(ui.artworkUri, Modifier.size(44.dp), sizePx = 128)
                Spacer(Modifier.width(MeloaSpacing.M))
                Column(Modifier.weight(1f)) {
                    Text(ui.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = playback::togglePlay) {
                    Icon(if (ui.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = stringResource(if (ui.isPlaying) R.string.common_pause else R.string.common_play))
                }
                IconButton(onClick = playback::next, enabled = ui.hasNext) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.common_next))
                }
            }
        }
    }
}
