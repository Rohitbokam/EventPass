package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppBottomNav
import com.example.ui.screens.AttendeePassScreen
import com.example.ui.screens.CreateEventScreen
import com.example.ui.screens.EventDetailsScreen
import com.example.ui.screens.EventsListScreen
import com.example.ui.screens.GoogleSignInScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VerifyScannerScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.EventViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: EventViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            MyApplicationTheme {
                val currentUser by viewModel.currentUser.collectAsState()

                Crossfade(
                    targetState = currentUser,
                    animationSpec = tween(350, easing = FastOutSlowInEasing),
                    label = "AuthCrossfade"
                ) { user ->
                    if (user == null) {
                        GoogleSignInScreen(
                            onSignInSuccess = {
                                // Auto synced and updated via StateFlow in GoogleAuthManager
                            }
                        )
                    } else {
                        EventPassApp(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.dataString ?: intent?.data?.toString()
        if (!data.isNullOrBlank()) {
            val authManager = com.example.util.GoogleAuthManager.getInstance(this)
            if (authManager.isSignInWithEmailLink(data)) {
                authManager.completeSignInWithEmailLink(data) { success, user, _ ->
                    if (success) {
                        android.widget.Toast.makeText(this, "Signed in as ${user?.email}", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                viewModel.handleIncomingPassUrlOrToken(data)
            }
        }
    }
}

@Composable
fun EventPassApp(viewModel: EventViewModel = viewModel()) {
    val events by viewModel.events.collectAsState()
    val currentScreen by viewModel.currentScreen.collectAsState()
    val createEventState by viewModel.createEventState.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val verificationUiState by viewModel.verificationUiState.collectAsState()
    val torchEnabled by viewModel.torchEnabled.collectAsState()
    val continuousScan by viewModel.continuousScan.collectAsState()
    val recentVerifications by viewModel.recentVerifications.collectAsState()
    val autoSendSms by viewModel.autoSendSms.collectAsState()
    val autoSendEmail by viewModel.autoSendEmail.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val driveSyncStatus by viewModel.driveSyncStatus.collectAsState()

    val showBottomBar = currentScreen is AppScreen.EventsList ||
            currentScreen is AppScreen.VerifyScanner ||
            currentScreen is AppScreen.Settings

    // Handle system back navigation gracefully
    BackHandler(enabled = currentScreen !is AppScreen.EventsList) {
        when (val screen = currentScreen) {
            is AppScreen.CreateEvent -> {
                if (createEventState.currentStep > 0) {
                    viewModel.goToStep(createEventState.currentStep - 1)
                } else {
                    if (createEventState.editingDraftId != null) {
                        viewModel.saveCurrentStateAsDraft()
                        viewModel.setSelectedTab(com.example.ui.viewmodel.EventTabFilter.DRAFTS)
                    } else {
                        viewModel.saveCurrentStateAsDraft()
                    }
                    viewModel.navigateTo(AppScreen.EventsList)
                }
            }
            is AppScreen.EventDetails -> {
                viewModel.navigateTo(AppScreen.EventsList)
            }
            is AppScreen.PassView -> {
                viewModel.navigateTo(AppScreen.EventDetails(screen.eventId))
            }
            is AppScreen.VerifyScanner -> {
                viewModel.navigateTo(AppScreen.EventsList)
            }
            is AppScreen.Settings -> {
                viewModel.navigateTo(AppScreen.EventsList)
            }
            is AppScreen.EventsList -> {
                // Let system handle default back
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = PureWhite,
        bottomBar = {
            if (showBottomBar) {
                AppBottomNav(
                    currentScreen = currentScreen,
                    onNavigate = { screen -> viewModel.navigateTo(screen) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    val initialDepth = getScreenDepth(initialState)
                    val targetDepth = getScreenDepth(targetState)

                    if (targetDepth > initialDepth) {
                        // Forward push navigation (slide from right + fade)
                        (slideInHorizontally(
                            initialOffsetX = { fullWidth -> (fullWidth * 0.95f).toInt() },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(220)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { fullWidth -> (-fullWidth * 0.25f).toInt() },
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(180))
                        )
                    } else if (targetDepth < initialDepth) {
                        // Backward pop navigation (slide out to right + reveal)
                        (slideInHorizontally(
                            initialOffsetX = { fullWidth -> (-fullWidth * 0.25f).toInt() },
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween(220)))
                        .togetherWith(
                            slideOutHorizontally(
                                targetOffsetX = { fullWidth -> (fullWidth * 0.95f).toInt() },
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeOut(animationSpec = tween(180))
                        )
                    } else {
                        // Tab / Peer transition (smooth scale crossfade)
                        (fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                         scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            fadeOut(animationSpec = tween(160, easing = FastOutLinearInEasing)) +
                            scaleOut(targetScale = 1.02f, animationSpec = tween(160, easing = FastOutLinearInEasing))
                        )
                    }
                },
                label = "ScreenTransition"
            ) { screen ->
                when (screen) {
                    is AppScreen.EventsList -> {
                        EventsListScreen(
                            events = events,
                            selectedTab = selectedTab,
                            currentUser = currentUser,
                            onTabChange = { tab -> viewModel.setSelectedTab(tab) },
                            onCreateEventClick = {
                                viewModel.resetCreateEventState()
                                viewModel.navigateTo(AppScreen.CreateEvent)
                            },
                            onVerifyClick = {
                                viewModel.navigateTo(AppScreen.VerifyScanner)
                            },
                            onEventClick = { eventId ->
                                viewModel.navigateTo(AppScreen.EventDetails(eventId))
                            },
                            onDraftClick = { draftId ->
                                viewModel.loadDraft(draftId)
                            },
                            onDeleteEvent = { event ->
                                viewModel.deleteEvent(event)
                            },
                            onPopulateSampleData = {
                                viewModel.populateSampleEvents()
                            }
                        )
                    }

                    is AppScreen.CreateEvent -> {
                        CreateEventScreen(
                            state = createEventState,
                            onBackClick = {
                                if (createEventState.currentStep > 0) {
                                    viewModel.goToStep(createEventState.currentStep - 1)
                                } else {
                                    viewModel.navigateTo(AppScreen.EventsList)
                                }
                            },
                            onSaveDraftAndExit = {
                                viewModel.saveCurrentStateAsDraft()
                                viewModel.setSelectedTab(com.example.ui.viewmodel.EventTabFilter.DRAFTS)
                                viewModel.navigateTo(AppScreen.EventsList)
                            },
                            onDiscardAndExit = {
                                viewModel.navigateTo(AppScreen.EventsList)
                            },
                            onDeleteDraft = { draftId ->
                                viewModel.deleteDraft(draftId)
                                viewModel.setSelectedTab(com.example.ui.viewmodel.EventTabFilter.DRAFTS)
                                viewModel.navigateTo(AppScreen.EventsList)
                            },
                            onImportGuests = { guests, replace ->
                                viewModel.importGuestList(guests, replace)
                            },
                            onSyncGoogleForms = { url, onResult ->
                                viewModel.syncGoogleFormResponses(url, onResult)
                            },
                            onUpdateInfo = { title, date, time, venue, desc, photoUri, theme ->
                                viewModel.updateEventInfo(title, date, time, venue, desc, photoUri, theme)
                            },
                            onGoToStep = { step ->
                                viewModel.goToStep(step)
                            },
                            onAddGuestRow = {
                                viewModel.addGuestRow()
                            },
                            onUpdateGuestRow = { id, name, email, phone ->
                                viewModel.updateGuestRow(id, name, email, phone)
                            },
                            onRemoveGuestRow = { id ->
                                viewModel.removeGuestRow(id)
                            },
                            onSubmitAndDispatch = { ctx, onComplete ->
                                viewModel.createAndDispatchEvent(ctx, onComplete)
                            },
                            onEventCreatedSuccessfully = { eventId ->
                                viewModel.navigateTo(AppScreen.EventDetails(eventId))
                            }
                        )
                    }

                    is AppScreen.EventDetails -> {
                        val eventWithGuests = remember(events, screen.eventId) {
                            events.find { it.event.id == screen.eventId }
                        }
                        EventDetailsScreen(
                            eventWithGuests = eventWithGuests,
                            onBackClick = {
                                viewModel.navigateTo(AppScreen.EventsList)
                            },
                            onVerifyScannerClick = {
                                viewModel.navigateTo(AppScreen.VerifyScanner)
                            },
                            onViewPassClick = { guestId, eventId ->
                                viewModel.navigateTo(AppScreen.PassView(guestId, eventId))
                            },
                            onToggleCheckIn = { guestId, currentStatus ->
                                viewModel.toggleGuestCheckIn(guestId, currentStatus)
                            },
                            onToggleLiveStatus = { isLive ->
                                viewModel.toggleEventLive(screen.eventId, isLive)
                            },
                            onDeleteEvent = { event ->
                                viewModel.deleteEvent(event)
                            },
                            onDeleteGuest = { guest ->
                                viewModel.deleteGuest(guest)
                            },
                            onAddSingleGuest = { eventId, name, email, phone, ctx ->
                                viewModel.addSingleGuest(eventId, name, email, phone, ctx)
                            }
                        )
                    }

                    is AppScreen.VerifyScanner -> {
                        VerifyScannerScreen(
                            uiState = verificationUiState,
                            torchEnabled = torchEnabled,
                            continuousScan = continuousScan,
                            recentVerifications = recentVerifications,
                            onBackClick = {
                                viewModel.navigateTo(AppScreen.EventsList)
                            },
                            onQrScanned = { code, ctx ->
                                viewModel.onQrScanned(code, ctx)
                            },
                            onManualCodeSubmit = { code, ctx ->
                                viewModel.manualVerifyCode(code, ctx)
                            },
                            onDismissModal = {
                                viewModel.dismissVerificationModal()
                            },
                            onToggleTorch = { enabled ->
                                viewModel.setTorchEnabled(enabled)
                            },
                            onToggleContinuousScan = { enabled ->
                                viewModel.setContinuousScan(enabled)
                            }
                        )
                    }

                    is AppScreen.PassView -> {
                        val eventWithGuests = remember(events, screen.eventId) {
                            events.find { it.event.id == screen.eventId }
                        }
                        val guest = remember(eventWithGuests, screen.guestId) {
                            eventWithGuests?.guests?.find { it.id == screen.guestId }
                        }
                        AttendeePassScreen(
                            guest = guest,
                            event = eventWithGuests?.event,
                            onBackClick = {
                                viewModel.navigateTo(AppScreen.EventDetails(screen.eventId))
                            }
                        )
                    }

                    is AppScreen.Settings -> {
                        SettingsScreen(
                            currentUser = currentUser,
                            driveSyncStatus = driveSyncStatus,
                            onSyncDriveClick = {
                                viewModel.syncToGoogleDrive()
                            },
                            onSignOutClick = {
                                viewModel.signOut()
                            },
                            autoSendSms = autoSendSms,
                            onToggleAutoSendSms = { enabled ->
                                viewModel.setAutoSendSms(enabled)
                            },
                            autoSendEmail = autoSendEmail,
                            onToggleAutoSendEmail = { enabled ->
                                viewModel.setAutoSendEmail(enabled)
                            },
                            onPopulateSampleData = {
                                viewModel.populateSampleEvents()
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun getScreenDepth(screen: AppScreen): Int = when (screen) {
    is AppScreen.EventsList -> 0
    is AppScreen.VerifyScanner -> 0
    is AppScreen.Settings -> 0
    is AppScreen.CreateEvent -> 1
    is AppScreen.EventDetails -> 1
    is AppScreen.PassView -> 2
}

