package app.meloa.player.playback

import android.media.audiofx.Equalizer
import app.meloa.player.core.model.EqPreset
import app.meloa.player.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.log10

data class EqBand(val index: Int, val centerHz: Int, val minMb: Int, val maxMb: Int)

data class EqState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bands: List<EqBand> = emptyList(),
    val levelsMb: List<Int> = emptyList(),
)

/**
 * Wraps android.media.audiofx.Equalizer attached to the player's audio session.
 * If the device doesn't support it, [EqState.available] stays false and nothing crashes.
 */
class EqualizerManager(
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    private var eq: Equalizer? = null
    private var generation = 0

    fun attach(audioSessionId: Int) {
        val g = ++generation
        releaseEffect()
        if (audioSessionId == 0) return
        scope.launch {
            val saved = settings.current()
            if (g != generation) return@launch
            try {
                val e = Equalizer(0, audioSessionId)
                val range = e.bandLevelRange
                val bands = (0 until e.numberOfBands.toInt()).map {
                    EqBand(it, e.getCenterFreq(it.toShort()) / 1000, range[0].toInt(), range[1].toInt())
                }
                val levels = if (saved.eqLevelsMb.size == bands.size) saved.eqLevelsMb
                else levelsFor(saved.eqPreset, bands)
                e.enabled = saved.eqEnabled
                bands.forEachIndexed { i, b -> e.setBandLevel(i.toShort(), levels[i].coerceIn(b.minMb, b.maxMb).toShort()) }
                eq = e
                _state.value = EqState(true, saved.eqEnabled, saved.eqPreset, bands, levels)
            } catch (_: Exception) {
                _state.value = EqState(available = false)
            }
        }
    }

    fun release() {
        generation++
        releaseEffect()
        _state.value = EqState()
    }

    private fun releaseEffect() {
        try {
            eq?.release()
        } catch (_: Exception) {
        }
        eq = null
    }

    fun setEnabled(enabled: Boolean) {
        val e = eq ?: return
        try { e.enabled = enabled } catch (_: Exception) { return }
        _state.value = _state.value.copy(enabled = enabled)
        persist()
    }

    fun selectPreset(preset: EqPreset) {
        val s = _state.value
        if (!s.available) return
        val levels = if (preset == EqPreset.CUSTOM) s.levelsMb else levelsFor(preset, s.bands)
        applyLevels(levels)
        _state.value = s.copy(preset = preset, levelsMb = levels)
        persist()
    }

    fun setBandLevel(index: Int, levelMb: Int) {
        val s = _state.value
        val band = s.bands.getOrNull(index) ?: return
        val levels = s.levelsMb.toMutableList()
        levels[index] = levelMb.coerceIn(band.minMb, band.maxMb)
        applyLevels(levels)
        _state.value = s.copy(preset = EqPreset.CUSTOM, levelsMb = levels)
        persist()
    }

    private fun applyLevels(levels: List<Int>) {
        val e = eq ?: return
        try {
            levels.forEachIndexed { i, l -> e.setBandLevel(i.toShort(), l.toShort()) }
        } catch (_: Exception) {
        }
    }

    private fun persist() {
        val s = _state.value
        scope.launch { settings.setEq(s.enabled, s.preset, s.levelsMb) }
    }

    companion object {
        private val anchorsHz = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)

        /** Interpolates the preset's 5-point curve (log-frequency) onto the device's actual bands. */
        fun levelsFor(preset: EqPreset, bands: List<EqBand>): List<Int> = bands.map { b ->
            val gains = preset.gainsDb
            val f = b.centerHz.coerceAtLeast(1).toDouble()
            val db: Double = when {
                f <= anchorsHz.first() -> gains.first().toDouble()
                f >= anchorsHz.last() -> gains.last().toDouble()
                else -> {
                    var i = 0
                    while (i < anchorsHz.size - 2 && f > anchorsHz[i + 1]) i++
                    val t = (log10(f) - log10(anchorsHz[i])) / (log10(anchorsHz[i + 1]) - log10(anchorsHz[i]))
                    gains[i] + (gains[i + 1] - gains[i]) * t
                }
            }
            (db * 100).toInt().coerceIn(b.minMb, b.maxMb)
        }
    }
}
