package app.meloa.player.feature.playlist

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import app.meloa.player.core.model.SmartKind
import app.meloa.player.core.model.SmartRule
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun SmartPlaylistDialog(onDismiss: () -> Unit, onCreate: (String, SmartRule) -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(SmartKind.FAVORITES) }
    var value by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.smart_new_playlist)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MeloaSpacing.S)) {
                OutlinedTextField(name, { name = it.take(120) }, singleLine = true, label = { Text(stringResource(R.string.common_name)) })
                Box {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(kind.labelRes)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        SmartKind.entries.forEach { k ->
                            DropdownMenuItem(text = { Text(stringResource(k.labelRes)) }, onClick = { kind = k; menu = false })
                        }
                    }
                }
                if (kind.needsValue) {
                    OutlinedTextField(value, { value = it.take(120) }, singleLine = true,
                        label = { Text(stringResource(if (kind == SmartKind.ARTIST) R.string.smart_artist_name else R.string.smart_genre_name)) })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (!kind.needsValue || value.isNotBlank()),
                onClick = { onCreate(name, SmartRule(kind, value.takeIf { kind.needsValue }?.trim())) },
            ) { Text(stringResource(R.string.common_create)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

@Composable
fun smartDescription(rule: SmartRule): String = when (rule.kind) {
    SmartKind.FAVORITES -> stringResource(R.string.smart_desc_favorites)
    SmartKind.RECENTLY_ADDED -> stringResource(R.string.smart_desc_recently_added, rule.limit)
    SmartKind.MOST_PLAYED -> stringResource(R.string.smart_desc_most_played, rule.limit)
    SmartKind.RECENTLY_PLAYED -> stringResource(R.string.smart_desc_recently_played, rule.limit)
    SmartKind.ARTIST -> stringResource(R.string.smart_desc_artist, rule.value.orEmpty())
    SmartKind.GENRE -> stringResource(R.string.smart_desc_genre, rule.value.orEmpty())
}
