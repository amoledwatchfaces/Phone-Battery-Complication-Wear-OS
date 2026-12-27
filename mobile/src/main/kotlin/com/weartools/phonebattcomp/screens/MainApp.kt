package com.weartools.phonebattcomp.screens

import android.app.Activity
import android.content.Intent
import android.util.Log
import androidx.activity.BackEventCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Shop2
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.weartools.phonebattcomp.MainViewModel
import com.weartools.phonebattcomp.R
import com.weartools.phonebattcomp.ui.components.AppAlertDialog
import com.weartools.phonebattcomp.ui.components.Screen
import com.weartools.phonebattcomp.utils.openPlayStore
import com.weartools.phonebattcomp.utils.openPlayStorePortfolio
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val listState = rememberLazyListState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val density = LocalDensity.current
    val hazeState = rememberHazeState()
    val topBarHeightPx = with(density) { TopAppBarDefaults.TopAppBarExpandedHeight.toPx() }
    var topBarOffsetPx by remember { mutableFloatStateOf(0f) }
    var isNavBarCompact by remember { mutableStateOf(false) }
    var showDeveloperPortfolioDialog by remember { mutableStateOf(false) }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isWearableConnected by viewModel.watchAvailableStateStateFlow.collectAsStateWithLifecycle()
    val isWearableApiSupported by viewModel.isWearableApiSupportedStateFlow.collectAsStateWithLifecycle()
    val commonNodesList by viewModel.commonNodesStateFlow.collectAsStateWithLifecycle()
    val connectedNodesList by viewModel.connectedNodesStateFlow.collectAsStateWithLifecycle()
    val selectedWearNode by viewModel.selectedWearNode.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.loaderStateStateFlow.collectAsStateWithLifecycle()

    val permissionStateCalendar = rememberPermissionState(
        permission = "android.permission.READ_CALENDAR",
        onPermissionResult = { granted ->
            if (granted) {
                viewModel.saveAllCalendarsOnEnabled(context)
                viewModel.setCalendarSyncState(true)
                viewModel.changeCalendarContentObserver(true, context)
            }
        }
    )

    // Play In-App Updates (Flexible flow)
    val appUpdateManager = remember { AppUpdateManagerFactory.create(context.applicationContext) }
    var appUpdateDownloaded by remember { mutableStateOf(false) }

    val appUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            Log.d("MainApp", "In-app update flow dismissed/canceled (code=${result.resultCode})")
        }
    }

    DisposableEffect(appUpdateManager) {
        val stateListener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                appUpdateDownloaded = true
            }
        }
        appUpdateManager.registerListener(stateListener)
        onDispose {
            appUpdateManager.unregisterListener(stateListener)
        }
    }

    LaunchedEffect(appUpdateManager) {
        try {
            val info = appUpdateManager.appUpdateInfo.await()
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                appUpdateDownloaded = true
            } else if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                appUpdateManager.startUpdateFlowForResult(
                    info,
                    appUpdateLauncher,
                    AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE)
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("MainApp", "In-app update check skipped: ${e.message}")
        }
    }

    DisposableEffect(lifecycleOwner, appUpdateManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                    if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        appUpdateDownloaded = true
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val appUpdateReadyMessage = stringResource(R.string.in_app_update_downloaded)
    val appUpdateRestartAction = stringResource(R.string.action_restart)
    LaunchedEffect(appUpdateDownloaded) {
        if (appUpdateDownloaded) {
            val result = snackbarHostState.showSnackbar(
                message = appUpdateReadyMessage,
                actionLabel = appUpdateRestartAction,
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) {
                appUpdateManager.completeUpdate()
            }
        }
    }

    LaunchedEffect(currentDestination?.route) {
        topBarOffsetPx = 0f
        isNavBarCompact = false
    }

    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(state = Lifecycle.State.CREATED) {
            viewModel.findAllWearDevices()
        }
    }
    LaunchedEffect(Unit) {
        lifecycleOwner.repeatOnLifecycle(state = Lifecycle.State.RESUMED) {
            viewModel.isMyNotificationsServiceRunning(context)
        }
    }
    LaunchedEffect(Unit) {
        viewModel.activateBatterySync(context)
        if (permissionStateCalendar.status.isGranted.not()) {
            viewModel.setCalendarSyncState(false)
        }
    }
    LaunchedEffect(Unit) {
        viewModel.isMessageShownFlow.collectLatest { isShown ->
            if (isShown) {
                snackbarHostState.showSnackbar(message = viewModel.message)
            }
        }
    }

    val topBarNestedScrollConnection = remember(topBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val newOffset = (topBarOffsetPx + consumed.y).coerceIn(-topBarHeightPx, 0f)
                topBarOffsetPx = newOffset
                if (consumed.y < -2f && newOffset <= -topBarHeightPx * 0.4f) {
                    isNavBarCompact = true
                } else if (consumed.y > 2f && newOffset >= -topBarHeightPx * 0.25f) {
                    isNavBarCompact = false
                }
                return Offset.Zero
            }
        }
    }

    val topBarProgress = (-topBarOffsetPx / topBarHeightPx).coerceIn(0f, 1f)
    val pillGlassStyle = HazeMaterials.thin(containerColor = colorScheme.surfaceContainerHigh)
    val topBarGlassStyle = HazeMaterials.thin(containerColor = colorScheme.background)

    val pillMaxWidth by animateDpAsState(
        targetValue = if (isNavBarCompact) 188.dp else 340.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_pill_max_width"
    )
    val navItemHeight by animateDpAsState(
        targetValue = if (isNavBarCompact) 44.dp else 52.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_item_height"
    )

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = Modifier.nestedScroll(topBarNestedScrollConnection),
        containerColor = colorScheme.background,
        bottomBar = {
            val screens = remember {
                listOf(
                    Screen.Home,
                    Screen.Settings,
                    Screen.About
                )
            }
            val pillShape = RoundedCornerShape(50)
            val activePillColor = colorScheme.primary.copy(alpha = 0.15f)
            val activeContentColor = colorScheme.primary

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = pillMaxWidth)
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = pillShape,
                            ambientColor = Color.Black.copy(alpha = 0.25f),
                            spotColor = Color.Black.copy(alpha = 0.25f)
                        )
                        .clip(pillShape)
                        .hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = pillGlassStyle
                        )
                        .border(
                            width = 1.dp,
                            color = colorScheme.onSurface.copy(alpha = 0.14f),
                            shape = pillShape
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        screens.forEach { screen ->
                            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) activePillColor else Color.Transparent,
                                animationSpec = tween(durationMillis = 200),
                                label = "nav_pill_bg"
                            )
                            val contentTint by animateColorAsState(
                                targetValue = if (selected) activeContentColor else colorScheme.onSurfaceVariant,
                                animationSpec = tween(durationMillis = 200),
                                label = "nav_pill_tint"
                            )

                            Surface(
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                shape = pillShape,
                                color = pillBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(navItemHeight)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) screen.icon else screen.unselectedIcon,
                                        contentDescription = stringResource(screen.titleRes),
                                        tint = contentTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    AnimatedVisibility(
                                        visible = !isNavBarCompact,
                                        enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                                        exit = fadeOut(tween(130)) + shrinkVertically(tween(130))
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = stringResource(screen.titleRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = contentTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { _ ->
        val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val topBarClearance = statusBarHeight + TopAppBarDefaults.TopAppBarExpandedHeight

        val tabFadeOutMillis = 110
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = { fadeIn(tween(durationMillis = 160, delayMillis = tabFadeOutMillis)) },
                exitTransition = { fadeOut(tween(durationMillis = tabFadeOutMillis)) },
                predictivePopEnterTransition = { EnterTransition.None },
                predictivePopExitTransition = { swipeEdge ->
                    slideOutHorizontally(animationSpec = tween(220, easing = LinearEasing)) { width ->
                        if (swipeEdge == BackEventCompat.EDGE_RIGHT) -width else width
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            ) {
                composable(Screen.Home.route) {
                    AppDestination {
                        HomeScreen(
                            context = context,
                            viewModel = viewModel,
                            scope = scope,
                            isWatchConnected = isWearableConnected,
                            isWearableApiSupported = isWearableApiSupported,
                            activeNode = selectedWearNode,
                            commonNodesList = commonNodesList.orEmpty(),
                            connectedNodesList = connectedNodesList.orEmpty(),
                            isRefreshing = isRefreshing,
                            listState = listState,
                            topBarPadding = topBarClearance
                        )
                    }
                }
                composable(
                    deepLinks = listOf(
                        navDeepLink {
                            uriPattern = "https://amoledwatchfaces.com/apps/phonebattcomp"
                            action = Intent.ACTION_VIEW
                        }
                    ),
                    route = Screen.Settings.route
                ) {
                    AppDestination {
                        SettingsScreen(
                            context = context,
                            preferences = preferences,
                            viewModel = viewModel,
                            scope = scope,
                            isWatchConnected = isWearableConnected,
                            isWearableApiSupported = isWearableApiSupported,
                            activeNode = selectedWearNode,
                            commonNodesList = commonNodesList.orEmpty(),
                            connectedNodesList = connectedNodesList.orEmpty(),
                            permissionStateCalendar = permissionStateCalendar,
                            topBarPadding = topBarClearance
                        )
                    }
                }
                composable(Screen.About.route) {
                    AppDestination {
                        InfoScreen(
                            context = context,
                            viewModel = viewModel,
                            scope = scope,
                            isWatchConnected = isWearableConnected,
                            isWearableApiSupported = isWearableApiSupported,
                            activeNode = selectedWearNode,
                            commonNodesList = commonNodesList.orEmpty(),
                            connectedNodesList = connectedNodesList.orEmpty(),
                            isRefreshing = isRefreshing,
                            topBarPadding = topBarClearance
                        )
                    }
                }
            }

            // Synchronized frosted-glass TopAppBar
            val currentTitle = when (currentDestination?.route) {
                Screen.Settings.route -> stringResource(R.string.nav_settings)
                Screen.About.route -> stringResource(R.string.nav_about)
                else -> stringResource(R.string.app_name)
            }
            val isAboutScreen = currentDestination?.hierarchy?.any { it.route == Screen.About.route } == true

            TopAppBar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        translationY = topBarOffsetPx
                        alpha = (1f - topBarProgress * 1.15f).coerceIn(0f, 1f)
                    }
                    .hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = topBarGlassStyle
                    ),
                title = {
                    Text(
                        text = currentTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (isAboutScreen) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
                            tooltip = {
                                PlainTooltip {
                                    Text(stringResource(R.string.dialog_portfolio_title))
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            IconButton(
                                onClick = {
                                    showDeveloperPortfolioDialog = true
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shop2,
                                    contentDescription = stringResource(R.string.dialog_portfolio_title),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
                            tooltip = {
                                PlainTooltip {
                                    Text(stringResource(R.string.open_play_store))
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            IconButton(
                                onClick = {
                                    context.openPlayStore()
                                },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shop,
                                    contentDescription = stringResource(R.string.open_play_store),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = colorScheme.onBackground
                )
            )

            // Smooth top status bar gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarHeight + 24.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to colorScheme.background.copy(alpha = 0.88f),
                                0.55f to colorScheme.background.copy(alpha = 0.48f),
                                1.0f to Color.Transparent
                            )
                        )
                    )
            )

            // Matching smooth bottom gradient scrim behind the floating pill nav bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(navBarHeight + 88.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.55f to colorScheme.background.copy(alpha = 0.55f),
                                1.0f to colorScheme.background.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
        }
    }

    if (showDeveloperPortfolioDialog) {
        AppAlertDialog(
            onDismissRequest = { showDeveloperPortfolioDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Shop2,
                    contentDescription = null,
                    tint = colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.dialog_portfolio_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = stringResource(R.string.dialog_portfolio_message))
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeveloperPortfolioDialog = false
                        context.openPlayStorePortfolio()
                    }
                ) {
                    Text(stringResource(R.string.dialog_portfolio_positive))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeveloperPortfolioDialog = false
                    }
                ) {
                    Text(stringResource(R.string.dialog_portfolio_negative))
                }
            }
        )
    }
}

@Composable
private fun AppDestination(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        content()
    }
}
