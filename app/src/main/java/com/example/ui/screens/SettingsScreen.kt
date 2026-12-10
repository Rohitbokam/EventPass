package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.components.AppTopBar
import com.example.ui.components.bounceClick
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertRed
import com.example.ui.theme.EditorialBlack
import com.example.ui.theme.EditorialGray100
import com.example.ui.theme.EditorialGray200
import com.example.ui.theme.EditorialGray400
import com.example.ui.theme.EditorialGray50
import com.example.ui.theme.EditorialGray500
import com.example.ui.theme.EditorialGray700
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.PureWhite
import com.example.util.DriveSyncStatus
import com.example.util.GoogleUser

@Composable
fun SettingsScreen(
    currentUser: GoogleUser? = null,
    driveSyncStatus: DriveSyncStatus = DriveSyncStatus(),
    onSyncDriveClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    autoSendSms: Boolean,
    onToggleAutoSendSms: (Boolean) -> Unit,
    autoSendEmail: Boolean = true,
    onToggleAutoSendEmail: (Boolean) -> Unit = {},
    onPopulateSampleData: () -> Unit
) {
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasStoragePermission by remember {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        )
    }

    val multiplePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasSmsPermission = result[Manifest.permission.SEND_SMS] ?: hasSmsPermission
        val storageKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        hasStoragePermission = result[storageKey] ?: hasStoragePermission
    }

    val singleSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasSmsPermission = isGranted
    }

    val singleCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Settings"
            )
        },
        containerColor = PureWhite
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PureWhite),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Account Profile Card
            item {
                Text(
                    text = "ACCOUNT & CLOUD BACKUP",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = EditorialGray500
                )
                Spacer(modifier = Modifier.height(6.dp))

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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(EditorialBlack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUser?.initials ?: "EP",
                                        color = PureWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = currentUser?.name ?: "EventPass User",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = EditorialBlack
                                    )
                                    Text(
                                        text = currentUser?.email ?: "user@example.com",
                                        fontSize = 12.sp,
                                        color = EditorialGray500
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(EmeraldLight)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldDark,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "SIGNED IN",
                                        color = EmeraldDark,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Drive Sync Status Sub-card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(PureWhite)
                                .border(1.dp, EditorialGray100, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Folder,
                                        contentDescription = null,
                                        tint = EditorialBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Google Drive > ${driveSyncStatus.folderName}",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = EditorialBlack
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Status: ${driveSyncStatus.message}",
                                    fontSize = 11.sp,
                                    color = EditorialGray500
                                )
                                Text(
                                    text = "Last synced: ${driveSyncStatus.lastSyncFormatted}",
                                    fontSize = 10.sp,
                                    color = EditorialGray400
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSyncDriveClick()
                                    Toast.makeText(context, "Syncing events and drafts to Google Drive...", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .bounceClick(scaleDown = 0.95f) {
                                        onSyncDriveClick()
                                        Toast.makeText(context, "Syncing events and drafts to Google Drive...", Toast.LENGTH_SHORT).show()
                                    }
                                    .testTag("sync_drive_now_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack)
                            ) {
                                if (driveSyncStatus.isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = PureWhite, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SYNCING...", fontSize = 10.sp, color = PureWhite, letterSpacing = 1.0.sp)
                                } else {
                                    Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(15.dp), tint = PureWhite)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("SYNC DRIVE NOW", fontSize = 10.sp, color = PureWhite, letterSpacing = 1.0.sp)
                                }
                            }

                            OutlinedButton(
                                onClick = onSignOutClick,
                                modifier = Modifier
                                    .height(42.dp)
                                    .bounceClick(scaleDown = 0.95f, onClick = onSignOutClick)
                                    .testTag("sign_out_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = ButtonDefaults.outlinedButtonBorder.copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(AlertRed.copy(alpha = 0.4f))
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AlertRed, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SIGN OUT", color = AlertRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            }
                        }
                    }
                }
            }

            // Header
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "SYSTEM ACCESS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = EditorialGray500
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Permissions & Dispatch",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Light,
                        color = EditorialBlack,
                        fontSize = 24.sp
                    )
                )
                Text(
                    text = "Configure hardware sensors and automated invitation dispatch protocols.",
                    style = MaterialTheme.typography.bodySmall.copy(color = EditorialGray500)
                )
            }

            // Quick Auto-Grant All Button
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = EditorialBlack, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Automatic Permission Setup", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = EditorialBlack)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Grant SMS and Camera permissions simultaneously so invitations and check-in verifications execute smoothly.",
                            fontSize = 11.sp,
                            color = EditorialGray500
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val perms = mutableListOf(
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.SEND_SMS
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    perms.add(Manifest.permission.READ_MEDIA_IMAGES)
                                } else {
                                    perms.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                                }
                                multiplePermissionLauncher.launch(perms.toTypedArray())
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("request_all_permissions_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = PureWhite, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("GRANT ALL PERMISSIONS", color = PureWhite, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 1.0.sp)
                        }
                    }
                }
            }

            // Individual Permission Tiles
            item {
                Text("INDIVIDUAL HARDWARE ACCESS", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp, color = EditorialGray500)
            }

            item {
                PermissionItemCard(
                    title = "Send SMS Messages",
                    description = "Used to dispatch invitation text messages and unique QR pass links directly to guests' mobile numbers.",
                    icon = Icons.Filled.Message,
                    isGranted = hasSmsPermission,
                    onRequestClick = { singleSmsLauncher.launch(Manifest.permission.SEND_SMS) }
                )
            }

            item {
                PermissionItemCard(
                    title = "Camera Access",
                    description = "Used for rapid live QR code scanning and instant ticket validation at venue check-in.",
                    icon = Icons.Filled.CameraAlt,
                    isGranted = hasCameraPermission,
                    onRequestClick = { singleCameraLauncher.launch(Manifest.permission.CAMERA) }
                )
            }

            item {
                PermissionItemCard(
                    title = "Photos & Storage Access",
                    description = "Used to select custom event banner photos for the pass background.",
                    icon = Icons.Filled.PhotoLibrary,
                    isGranted = hasStoragePermission,
                    onRequestClick = {
                        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Manifest.permission.READ_MEDIA_IMAGES
                        } else {
                            Manifest.permission.READ_EXTERNAL_STORAGE
                        }
                        singleSmsLauncher.launch(perm)
                    }
                )
            }

            // Preferences
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("AUTOMATION PROTOCOLS", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp, color = EditorialGray500)
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, EditorialGray100, RoundedCornerShape(20.dp)),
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
                                Text("Automated SMS Dispatch", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = EditorialBlack)
                                Text(
                                    "Sends text invitations with event details and unique single-use QR pass links directly to attendees' phone numbers.",
                                    fontSize = 11.sp,
                                    color = EditorialGray500
                                )
                            }

                            Switch(
                                checked = autoSendSms,
                                onCheckedChange = onToggleAutoSendSms,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = EditorialBlack,
                                    uncheckedThumbColor = PureWhite,
                                    uncheckedTrackColor = EditorialGray200
                                ),
                                modifier = Modifier.testTag("auto_send_sms_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Automated Email Dispatch", fontWeight = FontWeight.Medium, fontSize = 14.sp, color = EditorialBlack)
                                Text(
                                    "Prepares and sends formal digital email invitations with individual attendee entry passes and event schedule.",
                                    fontSize = 11.sp,
                                    color = EditorialGray500
                                )
                            }

                            Switch(
                                checked = autoSendEmail,
                                onCheckedChange = onToggleAutoSendEmail,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = EditorialBlack,
                                    uncheckedThumbColor = PureWhite,
                                    uncheckedTrackColor = EditorialGray200
                                ),
                                modifier = Modifier.testTag("auto_send_email_switch")
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, EditorialGray100, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = EditorialBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Single-Use Pass Security", fontWeight = FontWeight.Medium, fontSize = 13.sp, color = EditorialBlack)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Every ticket pass includes a unique cryptographic token. Once scanned and verified at the door, the pass is locked permanently to prevent reuse.",
                            fontSize = 11.sp,
                            color = EditorialGray500,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Demo Data & Utilities
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("DEMONSTRATION UTILITY", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.2.sp, color = EditorialGray500)
            }

            item {
                OutlinedButton(
                    onClick = onPopulateSampleData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("populate_demo_data_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EditorialGray200))
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = EditorialBlack)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("RELOAD SAMPLE DATA & PASSES", color = EditorialBlack, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.8.sp)
                }
            }

            // App info
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "EVENTPASS EDITION 2026",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.5.sp,
                        color = EditorialBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "made with love by rohit bokam",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = EditorialGray500,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionItemCard(
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    onRequestClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, EditorialGray100, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = EditorialGray50),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(EditorialGray100),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = EditorialBlack)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(title, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = EditorialBlack)
                        Text(
                            text = if (isGranted) "AUTHORIZED" else "ACCESS REQUIRED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = if (isGranted) EmeraldDark else EditorialGray400
                        )
                    }
                }

                if (isGranted) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(EmeraldLight)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(11.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ACTIVE", color = EmeraldDark, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        }
                    }
                } else {
                    Button(
                        onClick = onRequestClick,
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EditorialBlack, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text("GRANT", color = PureWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(description, fontSize = 11.sp, color = EditorialGray500)
        }
    }
}
