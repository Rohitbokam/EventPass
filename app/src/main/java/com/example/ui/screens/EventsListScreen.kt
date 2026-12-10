package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import com.example.data.model.EventEntity
import com.example.data.model.EventWithGuests
import com.example.ui.components.bounceClick
import com.example.ui.components.pulseEffect
import com.example.ui.components.springPress
import com.example.ui.theme.AlertRed
import com.example.ui.theme.EditorialBlack
import com.example.ui.theme.EditorialBlueBg
import com.example.ui.theme.EditorialBlueBorder
import com.example.ui.theme.EditorialBlueText
import com.example.ui.theme.EditorialGray100
import com.example.ui.theme.EditorialGray200
import com.example.ui.theme.EditorialGray400
import com.example.ui.theme.EditorialGray50
import com.example.ui.theme.EditorialGray500
import com.example.ui.theme.EditorialGray700
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.EventTabFilter
import com.example.util.DispatchHelper
import com.example.util.EventPresets

@Composable
fun EventsListScreen(
    events: List<EventWithGuests>,
    selectedTab: EventTabFilter = EventTabFilter.ACTIVE,
    currentUser: com.example.util.GoogleUser? = null,
    onTabChange: (EventTabFilter) -> Unit = {},
    onCreateEventClick: () -> Unit,
    onVerifyClick: () -> Unit,
    onEventClick: (Long) -> Unit,
    onDraftClick: (Long) -> Unit = {},
    onDeleteEvent: (EventEntity) -> Unit = {},
    onPopulateSampleData: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var draftToDelete by remember { mutableStateOf<EventEntity?>(null) }

    val activeCount = remember(events) { events.count { !it.event.isDraft && it.event.isLive } }
    val pastCount = remember(events) { events.count { !it.event.isDraft && !it.event.isLive } }
    val draftsCount = remember(events) { events.count { it.event.isDraft } }

    val filteredEvents = remember(events, searchQuery, selectedTab) {
        val base = when (selectedTab) {
            EventTabFilter.ACTIVE -> events.filter { !it.event.isDraft && it.event.isLive }
            EventTabFilter.PAST -> events.filter { !it.event.isDraft && !it.event.isLive }
            EventTabFilter.DRAFTS -> events.filter { it.event.isDraft }
        }
        if (searchQuery.isBlank()) {
            base
        } else {
            base.filter {
                it.event.title.contains(searchQuery, ignoreCase = true) ||
                        it.event.venue.contains(searchQuery, ignoreCase = true) ||
                        it.guests.any { g -> g.guestName.contains(searchQuery, ignoreCase = true) }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .pointerInput(isSearchExpanded) {
                if (isSearchExpanded) {
                    detectTapGestures(onTap = {
                        isSearchExpanded = false
                        focusManager.clearFocus()
                    })
                }
            }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            // Editorial Header: Title + Search & User Initials Avatar ("RB")
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Events",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.5).sp,
                                color = EditorialBlack
                            )
                        )
                        if (!currentUser?.name.isNullOrBlank()) {
                            Text(
                                text = "Welcome, ${currentUser?.name}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = EditorialGray500
                                )
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = {
                                isSearchExpanded = !isSearchExpanded
                                if (!isSearchExpanded) {
                                    searchQuery = ""
                                    focusManager.clearFocus()
                                }
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .springPress(scaleDown = 0.88f) {
                                    isSearchExpanded = !isSearchExpanded
                                    if (!isSearchExpanded) {
                                        searchQuery = ""
                                        focusManager.clearFocus()
                                    }
                                }
                                .testTag("toggle_search_button")
                        ) {
                            Icon(
                                imageVector = if (isSearchExpanded) Icons.Filled.Close else Icons.Outlined.Search,
                                contentDescription = if (isSearchExpanded) "Close Search" else "Search",
                                tint = EditorialBlack,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // User Initials Pill
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(EditorialBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentUser?.initials ?: "U",
                                color = PureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Expandable Search Bar
            if (isSearchExpanded || (events.isNotEmpty() && searchQuery.isNotBlank())) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_events_input"),
                            placeholder = {
                                Text(
                                    "Search events, venues, attendees...",
                                    color = EditorialGray400,
                                    fontSize = 14.sp
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = EditorialGray400,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { searchQuery = "" }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear search",
                                            tint = EditorialGray500,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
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
                    }
                }
            }

            // Filter Tabs (Active / Past / Drafts) with clean balanced pill layout
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(EditorialGray50)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SegmentedFilterPill(
                        text = "Active",
                        count = activeCount,
                        isSelected = selectedTab == EventTabFilter.ACTIVE,
                        onClick = { onTabChange(EventTabFilter.ACTIVE) },
                        modifier = Modifier.weight(1f),
                        testTag = "tab_active_events"
                    )
                    SegmentedFilterPill(
                        text = "Past",
                        count = pastCount,
                        isSelected = selectedTab == EventTabFilter.PAST,
                        onClick = { onTabChange(EventTabFilter.PAST) },
                        modifier = Modifier.weight(1f),
                        testTag = "tab_past_events"
                    )
                    SegmentedFilterPill(
                        text = "Drafts",
                        count = draftsCount,
                        isSelected = selectedTab == EventTabFilter.DRAFTS,
                        onClick = { onTabChange(EventTabFilter.DRAFTS) },
                        modifier = Modifier.weight(1f),
                        testTag = "tab_drafts_events"
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Events List or Empty State
            if (events.isEmpty()) {
                item {
                    EmptyEditorialEventsState(
                        onCreateClick = onCreateEventClick
                    )
                }
            } else if (filteredEvents.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = when (selectedTab) {
                                    EventTabFilter.ACTIVE -> "No active events right now."
                                    EventTabFilter.PAST -> "No past events recorded."
                                    EventTabFilter.DRAFTS -> "No saved drafts."
                                },
                                fontSize = 14.sp,
                                color = EditorialGray500
                            )
                            if (selectedTab == EventTabFilter.DRAFTS) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onCreateEventClick,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("CREATE NEW EVENT", fontSize = 11.sp, color = EditorialBlack)
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredEvents, key = { it.event.id }) { item ->
                    Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) {
                        EditorialEventCard(
                            eventWithGuests = item,
                            onClick = {
                                if (item.event.isDraft) {
                                    onDraftClick(item.event.id)
                                } else {
                                    onEventClick(item.event.id)
                                }
                            },
                            onVerifyClick = onVerifyClick,
                            onDeleteClick = if (item.event.isDraft) {
                                { draftToDelete = item.event }
                            } else null
                        )
                    }
                }
            }

            // Automation Active Callout Banner
            item {
                Spacer(modifier = Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(EditorialBlueBg)
                        .border(1.dp, EditorialBlueBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = EditorialBlueText,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Automation Active: System-wide SMS and Email access configured for rapid check-in delivery.",
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = EditorialBlueText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = onCreateEventClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 24.dp, bottom = 16.dp)
                .size(60.dp)
                .bounceClick(scaleDown = 0.92f, onClick = onCreateEventClick)
                .testTag("create_event_main_button"),
            shape = RoundedCornerShape(22.dp),
            containerColor = EditorialBlack,
            contentColor = PureWhite,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Create Event",
                modifier = Modifier.size(28.dp)
            )
        }

        // Delete Draft Confirmation Dialog
        if (draftToDelete != null) {
            AlertDialog(
                onDismissRequest = { draftToDelete = null },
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
                        text = "Are you sure you want to delete \"${draftToDelete?.title?.ifBlank { "Untitled Draft" }}\"? This action cannot be undone.",
                        fontSize = 14.sp,
                        color = EditorialGray700
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val draft = draftToDelete
                            draftToDelete = null
                            if (draft != null) {
                                onDeleteEvent(draft)
                            }
                        },
                        modifier = Modifier.testTag("confirm_delete_draft_button")
                    ) {
                        Text("Delete", color = AlertRed, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { draftToDelete = null }) {
                        Text("Cancel", color = EditorialBlack, fontWeight = FontWeight.Medium)
                    }
                }
            )
        }
    }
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

@Composable
fun EditorialEventCard(
    eventWithGuests: EventWithGuests,
    onClick: () -> Unit,
    onVerifyClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    val event = eventWithGuests.event
    val context = LocalContext.current

    val animatedProgress by animateFloatAsState(
        targetValue = eventWithGuests.checkedInPercentage,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "ProgressAnimation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .border(1.dp, EditorialGray100, RoundedCornerShape(32.dp))
            .bounceClick(scaleDown = 0.97f, onClick = onClick)
            .clickable(onClick = onClick)
            .testTag("event_card_${event.id}"),
        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            // Top Row: Title + Live/Upcoming Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            color = EditorialBlack
                        ),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${event.date.uppercase()} • ${event.time}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = EditorialGray500
                        )
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Status badge (Draft / Live / Paused)
                if (event.isDraft) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFEF3C7))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "DRAFT",
                            color = Color(0xFFB45309),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                } else if (event.isLive) {
                    Box(
                        modifier = Modifier
                            .pulseEffect(minAlpha = 0.75f, maxAlpha = 1.0f, durationMs = 1400)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldLight)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "LIVE",
                            color = EmeraldDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(EditorialGray200)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "PAUSED",
                            color = EditorialGray700,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Guest Checked in stats + Animated Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular Guest Avatar Count indicator (+48)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(EditorialGray200)
                        .border(2.dp, PureWhite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+${eventWithGuests.totalGuests}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = EditorialGray700
                    )
                }

                // Progress Bar and text
                Column(modifier = Modifier.weight(1f)) {
                    LinearProgressIndicator(
                        progress = { if (event.isDraft) 0f else animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = EditorialBlack,
                        trackColor = EditorialGray200
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (event.isDraft) {
                            "${eventWithGuests.totalGuests} GUESTS DRAFTED"
                        } else {
                            "${eventWithGuests.verifiedCount} / ${eventWithGuests.totalGuests} GUEST CHECKED IN"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = EditorialGray500
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Buttons: "VIEW LIST" or "CONTINUE EDITING" + "DELETE" (for drafts) + Share Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .bounceClick(scaleDown = 0.95f, onClick = onClick),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EditorialBlack,
                        contentColor = PureWhite
                    )
                ) {
                    Text(
                        text = if (event.isDraft) "CONTINUE EDITING" else "VIEW LIST",
                        color = PureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.5.sp
                    )
                }

                if (event.isDraft && onDeleteClick != null) {
                    OutlinedButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .height(44.dp)
                            .bounceClick(scaleDown = 0.95f, onClick = onDeleteClick)
                            .testTag("delete_draft_button_${event.id}"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AlertRed.copy(alpha = 0.05f),
                            contentColor = AlertRed
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Text(
                            text = "Delete",
                            color = AlertRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, EditorialBlack.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                        .springPress(scaleDown = 0.90f) {
                            val msg = "Check out the guest passes and schedule for ${event.title} at ${event.venue} on ${event.date}!"
                            DispatchHelper.shareGeneralText(context, msg, "Share Event Passes")
                        }
                        .clickable {
                            val msg = "Check out the guest passes and schedule for ${event.title} at ${event.venue} on ${event.date}!"
                            DispatchHelper.shareGeneralText(context, msg, "Share Event Passes")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share",
                        tint = EditorialBlack,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialQuickAccessCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp))
            .bounceClick(scaleDown = 0.94f, onClick = onClick)
            .clickable(onClick = onClick)
            .testTag(testTag),
        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = EditorialBlack,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = EditorialBlack
            )
        }
    }
}

@Composable
fun EmptyEditorialEventsState(
    onCreateClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(EditorialGray50)
                .border(1.dp, EditorialGray100, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = EditorialBlack
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "No Events Published",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = EditorialBlack
            )
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Create an event, import your guest list, and dispatch single-use QR passes directly via SMS or email.",
            style = MaterialTheme.typography.bodySmall.copy(
                color = EditorialGray500,
                fontSize = 13.sp
            ),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onCreateClick,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("empty_state_create_button")
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("CREATE EVENT", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.5.sp)
        }
    }
}

