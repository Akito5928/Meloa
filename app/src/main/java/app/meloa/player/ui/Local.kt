package app.meloa.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import app.meloa.player.AppContainer
import app.meloa.player.core.locale.AppLanguage

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("AppContainer not provided") }

/** Creates a ViewModel that receives the app container (manual DI). */
@Composable
inline fun <reified VM : ViewModel> containerViewModel(
    key: String? = null,
    crossinline factory: (AppContainer) -> VM,
): VM {
    val container = LocalContainer.current
    // A new language gets fresh ViewModels so cached, already-localized labels are rebuilt.
    val language = AppLanguage.load(androidx.compose.ui.platform.LocalContext.current).name
    return viewModel(
        key = (key ?: VM::class.java.name) + ":" + language,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = factory(container) as T
        },
    )
}
