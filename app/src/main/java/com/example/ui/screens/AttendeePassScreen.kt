package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.EventEntity
import com.example.data.model.GuestTicketEntity
import com.example.ui.components.bounceClick
import com.example.ui.components.springPress
import com.example.ui.theme.EditorialBlack
import com.example.ui.theme.EditorialGray100
import com.example.ui.theme.EditorialGray200
import com.example.ui.theme.EditorialGray300
import com.example.ui.theme.EditorialGray400
import com.example.ui.theme.EditorialGray50
import com.example.ui.theme.EditorialGray500
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PureWhite
import com.example.util.DispatchHelper
import com.example.util.EventPresets
import com.example.util.MorseCodeHelper
import com.example.util.TicketPdfGenerator

@Composable
fun AttendeePassScreen(
    guest: GuestTicketEntity?,
    event: EventEntity?,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current

    if (guest == null || event == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Text("Pass not found", color = EditorialBlack)
        }
        return
    }

    val preset = EventPresets.getPresetById(event.themePresetId)
    val morseDisplay = remember(guest.qrToken) {
        MorseCodeHelper.textToMorseDisplay(guest.qrToken.take(14))
    }

    // Generate Morse Code barcode bitmap
    val morseBitmap = remember(guest.qrToken) {
        MorseCodeHelper.generateMorseBitmap(
            morseContent = morseDisplay,
            tokenLabel = guest.qrToken,
            width = 600,
            height = 260,
            darkColor = Color(0xFF0F172A),
            lightColor = Color.White
        )
    }

    Scaffold(
        topBar = {
            // Standardized Editorial Header Matching Home Events Page
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Attendee Pass",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.5).sp,
                        color = EditorialBlack
                    )
                )

                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("attendee_pass_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = EditorialBlack
                    )
                }
            }
        },
        containerColor = PureWhite
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PureWhite),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Digital Pass Card (Editorial Look)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .border(1.dp, EditorialGray100, RoundedCornerShape(28.dp))
                        .testTag("digital_pass_card"),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column {
                        // Pass Header with Photo Backdrop & Guest Name
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .background(preset.gradient)
                        ) {
                            if (event.photoUri != null && event.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = event.photoUri,
                                    contentDescription = "Event Backdrop",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.45f))
                                    )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Top row: Pass badge & Status
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.7f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "MORSE ADMISSION PASS",
                                            color = PureWhite,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        )
                                    }

                                    if (guest.isVerified) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(EmeraldDark)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "✓ VERIFIED",
                                                color = PureWhite,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 1.0.sp
                                            )
                                        }
                                    }
                                }

                                // Guest Name & Event
                                Column {
                                    Text(
                                        text = guest.guestName,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = PureWhite
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = PureWhite.copy(alpha = 0.9f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Perforation Line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(EditorialGray100)
                        )

                        // Pass Details & Morse Code Centerpiece
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Event Metadata (Date, Time, Venue)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("DATE & TIME", fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("${event.date}\n${event.time}", fontWeight = FontWeight.Medium, fontSize = 12.sp, color = EditorialBlack)
                                }

                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text("VENUE", fontWeight = FontWeight.Bold, fontSize = 9.sp, letterSpacing = 1.0.sp, color = EditorialGray500)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(event.venue, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = EditorialBlack, textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 2)
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Morse Code Visual Barcode Block (Clean, unboxed)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .testTag("morse_code_display_box"),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = morseBitmap.asImageBitmap(),
                                    contentDescription = "Morse Code Pass for ${guest.guestName}",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Morse Pattern String & Play Audio Beep Button (Clean unboxed row)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "MORSE SEQUENCE",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = EditorialGray500
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = morseDisplay,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = EditorialBlack,
                                        lineHeight = 16.sp,
                                        softWrap = true
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(
                                    onClick = {
                                        MorseCodeHelper.playMorseAudio(context, guest.qrToken)
                                        Toast.makeText(context, "Transmitting Morse audio beeps...", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(EditorialGray100)
                                        .testTag("play_morse_audio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = "Play Morse Tone",
                                        tint = EditorialBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Token & Pass ID
                            Text(
                                text = "TOKEN: ${guest.qrToken.take(14).uppercase()}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = EditorialGray500
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "TICKET # ${guest.id.toString().padStart(5, '0')}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.0.sp,
                                color = EditorialBlack
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Security watermark (Clean, unboxed)
                            Text(
                                text = "Single-use admission ticket: Verified via optical Morse code scanner at entrance.",
                                fontSize = 10.sp,
                                color = EditorialGray500,
                                fontWeight = FontWeight.Medium,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Ticket PDF & Invitation Actions
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Primary Action: Generate PDF & Share via Google Drive / System
                    Button(
                        onClick = { TicketPdfGenerator.shareTicketPdf(context, guest, event) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .bounceClick(scaleDown = 0.95f) { TicketPdfGenerator.shareTicketPdf(context, guest, event) }
                            .testTag("share_pdf_drive_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SHARE PDF (SAVE TO GOOGLE DRIVE)", color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.0.sp)
                    }

                    // Direct SMS Pass trigger if phone exists
                    if (guest.phone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val cleanPhone = DispatchHelper.cleanPhoneNumber(guest.phone)
                                val msg = DispatchHelper.formatSmsInvitationMessage(guest.guestName, event, guest.qrToken)
                                val sent = DispatchHelper.sendSmsDirect(context, cleanPhone, msg)
                                if (sent) {
                                    Toast.makeText(context, "SMS sent to ${cleanPhone.ifBlank { guest.phone }}", Toast.LENGTH_SHORT).show()
                                } else {
                                    DispatchHelper.launchSmsApp(context, cleanPhone.ifBlank { guest.phone }, msg)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .bounceClick(scaleDown = 0.96f) {}
                                .testTag("send_sms_pass_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(15.dp), tint = EditorialBlack)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SEND SMS PASS TO ${guest.phone}", color = EditorialBlack, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
                        }
                    }

                    // Direct Email Pass trigger if email exists
                    if (guest.email.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                val subject = DispatchHelper.formatEmailSubject(event, guest.guestName)
                                val body = DispatchHelper.formatEmailBody(guest.guestName, event, guest.qrToken)
                                DispatchHelper.launchEmailApp(context, guest.email, subject, body)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .bounceClick(scaleDown = 0.96f) {
                                    val subject = DispatchHelper.formatEmailSubject(event, guest.guestName)
                                    val body = DispatchHelper.formatEmailBody(guest.guestName, event, guest.qrToken)
                                    DispatchHelper.launchEmailApp(context, guest.email, subject, body)
                                }
                                .testTag("send_email_pass_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                        ) {
                            Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(15.dp), tint = EditorialBlack)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SEND EMAIL PASS TO ${guest.email}", color = EditorialBlack, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
                        }
                    }
                }
            }
        }
    }
}
