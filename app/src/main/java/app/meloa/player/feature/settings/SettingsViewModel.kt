package app.meloa.player.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.R
import app.meloa.player.core.model.AppSettings
import app.meloa.player.core.util.UiText
import app.meloa.player.data.repository.BackupException
import app.meloa.player.data.repository.ScanUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> = c.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
    val scan: StateFlow<ScanUiState> = c.trackRepository.scanState
    val trackCount: StateFlow<Int> = c.trackRepository.tracks.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _message = MutableStateFlow<UiText?>(null)
    val message: StateFlow<UiText?> = _message
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy

    fun clearMessage() { _message.value = null }
    fun rescan() = c.trackRepository.startScan(force = true)

    fun setLyricsFolder(context: Context, uri: Uri?) {
        viewModelScope.launch {
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) {
                }
            }
            c.settingsRepository.setLyricsTreeUri(uri?.toString())
        }
    }

    /** Turns any failure into a localized detail string for the result dialog. */
    private fun detail(e: Exception, context: Context): String = when {
        e is BackupException -> UiText(e.resId, e.args).resolve(context)
        !e.message.isNullOrBlank() -> e.message!!
        else -> context.getString(R.string.common_unknown_error)
    }

    // Backup work runs in the app scope so it isn't cancelled if the user leaves this screen.
    fun exportBackup(target: Uri, context: Context) {
        val appContext = context.applicationContext
        _busy.value = true
        c.appScope.launch {
            _message.value = try {
                c.backupRepository.export(target)
                UiText(R.string.backup_saved)
            } catch (e: Exception) {
                UiText(R.string.backup_failed, listOf(detail(e, appContext)))
            }
            _busy.value = false
        }
    }

    fun importBackup(source: Uri, context: Context) {
        val appContext = context.applicationContext
        _busy.value = true
        c.appScope.launch {
            _message.value = try {
                val r = c.backupRepository.import(source)
                UiText(R.string.import_done, listOf(r.playlistsImported, r.tracksResolved, r.tracksUnresolved))
            } catch (e: Exception) {
                UiText(R.string.import_failed, listOf(detail(e, appContext)))
            }
            _busy.value = false
        }
    }
}
