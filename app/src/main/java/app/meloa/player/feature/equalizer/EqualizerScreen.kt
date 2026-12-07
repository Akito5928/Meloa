package app.meloa.player.feature.equalizer

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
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
        ScreenHeader(stringResource(R.string.eq_title), onBack = onBack)
        if (!state.available) {
            EmptyState(stringResource(R.string.eq_unavailable_title), stringResource(R.string.eq_unavailable_msg))
            return@Column
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(MeloaSpacing.M)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.eq_enable), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = state.enabled, onCheckedChange = eq::setEnabled)
            }
            Spacer(Modifier.height(MeloaSpacing.M))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(MeloaSpacing.S)) {
                items(EqPreset.entries.toList()) { p ->
                    FilterChip(selected = state.preset == p, onClick = { eq.selectPreset(p) }, label = { Text(stringResource(p.labelRes)) })
                }
            }
            Spacer(Modifier.height(MeloaSpacing.L))
            state.bands.forEachIndexed { i, band ->
                val level = state.levelsMb.getOrElse(i) { 0 }
                val freq = if (band.centerHz >= 1000) stringResource(R.string.eq_band_khz, band.centerHz / 1000f)
                else stringResource(R.string.eq_band_hz, band.centerHz)
                Text(freq + "   " + stringResource(R.string.eq_level_db, level / 100f), style = MaterialTheme.typography.labelMedium)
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
