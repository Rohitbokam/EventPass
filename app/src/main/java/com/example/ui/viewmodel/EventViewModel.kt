package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.EventEntity
import com.example.data.model.EventWithGuests
import com.example.data.model.GuestTicketEntity
import com.example.data.repository.EventRepository
import com.example.data.repository.VerificationResult
import com.example.util.DispatchHelper
import com.example.util.DriveSyncStatus
import com.example.util.GoogleAuthManager
import com.example.util.GoogleDriveManager
import com.example.util.GoogleUser
import com.example.util.SampleDataGenerator
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class EventTabFilter { ACTIVE, PAST, DRAFTS }

sealed class AppScreen {
    data object EventsList : AppScreen()
    data object CreateEvent : AppScreen()
    data class EventDetails(val eventId: Long) : AppScreen()
    data object VerifyScanner : AppScreen()
    data class PassView(val guestId: Long, val eventId: Long) : AppScreen()
    data object Settings : AppScreen()
}

data class GuestInput(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val email: String = "",
    val phone: String = ""
)

data class CreateEventState(
    val currentStep: Int = 0, // 0: Info, 1: Guests, 2: Dispatch
    val editingDraftId: Long? = null,
    val title: String = "",
    val date: String = "",
    val time: String = "",
    val venue: String = "",
    val description: String = "",
    val photoUri: String? = null,
    val themePresetId: String = "tech_summit",
    val guests: List<GuestInput> = listOf(GuestInput()),
    val isCreating: Boolean = false,
    val dispatchProgress: Float = 0f,
    val dispatchStatusText: String = "",
    val createdEventId: Long? = null
)

sealed class VerificationUiState {
    data object Idle : VerificationUiState()
    data object Scanning : VerificationUiState()
    data class Success(val guest: GuestTicketEntity, val event: EventEntity?, val timestamp: Long) : VerificationUiState()
    data class AlreadyVerified(val guest: GuestTicketEntity, val event: EventEntity?, val timestamp: Long) : VerificationUiState()
    data class EventNotLive(val guest: GuestTicketEntity, val event: EventEntity) : VerificationUiState()
    data class Invalid(val rawCode: String, val message: String) : VerificationUiState()
}

class EventViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: EventRepository
    private val authManager: GoogleAuthManager = GoogleAuthManager.getInstance(application)
    private val driveManager: GoogleDriveManager = GoogleDriveManager.getInstance(application)

    val currentUser: StateFlow<GoogleUser?> = authManager.currentUser
    val driveSyncStatus: StateFlow<DriveSyncStatus> = driveManager.syncStatus

    val events: StateFlow<List<EventWithGuests>>
    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.EventsList)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _createEventState = MutableStateFlow(CreateEventState())
    val createEventState: StateFlow<CreateEventState> = _createEventState.asStateFlow()

    private val _verificationUiState = MutableStateFlow<VerificationUiState>(VerificationUiState.Idle)
    val verificationUiState: StateFlow<VerificationUiState> = _verificationUiState.asStateFlow()

    private val _selectedTab = MutableStateFlow(EventTabFilter.ACTIVE)
    val selectedTab: StateFlow<EventTabFilter> = _selectedTab.asStateFlow()

    private val _autoSendSms = MutableStateFlow(true)
    val autoSendSms: StateFlow<Boolean> = _autoSendSms.asStateFlow()

    private val _autoSendEmail = MutableStateFlow(true)
    val autoSendEmail: StateFlow<Boolean> = _autoSendEmail.asStateFlow()

    private val _autoSendWhatsApp = MutableStateFlow(false)
    val autoSendWhatsApp: StateFlow<Boolean> = _autoSendWhatsApp.asStateFlow()

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    private val _continuousScan = MutableStateFlow(false)
    val continuousScan: StateFlow<Boolean> = _continuousScan.asStateFlow()

    private val _recentVerifications = MutableStateFlow<List<VerificationResult>>(emptyList())
    val recentVerifications: StateFlow<List<VerificationResult>> = _recentVerifications.asStateFlow()

    init {
        val db = AppDatabase.getInstance(application)
        repository = EventRepository(db.eventDao())
        events = repository.allEventsWithGuests.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
        if (screen == AppScreen.VerifyScanner) {
            _verificationUiState.value = VerificationUiState.Idle
        }
    }

    fun setSelectedTab(tab: EventTabFilter) {
        _selectedTab.value = tab
    }

    fun setTorchEnabled(enabled: Boolean) {
        _torchEnabled.value = enabled
    }

    fun setContinuousScan(enabled: Boolean) {
        _continuousScan.value = enabled
    }

    fun setAutoSendSms(enabled: Boolean) {
        _autoSendSms.value = enabled
    }

    fun setAutoSendEmail(enabled: Boolean) {
        _autoSendEmail.value = enabled
    }

    fun setAutoSendWhatsApp(enabled: Boolean) {
        _autoSendWhatsApp.value = enabled
    }

    // --- Create Event Wizard Actions & Drafts ---

    fun resetCreateEventState() {
        _createEventState.value = CreateEventState(
            editingDraftId = null,
            title = "",
            date = "",
            time = "",
            venue = "",
            description = "",
            guests = listOf(GuestInput())
        )
    }

    fun saveCurrentStateAsDraft(onSaved: (Long) -> Unit = {}) {
        val state = _createEventState.value
        // Only save if user has entered at least a title, venue, or guest
        val hasAnyInfo = state.title.isNotBlank() || state.venue.isNotBlank() || state.guests.any { it.name.isNotBlank() }
        if (!hasAnyInfo) {
            onSaved(0L)
            return
        }

        viewModelScope.launch {
            val event = EventEntity(
                id = state.editingDraftId ?: 0,
                title = state.title.ifBlank { "Untitled Draft" },
                date = state.date.ifBlank { "TBD" },
                time = state.time.ifBlank { "TBD" },
                venue = state.venue.ifBlank { "TBD" },
                description = state.description,
                photoUri = state.photoUri,
                themePresetId = state.themePresetId,
                isLive = false,
                isDraft = true
            )
            val guestInputs = state.guests.filter { it.name.isNotBlank() }.map {
                it.name to (it.email to it.phone)
            }
            if (state.editingDraftId != null && state.editingDraftId > 0) {
                repository.updateEvent(event)
                onSaved(state.editingDraftId)
            } else {
                val newId = repository.createEventWithGuests(event, guestInputs)
                _createEventState.value = _createEventState.value.copy(editingDraftId = newId)
                onSaved(newId)
            }
        }
    }

    fun loadDraft(draftEventId: Long) {
        _selectedTab.value = EventTabFilter.DRAFTS
        viewModelScope.launch {
            val event = repository.getEventById(draftEventId) ?: return@launch
            val guests = repository.getGuestsListForEvent(draftEventId)
            val guestInputs = if (guests.isNotEmpty()) {
                guests.map { GuestInput(id = it.id.toString(), name = it.guestName, email = it.email, phone = it.phone) }
            } else {
                listOf(GuestInput())
            }
            _createEventState.value = CreateEventState(
                currentStep = 0,
                editingDraftId = draftEventId,
                title = if (event.title == "Untitled Draft") "" else event.title,
                date = if (event.date == "TBD") "" else event.date,
                time = if (event.time == "TBD") "" else event.time,
                venue = if (event.venue == "TBD") "" else event.venue,
                description = event.description,
                photoUri = event.photoUri,
                themePresetId = event.themePresetId,
                guests = guestInputs
            )
            _currentScreen.value = AppScreen.CreateEvent
        }
    }

    fun updateEventInfo(
        title: String,
        date: String,
        time: String,
        venue: String,
        description: String,
        photoUri: String?,
        themePresetId: String
    ) {
        _createEventState.value = _createEventState.value.copy(
            title = title,
            date = date,
            time = time,
            venue = venue,
            description = description,
            photoUri = photoUri,
            themePresetId = themePresetId
        )
    }

    fun goToStep(step: Int) {
        _createEventState.value = _createEventState.value.copy(currentStep = step)
    }

    fun addGuestRow() {
        val currentGuests = _createEventState.value.guests.toMutableList()
        currentGuests.add(GuestInput())
        _createEventState.value = _createEventState.value.copy(guests = currentGuests)
    }

    fun importGuestList(newGuests: List<GuestInput>, replace: Boolean = false) {
        if (newGuests.isEmpty()) return
        val currentGuests = if (replace) {
            newGuests
        } else {
            val nonBlankCurrent = _createEventState.value.guests.filter { it.name.isNotBlank() }
            nonBlankCurrent + newGuests
        }
        _createEventState.value = _createEventState.value.copy(
            guests = if (currentGuests.isEmpty()) listOf(GuestInput()) else currentGuests
        )
    }

    fun updateGuestRow(id: String, name: String, email: String, phone: String) {
        val updated = _createEventState.value.guests.map {
            if (it.id == id) it.copy(name = name, email = email, phone = phone) else it
        }
        _createEventState.value = _createEventState.value.copy(guests = updated)
    }

    fun removeGuestRow(id: String) {
        val currentGuests = _createEventState.value.guests.filterNot { it.id == id }
        val finalGuests = if (currentGuests.isEmpty()) listOf(GuestInput()) else currentGuests
        _createEventState.value = _createEventState.value.copy(guests = finalGuests)
    }

    fun syncGoogleFormResponses(
        url: String,
        onResult: (Boolean, Int, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = com.example.util.GoogleFormHelper.fetchGoogleFormResponses(url)
            result.fold(
                onSuccess = { parseResult ->
                    if (parseResult.guests.isEmpty()) {
                        onResult(false, 0, "No guest rows found in the provided Google Sheet.")
                    } else {
                        importGuestList(parseResult.guests, replace = false)
                        onResult(
                            true,
                            parseResult.guests.size,
                            "Successfully imported ${parseResult.guests.size} guests from Google Forms/Sheets."
                        )
                    }
                },
                onFailure = { error ->
                    onResult(false, 0, error.message ?: "Failed to sync Google Form responses.")
                }
            )
        }
    }

    fun createAndDispatchEvent(context: Context, onComplete: (Long) -> Unit) {
        val state = _createEventState.value
        val validGuests = state.guests.filter { it.name.isNotBlank() }

        if (state.title.isBlank() || validGuests.isEmpty()) {
            return
        }

        _createEventState.value = state.copy(
            isCreating = true,
            dispatchStatusText = "Saving event and generating unique single-use QR passes..."
        )

        viewModelScope.launch {
            val event = EventEntity(
                title = state.title.trim(),
                date = state.date.trim().ifBlank { "TBD" },
                time = state.time.trim().ifBlank { "TBD" },
                venue = state.venue.trim().ifBlank { "Main Venue" },
                description = state.description.trim(),
                photoUri = state.photoUri,
                themePresetId = state.themePresetId
            )

            val guestInputs = validGuests.map {
                it.name to (it.email to it.phone)
            }

            // If we were editing an existing draft, delete old draft record first
            if (state.editingDraftId != null && state.editingDraftId > 0) {
                val oldDraft = repository.getEventById(state.editingDraftId)
                if (oldDraft != null) {
                    repository.deleteEvent(oldDraft)
                }
            }

            val eventId = repository.createEventWithGuests(event, guestInputs)
            val savedEvent = event.copy(id = eventId)

            withContext(Dispatchers.Main) {
                _createEventState.value = _createEventState.value.copy(
                    dispatchStatusText = "Dispatching automated SMS and Email passes...",
                    dispatchProgress = 0.5f,
                    createdEventId = eventId
                )
            }

            // Fetch newly inserted guests from database
            val dbGuests = repository.getGuestsListForEvent(eventId)

            // 1. Automated SMS Delivery (only for guests who entered phone number)
            if (_autoSendSms.value) {
                val phoneGuests = dbGuests.filter { it.phone.isNotBlank() }
                phoneGuests.forEachIndexed { index, guest ->
                    val cleanPhone = DispatchHelper.cleanPhoneNumber(guest.phone)
                    if (cleanPhone.length >= 7) {
                        withContext(Dispatchers.Main) {
                            _createEventState.value = _createEventState.value.copy(
                                dispatchStatusText = "Sending SMS pass ${index + 1} of ${phoneGuests.size} (${guest.guestName})...",
                                dispatchProgress = 0.5f + (0.45f * (index + 1) / phoneGuests.size)
                            )
                        }
                        val message = DispatchHelper.formatSmsInvitationMessage(
                            guestName = guest.guestName,
                            event = savedEvent,
                            qrToken = guest.qrToken
                        )
                        val sent = DispatchHelper.sendSmsDirect(context, cleanPhone, message)
                        if (sent) {
                            repository.markSmsSent(guest.id)
                        }
                        // Pacing delay (400ms) between consecutive SMS sends to avoid carrier / radio buffer throttling
                        if (index < phoneGuests.size - 1) {
                            delay(400)
                        }
                    }
                }
            }

            // WhatsApp automated delivery is disabled per user request

            // 3. Automated Email Delivery (strictly each individual guest's own pass only)
            val emailGuests = dbGuests.filter { it.email.isNotBlank() }
            if (_autoSendEmail.value && emailGuests.isNotEmpty()) {
                emailGuests.forEach { guest ->
                    repository.markEmailSent(guest.id)
                    withContext(Dispatchers.Main) {
                        dispatchGuestEmail(guest, savedEvent, context)
                    }
                }
            }

            withContext(Dispatchers.Main) {
                _createEventState.value = _createEventState.value.copy(
                    isCreating = false,
                    dispatchProgress = 1f,
                    dispatchStatusText = "All passes created and invitations dispatched!"
                )
                triggerAutoDriveSync()
                onComplete(eventId)
            }
        }
    }

    // --- Verify / Scan Actions ---

    fun onQrScanned(rawToken: String, context: Context) {
        if (_verificationUiState.value is VerificationUiState.Scanning) return
        _verificationUiState.value = VerificationUiState.Scanning

        viewModelScope.launch {
            val result = repository.verifyTicket(rawToken)
            val updatedRecent = listOf(result) + _recentVerifications.value.take(15)
            _recentVerifications.value = updatedRecent

            when (result) {
                is VerificationResult.Success -> {
                    DispatchHelper.triggerHapticFeedback(context, isSuccess = true)
                    _verificationUiState.value = VerificationUiState.Success(
                        guest = result.guest,
                        event = result.event,
                        timestamp = result.verifiedTime
                    )
                }
                is VerificationResult.AlreadyVerified -> {
                    DispatchHelper.triggerHapticFeedback(context, isSuccess = false)
                    _verificationUiState.value = VerificationUiState.AlreadyVerified(
                        guest = result.guest,
                        event = result.event,
                        timestamp = result.originalVerifiedTime
                    )
                }
                is VerificationResult.EventNotLive -> {
                    DispatchHelper.triggerHapticFeedback(context, isSuccess = false)
                    _verificationUiState.value = VerificationUiState.EventNotLive(
                        guest = result.guest,
                        event = result.event
                    )
                }
                is VerificationResult.InvalidTicket -> {
                    DispatchHelper.triggerHapticFeedback(context, isSuccess = false)
                    _verificationUiState.value = VerificationUiState.Invalid(
                        rawCode = result.rawToken,
                        message = result.message
                    )
                }
            }
        }
    }

    fun dismissVerificationModal() {
        _verificationUiState.value = VerificationUiState.Idle
    }

    fun manualVerifyCode(code: String, context: Context) {
        if (code.isNotBlank()) {
            onQrScanned(code, context)
        }
    }

    fun toggleGuestCheckIn(guestId: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            repository.toggleManualVerification(guestId, !currentStatus)
        }
    }

    fun toggleEventLive(eventId: Long, isLive: Boolean) {
        viewModelScope.launch {
            repository.toggleEventLiveStatus(eventId, isLive)
        }
    }

    fun handleIncomingPassUrlOrToken(tokenOrUrl: String) {
        viewModelScope.launch {
            val match = repository.getGuestWithEventByToken(tokenOrUrl)
            if (match != null) {
                _currentScreen.value = AppScreen.PassView(guestId = match.guest.id, eventId = match.guest.eventId)
            }
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            repository.deleteEvent(event)
            if (event.isDraft) {
                _selectedTab.value = EventTabFilter.DRAFTS
            }
            if (_currentScreen.value is AppScreen.EventDetails || _currentScreen.value is AppScreen.CreateEvent) {
                _currentScreen.value = AppScreen.EventsList
            }
        }
    }

    fun deleteDraft(draftId: Long) {
        viewModelScope.launch {
            val draft = repository.getEventById(draftId)
            if (draft != null) {
                repository.deleteEvent(draft)
            }
            _selectedTab.value = EventTabFilter.DRAFTS
            if (_currentScreen.value is AppScreen.CreateEvent) {
                resetCreateEventState()
                _currentScreen.value = AppScreen.EventsList
            }
        }
    }

    fun deleteGuest(guest: GuestTicketEntity) {
        viewModelScope.launch {
            repository.deleteGuest(guest)
        }
    }

    fun addSingleGuest(eventId: Long, name: String, email: String, phone: String, context: Context) {
        viewModelScope.launch {
            val newGuest = repository.addGuestToEvent(eventId, name, email, phone)
            val event = events.value.find { it.event.id == eventId }?.event ?: repository.getEventById(eventId)
            if (event != null) {
                if (phone.isNotBlank() && _autoSendSms.value) {
                    val cleanPhone = DispatchHelper.cleanPhoneNumber(phone)
                    val msg = DispatchHelper.formatSmsInvitationMessage(name, event, newGuest.qrToken)
                    val sent = DispatchHelper.sendSmsDirect(context, cleanPhone, msg)
                    if (sent) {
                        repository.markSmsSent(newGuest.id)
                    } else {
                        DispatchHelper.launchSmsApp(context, cleanPhone.ifBlank { phone }, msg)
                    }
                }
                if (email.isNotBlank() && _autoSendEmail.value) {
                    dispatchGuestEmail(newGuest, event, context)
                }
            }
        }
    }

    fun dispatchGuestSms(guest: GuestTicketEntity, event: EventEntity, context: Context) {
        val cleanPhone = DispatchHelper.cleanPhoneNumber(guest.phone)
        val message = DispatchHelper.formatSmsInvitationMessage(guest.guestName, event, guest.qrToken)
        val sentDirect = DispatchHelper.sendSmsDirect(context, cleanPhone, message)
        if (sentDirect) {
            viewModelScope.launch {
                repository.markSmsSent(guest.id)
            }
            Toast.makeText(context, "SMS pass sent to ${guest.guestName}", Toast.LENGTH_SHORT).show()
        } else {
            DispatchHelper.launchSmsApp(context, cleanPhone.ifBlank { guest.phone }, message)
            viewModelScope.launch {
                repository.markSmsSent(guest.id)
            }
        }
    }

    fun dispatchGuestEmail(guest: GuestTicketEntity, event: EventEntity, context: Context) {
        val subject = DispatchHelper.formatEmailSubject(event, guest.guestName)
        val body = DispatchHelper.formatEmailBody(guest.guestName, event, guest.qrToken)
        DispatchHelper.launchEmailApp(context, guest.email, subject, body)
        viewModelScope.launch {
            repository.markEmailSent(guest.id)
        }
    }

    @Deprecated("WhatsApp integration disabled by user preference")
    fun dispatchGuestWhatsApp(guest: GuestTicketEntity, event: EventEntity, context: Context) {
        // WhatsApp disabled - fallback to share
        DispatchHelper.shareTicketPass(context, guest, event)
    }

    @Deprecated("WhatsApp integration disabled by user preference")
    fun dispatchAllEventWhatsApp(eventId: Long, context: Context) {
        // WhatsApp disabled
    }

    fun dispatchAllEventSms(eventId: Long, context: Context) {
        viewModelScope.launch {
            val event = repository.getEventById(eventId) ?: return@launch
            val guestList = repository.getGuestsListForEvent(eventId)
            val phoneGuests = guestList.filter { it.phone.isNotBlank() }
            if (phoneGuests.isEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "No attendees with phone numbers found", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            var sentCount = 0
            phoneGuests.forEachIndexed { index, guest ->
                val cleanPhone = DispatchHelper.cleanPhoneNumber(guest.phone)
                if (cleanPhone.length >= 7) {
                    val msg = DispatchHelper.formatSmsInvitationMessage(guest.guestName, event, guest.qrToken)
                    val sent = DispatchHelper.sendSmsDirect(context, cleanPhone, msg)
                    if (sent) {
                        repository.markSmsSent(guest.id)
                        sentCount++
                    }
                    if (index < phoneGuests.size - 1) {
                        delay(400)
                    }
                }
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    "SMS dispatched to $sentCount of ${phoneGuests.size} attendees",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun dispatchAllEventEmail(eventId: Long, context: Context) {
        viewModelScope.launch {
            val event = repository.getEventById(eventId) ?: return@launch
            val guestList = repository.getGuestsListForEvent(eventId)
            val emailGuests = guestList.filter { it.email.isNotBlank() }
            emailGuests.forEach { guest ->
                repository.markEmailSent(guest.id)
                withContext(Dispatchers.Main) {
                    dispatchGuestEmail(guest, event, context)
                }
            }
        }
    }

    fun populateSampleEvents() {
        viewModelScope.launch {
            SampleDataGenerator.populateDemoDataIfEmpty(repository)
            triggerAutoDriveSync()
        }
    }

    fun syncToGoogleDrive(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val allData = repository.allEventsWithGuests.stateIn(viewModelScope).value.ifEmpty { events.value }
            driveManager.syncAllDataToDrive(allData, onComplete)
        }
    }

    fun triggerAutoDriveSync() {
        viewModelScope.launch {
            if (authManager.isSignedIn) {
                val currentData = events.value
                if (currentData.isNotEmpty()) {
                    driveManager.syncAllDataToDrive(currentData)
                }
            }
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        authManager.signOut {
            _currentScreen.value = AppScreen.EventsList
            onComplete()
        }
    }
}
