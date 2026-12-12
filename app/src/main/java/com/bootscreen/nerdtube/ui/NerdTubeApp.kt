package com.bootscreen.nerdtube.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import com.bootscreen.nerdtube.R
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.DatabaseProvider
import com.bootscreen.nerdtube.data.ImportState
import com.bootscreen.nerdtube.data.ImportStatus
import com.bootscreen.nerdtube.ui.components.LocalMiddleFrameThumbnails
import com.bootscreen.nerdtube.ui.home.HomeScreen
import com.bootscreen.nerdtube.ui.browse.BrowseScreen
import com.bootscreen.nerdtube.ui.search.SearchScreen
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bootscreen.nerdtube.ui.navigation.*
import com.bootscreen.nerdtube.ui.detail.DetailScreen
import com.bootscreen.nerdtube.ui.library.LibraryScreen
import com.bootscreen.nerdtube.ui.settings.SettingsScreen

@Composable
fun NerdTubeApp(onRetryImport: () -> Unit) {
    val importState by ImportStatus.state.collectAsStateWithLifecycle()
    if (importState !is ImportState.Ready) {
        ImportGate(importState, onRetryImport)
    } else {
        NerdTubeScaffold()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NerdTubeScaffold() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dao = remember(context) { DatabaseProvider.get(context).dao() }
    val repository = remember(dao) { CatalogueRepository(dao) }
    val preferences = remember(context) { AppPreferences(context) }
    var middleFrame by remember { mutableStateOf(preferences.middleFrameThumbnails) }
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isDetail = destination?.hasRoute<DetailRoute>() == true
    CompositionLocalProvider(LocalMiddleFrameThumbnails provides middleFrame) {
    Scaffold(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(
                    MaterialTheme.colorScheme.background,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.045f),
                    MaterialTheme.colorScheme.background
                )
            )
        ),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.nerdtube_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Text("NerdTube", style = MaterialTheme.typography.titleLarge)
                    }
                },
                navigationIcon = {
                    if (isDetail) IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        bottomBar = {
            if (!isDetail) Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f))
            ) {
                NavigationBar(
                    containerColor = Color.Transparent,
                    tonalElevation = 0.dp
                ) {
                NavigationBarItem(destination?.hasRoute<HomeRoute>() == true, { navController.navigate(HomeRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } }, { Icon(Icons.Outlined.Home, contentDescription = "Home") }, label = { Text("Home") })
                NavigationBarItem(destination?.hasRoute<BrowseRoute>() == true, { navController.navigate(BrowseRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } }, { Icon(Icons.Outlined.Explore, contentDescription = "Browse") }, label = { Text("Browse") })
                NavigationBarItem(destination?.hasRoute<SearchRoute>() == true, { navController.navigate(SearchRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } }, { Icon(Icons.Outlined.Search, contentDescription = "Search") }, label = { Text("Search") })
                NavigationBarItem(destination?.hasRoute<LibraryRoute>() == true, { navController.navigate(LibraryRoute) { popUpTo<HomeRoute> { saveState = true }; launchSingleTop = true; restoreState = true } }, { Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Library") }, label = { Text("Library") })
            }
        }
        },
    ) { padding ->
        NavHost(navController, startDestination = HomeRoute, modifier = Modifier.padding(padding)) {
            composable<HomeRoute> { HomeScreen(repository) { navController.navigate(DetailRoute(it)) } }
            composable<BrowseRoute> { BrowseScreen(repository) { navController.navigate(DetailRoute(it)) } }
            composable<DetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<DetailRoute>()
                DetailScreen(dao, route.vid, onBack = { navController.popBackStack() }, onVideoClick = { navController.navigate(DetailRoute(it)) })
            }
            composable<SearchRoute> { SearchScreen(repository) { navController.navigate(DetailRoute(it)) } }
            composable<LibraryRoute> { LibraryScreen(dao) { navController.navigate(DetailRoute(it)) } }
            composable<SettingsRoute> {
                SettingsScreen(
                    dao,
                    middleFrameThumbnails = middleFrame,
                    onMiddleFrameThumbnailsChange = { middleFrame = it; preferences.middleFrameThumbnails = it }
                )
            }
        }
    }
    }
}
