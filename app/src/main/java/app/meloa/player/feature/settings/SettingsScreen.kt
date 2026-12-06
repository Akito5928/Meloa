package app.meloa.player.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.meloa.player.BuildConfig
import app.meloa.player.ui.components.ConfirmDialog
import app.meloa.player.ui.components.ScreenHeader
import app.meloa.player.ui.containerViewModel
import app.meloa.player.ui.theme.MeloaSpacing
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(onOpenEqualizer: () -> Unit, onOpenHomeCustomize: () -> Unit, modifier: Modifier = Modifier) {
    val vm = containerViewModel { SettingsViewModel(it) }
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val scan by vm.scan.collectAsState()
    val trackCount by vm.trackCount.collectAsState()
    val message by vm.message.collectAsState()
    val busy by vm.busy.collectAsState()
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }
    val lyricsFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setLyricsFolder(context, uri)
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader("Settings")
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        Group("Library") {
            Item("Rescan library", "$trackCount songs" + if (settings.lastScanAt > 0)
                " • last scan ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(settings.lastScanAt))}" else "") {
                vm.rescan()
            }
            if (scan.running) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = MeloaSpacing.M))
            scan.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = MeloaSpacing.M)) }
            scan.lastResult?.let { Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = MeloaSpacing.M)) }
            Item(
                "Lyrics folder",
                if (settings.lyricsTreeUri != null) "Folder selected (tap to change)" else "Optional: choose a folder containing .lrc files",
            ) { lyricsFolderLauncher.launch(null) }
            if (settings.lyricsTreeUri != null) Item("Clear lyrics folder", null) { vm.setLyricsFolder(context, null) }
        }
        Group("Playback") {
            Item("Equalizer", "Presets and per-band control", onOpenEqualizer)
        }
        Group("Home") {
            Item("Customize Home", "Show, hide and reorder sections", onOpenHomeCustomize)
        }
        Group("Backup") {
            Item("Export backup", "Playlists, favorites, play counts and settings (no music files)") {
                exportLauncher.launch("meloa-backup-" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) + ".zip")
            }
            Item("Import backup", "Merges playlists; existing data is never deleted") {
                importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
            }
        }
        Group("About") {
            Item("Meloa ${BuildConfig.VERSION_NAME}", "Fully offline. No INTERNET permission, no ads, no analytics.", null)
            Item("Your music files", "Meloa only reads them. It never edits, moves or deletes your music.", null)
        }
        Spacer(Modifier.height(MeloaSpacing.XL))
    }

    pendingImport?.let { uri ->
        ConfirmDialog(
            "Import backup?",
            "Playlists from the backup will be added next to your existing ones, and favorites / play counts / settings from the backup will be applied. Nothing is deleted.",
            "Import", onDismiss = { pendingImport = null },
        ) { vm.importBackup(uri); pendingImport = null }
    }
    message?.let { m ->
        AlertDialog(onDismissRequest = vm::clearMessage, text = { Text(m) }, confirmButton = { TextButton(onClick = vm::clearMessage) { Text("OK") } })
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(start = MeloaSpacing.M, top = MeloaSpacing.M, bottom = MeloaSpacing.XS))
    content()
    HorizontalDivider(Modifier.padding(top = MeloaSpacing.S))
}

@Composable
private fun Item(title: String, subtitle: String?, onClick: (() -> Unit)? = null) {
    val mod = if (onClick != null) Modifier.fillMaxWidth().clickable { onClick() } else Modifier.fillMaxWidth()
    Column(mod.heightIn(min = 56.dp).padding(horizontal = MeloaSpacing.M, vertical = MeloaSpacing.S)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
