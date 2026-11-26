package app.critters

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.critters.dex.DexScreen
import app.critters.flavor.flavorDestinations
import app.critters.home.HomeConfig
import app.critters.home.HomeScreen
import app.critters.settings.SettingsScreen
import app.critters.settings.SettingsViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

object Routes {
    const val HOME = "home"
    const val DEX = "dex"
    const val SETTINGS = "settings"
}

@Composable
fun AppRoot(config: HomeConfig, settings: SettingsViewModel = hiltViewModel()) {
    val onboarded by settings.onboarded.collectAsStateWithLifecycle()
    when (onboarded) {
        null -> Unit
        false -> OnboardingScreen(onFinish = settings::finishOnboarding)
        true -> MainContent(config)
    }
}

@Composable
private fun MainContent(config: HomeConfig) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val tabRoutes = config.tabs.map { it.route }
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            if (current == null || current in tabRoutes) {
                NavigationBar {
                    config.tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Text(tab.emoji) },
                            label = { Text(stringResource(tab.label)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                HomeScreen(onNavigate = { nav.navigate(it) }, onOpenSettings = { nav.navigate(Routes.SETTINGS) })
            }
            composable(Routes.DEX) { DexScreen() }
            composable(Routes.SETTINGS) { SettingsScreen(onBack = { nav.popBackStack() }) }
            flavorDestinations(nav)
        }
    }
}
