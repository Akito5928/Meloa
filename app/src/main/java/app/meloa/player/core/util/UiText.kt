package app.meloa.player.core.util

import android.content.Context
import androidx.annotation.StringRes

/** A localizable message that can travel through ViewModels / repositories without holding a Context. */
data class UiText(@StringRes val id: Int, val args: List<Any> = emptyList()) {
    fun resolve(context: Context): String = context.getString(id, *args.toTypedArray())
}
