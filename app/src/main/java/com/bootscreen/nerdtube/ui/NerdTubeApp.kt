package com.bootscreen.nerdtube.ui

import android.content.Intent
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.shape.RoundedCornerShape
import com.bootscreen.nerdtube.ui.player.PlayerControlsOverlay
import com.bootscreen.nerdtube.ui.player.PlayerGestureHost
import com.bootscreen.nerdtube.ui.player.SettingsSheetPage
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bootscreen.nerdtube.R
import com.bootscreen.nerdtube.data.AppPreferences
import com.bootscreen.nerdtube.data.CatalogueRepository
import com.bootscreen.nerdtube.data.NerdTubeApiClient
import com.bootscreen.nerdtube.data.NerdTubeDao
import com.bootscreen.nerdtube.data.ThemeMode
import com.bootscreen.nerdtube.data.VideoItem
import com.bootscreen.nerdtube.player.PlayerController
import com.bootscreen.nerdtube.ui.browse.BrowseScreen
import com.bootscreen.nerdtube.ui.components.LocalMiddleFrameThumbnails
import com.bootscreen.nerdtube.ui.components.MiniPlayerBar
import com.bootscreen.nerdtube.ui.components.PlaylistPickerDialog
import com.bootscreen.nerdtube.ui.components.QueueBottomSheet
import com.bootscreen.nerdtube.ui.components.VideoCardActions
import com.bootscreen.nerdtube.ui.detail.DetailScreen
import com.bootscreen.nerdtube.ui.home.HomeScreen
import com.bootscreen.nerdtube.ui.library.LibraryScreen
import com.bootscreen.nerdtube.ui.navigation.BrowseRoute
import com.bootscreen.nerdtube.ui.navigation.DeveloperRoute
import com.bootscreen.nerdtube.ui.navigation.HomeRoute
import com.bootscreen.nerdtube.ui.navigation.LibraryRoute
import com.bootscreen.nerdtube.ui.navigation.SearchRoute
import com.bootscreen.nerdtube.ui.navigation.SettingsRoute
import com.bootscreen.nerdtube.ui.search.SearchScreen
import com.bootscreen.nerdtube.ui.settings.DeveloperScreen
import com.bootscreen.nerdtube.ui.settings.SettingsScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NerdTubeApp(
    preferences: AppPreferences,
    dao: NerdTubeDao,
    playerController: PlayerController,
    inPipMode: Boolean,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dynamicColors: Boolean,
    onDynamicColorsChange: (Boolean) -> Unit,
    onEnterPip: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var middleFrame by remember { mutableStateOf(preferences.middleFrameThumbnails) }
    var compactFeed by remember { mutableStateOf(preferences.compactFeed) }
    var playlistPickerVideo by remember { mutableStateOf<VideoItem?>(null) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var hiddenRefreshKey by remember { mutableStateOf(0) }

    val apiClient = remember { NerdTubeApiClient() }
    val repository = remember(apiClient) { CatalogueRepository(apiClient) }
    LaunchedEffect(repository, playerController) {
        playerController.setRelatedVideoLookup { vid -> repository.relatedVideos(vid, limit = 5) }
    }
    val playerState by playerController.state.collectAsStateWithLifecycle()

    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val isSettings = destination?.hasRoute<SettingsRoute>() == true
    val isDeveloper = destination?.hasRoute<DeveloperRoute>() == true
    val isSearch = destination?.hasRoute<SearchRoute>() == true
    val hideNavBar = isSettings || isDeveloper || isSearch

    val showToast: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val cardActions = remember(playerController, dao) {
        VideoCardActions(
            onPlay = { video ->
                playerController.playVideo(video, expandPlayer = true)
                // Reassert expansion at the UI boundary so a card tap always opens the player.
                playerController.setPlayerExpanded(true)
            },
            onPlayNext = {
                playerController.playNext(it)
                showToast("Playing next: ${it.title}")
            },
            onAddToQueue = {
                playerController.addToQueue(it)
                showToast("Added to queue")
            },
            onWatchLater = {
                scope.launch {
                    dao.addWatchLater(it)
                    showToast("Saved to Watch later")
                }
            },
            onAddToPlaylist = { playlistPickerVideo = it },
            onShare = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, it.title)
                    putExtra(Intent.EXTRA_TEXT, "${it.title}\nhttps://www.youtube.com/watch?v=${it.vid}")
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "Share video")) }
            },
            onHideRecommendation = {
                scope.launch {
                    dao.hideRecommendation(it)
                    hiddenRefreshKey++
                    showToast("Hidden from recommendations")
                }
            }
        )
    }

    if (playlistPickerVideo != null) {
        PlaylistPickerDialog(
            video = playlistPickerVideo!!,
            dao = dao,
            onDismiss = { playlistPickerVideo = null },
            onAdded = { name ->
                playlistPickerVideo = null
                showToast("Saved to \"$name\"")
            }
        )
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            state = playerState,
            controller = playerController,
            onDismiss = { showQueueSheet = false }
        )
    }

    val collapseProgress = remember { Animatable(if (playerState.isPlayerExpanded) 0f else 1f) }
    var isFullscreenRequested by remember { mutableStateOf(false) }
    var showPlayerSettingsSheet by remember { mutableStateOf(false) }
    var settingsSheetPage by remember { mutableStateOf(SettingsSheetPage.MAIN) }
    var controlsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(playerState.isPlayerExpanded, playerState.currentVideo?.vid) {
        if (playerState.currentVideo == null || !playerState.isPlayerExpanded) {
            isFullscreenRequested = false
            showPlayerSettingsSheet = false
        }
        collapseProgress.animateTo(
            targetValue = if (playerState.isPlayerExpanded && playerState.currentVideo != null) 0f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        )
    }

    if (playerState.isPlayerExpanded && playerState.currentVideo != null) {
        BackHandler(enabled = !inPipMode && !isFullscreenRequested) {
            playerController.setPlayerExpanded(false)
        }
    }

    CompositionLocalProvider(LocalMiddleFrameThumbnails provides middleFrame) {
        BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            val density = LocalDensity.current
            val screenWidthDp = maxWidth
            val screenHeightDp = maxHeight
            val statusTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val miniWidthDp = 86.dp
            val miniHeightDp = 48.dp
            val expandedHeightDp = screenWidthDp * 9f / 16f
            val miniTopDp = (screenHeightDp - navBottomDp - 120.dp).coerceAtLeast(statusTopDp)
            val dragRangePx = with(density) { (miniTopDp - statusTopDp).toPx().coerceAtLeast(200f) }

            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val isFullscreen = isFullscreenRequested || isLandscape || inPipMode
            val p = collapseProgress.value.coerceIn(0f, 1f)

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onBackground,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isSearch && !(playerState.isPlayerExpanded && playerState.currentVideo != null)) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground,
                                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                                actionIconContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                when {
                                    isDeveloper -> Text("Creator & Developer", style = MaterialTheme.typography.titleLarge)
                                    isSettings -> Text("Settings", style = MaterialTheme.typography.titleLarge)
                                    else -> {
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
                                }
                            },
                            navigationIcon = {
                                if (isSettings || isDeveloper) {
                                    IconButton(onClick = { navController.popBackStack() }) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.ArrowBack,
                                            contentDescription = "Back"
                                        )
                                    }
                                }
                            },
                            actions = {
                                if (!isSettings && !isDeveloper) {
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
                    if (!(playerState.isPlayerExpanded && playerState.currentVideo != null)) {
                        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                            if (playerState.currentVideo != null) {
                                MiniPlayerBar(
                                    state = playerState,
                                    onExpand = { playerController.setPlayerExpanded(true) },
                                    onDragExpandDelta = { deltaPx ->
                                        val next = (collapseProgress.value + deltaPx / dragRangePx).coerceIn(0f, 1f)
                                        collapseProgress.snapTo(next)
                                    },
                                    onDragExpandEnd = { velocity ->
                                        val expand = collapseProgress.value < 0.72f || velocity < -550f
                                        if (expand) {
                                            playerController.setPlayerExpanded(true)
                                            collapseProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                        } else {
                                            collapseProgress.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                                        }
                                    },
                                    onPlayPause = { playerController.togglePlayPause() },
                                    onNext = { playerController.next() },
                                    onClose = { playerController.closePlayer() }
                                )
                            }
                            if (!hideNavBar) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                NavigationBar(
                                modifier = Modifier.height(60.dp),
                                containerColor = MaterialTheme.colorScheme.background,
                                tonalElevation = 0.dp
                            ) {
                                val itemColors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                    indicatorColor = Color.Transparent,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val isHome = destination?.hasRoute<HomeRoute>() == true
                                val isBrowse = destination?.hasRoute<BrowseRoute>() == true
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
                                    label = { Text("Home", style = MaterialTheme.typography.labelSmall) },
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
                                            contentDescription = "Explore"
                                        )
                                    },
                                    label = { Text("Explore", style = MaterialTheme.typography.labelSmall) },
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
                                    label = { Text("Library", style = MaterialTheme.typography.labelSmall) },
                                    colors = itemColors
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
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(padding),
                    enterTransition = { fadeIn(animationSpec = tween(140)) },
                    exitTransition = { fadeOut(animationSpec = tween(140)) }
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            repository = repository,
                            dao = dao,
                            compactFeed = compactFeed,
                            hiddenRefreshKey = hiddenRefreshKey,
                            actions = cardActions,
                            onOpenSettings = { navController.navigate(SettingsRoute) { launchSingleTop = true } }
                        )
                    }
                    composable<BrowseRoute> {
                        BrowseScreen(
                            repository = repository,
                            dao = dao,
                            hiddenRefreshKey = hiddenRefreshKey,
                            actions = cardActions
                        )
                    }
                    composable<SearchRoute> {
                        SearchScreen(
                            repository = repository,
                            dao = dao,
                            preferences = preferences,
                            actions = cardActions,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<LibraryRoute> {
                        LibraryScreen(
                            dao = dao,
                            playerController = playerController,
                            actions = cardActions
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            dao = dao,
                            repository = repository,
                            preferences = preferences,
                            middleFrameThumbnails = middleFrame,
                            onMiddleFrameThumbnailsChange = {
                                middleFrame = it
                                preferences.middleFrameThumbnails = it
                            },
                            compactFeed = compactFeed,
                            onCompactFeedChange = {
                                compactFeed = it
                                preferences.compactFeed = it
                            },
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            dynamicColors = dynamicColors,
                            onDynamicColorsChange = onDynamicColorsChange,
                            onOpenDeveloper = { navController.navigate(DeveloperRoute) { launchSingleTop = true } },
                            onShowToast = showToast
                        )
                    }
                    composable<DeveloperRoute> {
                        DeveloperScreen(onShowToast = showToast)
                    }
                }
            }

            if (p < 0.99f && playerState.currentVideo != null) {
                DetailScreen(
                    repository = repository,
                    dao = dao,
                    preferences = preferences,
                    playerController = playerController,
                    inPipMode = inPipMode,
                    collapseProgress = p,
                    isFullscreenRequested = isFullscreenRequested,
                    showSettingsSheet = showPlayerSettingsSheet,
                    settingsSheetInitialPage = settingsSheetPage,
                    onDismissSettingsSheet = { showPlayerSettingsSheet = false },
                    onExitFullscreen = { isFullscreenRequested = false },
                    actions = cardActions,
                    onOpenQueue = { showQueueSheet = true },
                    onAddToPlaylist = { playlistPickerVideo = it },
                    onEnterPip = onEnterPip,
                    onShowToast = showToast
                )
            }

            // Keep WebView permanently attached while a video is loaded so minimizing
            // or dragging between mini and expanded never detaches Chromium or pauses playback.
            if (playerState.currentVideo != null) {
                val playerModifier = when {
                    playerState.errorMessage != null -> Modifier.size(1.dp)
                    p >= 0.99f -> Modifier.align(Alignment.BottomStart).size(1.dp)
                    isFullscreen -> Modifier.fillMaxSize()
                    else -> {
                        val curW = lerp(screenWidthDp, miniWidthDp, p)
                        val curH = lerp(expandedHeightDp, miniHeightDp, p)
                        val curX = lerp(0.dp, 8.dp, p)
                        val curY = lerp(statusTopDp, miniTopDp, p)
                        val corner = lerp(0.dp, 6.dp, p)
                        Modifier
                            .offset { IntOffset(curX.roundToPx(), curY.roundToPx()) }
                            .width(curW)
                            .height(curH)
                            .clip(RoundedCornerShape(corner))
                    }
                }

                PlayerGestureHost(
                    isFullscreen = isFullscreen,
                    enabled = p < 0.99f && !inPipMode && !playerState.isUsingWebFallback && playerState.errorMessage == null,
                    onDragCollapseDelta = { deltaPx ->
                        val next = (collapseProgress.value + deltaPx / dragRangePx).coerceIn(0f, 1f)
                        collapseProgress.snapTo(next)
                    },
                    onDragCollapseEnd = { velocity ->
                        val collapse = collapseProgress.value > 0.35f || velocity > 600f
                        if (collapse) {
                            collapseProgress.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                            playerController.setPlayerExpanded(false)
                        } else {
                            collapseProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            playerController.setPlayerExpanded(true)
                        }
                    },
                    onEnterFullscreen = { isFullscreenRequested = true },
                    onExitFullscreen = { isFullscreenRequested = false },
                    modifier = playerModifier.background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            runCatching {
                                playerController.getOrCreateWebView().also { wv ->
                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                    wv.onResume()
                                    wv.resumeTimers()
                                }
                            }.getOrElse {
                                View(ctx).apply { setBackgroundColor(android.graphics.Color.BLACK) }
                            }
                        },
                        onRelease = { view ->
                            (view.parent as? ViewGroup)?.removeView(view)
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (p < 0.15f && !inPipMode && !playerState.isUsingWebFallback && playerState.errorMessage == null) {
                        PlayerControlsOverlay(
                            state = playerState,
                            seekIntervalSeconds = preferences.seekIntervalSeconds,
                            isFullscreen = isFullscreen,
                            controlsVisible = controlsVisible,
                            onControlsVisibleChange = { controlsVisible = it },
                            onPlayPause = { playerController.togglePlayPause() },
                            onPrevious = { playerController.previous() },
                            onNext = { playerController.next() },
                            onSeekTo = { playerController.seekTo(it) },
                            onSeekBy = { playerController.seekBy(it) },
                            onToggleCaptions = {
                                if (!playerState.captionsEnabled &&
                                    preferences.preferredCaptionLanguage.isBlank() &&
                                    playerState.captionTracks.isNotEmpty()
                                ) {
                                    settingsSheetPage = SettingsSheetPage.CAPTIONS
                                    showPlayerSettingsSheet = true
                                } else {
                                    playerController.toggleCaptions()
                                }
                            },
                            onOpenCaptionsSheet = {
                                if (playerState.captionTracks.isNotEmpty()) {
                                    settingsSheetPage = SettingsSheetPage.CAPTIONS
                                    showPlayerSettingsSheet = true
                                } else {
                                    showToast("No captions available for this video")
                                }
                            },
                            onOpenSettings = {
                                settingsSheetPage = SettingsSheetPage.MAIN
                                showPlayerSettingsSheet = true
                            },
                            onToggleFullscreen = { isFullscreenRequested = !isFullscreenRequested },
                            onCollapse = {
                                if (isFullscreenRequested) isFullscreenRequested = false
                                else playerController.setPlayerExpanded(false)
                            }
                        )
                    }
                }
            }
        }
    }
}
