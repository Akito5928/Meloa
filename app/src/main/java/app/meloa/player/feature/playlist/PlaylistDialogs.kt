package app.meloa.player.feature.playlist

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
        title = { Text("New smart playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MeloaSpacing.S)) {
                OutlinedTextField(name, { name = it.take(120) }, singleLine = true, label = { Text("Name") })
                Box {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) { Text(kind.label) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        SmartKind.entries.forEach { k ->
                            DropdownMenuItem(text = { Text(k.label) }, onClick = { kind = k; menu = false })
                        }
                    }
                }
                if (kind.needsValue) {
                    OutlinedTextField(value, { value = it.take(120) }, singleLine = true,
                        label = { Text(if (kind == SmartKind.ARTIST) "Artist name" else "Genre name") })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (!kind.needsValue || value.isNotBlank()),
                onClick = { onCreate(name, SmartRule(kind, value.takeIf { kind.needsValue }?.trim())) },
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
