package app.meloa.player.feature.homecustomize

import app.meloa.player.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.meloa.player.core.model.AppSettings
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.components.ScreenHeader
import app.meloa.player.ui.theme.MeloaSpacing
import kotlinx.coroutines.launch

@Composable
fun HomeCustomizeScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val repo = LocalContainer.current.settingsRepository
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())
    val list = settings.homeSections

    Column(modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.customize_home_title), onBack = onBack)
        list.forEachIndexed { i, cfg ->
            Row(Modifier.fillMaxWidth().padding(horizontal = MeloaSpacing.M), verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = cfg.visible, onCheckedChange = { v ->
                    scope.launch { repo.setHomeSections(list.toMutableList().also { it[i] = cfg.copy(visible = v) }) }
                })
                Text(stringResource(cfg.section.labelRes), Modifier.weight(1f).padding(start = MeloaSpacing.M), style = MaterialTheme.typography.titleMedium)
                IconButton(enabled = i > 0, onClick = {
                    scope.launch { repo.setHomeSections(list.toMutableList().also { val x = it.removeAt(i); it.add(i - 1, x) }) }
                }) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.customize_move_up, stringResource(cfg.section.labelRes))) }
                IconButton(enabled = i < list.lastIndex, onClick = {
                    scope.launch { repo.setHomeSections(list.toMutableList().also { val x = it.removeAt(i); it.add(i + 1, x) }) }
                }) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.customize_move_down, stringResource(cfg.section.labelRes))) }
            }
        }
    }
}
