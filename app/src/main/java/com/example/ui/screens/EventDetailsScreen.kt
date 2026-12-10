package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.EventEntity
import com.example.data.model.EventWithGuests
import com.example.data.model.GuestTicketEntity
import com.example.ui.components.AppTopBar
import com.example.ui.components.bounceClick
import com.example.ui.components.pulseEffect
import com.example.ui.components.springPress
import com.example.ui.theme.AlertRed
import com.example.ui.theme.EditorialBlack
import com.example.ui.theme.EditorialGray100
import com.example.ui.theme.EditorialGray200
import com.example.ui.theme.EditorialGray300
import com.example.ui.theme.EditorialGray400
import com.example.ui.theme.EditorialGray50
import com.example.ui.theme.EditorialGray500
import com.example.ui.theme.EditorialGray700
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PureWhite
import com.example.util.DispatchHelper
import com.example.util.EventPresets
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class GuestFilter { ALL, CHECKED_IN, PENDING }

@Composable
fun EventDetailsScreen(
    eventWithGuests: EventWithGuests?,
    onBackClick: () -> Unit,
    onVerifyScannerClick: () -> Unit,
    onViewPassClick: (Long, Long) -> Unit,
    onToggleCheckIn: (Long, Boolean) -> Unit,
    onToggleLiveStatus: (Boolean) -> Unit = {},
    onDeleteEvent: (EventEntity) -> Unit,
    onDeleteGuest: (GuestTicketEntity) -> Unit,
    onAddSingleGuest: (eventId: Long, name: String, email: String, phone: String, Context) -> Unit
) {
    val context = LocalContext.current

    if (eventWithGuests == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Text("Event not found", color = EditorialBlack)
        }
        return
    }

    val event = eventWithGuests.event
    val preset = EventPresets.getPresetById(event.themePresetId)

    var currentFilter by remember { mutableStateOf(GuestFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddGuestDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(context, "SMS permission granted. You can now send passes directly.", Toast.LENGTH_SHORT).show()
        }
    }

    val filteredGuests = remember(eventWithGuests.guests, currentFilter, searchQuery) {
        eventWithGuests.guests.filter { guest ->
            val matchesFilter = when (currentFilter) {
                GuestFilter.ALL -> true
                GuestFilter.CHECKED_IN -> guest.isVerified
                GuestFilter.PENDING -> !guest.isVerified
            }
            val matchesSearch = if (searchQuery.isBlank()) true else {
                guest.guestName.contains(searchQuery, ignoreCase = true) ||
                        guest.email.contains(searchQuery, ignoreCase = true) ||
                        guest.phone.contains(searchQuery, ignoreCase = true) ||
                        guest.qrToken.contains(searchQuery, ignoreCase = true)
            }
            matchesFilter && matchesSearch
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = event.title,
                onBackClick = onBackClick,
                actions = {
                    TextButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("delete_event_button")
                    ) {
                        Text(
                            text = "Delete",
                            color = AlertRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            )
        },
        containerColor = PureWhite
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PureWhite),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Event Header & Banner Photo
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .background(preset.gradient)
                ) {
                    if (event.photoUri != null && event.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = event.photoUri,
                            contentDescription = "Event cover",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                        )
                    }

                    // Live / Inactive Badge at Top-Right of Banner
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (event.isLive) EmeraldLight else EditorialGray200)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (event.isLive) "● LIVE ACTIVE" else "PAUSED",
                            color = if (event.isLive) EmeraldDark else EditorialGray700,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = PureWhite,
                                fontSize = 22.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${event.date.uppercase()} • ${event.time}",
                            color = PureWhite.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }

            // Venue and Details Info
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = EditorialGray500)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(event.venue, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = EditorialBlack)
                    }

                    if (event.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(event.description, fontSize = 13.sp, color = EditorialGray500, lineHeight = 18.sp)
                    }
                }
            }

            // Check-in Summary Stats Box (Editorial Style) + Live Event Toggle
            item {
                val animatedProgress by animateFloatAsState(
                    targetValue = eventWithGuests.checkedInPercentage,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                    label = "DetailsProgressAnimation"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .border(1.dp, EditorialGray100, RoundedCornerShape(28.dp)),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "ATTENDANCE CHECK-IN",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.5.sp,
                                color = EditorialGray500
                            )
                            Text(
                                "${eventWithGuests.verifiedCount} / ${eventWithGuests.totalGuests}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = EditorialBlack
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = EditorialBlack,
                            trackColor = EditorialGray200
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Live Scanning Event Toggle Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (event.isLive) EmeraldLight.copy(alpha = 0.35f) else EditorialGray100)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (event.isLive) "Live Entry Active" else "Live Entry Paused",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = if (event.isLive) EmeraldDark else EditorialBlack
                                )
                                Text(
                                    text = if (event.isLive) "Door passes can be scanned now." else "Scanning is rejected until event is Live.",
                                    fontSize = 10.sp,
                                    color = EditorialGray500
                                )
                            }
                            Switch(
                                checked = event.isLive,
                                onCheckedChange = { onToggleLiveStatus(it) },
                                modifier = Modifier.testTag("toggle_event_live_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = EmeraldDark,
                                    uncheckedThumbColor = PureWhite,
                                    uncheckedTrackColor = EditorialGray300
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onVerifyScannerClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .bounceClick(scaleDown = 0.95f, onClick = onVerifyScannerClick)
                                    .testTag("event_details_verify_scanner_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
                            ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SCAN PASSES", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
                            }

                            Button(
                                onClick = { showAddGuestDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .bounceClick(scaleDown = 0.95f) { showAddGuestDialog = true }
                                    .testTag("event_details_add_guest_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = EditorialBlack),
                                border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = EditorialBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ADD GUEST", fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
                            }
                        }
                    }
                }
            }

            // Search & Filter Tabs
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search attendee name, phone, email, token...", color = EditorialGray400, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = EditorialGray400, modifier = Modifier.size(16.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EditorialGray50,
                            unfocusedContainerColor = EditorialGray50,
                            focusedBorderColor = EditorialBlack,
                            unfocusedBorderColor = EditorialGray100,
                            focusedTextColor = EditorialBlack,
                            unfocusedTextColor = EditorialBlack
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(EditorialGray50)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentedFilterPill(
                            text = "All",
                            count = eventWithGuests.totalGuests,
                            isSelected = currentFilter == GuestFilter.ALL,
                            onClick = { currentFilter = GuestFilter.ALL },
                            modifier = Modifier.weight(1f),
                            testTag = "filter_chip_all"
                        )
                        SegmentedFilterPill(
                            text = "Checked In",
                            count = eventWithGuests.verifiedCount,
                            isSelected = currentFilter == GuestFilter.CHECKED_IN,
                            onClick = { currentFilter = GuestFilter.CHECKED_IN },
                            modifier = Modifier.weight(1f),
                            testTag = "filter_chip_checked_in"
                        )
                        SegmentedFilterPill(
                            text = "Pending",
                            count = eventWithGuests.pendingCount,
                            isSelected = currentFilter == GuestFilter.PENDING,
                            onClick = { currentFilter = GuestFilter.PENDING },
                            modifier = Modifier.weight(1f),
                            testTag = "filter_chip_pending"
                        )
                    }
                }
            }

            // Guest Items List
            if (filteredGuests.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "No guests in this category" else "No matching guests found",
                            color = EditorialGray400,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                item {
                    // Subtle gesture hint guide
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "💡 Swipe right to resend pass • Swipe left to delete",
                            fontSize = 11.sp,
                            color = EditorialGray500,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                items(filteredGuests, key = { it.id }) { guest ->
                    SwipeableGuestCard(
                        guest = guest,
                        event = event,
                        onViewPass = { onViewPassClick(guest.id, event.id) },
                        onToggleCheckIn = { onToggleCheckIn(guest.id, guest.isVerified) },
                        onSendSms = {
                            if (guest.phone.isNotBlank()) {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    android.Manifest.permission.SEND_SMS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (!hasPermission) {
                                    smsPermissionLauncher.launch(android.Manifest.permission.SEND_SMS)
                                } else {
                                    val cleanPhone = DispatchHelper.cleanPhoneNumber(guest.phone)
                                    val msg = DispatchHelper.formatSmsInvitationMessage(guest.guestName, event, guest.qrToken)
                                    val sent = DispatchHelper.sendSmsDirect(context, cleanPhone, msg)
                                    if (sent) {
                                        Toast.makeText(context, "SMS sent to ${cleanPhone.ifBlank { guest.phone }}", Toast.LENGTH_SHORT).show()
                                    } else {
                                        DispatchHelper.launchSmsApp(context, cleanPhone.ifBlank { guest.phone }, msg)
                                    }
                                }
                            }
                        },
                        onSendEmail = {
                            if (guest.email.isNotBlank()) {
                                val subject = DispatchHelper.formatEmailSubject(event, guest.guestName)
                                val body = DispatchHelper.formatEmailBody(guest.guestName, event, guest.qrToken)
                                DispatchHelper.launchEmailApp(context, guest.email, subject, body)
                            }
                        },
                        onSharePass = {
                            com.example.util.TicketPdfGenerator.shareTicketPdf(context, guest, event)
                        },
                        onDeleteGuest = { onDeleteGuest(guest) },
                        onResendInvitation = {
                            Toast.makeText(context, "Resending pass to ${guest.guestName}...", Toast.LENGTH_SHORT).show()
                            if (guest.phone.isNotBlank()) {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    android.Manifest.permission.SEND_SMS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (!hasPermission) {
                                    smsPermissionLauncher.launch(android.Manifest.permission.SEND_SMS)
                                } else {
                                    val cleanPhone = DispatchHelper.cleanPhoneNumber(guest.phone)
                                    val msg = DispatchHelper.formatSmsInvitationMessage(guest.guestName, event, guest.qrToken)
                                    val sent = DispatchHelper.sendSmsDirect(context, cleanPhone, msg)
                                    if (sent) {
                                        Toast.makeText(context, "SMS sent to ${cleanPhone.ifBlank { guest.phone }}", Toast.LENGTH_SHORT).show()
                                    } else {
                                        DispatchHelper.launchSmsApp(context, cleanPhone.ifBlank { guest.phone }, msg)
                                    }
                                }
                            } else if (guest.email.isNotBlank()) {
                                val subject = DispatchHelper.formatEmailSubject(event, guest.guestName)
                                val body = DispatchHelper.formatEmailBody(guest.guestName, event, guest.qrToken)
                                DispatchHelper.launchEmailApp(context, guest.email, subject, body)
                            } else {
                                com.example.util.TicketPdfGenerator.shareTicketPdf(context, guest, event)
                            }
                        }
                    )
                }
            }
        }
    }

    // Add Single Guest Dialog
    if (showAddGuestDialog) {
        AddSingleGuestDialog(
            onDismiss = { showAddGuestDialog = false },
            onConfirm = { name, email, phone ->
                onAddSingleGuest(event.id, name, email, phone, context)
                showAddGuestDialog = false
            }
        )
    }

    // Delete Event Confirm Dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = PureWhite,
            title = { Text("Delete Event?", fontWeight = FontWeight.Medium, color = EditorialBlack, fontSize = 18.sp) },
            text = { Text("Are you sure you want to delete \"${event.title}\" and all attendee tickets? This cannot be undone.", color = EditorialGray500, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteEvent(event)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
                ) {
                    Text("DELETE", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.0.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("CANCEL", color = EditorialGray500, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.0.sp)
                }
            }
        )
    }
}

@Composable
fun SwipeableGuestCard(
    guest: GuestTicketEntity,
    event: EventEntity,
    onViewPass: () -> Unit,
    onToggleCheckIn: () -> Unit,
    onSendSms: () -> Unit,
    onSendEmail: () -> Unit,
    onSharePass: () -> Unit,
    onDeleteGuest: () -> Unit,
    onResendInvitation: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val isOpenLeft = offsetX.value < -40f
    val isOpenRight = offsetX.value > 40f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 5.dp)
    ) {
        // Background Actions Layer
        Row(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(24.dp)),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Side Background: Emerald / Resend Invitation (Revealed when swiping Right)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(EmeraldLight)
                    .clickable {
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        }
                        onResendInvitation()
                    }
                    .padding(start = 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        }
                        onResendInvitation()
                    }
                ) {
                    Icon(
                        Icons.Filled.Send,
                        contentDescription = "Resend Invitation",
                        tint = EmeraldDark,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RESEND",
                        color = EmeraldDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // Right Side Background: AlertRed / Delete (Revealed when swiping Left)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color(0xFFFEE2E2))
                    .clickable {
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                        onDeleteGuest()
                    }
                    .padding(end = 18.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AlertRed.copy(alpha = 0.15f))
                        .clickable {
                            coroutineScope.launch {
                                offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                            onDeleteGuest()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "DELETE",
                        color = AlertRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete Guest",
                        tint = AlertRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Foreground Card with Drag Gestures and Click-to-Reset
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .fillMaxWidth()
                .pointerInput(guest.id) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val newOffset = (offsetX.value + dragAmount).coerceIn(-220f, 220f)
                            coroutineScope.launch {
                                offsetX.snapTo(newOffset)
                            }
                        },
                        onDragEnd = {
                            coroutineScope.launch {
                                when {
                                    offsetX.value < -70f -> {
                                        // Snap open to show Delete button
                                        offsetX.animateTo(-200f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                    }
                                    offsetX.value > 70f -> {
                                        // Snap open to show Resend button
                                        offsetX.animateTo(200f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                    }
                                    else -> {
                                        // Snap back to normal
                                        offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                offsetX.animateTo(0f)
                            }
                        }
                    )
                }
                .clickable {
                    if (isOpenLeft || isOpenRight) {
                        // Click anywhere to become normal
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        }
                    } else {
                        onViewPass()
                    }
                }
        ) {
            GuestAttendeeCardContent(
                guest = guest,
                event = event,
                onViewPass = {
                    if (isOpenLeft || isOpenRight) {
                        coroutineScope.launch {
                            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                        }
                    } else {
                        onViewPass()
                    }
                },
                onToggleCheckIn = onToggleCheckIn,
                onSendSms = onSendSms,
                onSendEmail = onSendEmail,
                onSharePass = onSharePass
            )
        }
    }
}

@Composable
fun GuestAttendeeCardContent(
    guest: GuestTicketEntity,
    event: EventEntity,
    onViewPass: () -> Unit,
    onToggleCheckIn: () -> Unit,
    onSendSms: () -> Unit,
    onSendEmail: () -> Unit,
    onSharePass: () -> Unit
) {
    val badgeBgColor by animateColorAsState(
        targetValue = if (guest.isVerified) EmeraldLight else EditorialGray200,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "BadgeBgColor"
    )

    val badgeTextColor by animateColorAsState(
        targetValue = if (guest.isVerified) EmeraldDark else EditorialGray700,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "BadgeTextColor"
    )

    val badgeIconTint by animateColorAsState(
        targetValue = if (guest.isVerified) EmeraldDark else EditorialGray500,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "BadgeIconTint"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp))
            .bounceClick(scaleDown = 0.98f, onClick = onViewPass),
        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = guest.guestName,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = EditorialBlack
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    if (guest.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(12.dp), tint = EditorialGray500)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(guest.phone, fontSize = 12.sp, color = EditorialGray500)
                        }
                    }

                    if (guest.email.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(12.dp), tint = EditorialGray500)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(guest.email, fontSize = 12.sp, color = EditorialGray500)
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "PASS: ${guest.qrToken}",
                        fontSize = 10.sp,
                        color = EditorialGray400,
                        letterSpacing = 1.0.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Check-in status badge with smooth color animation and tap to toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBgColor)
                        .springPress(scaleDown = 0.92f, onClick = onToggleCheckIn)
                        .clickable(onClick = onToggleCheckIn)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (guest.isVerified) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = badgeIconTint
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (guest.isVerified) "CHECKED IN" else "PENDING",
                            color = badgeTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // View Pass Button
                Button(
                    onClick = onViewPass,
                    modifier = Modifier
                        .height(36.dp)
                        .bounceClick(scaleDown = 0.94f, onClick = onViewPass),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
                ) {
                    Icon(Icons.Filled.QrCode, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("VIEW PASS", color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
                }

                // Quick Action Icons (SMS, Email, Share)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Manual Check In toggle
                    IconButton(
                        onClick = onToggleCheckIn,
                        modifier = Modifier
                            .size(36.dp)
                            .springPress(scaleDown = 0.88f, onClick = onToggleCheckIn)
                    ) {
                        Icon(
                            imageVector = if (guest.isVerified) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = "Toggle Check in",
                            tint = if (guest.isVerified) EmeraldDark else EditorialGray400,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // SMS Pass launcher
                    if (guest.phone.isNotBlank()) {
                        IconButton(
                            onClick = onSendSms,
                            modifier = Modifier
                                .size(36.dp)
                                .springPress(scaleDown = 0.88f, onClick = onSendSms)
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = "Send SMS Pass", tint = EditorialGray500, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Email Pass launcher
                    if (guest.email.isNotBlank()) {
                        IconButton(
                            onClick = onSendEmail,
                            modifier = Modifier
                                .size(36.dp)
                                .springPress(scaleDown = 0.88f, onClick = onSendEmail)
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = "Send Email Pass", tint = EditorialGray500, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Share Pass
                    IconButton(
                        onClick = onSharePass,
                        modifier = Modifier
                            .size(36.dp)
                            .springPress(scaleDown = 0.88f, onClick = onSharePass)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share", tint = EditorialGray500, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AddSingleGuestDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    val isPhoneValid = remember(phone) { phone.isBlank() || isValidPhoneNumber(phone) }
    val isEmailValid = remember(email) { email.isBlank() || isValidEmailAddress(email) }
    val hasValidContact = remember(phone, email) {
        (phone.isNotBlank() && isValidPhoneNumber(phone)) || (email.isNotBlank() && isValidEmailAddress(email))
    }
    val canSubmit = name.isNotBlank() && hasValidContact && isPhoneValid && isEmailValid

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = PureWhite,
        title = { Text("Add Guest Attendee", fontWeight = FontWeight.Medium, color = EditorialBlack, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Guest Name *", color = EditorialGray500) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EditorialGray50,
                            unfocusedContainerColor = EditorialGray50,
                            focusedBorderColor = EditorialBlack,
                            unfocusedBorderColor = EditorialGray100
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile Number (SMS)", color = EditorialGray500) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        isError = phone.isNotBlank() && !isPhoneValid,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EditorialGray50,
                            unfocusedContainerColor = EditorialGray50,
                            focusedBorderColor = EditorialBlack,
                            unfocusedBorderColor = EditorialGray100,
                            errorBorderColor = AlertRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (phone.isNotBlank() && !isPhoneValid) {
                        Text(
                            text = "Enter valid 10-digit mobile number (e.g. 9876543210)",
                            color = AlertRed,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                    }
                }

                Column {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email ID (Email Pass)", color = EditorialGray500) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        isError = email.isNotBlank() && !isEmailValid,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = EditorialGray50,
                            unfocusedContainerColor = EditorialGray50,
                            focusedBorderColor = EditorialBlack,
                            unfocusedBorderColor = EditorialGray100,
                            errorBorderColor = AlertRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (email.isNotBlank() && !isEmailValid) {
                        Text(
                            text = "Enter valid email address (e.g. name@example.com)",
                            color = AlertRed,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                        )
                    }
                }

                if (!hasValidContact && name.isNotBlank()) {
                    Text(
                        text = "At least one contact method (Mobile or Email) is required.",
                        color = AlertRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSubmit) {
                        onConfirm(name.trim(), email.trim(), phone.trim())
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack)
            ) {
                Text("ADD GUEST", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = EditorialGray500, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
            }
        }
    )
}

@Composable
private fun SegmentedFilterPill(
    text: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) EditorialBlack else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) PureWhite else EditorialGray500
            )
            if (count > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) PureWhite.copy(alpha = 0.25f) else EditorialGray200)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$count",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) PureWhite else EditorialGray700
                    )
                }
            }
        }
    }
}

private fun isValidPhoneNumber(phone: String): Boolean {
    val clean = phone.trim()
    if (clean.isBlank()) return false
    if (!clean.matches(Regex("^[0-9+()\\-\\s]{10,20}$"))) return false
    return clean.count { it.isDigit() } >= 10
}

private fun isValidEmailAddress(email: String): Boolean {
    val clean = email.trim()
    if (clean.isBlank()) return false
    return android.util.Patterns.EMAIL_ADDRESS.matcher(clean).matches()
}

