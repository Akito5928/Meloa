package app.meloa.player

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import app.meloa.player.core.locale.AppLanguage
import app.meloa.player.core.model.UnknownLabels
import app.meloa.player.navigation.MeloaApp
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.theme.MeloaTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        UnknownLabels.update(this)
        enableEdgeToEdge()
        val container = (application as MeloaApplication).container
        container.playback.connect()
        setContent {
            CompositionLocalProvider(LocalContainer provides container) {
                MeloaTheme {
                    MeloaApp()
                }
            }
        }
    }
}
