package app.meloa.player.navigation

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.meloa.player.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.meloa.player.core.model.DetailKind
import app.meloa.player.feature.detail.DetailScreen
import app.meloa.player.feature.equalizer.EqualizerScreen
import app.meloa.player.feature.home.HomeScreen
import app.meloa.player.feature.homecustomize.HomeCustomizeScreen
import app.meloa.player.feature.library.LibraryScreen
import app.meloa.player.feature.permission.PermissionScreen
import app.meloa.player.feature.player.MiniPlayer
import app.meloa.player.feature.player.PlayerScreen
import app.meloa.player.feature.queue.QueueScreen
import app.meloa.player.feature.search.SearchScreen
import app.meloa.player.feature.settings.SettingsScreen
import app.meloa.player.permissions.AudioPermission
import app.meloa.player.ui.LocalContainer
import app.meloa.player.ui.theme.MeloaColors

private data class NavItem(val destination: MeloaDestination, @StringRes val label: Int, val icon: ImageVector)

private val navItems = listOf(
    NavItem(MeloaDestination.Home, R.string.nav_home, Icons.Filled.Home),
    NavItem(MeloaDestination.Library, R.string.nav_library, Icons.Filled.LibraryMusic),
    NavItem(MeloaDestination.Search, R.string.nav_search, Icons.Filled.Search),
    NavItem(MeloaDestination.Settings, R.string.nav_settings, Icons.Filled.Settings),
)

@Composable
fun MeloaApp() {
    val context = LocalContext.current
    val container = LocalContainer.current

    // ---- audio permission gate ----
    var granted by remember { mutableStateOf(AudioPermission.isGranted(context)) }
    var requestedOnce by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        requestedOnce = true
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) granted = AudioPermission.isGranted(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!granted) {
        PermissionScreen(denied = requestedOnce, onRequest = { permissionLauncher.launch(AudioPermission.permission) })
        return
    }

    // ---- first scan + one-time notification permission (Android 13+) ----
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        container.trackRepository.startScan(force = false)
        if (Build.VERSION.SDK_INT >= 33 && !container.settingsRepository.current().notificationPermissionAsked) {
            container.settingsRepository.setNotificationPermissionAsked()
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(Unit) {
        container.playback.messages.collect { resId -> Toast.makeText(context, resId, Toast.LENGTH_SHORT).show() }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val route = destination?.route
    val fullScreen = route == Routes.PLAYER || route == Routes.QUEUE

    fun openDetail(kind: DetailKind, key: String) = navController.navigate(Routes.detail(kind, key))
    fun openPlayer() { if (route != Routes.PLAYER) navController.navigate(Routes.PLAYER) { launchSingleTop = true } }

    Scaffold(
        containerColor = MeloaColors.Background,
        bottomBar = {
            if (!fullScreen) {
                Column {
                    MiniPlayer(onOpen = ::openPlayer)
                    NavigationBar(containerColor = MeloaColors.Surface) {
                        navItems.forEach { item ->
                            val label = stringResource(item.label)
                            NavigationBarItem(
                                selected = destination?.hierarchy?.any { it.route == item.destination.route } == true,
                                onClick = {
                                    navController.navigate(item.destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.icon, contentDescription = label) },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MeloaColors.Background,
                                    selectedTextColor = MeloaColors.Cyan,
                                    indicatorColor = MeloaColors.Cyan,
                                    unselectedIconColor = MeloaColors.OnSurfaceMuted,
                                    unselectedTextColor = MeloaColors.OnSurfaceMuted,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = MeloaDestination.start.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(MeloaDestination.Home.route) { HomeScreen(onOpenDetail = ::openDetail) }
            composable(MeloaDestination.Library.route) { LibraryScreen(onOpenDetail = ::openDetail) }
            composable(MeloaDestination.Search.route) { SearchScreen(onOpenDetail = ::openDetail) }
            composable(MeloaDestination.Settings.route) {
                SettingsScreen(
                    onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
                    onOpenHomeCustomize = { navController.navigate(Routes.HOME_CUSTOMIZE) },
                )
            }
            composable(
                Routes.DETAIL_PATTERN,
                arguments = listOf(navArgument("kind") { type = NavType.StringType }, navArgument("key") { type = NavType.StringType }),
            ) { entry ->
                val kind = DetailKind.entries.firstOrNull { it.name == entry.arguments?.getString("kind") }
                val key = Routes.decodeKey(entry.arguments?.getString("key").orEmpty())
                if (kind != null) DetailScreen(kind, key, onBack = { navController.popBackStack() })
            }
            composable(
                Routes.PLAYER,
                enterTransition = { slideInVertically { it } },
                exitTransition = { slideOutVertically { it } },
                popEnterTransition = { slideInVertically { it } },
                popExitTransition = { slideOutVertically { it } },
            ) {
                PlayerScreen(
                    onBack = { navController.popBackStack() },
                    onOpenQueue = { navController.navigate(Routes.QUEUE) },
                    onOpenEqualizer = { navController.navigate(Routes.EQUALIZER) },
                )
            }
            composable(Routes.QUEUE) { QueueScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.EQUALIZER) { EqualizerScreen(onBack = { navController.popBackStack() }) }
            composable(Routes.HOME_CUSTOMIZE) { HomeCustomizeScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
