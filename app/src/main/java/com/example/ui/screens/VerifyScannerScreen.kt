package com.example.ui.screens

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.model.EventEntity
import com.example.data.model.GuestTicketEntity
import com.example.data.repository.VerificationResult
import com.example.ui.components.bounceClick
import com.example.ui.components.pulseEffect
import com.example.ui.components.rememberScanningOffset
import com.example.ui.components.springPress
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedLight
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
import com.example.ui.viewmodel.VerificationUiState
import com.example.util.MorseCodeAnalyzer
import com.example.util.MorseCodeHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

@Composable
fun VerifyScannerScreen(
    uiState: VerificationUiState,
    torchEnabled: Boolean,
    continuousScan: Boolean,
    recentVerifications: List<VerificationResult>,
    onBackClick: () -> Unit,
    onQrScanned: (String, Context) -> Unit,
    onManualCodeSubmit: (String, Context) -> Unit,
    onDismissModal: () -> Unit,
    onToggleTorch: (Boolean) -> Unit,
    onToggleContinuousScan: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var isScanningPaused by remember { mutableStateOf(false) }
    var manualCodeInput by remember { mutableStateOf("") }
    var showManualInput by remember { mutableStateOf(false) }
    var zoomRatio by remember { androidx.compose.runtime.mutableFloatStateOf(1.0f) }
    var tapFocusPoint by remember { mutableStateOf<android.graphics.PointF?>(null) }

    // Dynamic states for camera analyzer
    val currentContinuousScan by rememberUpdatedState(continuousScan)
    val currentUiState by rememberUpdatedState(uiState)
    val currentIsScanningPaused by rememberUpdatedState(isScanningPaused)
    val currentOnQrScanned by rememberUpdatedState(onQrScanned)

    var lastScannedToken by remember { mutableStateOf("") }
    var lastScannedTimestamp by remember { mutableStateOf(0L) }

    LaunchedEffect(torchEnabled, cameraInstance) {
        cameraInstance?.cameraControl?.enableTorch(torchEnabled)
    }

    LaunchedEffect(zoomRatio, cameraInstance) {
        cameraInstance?.cameraControl?.setZoomRatio(zoomRatio)
    }

    LaunchedEffect(tapFocusPoint) {
        if (tapFocusPoint != null) {
            kotlinx.coroutines.delay(1500)
            tapFocusPoint = null
        }
    }

    // Reset single-scan pause when result modal is dismissed or continuous mode is turned on
    LaunchedEffect(uiState, continuousScan) {
        if (uiState is VerificationUiState.Idle) {
            isScanningPaused = false
        }
        // In continuous mode, auto-dismiss result card after 1.8s so next attendees can be scanned seamlessly
        if (continuousScan && uiState !is VerificationUiState.Idle && uiState !is VerificationUiState.Scanning) {
            kotlinx.coroutines.delay(1800)
            onDismissModal()
        }
    }

    // Ensure camera and background thread stop immediately when screen is exited
    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                cameraProviderRef?.unbindAll()
                cameraExecutor.shutdown()
            } catch (_: Exception) {}
        }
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
                    text = "Morse Scanner",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.5).sp,
                        color = EditorialBlack
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onToggleTorch(!torchEnabled) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("toggle_torch_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = "Flashlight",
                            tint = if (torchEnabled) AlertAmber else EditorialBlack
                        )
                    }

                    IconButton(
                        onClick = {
                            try {
                                cameraProviderRef?.unbindAll()
                            } catch (_: Exception) {}
                            onBackClick()
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("scanner_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = EditorialBlack
                        )
                    }
                }
            }
        },
        containerColor = PureWhite
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PureWhite)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Camera Viewfinder Section
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(EditorialBlack)
                ) {
                    // CameraX Preview View
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                setOnTouchListener { _, event ->
                                    if (event.action == android.view.MotionEvent.ACTION_UP) {
                                        val factory = meteringPointFactory
                                        val point = factory.createPoint(event.x, event.y)
                                        val action = androidx.camera.core.FocusMeteringAction.Builder(
                                            point,
                                            androidx.camera.core.FocusMeteringAction.FLAG_AF or androidx.camera.core.FocusMeteringAction.FLAG_AE
                                        ).setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS).build()
                                        cameraInstance?.cameraControl?.startFocusAndMetering(action)
                                        tapFocusPoint = android.graphics.PointF(event.x, event.y)
                                    }
                                    true
                                }
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                            cameraProviderFuture.addListener({
                                try {
                                    val cameraProvider = cameraProviderFuture.get()
                                    cameraProviderRef = cameraProvider
                                    val preview = Preview.Builder()
                                        .setTargetResolution(android.util.Size(1280, 720))
                                        .build().also {
                                            it.surfaceProvider = previewView.surfaceProvider
                                        }

                                    val imageAnalysis = ImageAnalysis.Builder()
                                        .setTargetResolution(android.util.Size(1280, 720))
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also {
                                            it.setAnalyzer(cameraExecutor, MorseCodeAnalyzer { scannedToken ->
                                                val isContinuous = currentContinuousScan
                                                val state = currentUiState
                                                val paused = currentIsScanningPaused
                                                val now = System.currentTimeMillis()

                                                if (isContinuous) {
                                                    // In continuous mode, ignore duplicate rapid triggers of same token within 2.5s
                                                    if (scannedToken == lastScannedToken && (now - lastScannedTimestamp) < 2500L) {
                                                        return@MorseCodeAnalyzer
                                                    }
                                                    if (state is VerificationUiState.Scanning) {
                                                        return@MorseCodeAnalyzer
                                                    }
                                                    lastScannedToken = scannedToken
                                                    lastScannedTimestamp = now
                                                    currentOnQrScanned(scannedToken, ctx)
                                                } else {
                                                    // Single scan mode
                                                    if (paused || state !is VerificationUiState.Idle) {
                                                        return@MorseCodeAnalyzer
                                                    }
                                                    isScanningPaused = true
                                                    lastScannedToken = scannedToken
                                                    lastScannedTimestamp = now
                                                    currentOnQrScanned(scannedToken, ctx)
                                                }
                                            })
                                        }

                                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                    cameraProvider.unbindAll()
                                    cameraInstance = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        cameraSelector,
                                        preview,
                                        imageAnalysis
                                    )
                                    cameraInstance?.cameraControl?.setZoomRatio(zoomRatio)
                                } catch (_: Exception) {}
                            }, ContextCompat.getMainExecutor(ctx))

                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Visual Tap-to-Focus indicator ring
                    tapFocusPoint?.let { point ->
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = AlertAmber,
                                radius = 28.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(point.x, point.y),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                            )
                        }
                    }

                    // Laser Scanning Bar
                    val scanOffset = rememberScanningOffset()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .padding(horizontal = 32.dp)
                            .align(Alignment.TopCenter)
                            .padding(top = (scanOffset * 280).dp)
                            .background(PureWhite)
                    )

                    // Top Finder Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldDark)
                                    .pulseEffect()
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OPTICAL MORSE SENSOR",
                                color = PureWhite,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        // Manual Keypad Toggle
                        IconButton(
                            onClick = { showManualInput = !showManualInput },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .testTag("toggle_manual_keypad_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "Manual Code Entry",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Scanner Target Focus Bracket
                    Box(
                        modifier = Modifier
                            .size(200.dp, 130.dp)
                            .align(Alignment.Center)
                            .border(1.5.dp, PureWhite.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "• • • — — — • • •",
                                color = PureWhite.copy(alpha = 0.9f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ALIGN MORSE CODE PASS",
                                color = PureWhite.copy(alpha = 0.75f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.0.sp
                            )
                        }
                    }

                    // Quick Zoom Toggle Pill (1.0x / 2.0x)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 38.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, if (zoomRatio > 1.0f) AlertAmber else PureWhite.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .clickable {
                                zoomRatio = if (zoomRatio > 1.0f) 1.0f else 2.0f
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (zoomRatio > 1.0f) "2.0×" else "1.0×",
                            color = if (zoomRatio > 1.0f) AlertAmber else PureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Bottom info bar in viewfinder
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(vertical = 6.dp, horizontal = 12.dp)
                    ) {
                        Text(
                            text = "Point camera at QR, token code, or SMS pass • Tap screen to focus",
                            color = PureWhite.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                // Controls & History Section
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Manual Morse/Token Input Card
                    if (showManualInput) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                                border = androidx.compose.foundation.BorderStroke(1.dp, EditorialGray100)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "MANUAL MORSE OR TOKEN VERIFICATION",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.8.sp,
                                        color = EditorialGray500
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = manualCodeInput,
                                            onValueChange = { manualCodeInput = it },
                                            placeholder = { Text("e.g. 7K9X or SMS text", fontSize = 12.sp, color = EditorialGray400) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("manual_token_input_field"),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = PureWhite,
                                                unfocusedContainerColor = PureWhite,
                                                focusedBorderColor = EditorialBlack,
                                                unfocusedBorderColor = EditorialGray200,
                                                focusedTextColor = EditorialBlack,
                                                unfocusedTextColor = EditorialBlack
                                            )
                                        )
                                        Button(
                                            onClick = {
                                                if (manualCodeInput.isNotBlank()) {
                                                    var token = manualCodeInput.trim()
                                                    if (token.contains("•") || token.contains("—") || token.matches(Regex("^[.\\- /]+$"))) {
                                                        token = MorseCodeHelper.morseToText(token)
                                                    }
                                                    onManualCodeSubmit(token, context)
                                                    manualCodeInput = ""
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EditorialBlack,
                                                contentColor = PureWhite
                                            ),
                                            modifier = Modifier.testTag("manual_token_submit_button")
                                        ) {
                                            Text(
                                                text = "SUBMIT",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite,
                                                letterSpacing = 0.8.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Scanner Settings (Continuous scan switch)
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(EditorialGray50)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Continuous Scanning",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EditorialBlack
                                )
                                Text(
                                    text = "Auto-dismiss verified passes to speed door queue",
                                    fontSize = 11.sp,
                                    color = EditorialGray500
                                )
                            }
                            Switch(
                                checked = continuousScan,
                                onCheckedChange = onToggleContinuousScan,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = EditorialBlack,
                                    uncheckedThumbColor = EditorialGray500,
                                    uncheckedTrackColor = EditorialGray200
                                )
                            )
                        }
                    }

                    // Recent Verifications History Section
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = null,
                                    tint = EditorialGray500,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SESSION VERIFICATIONS",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.0.sp,
                                    color = EditorialGray500
                                )
                            }
                            Text(
                                text = "${recentVerifications.size} scanned",
                                fontSize = 11.sp,
                                color = EditorialGray400,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (recentVerifications.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No passes verified in this session yet",
                                    fontSize = 12.sp,
                                    color = EditorialGray400
                                )
                            }
                        }
                    } else {
                        items(recentVerifications) { result ->
                            RecentVerificationItem(result = result)
                        }
                    }
                }
            }

            // Real-time Result Overlay Modal Card
            AnimatedVisibility(
                visible = uiState !is VerificationUiState.Idle,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                when (uiState) {
                    is VerificationUiState.Success -> {
                        VerificationSuccessCard(
                            guest = uiState.guest,
                            event = uiState.event,
                            onDismiss = onDismissModal,
                            onPlayMorseAudio = {
                                MorseCodeHelper.playMorseAudio(context, uiState.guest.qrToken)
                            }
                        )
                    }
                    is VerificationUiState.AlreadyVerified -> {
                        VerificationAlreadyUsedCard(
                            guest = uiState.guest,
                            event = uiState.event,
                            onDismiss = onDismissModal
                        )
                    }
                    is VerificationUiState.EventNotLive -> {
                        VerificationEventNotLiveCard(
                            guest = uiState.guest,
                            event = uiState.event,
                            onDismiss = onDismissModal
                        )
                    }
                    is VerificationUiState.Invalid -> {
                        VerificationInvalidCard(
                            token = uiState.rawCode,
                            onDismiss = onDismissModal
                        )
                    }
                    else -> {}
                }
            }
        }
    }
}

@Composable
fun VerificationSuccessCard(
    guest: GuestTicketEntity,
    event: EventEntity?,
    onDismiss: () -> Unit,
    onPlayMorseAudio: () -> Unit
) {
    val morseDisplay = MorseCodeHelper.textToMorseDisplay(guest.qrToken.take(12))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_success_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldLight),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, EmeraldDark)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Success",
                        tint = EmeraldDark,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ADMISSION GRANTED",
                        color = EmeraldDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.0.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorialBlack, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = guest.guestName,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = EditorialBlack
                )
            )

            if (event != null) {
                Text(
                    text = event.title,
                    fontSize = 13.sp,
                    color = EditorialGray700,
                    fontWeight = FontWeight.Medium
                )
            }

            // Morse Pattern & Audio trigger
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PureWhite)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MORSE ADMISSION PATTERN",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = EditorialGray500,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = morseDisplay,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = EditorialBlack
                    )
                }

                IconButton(
                    onClick = onPlayMorseAudio,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(EditorialGray50)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeUp,
                        contentDescription = "Play Morse Tone",
                        tint = EditorialBlack,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Token: ${guest.qrToken}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = EditorialGray500
                )
                Text(
                    text = "Pass Verified ✓",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldDark
                )
            }
        }
    }
}

@Composable
fun VerificationAlreadyUsedCard(
    guest: GuestTicketEntity,
    event: EventEntity?,
    onDismiss: () -> Unit
) {
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val verifiedTimeString = guest.verifiedAt?.let { timeFormat.format(Date(it)) } ?: "earlier"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_already_verified_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = EditorialGray100),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, AlertAmber)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = AlertAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ALREADY CHECKED IN",
                        color = EditorialBlack,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.0.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorialBlack, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = guest.guestName,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = EditorialBlack
            )

            Text(
                text = "This pass was already verified at $verifiedTimeString${if (event != null) " for ${event.title}" else ""}.",
                fontSize = 12.sp,
                color = EditorialGray700
            )

            Text(
                text = "Token: ${guest.qrToken}",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = EditorialGray500
            )
        }
    }
}

@Composable
fun VerificationEventNotLiveCard(
    guest: GuestTicketEntity,
    event: EventEntity,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_event_not_live_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = EditorialGray100),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, EditorialGray400)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EVENT NOT LIVE",
                    color = EditorialBlack,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 1.0.sp
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorialBlack, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = guest.guestName,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = EditorialBlack
            )

            Text(
                text = "${event.title} is currently paused or inactive.",
                fontSize = 12.sp,
                color = EditorialGray700
            )
        }
    }
}

@Composable
fun VerificationInvalidCard(
    token: String,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("verification_invalid_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = AlertRedLight),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, AlertRed)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Error,
                        contentDescription = "Error",
                        tint = AlertRed,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "INVALID MORSE CODE PASS",
                        color = AlertRed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.0.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorialBlack, modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = "No matching attendee found for token:\n$token",
                fontSize = 12.sp,
                color = EditorialBlack
            )
        }
    }
}

@Composable
fun RecentVerificationItem(result: VerificationResult) {
    when (result) {
        is VerificationResult.Success -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PureWhite)
                    .border(1.dp, EditorialGray100, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = result.guest.guestName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = EditorialBlack
                    )
                    if (result.event != null) {
                        Text(
                            text = result.event.title,
                            fontSize = 11.sp,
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
                    Text(
                        text = "ADMITTED ✓",
                        color = EmeraldDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        is VerificationResult.AlreadyVerified -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PureWhite)
                    .border(1.dp, EditorialGray100, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = result.guest.guestName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = EditorialBlack
                    )
                    Text(
                        text = "Duplicate Check-in Attempt",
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
                    Text(
                        text = "DUPLICATE",
                        color = EditorialBlack,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        is VerificationResult.EventNotLive -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PureWhite)
                    .border(1.dp, EditorialGray100, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = result.guest.guestName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = EditorialBlack
                    )
                    Text(
                        text = "${result.event.title} (Paused)",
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
                    Text(
                        text = "NOT LIVE",
                        color = EditorialBlack,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        is VerificationResult.InvalidTicket -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PureWhite)
                    .border(1.dp, EditorialGray100, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Unknown: ${result.rawToken.take(12)}",
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = AlertRed
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AlertRedLight)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "INVALID",
                        color = AlertRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
