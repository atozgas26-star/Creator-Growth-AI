package com.example.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.core.UiState
import com.example.core.layoutDirectionFor
import com.example.core.stringsFor
import com.example.ui.screens.AdminControlScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GrowthMonetizationScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.CreatorViewModel
import kotlinx.serialization.Serializable

@Serializable object DashboardRoute
@Serializable object AiStudioRoute
@Serializable object CalendarRoute
@Serializable object GrowthRoute
@Serializable object SettingsRoute
@Serializable object NotificationsRoute
@Serializable object AdminRoute

private data class TopLevelDestination(
    val route: Any,
    val labelProvider: (com.example.core.AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(DashboardRoute, { it.navDashboard }, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TopLevelDestination(AiStudioRoute, { it.navAiStudio }, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_studio"),
    TopLevelDestination(CalendarRoute, { it.navCalendar }, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    TopLevelDestination(GrowthRoute, { it.navGrowth }, Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp, "nav_growth"),
    TopLevelDestination(SettingsRoute, { it.navSettings }, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorGrowthApp(
    viewModel: CreatorViewModel,
    fallbackLanguageCode: String
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val metricsState by viewModel.channelMetricsListState.collectAsStateWithLifecycle()
    val metricsList = (metricsState as? UiState.Success)?.data.orEmpty()
    val liveData by viewModel.liveChannelData.collectAsStateWithLifecycle()
    val youTubeSyncState by viewModel.youTubeSyncState.collectAsStateWithLifecycle()
    val availableChannels by viewModel.availableChannels.collectAsStateWithLifecycle()

    val ideasState by viewModel.ideasState.collectAsStateWithLifecycle()
    val seoState by viewModel.seoState.collectAsStateWithLifecycle()
    val shortsState by viewModel.shortsState.collectAsStateWithLifecycle()
    val longFormState by viewModel.longFormState.collectAsStateWithLifecycle()
    val analystState by viewModel.analystState.collectAsStateWithLifecycle()
    val thumbnailBitmapState by viewModel.thumbnailBitmapState.collectAsStateWithLifecycle()
    val savedThumbnailsState by viewModel.savedThumbnailsState.collectAsStateWithLifecycle()
    val savedThumbnails = (savedThumbnailsState as? UiState.Success)?.data.orEmpty()
    val aiHistoryState by viewModel.aiHistoryState.collectAsStateWithLifecycle()
    val aiHistory = (aiHistoryState as? UiState.Success)?.data.orEmpty()

    val calendarState by viewModel.calendarItemsState.collectAsStateWithLifecycle()
    val calendarItems = (calendarState as? UiState.Success)?.data.orEmpty()
    val offlineDrafts by viewModel.offlineDrafts.collectAsStateWithLifecycle()

    val topicDiscoveryState by viewModel.topicDiscoveryState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadNotifCount = remember(notifications) { notifications.count { !it.readFlag } }

    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val supportState by viewModel.supportRequestsState.collectAsStateWithLifecycle()
    val supportRequests = (supportState as? UiState.Success)?.data.orEmpty()
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
    val appConfig = (appConfigState as? UiState.Success)?.data

    val isAdminVerified by viewModel.isAdminVerified.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminTicketsState by viewModel.adminTickets.collectAsStateWithLifecycle()

    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val pendingOAuthConsent by viewModel.pendingOAuthConsent.collectAsStateWithLifecycle()

    val oAuthConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onYouTubeConsentResult(context, result.data)
        } else {
            viewModel.clearPendingOAuthConsent()
        }
    }

    LaunchedEffect(pendingOAuthConsent) {
        val intentSender = pendingOAuthConsent ?: return@LaunchedEffect
        runCatching {
            oAuthConsentLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
        }.onFailure {
            viewModel.clearPendingOAuthConsent()
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    val activeLanguage = AppLanguage.fromCode(profile?.languageCode ?: fallbackLanguageCode)
    val appStrings = remember(activeLanguage) { stringsFor(activeLanguage) }
    val layoutDirection = remember(activeLanguage) { layoutDirectionFor(activeLanguage) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isSecondaryRoute = currentDestination?.hasRoute(NotificationsRoute::class) == true ||
        currentDestination?.hasRoute(AdminRoute::class) == true

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides layoutDirection
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail && !isSecondaryRoute) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            val label = dest.labelProvider(appStrings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (!isSecondaryRoute) {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background
                                ),
                                title = {
                                    Column {
                                        Text(
                                            text = appStrings.appTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = appStrings.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                actions = {
                                    val statusLabel = when (profile?.youtubeConnectionStatus) {
                                        "OAUTH_CONNECTED" -> "API Live"
                                        "TEST_SNAPSHOT" -> "Test Baseline"
                                        else -> "Unlinked"
                                    }
                                    Surface(
                                        color = if (statusLabel == "Unlinked")
                                            MaterialTheme.colorScheme.surfaceVariant
                                        else MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (statusLabel == "Unlinked")
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { navController.navigate(NotificationsRoute) },
                                        modifier = Modifier.testTag("notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifCount > 0) {
                                                    Badge { Text("$unreadNotifCount") }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Notifications,
                                                contentDescription = appStrings.notifications
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail && !isSecondaryRoute) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                TOP_LEVEL_DESTINATIONS.forEach { dest ->
                                    val selected = currentDestination?.hasRoute(dest.route::class) == true
                                    val label = dest.labelProvider(appStrings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 920.dp)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.Top
                        ) {
                            if (appConfig?.maintenanceMode == true && !isAdminVerified) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Scheduled maintenance is in progress (${appConfig.apiHealthStatus}). Some live sync actions may be delayed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = DashboardRoute,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                composable<DashboardRoute> {
                                    DashboardScreen(
                                        viewModel = viewModel,
                                        profile = profile,
                                        metricsList = metricsList,
                                        liveData = liveData,
                                        youTubeSyncState = youTubeSyncState,
                                        analystState = analystState,
                                        announcements = announcements,
                                        availableChannels = availableChannels,
                                        onNavigateToAi = { navigateTopLevel(AiStudioRoute) },
                                        onNavigateToMonetization = { navigateTopLevel(GrowthRoute) }
                                    )
                                }
                                composable<AiStudioRoute> {
                                    AiStudioScreen(
                                        viewModel = viewModel,
                                        profile = profile,
                                        ideasState = ideasState,
                                        seoState = seoState,
                                        shortsState = shortsState,
                                        longFormState = longFormState,
                                        analystState = analystState,
                                        thumbnailBitmapState = thumbnailBitmapState,
                                        savedThumbnails = savedThumbnails,
                                        aiHistory = aiHistory
                                    )
                                }
                                composable<CalendarRoute> {
                                    CalendarScreen(
                                        viewModel = viewModel,
                                        calendarItems = calendarItems,
                                        offlineDrafts = offlineDrafts
                                    )
                                }
                                composable<GrowthRoute> {
                                    GrowthMonetizationScreen(
                                        viewModel = viewModel,
                                        profile = profile,
                                        metrics = CreatorViewModel.resolveActiveChannelMetrics(profile, metricsList),
                                        topicDiscoveryState = topicDiscoveryState
                                    )
                                }
                                composable<SettingsRoute> {
                                    SettingsScreen(
                                        viewModel = viewModel,
                                        profile = profile,
                                        supportRequests = supportRequests,
                                        availableChannels = availableChannels,
                                        isAdminVerified = isAdminVerified,
                                        onOpenNotifications = { navController.navigate(NotificationsRoute) },
                                        onOpenAdminCenter = { navController.navigate(AdminRoute) }
                                    )
                                }
                                composable<NotificationsRoute> {
                                    NotificationsScreen(
                                        viewModel = viewModel,
                                        notifications = notifications,
                                        announcements = announcements,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable<AdminRoute> {
                                    AdminControlScreen(
                                        viewModel = viewModel,
                                        appConfig = appConfig,
                                        adminUsersState = adminUsersState,
                                        adminTicketsState = adminTicketsState,
                                        onBack = { navController.popBackStack() }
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
