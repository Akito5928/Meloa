package app.meloa.player

import android.app.Application
import app.meloa.player.core.locale.AppLanguage
import app.meloa.player.core.model.UnknownLabels

class MeloaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        UnknownLabels.update(AppLanguage.wrap(this))
        container = AppContainer(this)
    }
}
