package app.meloa.player.feature.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meloa.player.AppContainer
import app.meloa.player.core.model.AppSettings
import app.meloa.player.data.repository.BackupException
import app.meloa.player.data.repository.ScanUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> = c.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
    val scan: StateFlow<ScanUiState> = c.trackRepository.scanState
    val trackCount: StateFlow<Int> = MutableStateFlow(0).also { flow ->
        viewModelScope.launch { c.trackRepository.tracks.collect { flow.value = it.size } }
    }

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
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

    // Backup work runs in the app scope so it isn't cancelled if the user leaves this screen.
    fun exportBackup(target: Uri) {
        _busy.value = true
        c.appScope.launch {
            _message.value = try {
                c.backupRepository.export(target)
                "Backup saved."
            } catch (e: BackupException) {
                e.message
            } catch (e: Exception) {
                "Backup failed: ${e.message ?: "unknown error"}"
            }
            _busy.value = false
        }
    }

    fun importBackup(source: Uri) {
        _busy.value = true
        c.appScope.launch {
            _message.value = try {
                val r = c.backupRepository.import(source)
                "Imported ${r.playlistsImported} playlists. Matched ${r.tracksResolved} songs; ${r.tracksUnresolved} not found on this device."
            } catch (e: BackupException) {
                "Import failed: ${e.message}. Nothing was changed."
            } catch (e: Exception) {
                "Import failed: ${e.message ?: "unknown error"}. Nothing was changed."
            }
            _busy.value = false
        }
    }
}
