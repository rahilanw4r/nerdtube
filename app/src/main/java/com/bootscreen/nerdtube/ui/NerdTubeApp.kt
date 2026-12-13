package com.bootscreen.nerdtube.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.bootscreen.nerdtube.R
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.DatabaseProvider
import com.bootscreen.nerdtube.data.NerdTubeApiClient
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.ui.browse.BrowseScreen
import com.bootscreen.nerdtube.ui.components.LocalMiddleFrameThumbnails
import com.bootscreen.nerdtube.ui.detail.DetailScreen
import com.bootscreen.nerdtube.ui.home.HomeScreen
import com.bootscreen.nerdtube.ui.library.LibraryScreen
import com.bootscreen.nerdtube.ui.navigation.BrowseRoute
import com.bootscreen.nerdtube.ui.navigation.DetailRoute
import com.bootscreen.nerdtube.ui.navigation.HomeRoute
import com.bootscreen.nerdtube.ui.navigation.LibraryRoute
import com.bootscreen.nerdtube.ui.navigation.SearchRoute
import com.bootscreen.nerdtube.ui.navigation.SettingsRoute
import com.bootscreen.nerdtube.ui.search.SearchScreen
import com.bootscreen.nerdtube.ui.settings.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NerdTubeApp(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val dao = remember(context) { DatabaseProvider.get(context).dao() }
    val preferences = remember(context) { AppPreferences(context) }
    var middleFrame by remember { mutableStateOf(preferences.middleFrameThumbnails) }
    var apiBaseUrl by remember { mutableStateOf(preferences.apiBaseUrl) }
    val apiClient = remember { NerdTubeApiClient { preferences.apiBaseUrl } }
    val repository = remember(apiClient) { CatalogueRepository(apiClient) }

    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isDetail = destination?.hasRoute<DetailRoute>() == true
    val isSettings = destination?.hasRoute<SettingsRoute>() == true
    val showBack = isDetail || isSettings

    CompositionLocalProvider(LocalMiddleFrameThumbnails provides middleFrame) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!showBack) {
                                Image(
                                    painter = painterResource(R.drawable.nerdtube_launcher_foreground),
                                    contentDescription = null,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = if (isSettings) "Settings" else "NerdTube",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    navigationIcon = {
                        if (showBack) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    },
                    actions = {
                        if (!isSettings) {
                            IconButton(onClick = {
                                navController.navigate(SettingsRoute) { launchSingleTop = true }
                            }) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!showBack) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        NavigationBar(
                            modifier = Modifier.height(66.dp),
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val isHome = destination?.hasRoute<HomeRoute>() == true
                            val isBrowse = destination?.hasRoute<BrowseRoute>() == true
                            val isSearch = destination?.hasRoute<SearchRoute>() == true
                            val isLibrary = destination?.hasRoute<LibraryRoute>() == true

                            NavigationBarItem(
                                selected = isHome,
                                onClick = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo<HomeRoute> { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (isHome) Icons.Rounded.Home else Icons.Outlined.Home,
                                        contentDescription = "Home"
                                    )
                                },
                                label = { Text("Home") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = isBrowse,
                                onClick = {
                                    navController.navigate(BrowseRoute) {
                                        popUpTo<HomeRoute> { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (isBrowse) Icons.Rounded.Explore else Icons.Outlined.Explore,
                                        contentDescription = "Browse"
                                    )
                                },
                                label = { Text("Browse") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = isSearch,
                                onClick = {
                                    navController.navigate(SearchRoute) {
                                        popUpTo<HomeRoute> { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (isSearch) Icons.Rounded.Search else Icons.Outlined.Search,
                                        contentDescription = "Search"
                                    )
                                },
                                label = { Text("Search") },
                                colors = itemColors
                            )
                            NavigationBarItem(
                                selected = isLibrary,
                                onClick = {
                                    navController.navigate(LibraryRoute) {
                                        popUpTo<HomeRoute> { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (isLibrary) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Library"
                                    )
                                },
                                label = { Text("Library") },
                                colors = itemColors
                            )
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(animationSpec = tween(180)) },
                exitTransition = { fadeOut(animationSpec = tween(180)) }
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        repository = repository,
                        onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                        onVideoClick = { navController.navigate(DetailRoute(it)) }
                    )
                }
                composable<BrowseRoute> {
                    BrowseScreen(repository) { navController.navigate(DetailRoute(it)) }
                }
                composable<DetailRoute> { backStackEntry ->
                    val route = backStackEntry.toRoute<DetailRoute>()
                    DetailScreen(
                        repository = repository,
                        dao = dao,
                        vid = route.vid,
                        onBack = { navController.popBackStack() },
                        onVideoClick = { navController.navigate(DetailRoute(it)) }
                    )
                }
                composable<SearchRoute> {
                    SearchScreen(repository) { navController.navigate(DetailRoute(it)) }
                }
                composable<LibraryRoute> {
                    LibraryScreen(dao) { navController.navigate(DetailRoute(it)) }
                }
                composable<SettingsRoute> {
                    SettingsScreen(
                        repository = repository,
                        dao = dao,
                        middleFrameThumbnails = middleFrame,
                        onMiddleFrameThumbnailsChange = {
                            middleFrame = it
                            preferences.middleFrameThumbnails = it
                        },
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        apiBaseUrl = apiBaseUrl,
                        onApiBaseUrlChange = {
                            preferences.apiBaseUrl = it
                            apiBaseUrl = preferences.apiBaseUrl
                        }
                    )
                }
            }
        }
    }
}
