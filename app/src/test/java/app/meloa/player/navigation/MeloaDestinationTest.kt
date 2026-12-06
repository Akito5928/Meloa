package app.meloa.player.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeloaDestinationTest {
    @Test
    fun hasFourTopLevelDestinations() {
        assertEquals(
            listOf("home", "library", "search", "settings"),
            MeloaDestination.entries.map { it.route },
        )
    }

    @Test
    fun routesAreUnique() {
        val routes = MeloaDestination.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun startDestinationIsHome() {
        assertEquals(MeloaDestination.Home, MeloaDestination.start)
        assertTrue(MeloaDestination.entries.contains(MeloaDestination.start))
    }
}
