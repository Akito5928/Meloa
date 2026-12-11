package app.meloa.player.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.meloa.player.BuildConfig
import app.meloa.player.R
import app.meloa.player.core.locale.AppLanguage
import app.meloa.player.core.locale.LanguageMode
import app.meloa.player.feature.player.SleepTimerDialog
import app.meloa.player.playback.FfmpegSupport
import app.meloa.player.ui.components.ConfirmDialog
import app.meloa.player.ui.components.ScreenHeader
import app.meloa.player.ui.components.asString
import app.meloa.player.ui.containerViewModel
import app.meloa.player.ui.theme.MeloaSpacing
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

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
    var showLanguage by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    val locale: Locale = LocalConfiguration.current.locales[0]
    val currentLanguage = AppLanguage.load(context)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.exportBackup(uri, context)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }
    val lyricsFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setLyricsFolder(context, uri)
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader(stringResource(R.string.settings_title))
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        Group(stringResource(R.string.settings_group_general)) {
            Item(stringResource(R.string.settings_language), languageLabel(currentLanguage)) { showLanguage = true }
            Item(stringResource(R.string.settings_about_version, BuildConfig.VERSION_NAME), stringResource(R.string.settings_about_offline), null)
            Item(stringResource(R.string.settings_about_readonly), null, null)
            val ffmpegVersion = FfmpegSupport.version
            Item(
                if (ffmpegVersion != null) stringResource(R.string.settings_about_ffmpeg, ffmpegVersion)
                else stringResource(R.string.settings_about_ffmpeg_missing),
                if (ffmpegVersion != null) stringResource(R.string.settings_formats_summary) else null,
                null,
            )
        }
        Group(stringResource(R.string.settings_group_library)) {
            val summary = if (settings.lastScanAt > 0) {
                stringResource(
                    R.string.settings_library_summary_scan, trackCount,
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale).format(Date(settings.lastScanAt)),
                )
            } else stringResource(R.string.settings_library_summary, trackCount)
            Item(stringResource(R.string.settings_rescan), summary) { vm.rescan() }
            if (scan.running) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = MeloaSpacing.M))
            scan.error?.let { Text(it.asString(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = MeloaSpacing.M)) }
            scan.lastResult?.let { Text(it.asString(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = MeloaSpacing.M)) }
            Item(
                stringResource(R.string.settings_lyrics_folder),
                stringResource(if (settings.lyricsTreeUri != null) R.string.settings_lyrics_folder_selected else R.string.settings_lyrics_folder_hint),
            ) { lyricsFolderLauncher.launch(null) }
            if (settings.lyricsTreeUri != null) Item(stringResource(R.string.settings_lyrics_folder_clear), null) { vm.setLyricsFolder(context, null) }
        }
        Group(stringResource(R.string.settings_group_playback)) {
            Item(stringResource(R.string.sleep_timer), stringResource(R.string.settings_sleep_timer_summary)) { showSleep = true }
        }
        Group(stringResource(R.string.settings_group_audio)) {
            Item(stringResource(R.string.settings_equalizer), stringResource(R.string.settings_equalizer_summary), onOpenEqualizer)
        }
        Group(stringResource(R.string.settings_group_home)) {
            Item(stringResource(R.string.settings_customize_home), stringResource(R.string.settings_customize_home_summary), onOpenHomeCustomize)
        }
        Group(stringResource(R.string.settings_group_data)) {
            Item(stringResource(R.string.settings_export), stringResource(R.string.settings_export_summary)) {
                exportLauncher.launch("meloa-backup-" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) + ".zip")
            }
            Item(stringResource(R.string.settings_import), stringResource(R.string.settings_import_summary)) {
                importLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
            }
        }
        Spacer(Modifier.height(MeloaSpacing.XL))
    }

    if (showLanguage) {
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column {
                    LanguageMode.entries.forEach { mode ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                showLanguage = false
                                if (mode != currentLanguage) {
                                    AppLanguage.save(context, mode)
                                    // Applies immediately: the Activity is recreated with the new locale.
                                    context.findActivity()?.recreate()
                                }
                            }.heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = mode == currentLanguage, onClick = null)
                            Text(languageLabel(mode), Modifier.padding(start = MeloaSpacing.M))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguage = false }) { Text(stringResource(R.string.common_close)) } },
        )
    }
    if (showSleep) SleepTimerDialog(onDismiss = { showSleep = false })

    pendingImport?.let { uri ->
        ConfirmDialog(
            stringResource(R.string.import_confirm_title),
            stringResource(R.string.import_confirm_message),
            stringResource(R.string.common_import), onDismiss = { pendingImport = null },
        ) { vm.importBackup(uri, context); pendingImport = null }
    }
    message?.let { m ->
        AlertDialog(
            onDismissRequest = vm::clearMessage,
            text = { Text(m.asString()) },
            confirmButton = { TextButton(onClick = vm::clearMessage) { Text(stringResource(R.string.common_ok)) } },
        )
    }
}

@Composable
private fun languageLabel(mode: LanguageMode): String = stringResource(
    when (mode) {
        LanguageMode.SYSTEM -> R.string.language_system
        LanguageMode.JAPANESE -> R.string.language_japanese
        LanguageMode.ENGLISH -> R.string.language_english
    },
)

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
