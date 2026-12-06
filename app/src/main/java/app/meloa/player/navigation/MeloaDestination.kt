package app.meloa.player.navigation

import app.meloa.player.core.model.DetailKind

/** Top-level destinations shown in the bottom navigation bar. Pure Kotlin so it is unit-testable. */
enum class MeloaDestination(val route: String) {
    Home("home"),
    Library("library"),
    Search("search"),
    Settings("settings");

    companion object {
        val start: MeloaDestination = Home
    }
}

object Routes {
    const val PLAYER = "player"
    const val QUEUE = "queue"
    const val EQUALIZER = "equalizer"
    const val HOME_CUSTOMIZE = "home_customize"
    const val DETAIL_PATTERN = "detail/{kind}/{key}"

    /** Keys can contain '/', control characters etc., so they travel as URL-safe base64. */
    fun detail(kind: DetailKind, key: String = ""): String =
        "detail/${kind.name}/${encodeKey(key)}"

    fun encodeKey(key: String): String =
        java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(("x$key").toByteArray(Charsets.UTF_8))

    fun decodeKey(encoded: String): String = try {
        String(java.util.Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8).drop(1)
    } catch (_: Exception) {
        ""
    }
}
