package app.meloa.player.feature.equalizer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.meloa.player.core.model.EqPreset
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.EmptyState
import app.meloa.player.ui.components.ScreenHeader
import app.meloa.player.ui.theme.MeloaSpacing

@Composable
fun EqualizerScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val eq = LocalContainer.current.equalizer
    val state by eq.state.collectAsState()

    Column(modifier.fillMaxSize()) {
        ScreenHeader("Equalizer", onBack = onBack)
        if (!state.available) {
            EmptyState("Equalizer unavailable", "This device doesn't support the system equalizer, or the player isn't ready yet.")
            return@Column
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(MeloaSpacing.M)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Enable equalizer", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = state.enabled, onCheckedChange = eq::setEnabled)
            }
            Spacer(Modifier.height(MeloaSpacing.M))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(MeloaSpacing.S)) {
                items(EqPreset.entries.toList()) { p ->
                    FilterChip(selected = state.preset == p, onClick = { eq.selectPreset(p) }, label = { Text(p.label) })
                }
            }
            Spacer(Modifier.height(MeloaSpacing.L))
            state.bands.forEachIndexed { i, band ->
                val level = state.levelsMb.getOrElse(i) { 0 }
                Text(
                    (if (band.centerHz >= 1000) "%.1f kHz".format(band.centerHz / 1000f) else "${band.centerHz} Hz") +
                        "   ${"%+.1f".format(level / 100f)} dB",
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = level.toFloat(),
                    onValueChange = { eq.setBandLevel(i, it.toInt()) },
                    valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                    enabled = state.enabled,
                )
            }
        }
    }
}
