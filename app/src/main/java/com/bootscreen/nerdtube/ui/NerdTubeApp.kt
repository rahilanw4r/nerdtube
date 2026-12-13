package com.bootscreen.nerdtube.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.bootscreen.nerdtube.ui.components.LiquidGlassSurface
import com.bootscreen.nerdtube.ui.components.LocalMiddleFrameThumbnails
import com.bootscreen.nerdtube.ui.components.liquidGlassBackdrop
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
    val apiClient = remember { NerdTubeApiClient() }
    val repository = remember(apiClient) { CatalogueRepository(apiClient) }

    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isDetail = destination?.hasRoute<DetailRoute>() == true
    val isSettings = destination?.hasRoute<SettingsRoute>() == true
    val isSearch = destination?.hasRoute<SearchRoute>() == true
    val hideBottomBar = isDetail || isSettings || isSearch

    CompositionLocalProvider(LocalMiddleFrameThumbnails provides middleFrame) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(liquidGlassBackdrop()),
            containerColor = Color.Transparent,
            topBar = {
                if (!isDetail && !isSearch) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            if (isSettings) {
                                Text("Settings", style = MaterialTheme.typography.titleLarge)
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.nerdtube_launcher_foreground),
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "NerdTube",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        letterSpacing = (-0.5).sp
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            if (isSettings) {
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
                                    navController.navigate(SearchRoute) { launchSingleTop = true }
                                }) {
                                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                                }
                                IconButton(onClick = {
                                    navController.navigate(SettingsRoute) { launchSingleTop = true }
                                }) {
                                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!hideBottomBar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(28.dp),
                            alpha = 0.82f,
                            elevation = 8.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val isHome = destination?.hasRoute<HomeRoute>() == true
                                val isBrowse = destination?.hasRoute<BrowseRoute>() == true
                                val isLibrary = destination?.hasRoute<LibraryRoute>() == true

                                GlassNavItem(
                                    label = "Home",
                                    icon = if (isHome) Icons.Rounded.Home else Icons.Outlined.Home,
                                    selected = isHome,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        navController.navigate(HomeRoute) {
                                            popUpTo<HomeRoute> { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                                GlassNavItem(
                                    label = "Explore",
                                    icon = if (isBrowse) Icons.Rounded.Explore else Icons.Outlined.Explore,
                                    selected = isBrowse,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        navController.navigate(BrowseRoute) {
                                            popUpTo<HomeRoute> { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                                GlassNavItem(
                                    label = "Library",
                                    icon = if (isLibrary) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    selected = isLibrary,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        navController.navigate(LibraryRoute) {
                                            popUpTo<HomeRoute> { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(animationSpec = tween(120)) },
                exitTransition = { fadeOut(animationSpec = tween(120)) }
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
                    SearchScreen(
                        repository = repository,
                        onBack = { navController.popBackStack() },
                        onVideoClick = { navController.navigate(DetailRoute(it)) }
                    )
                }
                composable<LibraryRoute> {
                    LibraryScreen(dao) { navController.navigate(DetailRoute(it)) }
                }
                composable<SettingsRoute> {
                    SettingsScreen(
                        dao = dao,
                        middleFrameThumbnails = middleFrame,
                        onMiddleFrameThumbnailsChange = {
                            middleFrame = it
                            preferences.middleFrameThumbnails = it
                        },
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
