package com.example.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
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
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesManager
import com.example.ui.components.ChannelConnectSheet
import com.example.ui.components.PendingAiReportTarget
import com.example.ui.components.ReportContentDialog
import com.example.ui.model.StudioText
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.UploadHubScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.viewmodel.AiCoachViewModel
import com.example.ui.viewmodel.ChannelsViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

const val ROUTE_UPLOAD = "upload"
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
fun Cast5App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferencesManager(context.applicationContext) }
    val language by prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.HINDI)
    val credentialManager = remember(context) { CredentialManager.create(context) }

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
            val settingsFactory = remember(app, user.uid) {
                viewModelFactory {
                    initializer { SettingsViewModel(app, user.uid) }
                }
            }
            val studioViewModel: StudioViewModel = viewModel(
                key = "studio_${user.uid}",
                factory = factory
            )
            val channelsViewModel: ChannelsViewModel = viewModel(
                key = "channels_${user.uid}",
                factory = factory
            )
            val aiCoachViewModel: AiCoachViewModel = viewModel(
                key = "coach_${user.uid}",
                factory = factory
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                key = "settings_${user.uid}",
                factory = settingsFactory
            )
            Cast5StudioHome(
                studioViewModel = studioViewModel,
                channelsViewModel = channelsViewModel,
                aiCoachViewModel = aiCoachViewModel,
                settingsViewModel = settingsViewModel,
                onSignOut = {
                    signOutUser(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Cast5StudioHome(
    studioViewModel: StudioViewModel,
    channelsViewModel: ChannelsViewModel,
    aiCoachViewModel: AiCoachViewModel,
    settingsViewModel: SettingsViewModel,
    onSignOut: () -> Unit
) {
    val language by studioViewModel.languageFlow.collectAsStateWithLifecycle()
    val linkedChannelCount by studioViewModel.linkedChannelCountFlow.collectAsStateWithLifecycle()
    val activeUploadCount by studioViewModel.activeUploadCountFlow.collectAsStateWithLifecycle()
    val text = remember(language) { StudioText(language) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_UPLOAD
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingReportTarget by remember { mutableStateOf<PendingAiReportTarget?>(null) }

    SnackbarEventRelay(
        studioViewModel = studioViewModel,
        channelsViewModel = channelsViewModel,
        settingsViewModel = settingsViewModel,
        snackbarHostState = snackbarHostState
    )

    val navItems = remember(text, linkedChannelCount, activeUploadCount) {
        listOf(
            StudioNavItem(
                route = ROUTE_UPLOAD,
                label = text.tabUpload,
                selectedIcon = Icons.Filled.CloudUpload,
                unselectedIcon = Icons.Outlined.CloudUpload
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

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(10.dp)
                            ) {}
                            Text(
                                text = text.appTitle,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.padding(end = 6.dp)
                        ) {
                            Text(
                                text = "$linkedChannelCount/5 CH",
                                style = MonoMetricStyle,
                                color = if (linkedChannelCount == 5) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            onClick = studioViewModel::toggleLanguage,
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("language_toggle_button")
                        ) {
                            Text(
                                text = if (language == AppLanguage.HINDI) "हिं / EN" else "EN / हिं",
                                style = MonoMetricStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = { navigateTo(ROUTE_SETTINGS) },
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
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = text.signOutLabel,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!isWide && currentRoute != ROUTE_SETTINGS) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    NavItemIcon(item = item, selected = selected)
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (isWide && currentRoute != ROUTE_SETTINGS) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.size(12.dp))
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { NavItemIcon(item = item, selected = selected) },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_rail_${item.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_UPLOAD
                    ) {
                        composable(ROUTE_UPLOAD) {
                            val state by studioViewModel.uiState.collectAsStateWithLifecycle()
                            UploadHubScreen(
                                state = state,
                                text = text,
                                onVideoPicked = studioViewModel::onVideoPicked,
                                onThumbnailPicked = studioViewModel::onThumbnailPicked,
                                onClearThumbnail = studioViewModel::clearThumbnail,
                                onTitleChange = studioViewModel::updateTitle,
                                onDescriptionChange = studioViewModel::updateDescription,
                                onTagsChange = studioViewModel::updateTags,
                                onPrivacyChange = studioViewModel::updatePrivacy,
                                onScheduledAtChange = studioViewModel::updateScheduledAt,
                                onCategoryChange = studioViewModel::updateCategory,
                                onMadeForKidsChange = studioViewModel::updateMadeForKids,
                                onToggleChannel = channelsViewModel::toggleChannelUpload,
                                onOpenSlotLink = channelsViewModel::openConnectSlot,
                                onNavigateToChannels = { navigateTo(ROUTE_CHANNELS) },
                                onRunPreFlightCheck = studioViewModel::runPreFlightCheck,
                                onApplyAiSuggestions = studioViewModel::applyAiSuggestions,
                                onReportPreFlight = { excerpt ->
                                    settingsViewModel.clearReportError()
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
                        composable(ROUTE_CHANNELS) {
                            val channelsState by channelsViewModel.uiState.collectAsStateWithLifecycle()
                            ChannelsScreen(
                                state = channelsState,
                                text = text,
                                onOpenSlotLink = channelsViewModel::openConnectSlot,
                                onRefreshMetadata = channelsViewModel::refreshChannelMetadata,
                                onToggleChannel = channelsViewModel::toggleChannelUpload,
                                onRemoveChannel = channelsViewModel::disconnectChannel
                            )
                        }
                        composable(ROUTE_QUEUE) {
                            val batches by studioViewModel.batchesFlow.collectAsStateWithLifecycle()
                            QueueScreen(
                                batches = batches,
                                text = text,
                                onRetryTask = studioViewModel::retryTask,
                                onDeleteBatch = studioViewModel::deleteBatch,
                                onClearCompleted = studioViewModel::clearCompletedBatches
                            )
                        }
                        composable(ROUTE_COACH) {
                            val coachState by aiCoachViewModel.uiState.collectAsStateWithLifecycle()
                            AiCoachScreen(
                                state = coachState,
                                text = text,
                                onSelectRole = aiCoachViewModel::selectRole,
                                onInputChange = aiCoachViewModel::updateInput,
                                onSendMessage = aiCoachViewModel::sendMessage,
                                onClearChat = aiCoachViewModel::clearChat,
                                onReportMessage = { excerpt ->
                                    settingsViewModel.clearReportError()
                                    pendingReportTarget = PendingAiReportTarget(
                                        source = "ai_coach",
                                        contentExcerpt = excerpt
                                    )
                                }
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                state = settingsState,
                                text = text,
                                onBack = { navController.popBackStack() },
                                onToggleLanguage = studioViewModel::toggleLanguage,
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
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    ChannelConnectSheetHost(
        channelsViewModel = channelsViewModel,
        text = text
    )

    val reportTarget = pendingReportTarget
    if (reportTarget != null) {
        ReportContentDialogHost(
            reportTarget = reportTarget,
            settingsViewModel = settingsViewModel,
            text = text,
            onClearTarget = { pendingReportTarget = null }
        )
    }
}

@Composable
private fun SnackbarEventRelay(
    studioViewModel: StudioViewModel,
    channelsViewModel: ChannelsViewModel,
    settingsViewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState
) {
    val studioMsgFlow = remember(studioViewModel) {
        studioViewModel.uiState.map { it.snackbarMessage }.distinctUntilChanged()
    }
    val channelMsgFlow = remember(channelsViewModel) {
        channelsViewModel.uiState.map { it.statusMessage }.distinctUntilChanged()
    }
    val settingsMsgFlow = remember(settingsViewModel) {
        settingsViewModel.uiState.map { it.snackbarMessage }.distinctUntilChanged()
    }

    val studioMsg by studioMsgFlow.collectAsStateWithLifecycle(initialValue = null)
    val channelMsg by channelMsgFlow.collectAsStateWithLifecycle(initialValue = null)
    val settingsMsg by settingsMsgFlow.collectAsStateWithLifecycle(initialValue = null)

    LaunchedEffect(studioMsg) {
        val msg = studioMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(channelMsg) {
        val msg = channelMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            channelsViewModel.clearStatusMessage()
        }
    }

    LaunchedEffect(settingsMsg) {
        val msg = settingsMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            settingsViewModel.clearSnackbar()
        }
    }
}

@Composable
private fun ChannelConnectSheetHost(
    channelsViewModel: ChannelsViewModel,
    text: StudioText
) {
    val sheetStateFlow = remember(channelsViewModel) {
        channelsViewModel.uiState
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
            onDismiss = channelsViewModel::closeConnectSlot,
            onSetVerifying = channelsViewModel::setVerifyingConnection,
            onError = channelsViewModel::setConnectError,
            onTokenObtained = channelsViewModel::linkChannelWithToken
        )
    }
}

@Composable
private fun ReportContentDialogHost(
    reportTarget: PendingAiReportTarget,
    settingsViewModel: SettingsViewModel,
    text: StudioText,
    onClearTarget: () -> Unit
) {
    val reportUiFlow = remember(settingsViewModel) {
        settingsViewModel.uiState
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
            settingsViewModel.clearReportError()
            onClearTarget()
        },
        onSubmit = { reason, details ->
            settingsViewModel.submitAiReport(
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
