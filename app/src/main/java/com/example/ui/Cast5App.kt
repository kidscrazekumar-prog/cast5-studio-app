package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.appContainer
import com.example.data.local.AppLanguage
import com.example.ui.components.ChannelConnectSheet
import com.example.ui.components.PendingAiReportTarget
import com.example.ui.components.PlaylistPickerDialog
import com.example.ui.components.ReportContentDialog
import com.example.ui.model.StudioText
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UploadHubScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.AnalyticsViewModel
import com.example.ui.viewmodel.ChannelsViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

const val ROUTE_UPLOAD = "upload"
const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_ANALYTICS = "analytics"
const val ROUTE_CHANNELS = "channels"
const val ROUTE_QUEUE = "queue"
const val ROUTE_COACH = "coach"
const val ROUTE_SETTINGS = "settings"

private data class StudioNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun Cast5App(
    sharedVideoUriFlow: StateFlow<Uri?> = remember { MutableStateFlow(null) },
    onConsumeSharedVideoUri: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { context.appContainer().preferencesManager }
    val language by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.HINDI)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            language = language,
            onToggleLanguage = {
                scope.launch {
                    val next = if (language == AppLanguage.HINDI) AppLanguage.ENGLISH else AppLanguage.HINDI
                    prefs.setLanguage(next)
                }
            },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val app = context.applicationContext as Application
        val factory = remember(app) { ViewModelProvider.AndroidViewModelFactory.getInstance(app) }
        key(user.uid) {
            // Only the start-screen StudioViewModel is created on launch; tab ViewModels stay lazy.
            val studioViewModel: StudioViewModel = viewModel(
                key = "studio_${user.uid}",
                factory = factory
            )
            Cast5StudioHome(
                userId = user.uid,
                app = app,
                factory = factory,
                studioViewModel = studioViewModel,
                sharedVideoUriFlow = sharedVideoUriFlow,
                onConsumeSharedVideoUri = onConsumeSharedVideoUri,
                onSignOut = {
                    val cm = CredentialManager.create(context)
                    signOutUser(credentialManager = cm, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun Cast5StudioHome(
    userId: String,
    app: Application,
    factory: ViewModelProvider.Factory,
    studioViewModel: StudioViewModel,
    sharedVideoUriFlow: StateFlow<Uri?>,
    onConsumeSharedVideoUri: () -> Unit,
    onSignOut: () -> Unit
) {
    val language by studioViewModel.languageFlow.collectAsStateWithLifecycle()
    val text = remember(language) { StudioText(language) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_UPLOAD
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingReportTarget by remember { mutableStateOf<PendingAiReportTarget?>(null) }

    val studioMsgFlow = remember(studioViewModel) {
        studioViewModel.uiState.map { it.snackbarMessage }.distinctUntilChanged()
    }
    val studioMsg by studioMsgFlow.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(studioMsg) {
        val msg = studioMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearSnackbar()
        }
    }

    val navigateTo: (String) -> Unit = remember(navController) {
        { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val sharedVideoUri by sharedVideoUriFlow.collectAsStateWithLifecycle()
    LaunchedEffect(sharedVideoUri) {
        val incomingUri = sharedVideoUri
        if (incomingUri != null) {
            studioViewModel.onVideoPicked(incomingUri, fromShareSheet = true)
            navigateTo(ROUTE_UPLOAD)
            onConsumeSharedVideoUri()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                StudioTopBar(
                    text = text,
                    language = language,
                    currentRoute = currentRoute,
                    linkedChannelCountFlow = studioViewModel.linkedChannelCountFlow,
                    onToggleLanguage = studioViewModel::toggleLanguage,
                    onOpenChannels = { navigateTo(ROUTE_CHANNELS) },
                    onOpenSettings = { navigateTo(ROUTE_SETTINGS) }
                )
            },
            bottomBar = {
                if (!isWide && currentRoute != ROUTE_SETTINGS) {
                    StudioNavigationBar(
                        text = text,
                        currentRoute = currentRoute,
                        linkedChannelCountFlow = studioViewModel.linkedChannelCountFlow,
                        activeUploadCountFlow = studioViewModel.activeUploadCountFlow,
                        onNavigate = navigateTo
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isWide && currentRoute != ROUTE_SETTINGS) {
                    StudioNavigationRail(
                        text = text,
                        currentRoute = currentRoute,
                        linkedChannelCountFlow = studioViewModel.linkedChannelCountFlow,
                        activeUploadCountFlow = studioViewModel.activeUploadCountFlow,
                        onNavigate = navigateTo
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_UPLOAD,
                        enterTransition = { fadeIn(animationSpec = tween(140)) },
                        exitTransition = { fadeOut(animationSpec = tween(100)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(140)) },
                        popExitTransition = { fadeOut(animationSpec = tween(100)) }
                    ) {
                        composable(ROUTE_UPLOAD) {
                            val state by studioViewModel.uiState.collectAsStateWithLifecycle()
                            UploadHubScreen(
                                state = state,
                                text = text,
                                onVideoPicked = { uri -> studioViewModel.onVideoPicked(uri) },
                                onThumbnailPicked = studioViewModel::onThumbnailPicked,
                                onClearThumbnail = studioViewModel::clearThumbnail,
                                onTitleChange = studioViewModel::updateTitle,
                                onDescriptionChange = studioViewModel::updateDescription,
                                onTagsChange = studioViewModel::updateTags,
                                onPrivacyChange = studioViewModel::updatePrivacy,
                                onScheduledAtChange = studioViewModel::updateScheduledAt,
                                onCategoryChange = studioViewModel::updateCategory,
                                onMadeForKidsChange = studioViewModel::updateMadeForKids,
                                onShortModeChange = studioViewModel::updateShortMode,
                                onScheduleFbReminderChange = studioViewModel::updateScheduleFbReminderWithUpload,
                                onScheduleFbOnly = studioViewModel::scheduleFacebookReminderOnly,
                                onShowMessage = studioViewModel::showMessage,
                                onWifiOnlyChange = studioViewModel::toggleWifiOnlyUpload,
                                onClearDraft = studioViewModel::clearDraft,
                                onSaveTemplate = studioViewModel::saveCurrentAsTemplate,
                                onApplyTemplate = studioViewModel::applyTemplate,
                                onDeleteTemplate = studioViewModel::deleteTemplate,
                                onDismissDuplicateWarning = studioViewModel::dismissDuplicateWarning,
                                onConfirmDuplicateUpload = {
                                    studioViewModel.startBroadcastUpload(
                                        bypassDuplicateCheck = true,
                                        onNavigateToQueue = { navigateTo(ROUTE_QUEUE) }
                                    )
                                },
                                onDismissExpiredTokenDialog = {
                                    studioViewModel.dismissExpiredTokenDialog()
                                    navigateTo(ROUTE_CHANNELS)
                                },
                                onToggleChannel = studioViewModel::toggleChannelUpload,
                                onOpenSlotLink = studioViewModel::openConnectSlot,
                                onOpenPlaylistPicker = studioViewModel::openPlaylistPicker,
                                onRefreshPlaylists = studioViewModel::refreshPlaylistsForSlot,
                                onSelectPlaylist = studioViewModel::selectPlaylistForSlot,
                                onDismissPlaylistPicker = studioViewModel::closePlaylistPicker,
                                onNavigateToChannels = { navigateTo(ROUTE_CHANNELS) },
                                onRunPreFlightCheck = studioViewModel::runPreFlightCheck,
                                onApplyAiSuggestions = studioViewModel::applyAiSuggestions,
                                onReportPreFlight = { excerpt ->
                                    studioViewModel.clearReportError()
                                    pendingReportTarget = PendingAiReportTarget(
                                        source = "preflight_scorer",
                                        contentExcerpt = excerpt
                                    )
                                },
                                onStartUpload = {
                                    studioViewModel.startBroadcastUpload(
                                        onNavigateToQueue = { navigateTo(ROUTE_QUEUE) }
                                    )
                                }
                            )
                        }
                        composable(ROUTE_DASHBOARD) {
                            val dashboardFactory = remember(app, userId) {
                                viewModelFactory {
                                    initializer { DashboardViewModel(app, userId) }
                                }
                            }
                            val dashboardViewModel: DashboardViewModel = viewModel(
                                key = "dashboard_$userId",
                                factory = dashboardFactory
                            )
                            val dashboardState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
                            LaunchedEffect(dashboardState.snackbarMessage) {
                                val msg = dashboardState.snackbarMessage
                                if (!msg.isNullOrBlank()) {
                                    snackbarHostState.showSnackbar(msg)
                                    dashboardViewModel.clearSnackbar()
                                }
                            }
                            DashboardScreen(
                                state = dashboardState,
                                text = text,
                                onRefresh = dashboardViewModel::refreshDashboard,
                                onNavigateToAnalytics = { navigateTo(ROUTE_ANALYTICS) },
                                onNavigateToChannels = { navigateTo(ROUTE_CHANNELS) },
                                onNavigateToQueue = { navigateTo(ROUTE_QUEUE) },
                                onSelectReviewFilter = dashboardViewModel::selectReviewFilter,
                                onToggleReviewUpvote = dashboardViewModel::toggleReviewUpvote,
                                onKaizenNameChange = dashboardViewModel::updateReviewerName,
                                onKaizenPillarChange = dashboardViewModel::updatePillar,
                                onKaizenIssueChange = dashboardViewModel::updateCurrentIssue,
                                onKaizenProposalChange = dashboardViewModel::updateProposedImprovement,
                                onKaizenBenefitChange = dashboardViewModel::updateExpectedBenefit,
                                onPickReviewImage = dashboardViewModel::attachReviewImage,
                                onClearReviewImage = dashboardViewModel::clearReviewImage,
                                onClearKaizenError = dashboardViewModel::clearFormError,
                                onSubmitKaizen = dashboardViewModel::submitKaizenReview,
                                onMarkKaizenShipped = dashboardViewModel::markKaizenImplemented,
                                onDeleteKaizen = dashboardViewModel::deleteKaizenReview
                            )
                        }
                        composable(ROUTE_ANALYTICS) {
                            val analyticsViewModel: AnalyticsViewModel = viewModel(
                                key = "analytics_$userId",
                                factory = factory
                            )
                            val analyticsState by analyticsViewModel.uiState.collectAsStateWithLifecycle()
                            LaunchedEffect(analyticsState.snackbarMessage) {
                                val msg = analyticsState.snackbarMessage
                                if (!msg.isNullOrBlank()) {
                                    snackbarHostState.showSnackbar(msg)
                                    analyticsViewModel.clearSnackbar()
                                }
                            }
                            AnalyticsScreen(
                                state = analyticsState,
                                text = text,
                                onSelectTimeframe = analyticsViewModel::selectTimeframe,
                                onRefresh = analyticsViewModel::refreshAnalytics,
                                onNavigateToOverview = { navigateTo(ROUTE_DASHBOARD) },
                                onNavigateToChannels = { navigateTo(ROUTE_CHANNELS) },
                                onNavigateToQueue = { navigateTo(ROUTE_QUEUE) }
                            )
                        }
                        composable(ROUTE_CHANNELS) {
                            val channelsViewModel: ChannelsViewModel = viewModel(
                                key = "channels_$userId",
                                factory = factory
                            )
                            val channelsState by channelsViewModel.uiState.collectAsStateWithLifecycle()
                            LaunchedEffect(channelsState.statusMessage) {
                                val msg = channelsState.statusMessage
                                if (!msg.isNullOrBlank()) {
                                    snackbarHostState.showSnackbar(msg)
                                    channelsViewModel.clearStatusMessage()
                                }
                            }
                            ChannelsScreen(
                                state = channelsState,
                                text = text,
                                onOpenSlotLink = channelsViewModel::openConnectSlot,
                                onRefreshMetadata = channelsViewModel::refreshChannelMetadata,
                                onToggleChannel = channelsViewModel::toggleChannelUpload,
                                onUpdateCustomSuffix = channelsViewModel::updateCustomTagSuffix,
                                onOpenPlaylistPicker = channelsViewModel::openPlaylistPicker,
                                onRemoveChannel = channelsViewModel::disconnectChannel
                            )
                            val channelConnectingSlot = channelsState.connectingSlot
                            if (channelConnectingSlot != null) {
                                ChannelConnectSheet(
                                    slotIndex = channelConnectingSlot,
                                    text = text,
                                    isVerifying = channelsState.isVerifyingConnection,
                                    errorMessage = channelsState.connectError,
                                    onDismiss = channelsViewModel::closeConnectSlot,
                                    onSetVerifying = channelsViewModel::setVerifyingConnection,
                                    onError = channelsViewModel::setConnectError,
                                    onTokenObtained = channelsViewModel::linkChannelWithToken
                                )
                            }
                            if (channelsState.playlistPicker.slotIndex != null) {
                                PlaylistPickerDialog(
                                    pickerState = channelsState.playlistPicker,
                                    text = text,
                                    onRefresh = channelsViewModel::refreshPlaylistsForSlot,
                                    onSelectPlaylist = channelsViewModel::selectPlaylistForSlot,
                                    onOpenReauth = channelsViewModel::openConnectSlot,
                                    onDismiss = channelsViewModel::closePlaylistPicker
                                )
                            }
                        }
                        composable(ROUTE_QUEUE) {
                            val batches by studioViewModel.batchesFlow.collectAsStateWithLifecycle()
                            QueueScreen(
                                batches = batches,
                                text = text,
                                onRetryTask = studioViewModel::retryTask,
                                onRetryThumbnail = studioViewModel::retryThumbnailOnly,
                                onRetryPlaylist = studioViewModel::retryPlaylistOnly,
                                onCancelTask = studioViewModel::cancelTask,
                                onCancelBatch = studioViewModel::cancelBatch,
                                onDeleteBatch = studioViewModel::deleteBatch,
                                onClearCompleted = studioViewModel::clearCompletedBatches,
                                onScheduleFbReminder = { batchWithTasks ->
                                    studioViewModel.scheduleBatchFacebookReminder(batchWithTasks.batch)
                                },
                                onShowMessage = studioViewModel::showMessage
                            )
                        }
                        composable(ROUTE_COACH) {
                            val aiCoachViewModel: AiCoachViewModel = viewModel(
                                key = "coach_$userId",
                                factory = factory
                            )
                            val coachState by aiCoachViewModel.uiState.collectAsStateWithLifecycle()
                            AiCoachScreen(
                                state = coachState,
                                text = text,
                                onSelectRole = aiCoachViewModel::selectRole,
                                onInputChange = aiCoachViewModel::updateInput,
                                onSendMessage = aiCoachViewModel::sendMessage,
                                onClearChat = aiCoachViewModel::clearChat,
                                onReportMessage = { excerpt ->
                                    studioViewModel.clearReportError()
                                    pendingReportTarget = PendingAiReportTarget(
                                        source = "ai_coach",
                                        contentExcerpt = excerpt
                                    )
                                }
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            val settingsFactory = remember(app, userId) {
                                viewModelFactory {
                                    initializer { SettingsViewModel(app, userId) }
                                }
                            }
                            val settingsViewModel: SettingsViewModel = viewModel(
                                key = "settings_$userId",
                                factory = settingsFactory
                            )
                            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                            LaunchedEffect(settingsState.snackbarMessage) {
                                val msg = settingsState.snackbarMessage
                                if (!msg.isNullOrBlank()) {
                                    snackbarHostState.showSnackbar(msg)
                                    settingsViewModel.clearSnackbar()
                                }
                            }
                            SettingsScreen(
                                state = settingsState,
                                text = text,
                                onBack = { navController.popBackStack() },
                                onToggleLanguage = studioViewModel::toggleLanguage,
                                onToggleDarkMode = settingsViewModel::toggleDarkMode,
                                onToggleWifiOnly = settingsViewModel::toggleWifiOnlyUpload,
                                onDefaultPrivacyChange = settingsViewModel::updateDefaultPrivacy,
                                onSupportCategoryChange = settingsViewModel::updateSupportCategory,
                                onSupportSubjectChange = settingsViewModel::updateSupportSubject,
                                onSupportMessageChange = settingsViewModel::updateSupportMessage,
                                onSupportEmailChange = settingsViewModel::updateSupportEmail,
                                onSubmitSupport = settingsViewModel::submitSupportTicket,
                                onDeleteAccount = { activity, cm ->
                                    settingsViewModel.deleteAccount(activity, cm) {
                                        // Firebase AuthStateListener returns user to AuthScreen automatically.
                                    }
                                },
                                onClearDeleteError = settingsViewModel::clearDeleteError,
                                onSignOut = onSignOut,
                                kaizenContributorNames = settingsState.kaizenContributorNames,
                                kaizenShippedCount = settingsState.kaizenShippedCount,
                                onOpenKaizen = { navigateTo(ROUTE_DASHBOARD) }
                            )
                        }
                    }
                }
            }
        }
    }

    ChannelConnectSheetHost(
        studioViewModel = studioViewModel,
        text = text
    )

    val reportTarget = pendingReportTarget
    if (reportTarget != null) {
        ReportContentDialogHost(
            reportTarget = reportTarget,
            studioViewModel = studioViewModel,
            text = text,
            onClearTarget = { pendingReportTarget = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudioTopBar(
    text: StudioText,
    language: AppLanguage,
    currentRoute: String,
    linkedChannelCountFlow: StateFlow<Int>,
    onToggleLanguage: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val linkedChannelCount by linkedChannelCountFlow.collectAsStateWithLifecycle()
    androidx.compose.foundation.layout.Column {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = text.appTitle,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                Surface(
                    onClick = onOpenChannels,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = "$linkedChannelCount/5 CH",
                        style = MonoMetricStyle,
                        color = if (linkedChannelCount == 5) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    onClick = onToggleLanguage,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .testTag("language_toggle_button")
                ) {
                    Text(
                        text = if (language == AppLanguage.HINDI) "हिं / EN" else "EN / हिं",
                        style = MonoMetricStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = text.settingsTitle,
                        tint = if (currentRoute == ROUTE_SETTINGS) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    }
}

@Composable
private fun rememberStudioNavItems(
    text: StudioText,
    linkedChannelCount: Int,
    activeUploadCount: Int
): List<StudioNavItem> = remember(text, linkedChannelCount, activeUploadCount) {
    listOf(
        StudioNavItem(
            route = ROUTE_UPLOAD,
            label = text.tabUpload,
            selectedIcon = Icons.Filled.CloudUpload,
            unselectedIcon = Icons.Outlined.CloudUpload
        ),
        StudioNavItem(
            route = ROUTE_ANALYTICS,
            label = text.tabAnalytics,
            selectedIcon = Icons.Filled.Analytics,
            unselectedIcon = Icons.Outlined.Analytics
        ),
        StudioNavItem(
            route = ROUTE_CHANNELS,
            label = text.tabChannels,
            selectedIcon = Icons.Filled.Tv,
            unselectedIcon = Icons.Outlined.Tv,
            badgeCount = linkedChannelCount
        ),
        StudioNavItem(
            route = ROUTE_QUEUE,
            label = text.tabQueue,
            selectedIcon = Icons.Filled.ListAlt,
            unselectedIcon = Icons.Outlined.ListAlt,
            badgeCount = activeUploadCount
        ),
        StudioNavItem(
            route = ROUTE_COACH,
            label = text.tabCoach,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome
        )
    )
}

@Composable
private fun StudioNavigationBar(
    text: StudioText,
    currentRoute: String,
    linkedChannelCountFlow: StateFlow<Int>,
    activeUploadCountFlow: StateFlow<Int>,
    onNavigate: (String) -> Unit
) {
    val linkedChannelCount by linkedChannelCountFlow.collectAsStateWithLifecycle()
    val activeUploadCount by activeUploadCountFlow.collectAsStateWithLifecycle()
    val navItems = rememberStudioNavItems(text, linkedChannelCount, activeUploadCount)
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        navItems.forEach { item ->
            val selected = currentRoute == item.route ||
                (item.route == ROUTE_ANALYTICS && currentRoute == ROUTE_DASHBOARD)
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = { NavItemIcon(item = item, selected = selected) },
                label = {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("nav_${item.route}")
            )
        }
    }
}

@Composable
private fun StudioNavigationRail(
    text: StudioText,
    currentRoute: String,
    linkedChannelCountFlow: StateFlow<Int>,
    activeUploadCountFlow: StateFlow<Int>,
    onNavigate: (String) -> Unit
) {
    val linkedChannelCount by linkedChannelCountFlow.collectAsStateWithLifecycle()
    val activeUploadCount by activeUploadCountFlow.collectAsStateWithLifecycle()
    val navItems = rememberStudioNavItems(text, linkedChannelCount, activeUploadCount)
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Spacer(Modifier.size(12.dp))
        navItems.forEach { item ->
            val selected = currentRoute == item.route ||
                (item.route == ROUTE_ANALYTICS && currentRoute == ROUTE_DASHBOARD)
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = { NavItemIcon(item = item, selected = selected) },
                label = {
                    Text(
                        text = item.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("nav_rail_${item.route}")
            )
        }
    }
}

@Composable
private fun ChannelConnectSheetHost(
    studioViewModel: StudioViewModel,
    text: StudioText
) {
    val sheetStateFlow = remember(studioViewModel) {
        studioViewModel.uiState
            .map { Triple(it.connectingSlot, it.isVerifyingConnection, it.connectError) }
            .distinctUntilChanged()
    }
    val (connectingSlot, isVerifying, connectError) = sheetStateFlow
        .collectAsStateWithLifecycle(initialValue = Triple(null, false, null))
        .value

    if (connectingSlot != null) {
        ChannelConnectSheet(
            slotIndex = connectingSlot,
            text = text,
            isVerifying = isVerifying,
            errorMessage = connectError,
            onDismiss = studioViewModel::closeConnectSlot,
            onSetVerifying = studioViewModel::setVerifyingConnection,
            onError = studioViewModel::setConnectError,
            onTokenObtained = studioViewModel::linkChannelWithToken
        )
    }
}

@Composable
private fun ReportContentDialogHost(
    reportTarget: PendingAiReportTarget,
    studioViewModel: StudioViewModel,
    text: StudioText,
    onClearTarget: () -> Unit
) {
    val reportUiFlow = remember(studioViewModel) {
        studioViewModel.uiState
            .map { it.isSubmittingReport to it.reportErrorMessage }
            .distinctUntilChanged()
    }
    val (isSubmittingReport, reportErrorMessage) = reportUiFlow
        .collectAsStateWithLifecycle(initialValue = false to null)
        .value

    ReportContentDialog(
        target = reportTarget,
        text = text,
        isSubmitting = isSubmittingReport,
        errorMessage = reportErrorMessage,
        onDismiss = {
            studioViewModel.clearReportError()
            onClearTarget()
        },
        onSubmit = { reason, details ->
            studioViewModel.submitAiReport(
                source = reportTarget.source,
                reason = reason,
                contentExcerpt = reportTarget.contentExcerpt,
                details = details,
                onReported = onClearTarget
            )
        }
    )
}

@Composable
private fun NavItemIcon(item: StudioNavItem, selected: Boolean) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(item.badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = item.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = item.label)
    }
}
