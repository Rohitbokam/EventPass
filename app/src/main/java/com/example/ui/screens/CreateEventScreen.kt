package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.AppTopBar
import com.example.ui.components.bounceClick
import com.example.ui.components.springPress
import com.example.ui.theme.AlertRed
import com.example.ui.theme.EditorialBlack
import com.example.ui.theme.EditorialGray100
import com.example.ui.theme.EditorialGray200
import com.example.ui.theme.EditorialGray300
import com.example.ui.theme.EditorialGray400
import com.example.ui.theme.EditorialGray50
import com.example.ui.theme.EditorialGray500
import com.example.ui.theme.EditorialGray600
import com.example.ui.theme.EditorialGray700
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.CreateEventState
import com.example.ui.viewmodel.GuestInput
import com.example.util.DispatchHelper
import com.example.util.EventPresets
import com.example.util.GoogleFormHelper
import com.example.util.SpreadsheetParseResult
import com.example.util.SpreadsheetParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.roundToInt

@Composable
fun CreateEventScreen(
    state: CreateEventState,
    onBackClick: () -> Unit,
    onSaveDraftAndExit: () -> Unit = {},
    onDiscardAndExit: () -> Unit = {},
    onDeleteDraft: (Long) -> Unit = {},
    onUpdateInfo: (title: String, date: String, time: String, venue: String, desc: String, photoUri: String?, themePresetId: String) -> Unit,
    onGoToStep: (Int) -> Unit,
    onAddGuestRow: () -> Unit,
    onImportGuests: (List<GuestInput>, Boolean) -> Unit = { _, _ -> },
    onSyncGoogleForms: (String, (Boolean, Int, String) -> Unit) -> Unit = { _, _ -> },
    onUpdateGuestRow: (id: String, name: String, email: String, phone: String) -> Unit,
    onRemoveGuestRow: (id: String) -> Unit,
    onSubmitAndDispatch: (android.content.Context, (Long) -> Unit) -> Unit,
    onEventCreatedSuccessfully: (Long) -> Unit
) {
    val context = LocalContext.current
    var showDeleteDraftDialog by remember { mutableStateOf(false) }
    var showSaveDraftConfirmDialog by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onSubmitAndDispatch(context) { eventId ->
            onEventCreatedSuccessfully(eventId)
        }
    }

    val hasEnteredAnyData = state.title.isNotBlank() ||
            state.venue.isNotBlank() ||
            state.description.isNotBlank() ||
            state.guests.any { it.name.isNotBlank() || it.phone.isNotBlank() || it.email.isNotBlank() }

    val handleBackPress = {
        if (state.currentStep > 0) {
            onGoToStep(state.currentStep - 1)
        } else {
            if (hasEnteredAnyData) {
                showSaveDraftConfirmDialog = true
            } else {
                onDiscardAndExit()
            }
        }
    }

    BackHandler {
        handleBackPress()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = when (state.currentStep) {
                    0 -> "Event Details"
                    1 -> "Add Guests"
                    else -> "Review & Dispatch"
                },
                onBackClick = {
                    handleBackPress()
                },
                actions = {
                    if (state.editingDraftId != null) {
                        TextButton(
                            onClick = { showDeleteDraftDialog = true },
                            modifier = Modifier.testTag("delete_draft_top_button")
                        ) {
                            Text(
                                text = "Delete",
                                color = AlertRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            )
        },
        containerColor = PureWhite
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PureWhite)
        ) {
            // Step Progress Indicator
            StepProgressBar(
                currentStep = state.currentStep,
                totalSteps = 3
            )

            // Step Content
            when (state.currentStep) {
                0 -> Step1EventDetails(
                    state = state,
                    onNext = { title, date, time, venue, desc, photoUri, theme ->
                        onUpdateInfo(title, date, time, venue, desc, photoUri, theme)
                        onGoToStep(1)
                    }
                )
                1 -> Step2GuestsInput(
                    guests = state.guests,
                    eventTitle = state.title,
                    eventDate = state.date,
                    eventVenue = state.venue,
                    onAddGuest = onAddGuestRow,
                    onImportGuests = onImportGuests,
                    onSyncGoogleForms = onSyncGoogleForms,
                    onUpdateGuest = onUpdateGuestRow,
                    onRemoveGuest = onRemoveGuestRow,
                    onNext = { onGoToStep(2) },
                    onPrev = { onGoToStep(0) }
                )
                2 -> Step3ReviewAndDispatch(
                    state = state,
                    isCreating = state.isCreating,
                    dispatchProgress = state.dispatchProgress,
                    statusText = state.dispatchStatusText,
                    onDispatch = {
                        val hasPhoneGuests = state.guests.any { it.phone.isNotBlank() }
                        val hasSmsPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.SEND_SMS
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                        if (hasPhoneGuests && !hasSmsPermission) {
                            smsPermissionLauncher.launch(android.Manifest.permission.SEND_SMS)
                        } else {
                            onSubmitAndDispatch(context) { eventId ->
                                onEventCreatedSuccessfully(eventId)
                            }
                        }
                    },
                    onPrev = { onGoToStep(1) }
                )
            }
        }

        // Save in Drafts Prompt Dialog
        if (showSaveDraftConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showSaveDraftConfirmDialog = false },
                shape = RoundedCornerShape(24.dp),
                containerColor = PureWhite,
                title = {
                    Text(
                        text = "Save in Drafts?",
                        fontWeight = FontWeight.SemiBold,
                        color = EditorialBlack,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "You have entered details for this event. Would you like to save everything in Drafts and continue where you left off?",
                        fontSize = 14.sp,
                        color = EditorialGray700,
                        lineHeight = 20.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSaveDraftConfirmDialog = false
                            onSaveDraftAndExit()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EditorialBlack,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier.testTag("save_draft_confirm_button")
                    ) {
                        Text("Save in Drafts", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                showSaveDraftConfirmDialog = false
                                onDiscardAndExit()
                            },
                            modifier = Modifier.testTag("discard_draft_button")
                        ) {
                            Text("Discard", color = AlertRed, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                        TextButton(
                            onClick = { showSaveDraftConfirmDialog = false }
                        ) {
                            Text("Keep Editing", color = EditorialGray500, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                    }
                }
            )
        }

        // Delete Draft Dialog
        if (showDeleteDraftDialog && state.editingDraftId != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDraftDialog = false },
                shape = RoundedCornerShape(28.dp),
                containerColor = PureWhite,
                title = {
                    Text(
                        text = "Delete Draft?",
                        fontWeight = FontWeight.Medium,
                        color = EditorialBlack,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "Are you sure you want to delete this draft? All details will be lost permanently.",
                        fontSize = 14.sp,
                        color = EditorialGray700
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteDraftDialog = false
                            onDeleteDraft(state.editingDraftId)
                        },
                        modifier = Modifier.testTag("confirm_delete_draft_editor_button")
                    ) {
                        Text("Delete", color = AlertRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDraftDialog = false }) {
                        Text("Cancel", color = EditorialBlack, fontWeight = FontWeight.Medium)
                    }
                }
            )
        }
    }
}

@Composable
fun StepProgressBar(
    currentStep: Int,
    totalSteps: Int
) {
    val stepTitles = listOf("DETAILS", "GUESTS", "DISPATCH")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until totalSteps) {
                val isCompleted = i < currentStep
                val isCurrent = i == currentStep

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCompleted -> EditorialBlack
                                    isCurrent -> EditorialBlack
                                    else -> EditorialGray50
                                }
                            )
                            .border(
                                1.dp,
                                if (isCurrent || isCompleted) Color.Transparent else EditorialGray200,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = PureWhite
                            )
                        } else {
                            Text(
                                text = "${i + 1}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) PureWhite else EditorialGray400
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(5.dp))

                    Text(
                        text = stepTitles[i],
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 1.0.sp,
                        color = if (isCurrent) EditorialBlack else EditorialGray400
                    )
                }

                if (i < totalSteps - 1) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .padding(horizontal = 6.dp)
                            .background(if (isCompleted) EditorialBlack else EditorialGray200)
                    )
                }
            }
        }
    }
}

private fun isValidGuestPhone(phone: String): Boolean {
    val clean = phone.trim()
    if (clean.isBlank()) return false
    if (!clean.matches(Regex("^[0-9+()\\-\\s]{7,25}$"))) return false
    return clean.count { it.isDigit() } >= 7
}

private fun isValidGuestEmail(email: String): Boolean {
    val clean = email.trim()
    if (clean.isBlank()) return false
    return android.util.Patterns.EMAIL_ADDRESS.matcher(clean).matches()
}

private fun isGuestRowValid(guest: GuestInput): Boolean {
    val hasName = guest.name.trim().isNotBlank()
    val phoneClean = guest.phone.trim()
    val emailClean = guest.email.trim()

    val isPhoneOk = phoneClean.isBlank() || isValidGuestPhone(phoneClean)
    val isEmailOk = emailClean.isBlank() || isValidGuestEmail(emailClean)
    val hasAtLeastOneValidContact = (phoneClean.isNotBlank() && isValidGuestPhone(phoneClean)) ||
            (emailClean.isNotBlank() && isValidGuestEmail(emailClean))

    return hasName && isPhoneOk && isEmailOk && hasAtLeastOneValidContact
}

@Composable
fun Step1EventDetails(
    state: CreateEventState,
    onNext: (String, String, String, String, String, String?, String) -> Unit
) {
    val currentCal = remember { java.util.Calendar.getInstance() }
    val liveToday = remember { java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).format(currentCal.time) }
    val rawHour = currentCal.get(java.util.Calendar.HOUR_OF_DAY)
    val rawMin = currentCal.get(java.util.Calendar.MINUTE)
    val livePeriod = if (rawHour >= 12) "PM" else "AM"
    val liveHour = when {
        rawHour == 0 -> 12
        rawHour > 12 -> rawHour - 12
        else -> rawHour
    }
    val liveMin = (rawMin / 5) * 5
    val liveDefaultTime = remember { formatEventTimeWindow(liveHour, liveMin, livePeriod, 3) }

    var title by remember { mutableStateOf(state.title) }
    var date by remember { mutableStateOf(state.date.ifBlank { liveToday }) }
    var time by remember { mutableStateOf(state.time.ifBlank { liveDefaultTime }) }
    var venue by remember { mutableStateOf(state.venue) }
    var description by remember { mutableStateOf(state.description) }
    var photoUri by remember { mutableStateOf<String?>(state.photoUri) }
    var selectedThemePresetId by remember { mutableStateOf(state.themePresetId) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }

    val isTitleValid = title.trim().isNotBlank()
    val isDateValid = date.trim().isNotBlank()
    val isTimeValid = time.trim().isNotBlank()
    val isVenueValid = venue.trim().isNotBlank()
    val isStep1Valid = isTitleValid && isDateValid && isTimeValid && isVenueValid

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    if (showDatePickerDialog) {
        CalendarDatePickerDialog(
            currentDate = date,
            onDateSelected = { newDate ->
                date = newDate
                showDatePickerDialog = false
            },
            onDismiss = { showDatePickerDialog = false }
        )
    }

    if (showTimePickerDialog) {
        TimeSelectorDialog(
            currentTime = time,
            onTimeSelected = { newTime ->
                time = newTime
                showTimePickerDialog = false
            },
            onDismiss = { showTimePickerDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Event Information",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = EditorialBlack,
                    fontSize = 22.sp
                )
            )
            Text(
                text = "All event details below are mandatory to generate verified attendee passes.",
                style = MaterialTheme.typography.bodySmall.copy(color = EditorialGray500)
            )
        }

        // Event Name input
        item {
            Text("EVENT NAME *", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input"),
                placeholder = { Text("e.g. Annual Design & Tech Conference", color = EditorialGray400, fontSize = 13.sp) },
                singleLine = true,
                isError = title.isNotBlank() && !isTitleValid,
                supportingText = if (title.isBlank()) {
                    { Text("Mandatory field", color = EditorialGray400, fontSize = 11.sp) }
                } else null,
                shape = RoundedCornerShape(16.dp),
                colors = editorialTextFieldColors()
            )
        }

        // Date and Time inputs (Dual: Manual keyboard entry + Calendar/Clock popup picker)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("DATE *", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_date_input"),
                        trailingIcon = {
                            IconButton(onClick = { showDatePickerDialog = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Event, contentDescription = "Open Calendar", tint = EditorialBlack, modifier = Modifier.size(16.dp))
                            }
                        },
                        placeholder = { Text("Nov 15, 2026", color = EditorialGray400, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = editorialTextFieldColors()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("TIMINGS *", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_time_input"),
                        trailingIcon = {
                            IconButton(onClick = { showTimePickerDialog = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Schedule, contentDescription = "Open Clock", tint = EditorialBlack, modifier = Modifier.size(16.dp))
                            }
                        },
                        placeholder = { Text("06:00 PM", color = EditorialGray400, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = editorialTextFieldColors()
                    )
                }
            }
        }

        // Venue input
        item {
            Text("VENUE / LOCATION *", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = venue,
                onValueChange = { venue = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_venue_input"),
                leadingIcon = {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = EditorialGray400, modifier = Modifier.size(16.dp))
                },
                placeholder = { Text("e.g. Grand Convention Center, Hall 4", color = EditorialGray400, fontSize = 13.sp) },
                singleLine = true,
                isError = venue.isNotBlank() && !isVenueValid,
                supportingText = if (venue.isBlank()) {
                    { Text("Mandatory field", color = EditorialGray400, fontSize = 11.sp) }
                } else null,
                shape = RoundedCornerShape(16.dp),
                colors = editorialTextFieldColors()
            )
        }

        // Event Cover Photo / QR Background
        item {
            Text("EVENT PHOTO (PASS BACKGROUND)", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
            Text(
                "Optional photo featured on attendee admission QR passes.",
                fontSize = 11.sp,
                color = EditorialGray400
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Photo Preview or Picker Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (photoUri != null) {
                            Modifier.background(PureWhite)
                        } else {
                            Modifier.background(EventPresets.getPresetById(selectedThemePresetId).gradient)
                        }
                    )
                    .border(1.dp, EditorialGray100, RoundedCornerShape(20.dp))
                    .clickable { photoPickerLauncher.launch("image/*") }
                    .testTag("event_photo_picker_box"),
                contentAlignment = Alignment.Center
            ) {
                if (photoUri != null) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Selected event cover",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    // Clear button
                    IconButton(
                        onClick = { photoUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            .size(32.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove photo", tint = PureWhite, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EditorialBlack.copy(alpha = 0.8f),
                                contentColor = PureWhite
                            ),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = "SELECT PHOTO",
                                color = PureWhite,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                letterSpacing = 1.0.sp
                            )
                        }
                    }
                }
            }
        }

        // Description input (optional)
        item {
            Text("DESCRIPTION (OPTIONAL)", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_description_input"),
                placeholder = { Text("Add instructions, dress code, parking details...", color = EditorialGray400, fontSize = 13.sp) },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = editorialTextFieldColors()
            )
        }

        // Next Button
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    if (isStep1Valid) {
                        onNext(title.trim(), date.trim(), time.trim(), venue.trim(), description.trim(), photoUri, selectedThemePresetId)
                    }
                },
                enabled = isStep1Valid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .bounceClick(scaleDown = 0.95f) {
                        if (isStep1Valid) {
                            onNext(title.trim(), date.trim(), time.trim(), venue.trim(), description.trim(), photoUri, selectedThemePresetId)
                        }
                    }
                    .testTag("step1_next_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isStep1Valid) EditorialBlack else EditorialGray300,
                    contentColor = PureWhite
                )
            ) {
                Text("CONTINUE TO GUESTS", color = PureWhite, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 1.2.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun Step2GuestsInput(
    guests: List<GuestInput>,
    eventTitle: String = "",
    eventDate: String = "",
    eventVenue: String = "",
    onAddGuest: () -> Unit,
    onImportGuests: (List<GuestInput>, Boolean) -> Unit = { _, _ -> },
    onSyncGoogleForms: (String, (Boolean, Int, String) -> Unit) -> Unit = { _, _ -> },
    onUpdateGuest: (String, String, String, String) -> Unit,
    onRemoveGuest: (String) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var previousGuestCount by remember { mutableStateOf(guests.size) }

    var showGoogleFormDialog by remember { mutableStateOf(false) }
    var showExcelPreviewDialog by remember { mutableStateOf(false) }
    var excelParseResult by remember { mutableStateOf<SpreadsheetParseResult?>(null) }
    var googleFormsUrl by remember { mutableStateOf("") }
    var isSyncingGoogleForms by remember { mutableStateOf(false) }
    var googleFormsSyncStatus by remember { mutableStateOf<String?>(null) }
    var autoDispatchGoogleForms by remember { mutableStateOf(true) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileNameFromUri(context, uri)
            val result = SpreadsheetParser.parseSpreadsheet(context, uri, fileName)
            if (result.guests.isEmpty()) {
                Toast.makeText(context, "No valid attendee records found in $fileName", Toast.LENGTH_LONG).show()
            } else {
                excelParseResult = result
                showExcelPreviewDialog = true
            }
        }
    }

    LaunchedEffect(guests.size) {
        if (guests.size > previousGuestCount) {
            val lastGuest = guests.lastOrNull()
            if (lastGuest != null) {
                kotlinx.coroutines.delay(100)
                focusRequesters[lastGuest.id]?.requestFocus()
            }
        }
        previousGuestCount = guests.size
    }

    val canProceedToStep3 = guests.isNotEmpty() && guests.all { isGuestRowValid(it) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Guest List",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = EditorialBlack,
                    fontSize = 22.sp
                )
            )
            Text(
                text = "Add guests manually or import automatically via Google Forms or Excel/Spreadsheet.",
                style = MaterialTheme.typography.bodySmall.copy(color = EditorialGray500)
            )
        }

        // Quick Import Option Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Google Forms Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showGoogleFormDialog = true }
                        .testTag("google_forms_import_card"),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(EditorialBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Google Forms", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EditorialBlack)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Create form & auto-import responses", fontSize = 11.sp, color = EditorialGray500, lineHeight = 15.sp)
                    }
                }

                // Excel Sheet Card
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { filePickerLauncher.launch("*/*") }
                        .testTag("excel_sheet_import_card"),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(EditorialBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.TableChart, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Excel Sheet", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EditorialBlack)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Upload .xlsx/.csv with 3 columns", fontSize = 11.sp, color = EditorialGray500, lineHeight = 15.sp)
                    }
                }
            }
        }

        // Guest rows
        itemsIndexed(guests, key = { _, item -> item.id }) { index, guest ->
            val focusRequester = remember(guest.id) {
                focusRequesters.getOrPut(guest.id) { FocusRequester() }
            }
            GuestInputCard(
                index = index + 1,
                guest = guest,
                focusRequester = focusRequester,
                canRemove = guests.size > 1,
                onUpdate = { name, email, phone ->
                    onUpdateGuest(guest.id, name, email, phone)
                },
                onRemove = { onRemoveGuest(guest.id) }
            )
        }

        // Add Another Guest Button
        item {
            Button(
                onClick = onAddGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("add_another_guest_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EditorialGray50, contentColor = EditorialBlack),
                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = EditorialBlack)
                Spacer(modifier = Modifier.width(6.dp))
                Text("ADD GUEST", fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.0.sp)
            }
        }

        // Navigation Buttons
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .bounceClick(scaleDown = 0.95f, onClick = onPrev),
                    shape = RoundedCornerShape(16.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                ) {
                    Text("BACK", color = EditorialBlack, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.0.sp)
                }

                Button(
                    onClick = onNext,
                    enabled = canProceedToStep3,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(52.dp)
                        .bounceClick(scaleDown = 0.95f, onClick = onNext)
                        .testTag("step2_next_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canProceedToStep3) EditorialBlack else EditorialGray300,
                        contentColor = PureWhite
                    )
                ) {
                    Text("REVIEW PASSES", color = PureWhite, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.2.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PureWhite, modifier = Modifier.size(15.dp))
                }
            }
        }
    }

    // Google Form Dialog
    if (showGoogleFormDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSyncingGoogleForms) showGoogleFormDialog = false
            },
            shape = RoundedCornerShape(24.dp),
            containerColor = PureWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = EditorialBlack, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Google Forms Integration", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EditorialBlack)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Collect guest details automatically. When attendees fill your form, sync their names and contact details directly here.",
                        fontSize = 13.sp,
                        color = EditorialGray600,
                        lineHeight = 18.sp
                    )

                    // Step 1: Create Form
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Step 1: Create Registration Form", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = EditorialBlack)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Create a form with 3 fields: 1) Full Name, 2) Mobile / SMS, 3) Email.", fontSize = 11.sp, color = EditorialGray500)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { GoogleFormHelper.launchGoogleFormsCreator(context) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
                                ) {
                                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = PureWhite)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Open Forms", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val inviteText = "Event Registration: $eventTitle\nPlease fill this form to receive your admission pass!\nDate: $eventDate | Venue: $eventVenue"
                                        clipboardManager.setText(AnnotatedString(inviteText))
                                        Toast.makeText(context, "Registration invitation copied to clipboard", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray300))
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = EditorialBlack)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy Invite", fontSize = 11.sp, color = EditorialBlack)
                                }
                            }
                        }
                    }

                    // Step 2: Paste Responses URL & Sync
                    Column {
                        Text("Step 2: Sync Responses Link", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = EditorialBlack)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Paste the Google Sheets response URL or published CSV link:", fontSize = 11.sp, color = EditorialGray500)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = googleFormsUrl,
                            onValueChange = { googleFormsUrl = it },
                            placeholder = { Text("https://docs.google.com/spreadsheets/d/...", fontSize = 12.sp, color = EditorialGray400) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("google_form_url_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = editorialTextFieldColors()
                        )
                    }

                    if (googleFormsSyncStatus != null) {
                        Text(
                            text = googleFormsSyncStatus ?: "",
                            fontSize = 12.sp,
                            color = if (googleFormsSyncStatus?.startsWith("Success") == true) EmeraldDark else AlertRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (googleFormsUrl.isBlank()) {
                            Toast.makeText(context, "Please enter a Google Sheet response URL", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isSyncingGoogleForms = true
                        googleFormsSyncStatus = "Connecting & downloading responses..."
                        onSyncGoogleForms(googleFormsUrl) { success, count, msg ->
                            isSyncingGoogleForms = false
                            googleFormsSyncStatus = if (success) "Success: Imported $count guests!" else msg
                            if (success) {
                                Toast.makeText(context, "Imported $count attendees successfully!", Toast.LENGTH_LONG).show()
                                showGoogleFormDialog = false
                            }
                        }
                    },
                    enabled = !isSyncingGoogleForms && googleFormsUrl.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite),
                    modifier = Modifier.testTag("sync_google_forms_button")
                ) {
                    if (isSyncingGoogleForms) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = PureWhite, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Syncing...", fontSize = 12.sp)
                    } else {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp), tint = PureWhite)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync & Import", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGoogleFormDialog = false },
                    enabled = !isSyncingGoogleForms
                ) {
                    Text("Close", color = EditorialGray500, fontWeight = FontWeight.Medium)
                }
            }
        )
    }

    // Excel Preview & Column Analysis Dialog
    if (showExcelPreviewDialog && excelParseResult != null) {
        val result = excelParseResult!!
        AlertDialog(
            onDismissRequest = { showExcelPreviewDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = PureWhite,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = EditorialBlack, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Excel Sheet Analyzed", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EditorialBlack)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "File: ${result.fileName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EditorialBlack
                    )

                    // Column mapping summary card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Column Mapping Structure:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = EditorialBlack)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("• Column 1: Attendee Name", fontSize = 11.sp, color = EditorialGray600)
                            Text("• Column 2: Mobile Number (SMS)", fontSize = 11.sp, color = EditorialGray600)
                            Text("• Column 3: Email ID", fontSize = 11.sp, color = EditorialGray600)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Intelligent Contact Rule: If only mobile number is present, it is recorded. If only email ID is present, it is recorded. If both are present, both are recorded.",
                                fontSize = 11.sp,
                                color = EditorialGray500,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    // Extraction Stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorialGray100)
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("TOTAL FOUND", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EditorialGray500)
                                Text("${result.validCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EditorialBlack)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorialGray100)
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("PHONE ONLY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EditorialGray500)
                                Text("${result.phoneOnlyCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EditorialBlack)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorialGray100)
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("EMAIL ONLY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EditorialGray500)
                                Text("${result.emailOnlyCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EditorialBlack)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EditorialGray100)
                                .padding(8.dp)
                        ) {
                            Column {
                                Text("BOTH", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EditorialGray500)
                                Text("${result.bothCount}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = EmeraldDark)
                            }
                        }
                    }

                    // Sample preview of first 3 rows
                    Text("Sample Extracted Guests:", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = EditorialBlack)
                    result.guests.take(3).forEachIndexed { i, g ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(EditorialGray50)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${i + 1}. ${g.name}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = EditorialBlack)
                            val contactDisplay = when {
                                g.phone.isNotBlank() && g.email.isNotBlank() -> "Phone + Email"
                                g.phone.isNotBlank() -> g.phone
                                else -> g.email
                            }
                            Text(contactDisplay, fontSize = 11.sp, color = EditorialGray500)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportGuests(result.guests, false)
                        showExcelPreviewDialog = false
                        Toast.makeText(context, "Added ${result.validCount} guests from ${result.fileName}", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite),
                    modifier = Modifier.testTag("confirm_excel_import_button")
                ) {
                    Text("Import ${result.validCount} Guests", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onImportGuests(result.guests, true)
                            showExcelPreviewDialog = false
                            Toast.makeText(context, "Replaced list with ${result.validCount} guests", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Replace All", color = AlertRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    TextButton(
                        onClick = { showExcelPreviewDialog = false }
                    ) {
                        Text("Cancel", color = EditorialGray500, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        )
    }
}

private fun getFileNameFromUri(context: android.content.Context, uri: Uri): String {
    var name = "Spreadsheet.xlsx"
    try {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    name = it.getString(nameIndex) ?: name
                }
            }
        }
    } catch (_: Exception) {}
    return name
}

@Composable
fun GuestInputCard(
    index: Int,
    guest: GuestInput,
    focusRequester: FocusRequester,
    canRemove: Boolean,
    onUpdate: (String, String, String) -> Unit,
    onRemove: () -> Unit
) {
    val phoneClean = guest.phone.trim()
    val isPhoneEntered = phoneClean.isNotBlank()
    val isPhoneValid = isValidGuestPhone(phoneClean)

    val emailClean = guest.email.trim()
    val isEmailEntered = emailClean.isNotBlank()
    val isEmailValid = isValidGuestEmail(emailClean)

    val hasAtLeastOneContact = (isPhoneEntered && isPhoneValid) || (isEmailEntered && isEmailValid)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(EditorialBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$index",
                            color = PureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (guest.name.isBlank()) "GUEST #$index" else guest.name.uppercase(),
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        letterSpacing = 1.0.sp,
                        color = EditorialBlack
                    )
                }

                if (canRemove) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_guest_button_$index"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Delete",
                            color = AlertRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Guest Name (With FocusRequester for auto-focus)
            OutlinedTextField(
                value = guest.name,
                onValueChange = { onUpdate(it, guest.email, guest.phone) },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("guest_name_input_$index"),
                placeholder = { Text("Full Name *", color = EditorialGray400, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = EditorialGray400, modifier = Modifier.size(16.dp))
                },
                isError = guest.name.isNotBlank() && guest.name.trim().isBlank(),
                supportingText = if (guest.name.isBlank()) {
                    { Text("Name is mandatory", color = EditorialGray400, fontSize = 11.sp) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = editorialTextFieldColors()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Phone Number (for SMS)
            OutlinedTextField(
                value = guest.phone,
                onValueChange = { onUpdate(guest.name, guest.email, it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_phone_input_$index"),
                placeholder = { Text("Mobile Number (10 digits required)", color = EditorialGray400, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Phone, contentDescription = null, tint = EditorialGray400, modifier = Modifier.size(16.dp))
                },
                isError = isPhoneEntered && !isPhoneValid,
                supportingText = if (isPhoneEntered && !isPhoneValid) {
                    { Text("Invalid phone number (10-digit number required, e.g. 9876543210)", color = AlertRed, fontSize = 11.sp) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = editorialTextFieldColors()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Email ID (for Email)
            OutlinedTextField(
                value = guest.email,
                onValueChange = { onUpdate(guest.name, it, guest.phone) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guest_email_input_$index"),
                placeholder = { Text("Email ID (e.g. name@domain.com)", color = EditorialGray400, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(Icons.Filled.Email, contentDescription = null, tint = EditorialGray400, modifier = Modifier.size(16.dp))
                },
                isError = isEmailEntered && !isEmailValid,
                supportingText = if (isEmailEntered && !isEmailValid) {
                    { Text("Invalid email address (e.g. guest@example.com)", color = AlertRed, fontSize = 11.sp) }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = editorialTextFieldColors()
            )

            if (!hasAtLeastOneContact && guest.name.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Provide at least one contact (Mobile Number or Email ID).",
                    color = AlertRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun Step3ReviewAndDispatch(
    state: CreateEventState,
    isCreating: Boolean,
    dispatchProgress: Float,
    statusText: String,
    onDispatch: () -> Unit,
    onPrev: () -> Unit
) {
    val validGuests = state.guests.filter { it.name.isNotBlank() }
    val smsCount = validGuests.count { it.phone.isNotBlank() }
    val emailCount = validGuests.count { it.email.isNotBlank() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 2.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Review & Dispatch",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = EditorialBlack,
                    fontSize = 22.sp
                )
            )
            Text(
                text = "Each attendee receives an authentic QR code pass. Invitations dispatch immediately upon publication.",
                style = MaterialTheme.typography.bodySmall.copy(color = EditorialGray500)
            )
        }

        // Summary Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, EditorialGray100, RoundedCornerShape(28.dp)),
                colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = state.title.ifBlank { "Untitled Event" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            color = EditorialBlack,
                            fontSize = 18.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = EditorialGray500)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${state.date} • ${state.time}", fontSize = 12.sp, color = EditorialGray500, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = EditorialGray500)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(state.venue, fontSize = 12.sp, color = EditorialGray500, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Dispatch Stats Matrix
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBox(
                            title = "GUESTS",
                            value = "${validGuests.size}",
                            icon = Icons.Filled.Person,
                            modifier = Modifier.weight(1f)
                        )
                        StatBox(
                            title = "SMS PASS",
                            value = "$smsCount",
                            icon = Icons.Filled.Phone,
                            modifier = Modifier.weight(1.3f)
                        )
                        StatBox(
                            title = "EMAIL PASS",
                            value = "$emailCount",
                            icon = Icons.Filled.Email,
                            modifier = Modifier.weight(1.1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Automation & Security Protocol Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EditorialGray100)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(13.dp), tint = EditorialBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "DISPATCH CHANNELS READY",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.0.sp,
                                    color = EditorialBlack
                                )
                            }
                            Text(
                                "Event admission passes with Morse Code/Token credentials will be dispatched automatically via direct SMS and Email to all attendee contacts.",
                                fontSize = 11.sp,
                                color = EditorialGray700,
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "🔒 SINGLE-USE QR PASS: Once scanned at the door, the ticket is verified and permanently locked to prevent duplicate entry.",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EditorialBlack,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Live Attendees Preview
        item {
            Text("ATTENDEES & PASS TOKENS", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp, color = EditorialGray500)
            Spacer(modifier = Modifier.height(4.dp))
        }

        items(validGuests) { guest ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, EditorialGray100, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(guest.name, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = EditorialBlack)
                        Text(
                            text = listOfNotNull(
                                guest.phone.takeIf { it.isNotBlank() },
                                guest.email.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            fontSize = 11.sp,
                            color = EditorialGray500
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EditorialGray100)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.QrCode, contentDescription = null, modifier = Modifier.size(12.dp), tint = EditorialBlack)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("QR READY", color = EditorialBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                    }
                }
            }
        }

        // Progress or Trigger Section
        item {
            Spacer(modifier = Modifier.height(12.dp))

            if (isCreating) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = EditorialBlack,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = statusText.ifBlank { "Generating QR tickets..." },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = EditorialBlack
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrev,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                    ) {
                        Text("BACK", color = EditorialBlack, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.0.sp)
                    }

                    Button(
                        onClick = onDispatch,
                        modifier = Modifier
                            .weight(2f)
                            .height(52.dp)
                            .testTag("publish_and_dispatch_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Filled.Send, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("DISPATCH PASSES", color = PureWhite, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.2.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun StatBox(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(PureWhite)
            .border(1.dp, EditorialGray100, RoundedCornerShape(14.dp))
            .padding(10.dp)
    ) {
        Column {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = EditorialGray500)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EditorialBlack)
            Text(title, fontSize = 9.sp, color = EditorialGray400, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
    }
}

@Composable
private fun editorialTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = EditorialGray50,
    unfocusedContainerColor = EditorialGray50,
    focusedBorderColor = EditorialBlack,
    unfocusedBorderColor = EditorialGray100,
    focusedTextColor = EditorialBlack,
    unfocusedTextColor = EditorialBlack
)

private fun formatEventTimeWindow(
    hour12: Int,
    minute: Int,
    period: String,
    durationHours: Int = 3
): String {
    val h = if (hour12 in 1..12) hour12 else 12
    val m = if (minute in 0..59) minute else 0
    val p = if (period.equals("PM", ignoreCase = true)) "PM" else "AM"

    val minuteStr = if (m < 10) "0$m" else "$m"
    val hourStr = if (h < 10) "0$h" else "$h"
    val startStr = "$hourStr:$minuteStr $p"

    val start24 = when {
        p == "PM" && h < 12 -> h + 12
        p == "AM" && h == 12 -> 0
        else -> h
    }
    val end24 = (start24 + durationHours) % 24
    val endP = if (end24 >= 12) "PM" else "AM"
    val end12 = when {
        end24 == 0 -> 12
        end24 > 12 -> end24 - 12
        else -> end24
    }
    val endHourStr = if (end12 < 10) "0$end12" else "$end12"
    val endStr = "$endHourStr:$minuteStr $endP"

    return "$startStr - $endStr"
}

@Composable
fun CalendarDatePickerDialog(
    currentDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    val daysOfWeek = listOf("S", "M", "T", "W", "T", "F", "S")

    // Dynamically initialized to current date every time it opens
    val currentCal = remember { java.util.Calendar.getInstance() }
    val liveYear = currentCal.get(java.util.Calendar.YEAR)
    val liveMonth = currentCal.get(java.util.Calendar.MONTH)
    val liveDay = currentCal.get(java.util.Calendar.DAY_OF_MONTH)

    // Browsing/viewing month and year state (independent of selection)
    var viewingMonthIndex by remember { mutableStateOf(liveMonth) }
    var viewingYear by remember { mutableStateOf(liveYear) }

    // User's explicitly chosen date
    var selectedDay by remember { mutableStateOf<Int?>(liveDay) }
    var selectedMonthIndex by remember { mutableStateOf(liveMonth) }
    var selectedYear by remember { mutableStateOf(liveYear) }

    val todayFormatted = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).format(currentCal.time)
    var manualDateText by remember {
        mutableStateOf(if (currentDate.isNotBlank()) currentDate else todayFormatted)
    }

    val daysInMonth = when (viewingMonthIndex) {
        1 -> if (viewingYear % 4 == 0) 29 else 28
        3, 5, 8, 10 -> 30
        else -> 31
    }

    val calTomorrow = (currentCal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, 1) }
    val tomorrowFormatted = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).format(calTomorrow.time)
    val calNextWeek = (currentCal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, 7) }
    val nextWeekFormatted = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.US).format(calNextWeek.time)

    val quickPresets = listOf(
        "Today" to todayFormatted,
        "Tomorrow" to tomorrowFormatted,
        "Next Week" to nextWeekFormatted,
        "End of Month" to "${months[viewingMonthIndex]} $daysInMonth, $viewingYear"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = PureWhite,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = EditorialBlack, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Event Date", fontWeight = FontWeight.Medium, color = EditorialBlack, fontSize = 18.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Today Indicator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(EditorialGray50)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "TODAY: $todayFormatted",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = EditorialGray700
                    )
                }

                // Month & Year header with navigation arrows (does NOT mutate selected date)
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (viewingMonthIndex == 0) {
                                    viewingMonthIndex = 11
                                    viewingYear--
                                } else {
                                    viewingMonthIndex--
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Month", tint = EditorialBlack, modifier = Modifier.size(16.dp))
                        }

                        Text(
                            text = "${months[viewingMonthIndex]} $viewingYear",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = EditorialBlack,
                            letterSpacing = 0.5.sp
                        )

                        IconButton(
                            onClick = {
                                if (viewingMonthIndex == 11) {
                                    viewingMonthIndex = 0
                                    viewingYear++
                                } else {
                                    viewingMonthIndex++
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Month", tint = EditorialBlack, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Days of week header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    daysOfWeek.forEach { day ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(day, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EditorialGray400)
                        }
                    }
                }

                // Calendar days grid
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val rows = (daysInMonth + 6) / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c + 1
                                if (dayNum <= daysInMonth) {
                                    val isSelected = selectedDay == dayNum &&
                                            selectedMonthIndex == viewingMonthIndex &&
                                            selectedYear == viewingYear
                                    val isToday = (dayNum == liveDay && viewingMonthIndex == liveMonth && viewingYear == liveYear)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> EditorialBlack
                                                    isToday -> EditorialGray200
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                selectedDay = dayNum
                                                selectedMonthIndex = viewingMonthIndex
                                                selectedYear = viewingYear
                                                val formatted = "${months[viewingMonthIndex]} $dayNum, $viewingYear"
                                                manualDateText = formatted
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) PureWhite else EditorialBlack
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Quick Presets
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickPresets) { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (manualDateText == preset.second) EditorialBlack else EditorialGray100)
                                .clickable {
                                    manualDateText = preset.second
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = preset.first,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (manualDateText == preset.second) PureWhite else EditorialBlack
                            )
                        }
                    }
                }

                // Manual Entry Option
                Column {
                    Text(
                        text = "MANUAL / CUSTOM DATE ENTRY",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = EditorialGray500,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = manualDateText,
                        onValueChange = { manualDateText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = editorialTextFieldColors(),
                        placeholder = { Text("e.g. Nov 15, 2026", color = EditorialGray400, fontSize = 11.sp) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDateSelected(manualDateText.ifBlank { todayFormatted }) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
            ) {
                Text("APPLY DATE", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = EditorialGray500, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            }
        }
    )
}

@Composable
fun TimeSelectorDialog(
    currentTime: String,
    onTimeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val currentCal = remember { java.util.Calendar.getInstance() }
    val rawHour = currentCal.get(java.util.Calendar.HOUR_OF_DAY)
    val rawMinute = currentCal.get(java.util.Calendar.MINUTE)
    val livePeriod = if (rawHour >= 12) "PM" else "AM"
    val liveHour = when {
        rawHour == 0 -> 12
        rawHour > 12 -> rawHour - 12
        else -> rawHour
    }
    val liveMinute = (rawMinute / 5) * 5

    var selectedHour by remember { mutableStateOf(liveHour) }
    var selectedMinute by remember { mutableStateOf(liveMinute) }
    var selectedPeriod by remember { mutableStateOf(livePeriod) }
    var durationHours by remember { mutableStateOf(3) }
    var clockMode by remember { mutableStateOf("HOUR") } // "HOUR" or "MINUTE"

    var manualTimeText by remember {
        val initial = if (currentTime.isNotBlank()) currentTime else formatEventTimeWindow(liveHour, liveMinute, livePeriod, 3)
        mutableStateOf(initial)
    }

    val hourStr = if (selectedHour < 10) "0$selectedHour" else "$selectedHour"
    val minuteStr = if (selectedMinute < 10) "0$selectedMinute" else "$selectedMinute"

    // Helper to calculate angle to time values during drag / tap
    val updateTimeFromPointer = { touchX: Float, touchY: Float, width: Float, height: Float ->
        val cx = width / 2f
        val cy = height / 2f
        val dx = touchX - cx
        val dy = touchY - cy
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > 16f) {
            // angle in degrees where 12 o'clock is 0 deg
            val rawDeg = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0 + 360.0) % 360.0
            if (clockMode == "HOUR") {
                var h = ((rawDeg + 15.0) / 30.0).toInt() % 12
                if (h == 0) h = 12
                selectedHour = h
                manualTimeText = formatEventTimeWindow(h, selectedMinute, selectedPeriod, durationHours)
            } else {
                val rawM = ((rawDeg + 3.0) / 6.0).toInt() % 60
                val m = ((rawM + 2) / 5) * 5 % 60
                selectedMinute = m
                manualTimeText = formatEventTimeWindow(selectedHour, m, selectedPeriod, durationHours)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = PureWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = EditorialBlack, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Select Event Time", fontWeight = FontWeight.Bold, color = EditorialBlack, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Interactive Digital Readout & AM/PM Switcher
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(EditorialGray50)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Digital Hour & Minute Interactive Tabs
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Hour Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (clockMode == "HOUR") EditorialBlack else EditorialGray200)
                                    .clickable { clockMode = "HOUR" }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = hourStr,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (clockMode == "HOUR") PureWhite else EditorialBlack
                                )
                            }

                            Text(":", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = EditorialBlack)

                            // Minute Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (clockMode == "MINUTE") EditorialBlack else EditorialGray200)
                                    .clickable { clockMode = "MINUTE" }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = minuteStr,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (clockMode == "MINUTE") PureWhite else EditorialBlack
                                )
                            }
                        }

                        // AM / PM Switcher
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(EditorialGray200)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selectedPeriod == "AM") EditorialBlack else Color.Transparent)
                                    .clickable {
                                        selectedPeriod = "AM"
                                        manualTimeText = formatEventTimeWindow(selectedHour, selectedMinute, "AM", durationHours)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "AM",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedPeriod == "AM") PureWhite else EditorialBlack
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selectedPeriod == "PM") EditorialBlack else Color.Transparent)
                                    .clickable {
                                        selectedPeriod = "PM"
                                        manualTimeText = formatEventTimeWindow(selectedHour, selectedMinute, "PM", durationHours)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "PM",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedPeriod == "PM") PureWhite else EditorialBlack
                                )
                            }
                        }
                    }
                }

                // Interactive Circular Analog Clock Face with Continuous Touch/Drag Support
                Box(
                    modifier = Modifier
                        .size(190.dp)
                        .clip(CircleShape)
                        .background(EditorialGray100)
                        .border(1.dp, EditorialGray200, CircleShape)
                        .pointerInput(clockMode, selectedPeriod, durationHours) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    updateTimeFromPointer(offset.x, offset.y, size.width.toFloat(), size.height.toFloat())
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    updateTimeFromPointer(change.position.x, change.position.y, size.width.toFloat(), size.height.toFloat())
                                }
                            )
                        }
                        .pointerInput(clockMode, selectedPeriod, durationHours) {
                            detectTapGestures { offset ->
                                updateTimeFromPointer(offset.x, offset.y, size.width.toFloat(), size.height.toFloat())
                                if (clockMode == "HOUR") {
                                    clockMode = "MINUTE"
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Clock Hand Canvas
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angleDeg = if (clockMode == "HOUR") {
                            (selectedHour % 12) * 30.0 - 90.0
                        } else {
                            (selectedMinute % 60) * 6.0 - 90.0
                        }
                        val angleRad = angleDeg * (PI / 180.0)
                        val handLength = size.width * 0.36f
                        val targetX = cx + (handLength * cos(angleRad)).toFloat()
                        val targetY = cy + (handLength * sin(angleRad)).toFloat()

                        // Center Pivot Dot
                        drawCircle(color = EditorialBlack, radius = 6f, center = Offset(cx, cy))

                        // Clock Hand Line
                        drawLine(
                            color = EditorialBlack,
                            start = Offset(cx, cy),
                            end = Offset(targetX, targetY),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )

                        // Selector tip ball
                        drawCircle(color = EditorialBlack, radius = 10f, center = Offset(targetX, targetY))
                    }

                    // Dial Numbers placed via Polar Coordinate Offsets
                    val clockRadius = 68.0
                    if (clockMode == "HOUR") {
                        val hours = listOf(12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)
                        hours.forEach { h ->
                            val angleDeg = (h % 12) * 30.0 - 90.0
                            val angleRad = angleDeg * (PI / 180.0)
                            val offsetX = (clockRadius * cos(angleRad)).toInt().dp
                            val offsetY = (clockRadius * sin(angleRad)).toInt().dp
                            val isSelected = selectedHour == h

                            Box(
                                modifier = Modifier
                                    .offset(x = offsetX, y = offsetY)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) EditorialBlack else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$h",
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) PureWhite else EditorialBlack
                                )
                            }
                        }
                    } else {
                        val minutes = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55)
                        minutes.forEach { m ->
                            val angleDeg = (m % 60) * 6.0 - 90.0
                            val angleRad = angleDeg * (PI / 180.0)
                            val offsetX = (clockRadius * cos(angleRad)).toInt().dp
                            val offsetY = (clockRadius * sin(angleRad)).toInt().dp
                            val isSelected = selectedMinute == m
                            val mLabel = if (m < 10) "0$m" else "$m"

                            Box(
                                modifier = Modifier
                                    .offset(x = offsetX, y = offsetY)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) EditorialBlack else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mLabel,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) PureWhite else EditorialBlack
                                )
                            }
                        }
                    }
                }

                // Scrollable Quick Number Selector Strip (Scroll through Hour / Minute values)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (clockMode == "HOUR") "SCROLL OR TAP HOUR" else "SCROLL OR TAP MINUTES",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = EditorialGray500,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = if (clockMode == "HOUR") "Switch to Minutes →" else "← Switch to Hours",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = EditorialBlack,
                            modifier = Modifier.clickable {
                                clockMode = if (clockMode == "HOUR") "MINUTE" else "HOUR"
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        if (clockMode == "HOUR") {
                            items((1..12).toList()) { h ->
                                val isSelected = selectedHour == h
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) EditorialBlack else EditorialGray100)
                                        .clickable {
                                            selectedHour = h
                                            manualTimeText = formatEventTimeWindow(h, selectedMinute, selectedPeriod, durationHours)
                                            clockMode = "MINUTE"
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$h",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) PureWhite else EditorialBlack
                                    )
                                }
                            }
                        } else {
                            val mins = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55)
                            items(mins) { m ->
                                val isSelected = selectedMinute == m
                                val label = if (m < 10) "0$m" else "$m"
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) EditorialBlack else EditorialGray100)
                                        .clickable {
                                            selectedMinute = m
                                            manualTimeText = formatEventTimeWindow(selectedHour, m, selectedPeriod, durationHours)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ":$label",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) PureWhite else EditorialBlack
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Duration Selector (1h, 2h, 3h, 4h, 5h)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "EVENT WINDOW DURATION",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = EditorialGray500,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(1 to "1 hr", 2 to "2 hrs", 3 to "3 hrs", 4 to "4 hrs", 5 to "5 hrs").forEach { (d, label) ->
                            val isSelected = durationHours == d
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) EditorialBlack else EditorialGray100)
                                    .clickable {
                                        durationHours = d
                                        manualTimeText = formatEventTimeWindow(selectedHour, selectedMinute, selectedPeriod, d)
                                    }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) PureWhite else EditorialBlack
                                )
                            }
                        }
                    }
                }

                // Final Timings Preview / Manual Entry
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "FINAL TIMINGS PREVIEW / MANUAL ENTRY",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = EditorialGray500,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = manualTimeText,
                        onValueChange = { manualTimeText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = editorialTextFieldColors(),
                        placeholder = { Text("e.g. 06:00 PM - 10:00 PM", color = EditorialGray400, fontSize = 11.sp) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalTime = manualTimeText.ifBlank {
                        formatEventTimeWindow(selectedHour, selectedMinute, selectedPeriod, durationHours)
                    }
                    onTimeSelected(finalTime)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
            ) {
                Text("APPLY TIMINGS", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = EditorialGray500, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
            }
        }
    )
}
