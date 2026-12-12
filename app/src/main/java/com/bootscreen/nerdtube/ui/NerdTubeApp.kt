package com.bootscreen.nerdtube.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bootscreen.nerdtube.data.DatabaseProvider
import com.bootscreen.nerdtube.ui.home.HomeScreen
import com.bootscreen.nerdtube.ui.browse.BrowseScreen
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bootscreen.nerdtube.ui.navigation.*
import com.bootscreen.nerdtube.ui.screens.EmptyDestinationScreen
import com.bootscreen.nerdtube.ui.detail.DetailScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NerdTubeApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dao = remember(context) { DatabaseProvider.get(context).dao() }
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isDetail = destination?.hasRoute<DetailRoute>() == true

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NerdTube", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (isDetail) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.Outlined.Home, contentDescription = "Back")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        navController.navigate(SettingsRoute) { launchSingleTop = true }
                    }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            if (!isDetail) NavigationBar {
                NavigationBarItem(
                    selected = destination?.hasRoute<HomeRoute>() == true,
                    onClick = { navController.navigate(HomeRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = "Home") }, label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = destination?.hasRoute<BrowseRoute>() == true,
                    onClick = { navController.navigate(BrowseRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } },
                    icon = { Icon(Icons.Outlined.Explore, contentDescription = "Browse") }, label = { Text("Browse") }
                )
                NavigationBarItem(
                    selected = destination?.hasRoute<SearchRoute>() == true,
                    onClick = { navController.navigate(SearchRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } },
                    icon = { Icon(Icons.Outlined.Search, contentDescription = "Search") }, label = { Text("Search") }
                )
                NavigationBarItem(
                    selected = destination?.hasRoute<LibraryRoute>() == true,
                    onClick = { navController.navigate(LibraryRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } },
                    icon = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Library") }, label = { Text("Library") }
                )
            }
        }
    ) { padding ->
        NavHost(navController = navController, startDestination = HomeRoute, modifier = Modifier.padding(padding)) {
            composable<HomeRoute> {
                HomeScreen(dao) { vid -> navController.navigate(DetailRoute(vid)) }
            }
            composable<BrowseRoute> {
                BrowseScreen(dao) { vid -> navController.navigate(DetailRoute(vid)) }
            }
            composable<DetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<DetailRoute>()
                DetailScreen(dao, route.vid) { navController.popBackStack() }
            }
            composable<SearchRoute> {
                EmptyDestinationScreen("FIND SOMETHING", "Search with intent.", "Search videos, channels, topics and the Hacker News discussions behind them.")
            }
            composable<LibraryRoute> {
                EmptyDestinationScreen("YOUR LIBRARY", "Keep what matters.", "Liked videos, watch history and your Watch later list will live here.")
            }
            composable<SettingsRoute> {
                EmptyDestinationScreen("PREFERENCES", "Make it yours.", "Theme, thumbnail preferences and dataset information will be available here.")
            }
        }
    }
}
