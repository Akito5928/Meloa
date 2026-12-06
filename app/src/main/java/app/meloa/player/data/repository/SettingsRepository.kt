package app.meloa.player.data.repository

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.meloa.player.core.model.AppSettings
import app.meloa.player.core.model.EqPreset
import app.meloa.player.core.model.HomeSectionCodec
import app.meloa.player.core.model.HomeSectionConfig
import app.meloa.player.core.model.SortDirection
import app.meloa.player.core.model.SortField
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import java.io.IOException

private val Context.meloaDataStore by preferencesDataStore(name = "meloa_settings")

@Serializable
data class SettingsBackup(
    val songSortField: String? = null,
    val songSortDirection: String? = null,
    val homeSections: String? = null,
    val eqEnabled: Boolean? = null,
    val eqPreset: String? = null,
    val eqLevelsMb: List<Int>? = null,
)

class SettingsRepository(private val context: Context) {
    private object K {
        val SORT_FIELD = stringPreferencesKey("song_sort_field")
        val SORT_DIR = stringPreferencesKey("song_sort_dir")
        val LAST_TAB = intPreferencesKey("last_tab")
        val HOME = stringPreferencesKey("home_sections")
        val LAST_SCAN = longPreferencesKey("last_scan_at")
        val LAST_GEN = longPreferencesKey("last_generation")
        val LYRICS_TREE = stringPreferencesKey("lyrics_tree_uri")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_LEVELS = stringPreferencesKey("eq_levels")
        val NOTIF_ASKED = booleanPreferencesKey("notif_asked")
    }

    val settings: Flow<AppSettings> = context.meloaDataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    suspend fun current(): AppSettings = settings.first()

    private fun Preferences.toSettings() = AppSettings(
        songSortField = enumOr(this[K.SORT_FIELD], SortField.TITLE),
        songSortDirection = enumOr(this[K.SORT_DIR], SortDirection.ASC),
        lastTab = this[K.LAST_TAB] ?: 0,
        homeSections = HomeSectionCodec.decode(this[K.HOME]),
        lastScanAt = this[K.LAST_SCAN] ?: 0L,
        lastGeneration = this[K.LAST_GEN] ?: -1L,
        lyricsTreeUri = this[K.LYRICS_TREE],
        eqEnabled = this[K.EQ_ENABLED] ?: false,
        eqPreset = enumOr(this[K.EQ_PRESET], EqPreset.FLAT),
        eqLevelsMb = this[K.EQ_LEVELS]?.split(',')?.mapNotNull { it.toIntOrNull() } ?: emptyList(),
        notificationPermissionAsked = this[K.NOTIF_ASKED] ?: false,
    )

    private inline fun <reified E : Enum<E>> enumOr(name: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: default

    private suspend fun edit(block: MutablePreferences.() -> Unit) {
        context.meloaDataStore.edit { it.block() }
    }

    suspend fun setSongSort(field: SortField, direction: SortDirection) = edit {
        this[K.SORT_FIELD] = field.name
        this[K.SORT_DIR] = direction.name
    }

    suspend fun setLastTab(index: Int) = edit { this[K.LAST_TAB] = index }

    suspend fun setHomeSections(list: List<HomeSectionConfig>) = edit { this[K.HOME] = HomeSectionCodec.encode(list) }

    suspend fun setLastScan(at: Long, generation: Long) = edit {
        this[K.LAST_SCAN] = at
        this[K.LAST_GEN] = generation
    }

    suspend fun setLyricsTreeUri(uri: String?) = edit {
        if (uri == null) remove(K.LYRICS_TREE) else this[K.LYRICS_TREE] = uri
    }

    suspend fun setEq(enabled: Boolean, preset: EqPreset, levelsMb: List<Int>) = edit {
        this[K.EQ_ENABLED] = enabled
        this[K.EQ_PRESET] = preset.name
        this[K.EQ_LEVELS] = levelsMb.joinToString(",")
    }

    suspend fun setNotificationPermissionAsked() = edit { this[K.NOTIF_ASKED] = true }

    suspend fun exportBackup(): SettingsBackup {
        val s = current()
        return SettingsBackup(
            songSortField = s.songSortField.name,
            songSortDirection = s.songSortDirection.name,
            homeSections = HomeSectionCodec.encode(s.homeSections),
            eqEnabled = s.eqEnabled,
            eqPreset = s.eqPreset.name,
            eqLevelsMb = s.eqLevelsMb,
        )
    }

    /** Applies only recognised, valid values; everything else is ignored. */
    suspend fun importBackup(b: SettingsBackup) = edit {
        SortField.entries.firstOrNull { it.name == b.songSortField }?.let { this[K.SORT_FIELD] = it.name }
        SortDirection.entries.firstOrNull { it.name == b.songSortDirection }?.let { this[K.SORT_DIR] = it.name }
        b.homeSections?.let { this[K.HOME] = HomeSectionCodec.encode(HomeSectionCodec.decode(it)) }
        b.eqEnabled?.let { this[K.EQ_ENABLED] = it }
        EqPreset.entries.firstOrNull { it.name == b.eqPreset }?.let { this[K.EQ_PRESET] = it.name }
        b.eqLevelsMb?.takeIf { it.size <= 32 }?.let { this[K.EQ_LEVELS] = it.joinToString(",") }
    }
}
