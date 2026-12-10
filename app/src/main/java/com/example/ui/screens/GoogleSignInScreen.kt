package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.bounceClick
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

enum class AuthScreenState {
    WELCOME,          // Landing page: Shows only "SIGN IN" button & "Don't have an account? Sign Up"
    SIGN_IN,          // Dedicated page: Shows email and password placeholders
    SIGN_UP,          // Dedicated page: Shows name, email and password placeholders
    VERIFY_EMAIL,     // Firebase Email verification page shown after signing up
    FORGOT_PASSWORD   // Dedicated forgot password page
}

@Composable
fun GoogleSignInScreen(
    onSignInSuccess: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val authManager = remember { com.example.util.GoogleAuthManager.getInstance(context) }

    var currentScreenState by remember { mutableStateOf(AuthScreenState.WELCOME) }
    var isLoading by remember { mutableStateOf(false) }
    var isCheckingVerification by remember { mutableStateOf(false) }
    var isSendingResetEmail by remember { mutableStateOf(false) }
    var resetEmailSentSuccess by remember { mutableStateOf(false) }

    // Form fields
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var resetEmailInput by remember { mutableStateOf("") }
    var resetErrorMessage by remember { mutableStateOf<String?>(null) }
    var passwordVisible by remember { mutableStateOf(false) }

    // Errors & feedback
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isAccountNotFound by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(false) }

    // Slogan Typewriter Animation
    val slogans = remember {
        listOf(
            "Pass to Every Moment.",
            "Access Every Experience.",
            "Where Every Event Begins.",
            "Curate. Connect. Experience.",
            "One Pass. Endless Events."
        )
    }
    var currentSloganIndex by remember { mutableIntStateOf(0) }
    var displayedSloganText by remember { mutableStateOf("") }
    var isCursorVisible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    // Blinking cursor
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            isCursorVisible = !isCursorVisible
        }
    }

    // Typing and backspacing loop
    LaunchedEffect(Unit) {
        while (true) {
            val slogan = slogans[currentSloganIndex]
            for (i in 1..slogan.length) {
                displayedSloganText = slogan.substring(0, i)
                delay(65)
            }
            delay(2000)
            for (i in slogan.length downTo 0) {
                displayedSloganText = slogan.substring(0, i)
                delay(30)
            }
            delay(400)
            currentSloganIndex = (currentSloganIndex + 1) % slogans.size
        }
    }

    val clearAuthInputs = {
        nameInput = ""
        emailInput = ""
        passwordInput = ""
        errorMessage = null
        isAccountNotFound = false
        passwordVisible = false
    }

    // Handle system back gesture / back button navigation
    BackHandler(enabled = currentScreenState != AuthScreenState.WELCOME) {
        clearAuthInputs()
        currentScreenState = AuthScreenState.WELCOME
    }

    val handleFormSubmit = {
        focusManager.clearFocus()
        val cleanEmail = emailInput.trim()
        val cleanPassword = passwordInput.trim()
        val cleanName = nameInput.trim()

        if (currentScreenState == AuthScreenState.SIGN_UP && cleanName.isEmpty()) {
            errorMessage = "Please enter your name"
            isAccountNotFound = false
        } else if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            errorMessage = "Please enter a valid email address"
            isAccountNotFound = false
        } else if (cleanPassword.length < 6) {
            errorMessage = "Password must be at least 6 characters"
            isAccountNotFound = false
        } else {
            errorMessage = null
            isAccountNotFound = false
            isLoading = true

            if (currentScreenState == AuthScreenState.SIGN_IN) {
                authManager.signInWithEmailPassword(cleanEmail, cleanPassword) { success, accountNotFound, err ->
                    isLoading = false
                    if (success) {
                        Toast.makeText(context, "Welcome back!", Toast.LENGTH_SHORT).show()
                        onSignInSuccess()
                    } else {
                        isAccountNotFound = accountNotFound
                        errorMessage = err ?: "Sign in failed. Check your email and password."
                    }
                }
            } else {
                // Sign Up: creates account and sends Firebase verification email
                authManager.signUpWithEmailPassword(cleanName, cleanEmail, cleanPassword, sendVerification = true) { success, requiresVerification, err ->
                    isLoading = false
                    if (success) {
                        if (requiresVerification) {
                            errorMessage = null
                            isAccountNotFound = false
                            currentScreenState = AuthScreenState.VERIFY_EMAIL
                        } else {
                            Toast.makeText(context, "Account created successfully!", Toast.LENGTH_SHORT).show()
                            onSignInSuccess()
                        }
                    } else {
                        errorMessage = err ?: "Sign up failed. Please try again."
                        isAccountNotFound = false
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .testTag("auth_screen")
    ) {
        AnimatedContent(
            targetState = currentScreenState,
            transitionSpec = {
                if (targetState != AuthScreenState.WELCOME && initialState == AuthScreenState.WELCOME) {
                    slideInHorizontally { width -> width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> -width } + fadeOut()
                } else if (targetState == AuthScreenState.WELCOME) {
                    slideInHorizontally { width -> -width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> width } + fadeOut()
                } else {
                    fadeIn() togetherWith fadeOut()
                }
            },
            label = "AuthScreenTransition"
        ) { screenState ->
            when (screenState) {
                AuthScreenState.WELCOME -> {
                    // SCREEN 1: Landing UI with SIGN IN button & "Don't have an account? Sign Up"
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 28.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedVisibility(
                            visible = isVisible,
                            enter = fadeIn() + slideInVertically(initialOffsetY = { 30 })
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // App Logo & Brand Banner (Matching uploaded EVENTPASS artwork)
                                Image(
                                    painter = painterResource(id = R.drawable.ic_eventpass_banner),
                                    contentDescription = "EventPass - Events Made Effortless",
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .height(130.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                // Slogan with Typing Animation & Blinking Cursor
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = displayedSloganText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 16.sp,
                                                color = EditorialGray700,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.2.sp
                                            ),
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "|",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 17.sp,
                                                color = if (isCursorVisible) EditorialBlack else Color.Transparent,
                                                fontWeight = FontWeight.Normal
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(28.dp))

                                // SIGN IN Primary Button
                                Button(
                                    onClick = {
                                        clearAuthInputs()
                                        currentScreenState = AuthScreenState.SIGN_IN
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .bounceClick(scaleDown = 0.97f) {
                                            clearAuthInputs()
                                            currentScreenState = AuthScreenState.SIGN_IN
                                        }
                                        .testTag("welcome_signin_button"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EditorialBlack,
                                        contentColor = PureWhite
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(
                                        defaultElevation = 3.dp,
                                        pressedElevation = 1.dp
                                    )
                                ) {
                                    Text(
                                        text = "SIGN IN",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp,
                                            fontSize = 15.sp,
                                            color = PureWhite
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Don't have an account? Sign Up
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Don't have an account? ",
                                        fontSize = 13.sp,
                                        color = EditorialGray500
                                    )
                                    Text(
                                        text = "Sign Up",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EditorialBlack,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable {
                                                clearAuthInputs()
                                                currentScreenState = AuthScreenState.SIGN_UP
                                            }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .testTag("welcome_signup_link")
                                    )
                                }
                            }
                        }
                    }
                }

                AuthScreenState.SIGN_IN, AuthScreenState.SIGN_UP -> {
                    // SCREEN 2: Dedicated Sign In / Sign Up Form Page (Centered vertically)
                    val isSignUp = screenState == AuthScreenState.SIGN_UP

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    ) {
                        // Top Back Button
                        IconButton(
                            onClick = {
                                clearAuthInputs()
                                currentScreenState = AuthScreenState.WELCOME
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EditorialGray50)
                                .testTag("auth_form_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = EditorialBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Center content
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Form Card Container
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp)),
                                colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isSignUp) "Sign Up" else "Sign In",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = EditorialBlack,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = if (isSignUp) "Enter your name, email and password to register" else "Enter your email and password to sign in",
                                        fontSize = 12.sp,
                                        color = EditorialGray500,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(24.dp))

                                    // Name Field (Sign Up only)
                                    if (isSignUp) {
                                        OutlinedTextField(
                                            value = nameInput,
                                            onValueChange = {
                                                nameInput = it
                                                errorMessage = null
                                                isAccountNotFound = false
                                            },
                                            placeholder = {
                                                Text(
                                                    text = "Name",
                                                    color = EditorialGray400,
                                                    fontSize = 14.sp
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Person,
                                                    contentDescription = "Name",
                                                    tint = EditorialGray500,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Text,
                                                imeAction = ImeAction.Next
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_name_field"),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = EditorialBlack,
                                                unfocusedTextColor = EditorialBlack,
                                                focusedPlaceholderColor = EditorialGray400,
                                                unfocusedPlaceholderColor = EditorialGray400,
                                                focusedBorderColor = EditorialBlack,
                                                unfocusedBorderColor = EditorialGray200,
                                                focusedContainerColor = PureWhite,
                                                unfocusedContainerColor = PureWhite,
                                                cursorColor = EditorialBlack
                                            )
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))
                                    }

                                    // Email Field (Placeholder: "Email")
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = {
                                            emailInput = it
                                            errorMessage = null
                                            isAccountNotFound = false
                                        },
                                        placeholder = {
                                            Text(
                                                text = "Email",
                                                color = EditorialGray400,
                                                fontSize = 14.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Email,
                                                contentDescription = "Email",
                                                tint = EditorialGray500,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_email_field"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = EditorialBlack,
                                            unfocusedTextColor = EditorialBlack,
                                            focusedPlaceholderColor = EditorialGray400,
                                            unfocusedPlaceholderColor = EditorialGray400,
                                            focusedBorderColor = EditorialBlack,
                                            unfocusedBorderColor = EditorialGray200,
                                            focusedContainerColor = PureWhite,
                                            unfocusedContainerColor = PureWhite,
                                            cursorColor = EditorialBlack
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Password Field (Placeholder: "Password")
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = {
                                            passwordInput = it
                                            errorMessage = null
                                            isAccountNotFound = false
                                        },
                                        placeholder = {
                                            Text(
                                                text = "Password",
                                                color = EditorialGray400,
                                                fontSize = 14.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Password",
                                                tint = EditorialGray500,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                Icon(
                                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                                    tint = EditorialGray500,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        },
                                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { handleFormSubmit() }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("auth_password_field"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = EditorialBlack,
                                            unfocusedTextColor = EditorialBlack,
                                            focusedPlaceholderColor = EditorialGray400,
                                            unfocusedPlaceholderColor = EditorialGray400,
                                            focusedBorderColor = EditorialBlack,
                                            unfocusedBorderColor = EditorialGray200,
                                            focusedContainerColor = PureWhite,
                                            unfocusedContainerColor = PureWhite,
                                            cursorColor = EditorialBlack
                                        )
                                    )

                                    // Forgot Password Link (Sign In only)
                                    if (!isSignUp) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Text(
                                                text = "Forgot Password?",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = EditorialBlack,
                                                modifier = Modifier
                                                    .clickable {
                                                        resetEmailInput = emailInput.trim()
                                                        resetErrorMessage = null
                                                        resetEmailSentSuccess = false
                                                        currentScreenState = AuthScreenState.FORGOT_PASSWORD
                                                    }
                                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                                    .testTag("forgot_password_link")
                                            )
                                        }
                                    }

                                    // Error message display
                                    if (errorMessage != null) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = errorMessage ?: "",
                                            color = AlertRed,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_error_message")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(24.dp))

                                    // Submit Button
                                    Button(
                                        onClick = { handleFormSubmit() },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .bounceClick(scaleDown = 0.97f) {
                                                if (!isLoading) handleFormSubmit()
                                            }
                                            .testTag("auth_submit_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EditorialBlack,
                                            contentColor = PureWhite,
                                            disabledContainerColor = EditorialGray400,
                                            disabledContentColor = PureWhite
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = PureWhite,
                                                strokeWidth = 2.5.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = if (isSignUp) "CREATING ACCOUNT..." else "SIGNING IN...",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite,
                                                letterSpacing = 1.0.sp
                                            )
                                        } else {
                                            Text(
                                                text = if (isSignUp) "SIGN UP" else "SIGN IN",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PureWhite,
                                                letterSpacing = 1.2.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    // Switch between Sign In & Sign Up
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = if (isSignUp) "Already have an account? " else "Don't have an account? ",
                                            fontSize = 13.sp,
                                            color = EditorialGray500
                                        )
                                        Text(
                                            text = if (isSignUp) "Sign In" else "Sign Up",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EditorialBlack,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .clickable {
                                                    clearAuthInputs()
                                                    currentScreenState = if (isSignUp) AuthScreenState.SIGN_IN else AuthScreenState.SIGN_UP
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .testTag("auth_toggle_screen")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Return to Welcome screen
                                    Text(
                                        text = "Cancel",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = EditorialGray500,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable {
                                                clearAuthInputs()
                                                currentScreenState = AuthScreenState.WELCOME
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("auth_cancel_button")
                                    )
                                }
                            }
                        }
                    }
                }

                AuthScreenState.VERIFY_EMAIL -> {
                    // SCREEN 3: Firebase Email Verification Screen
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp)),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MarkEmailRead,
                                        contentDescription = "Verify Email",
                                        tint = EmeraldDark,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = "Verify Your Email",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = EditorialBlack
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "A Firebase verification email has been sent to:",
                                    fontSize = 12.sp,
                                    color = EditorialGray500,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = emailInput.trim(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = EditorialBlack,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EditorialGray50)
                                        .padding(14.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "Please open your email inbox and tap the verification link. If you don't see it within a minute, please check your Spam or Junk folder.",
                                            fontSize = 11.5.sp,
                                            color = EditorialGray700,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = errorMessage ?: "",
                                        color = AlertRed,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.height(24.dp))

                                // Check verification button
                                Button(
                                    onClick = {
                                        errorMessage = null
                                        isCheckingVerification = true
                                        authManager.checkEmailVerificationStatus(
                                            name = nameInput.trim(),
                                            email = emailInput.trim()
                                        ) { isVerified, err ->
                                            isCheckingVerification = false
                                            if (isVerified) {
                                                Toast.makeText(context, "Email verified! Welcome to EventPass", Toast.LENGTH_SHORT).show()
                                                onSignInSuccess()
                                            } else {
                                                errorMessage = err ?: "Email not verified yet. Please check your inbox and tap the link."
                                            }
                                        }
                                    },
                                    enabled = !isCheckingVerification,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .bounceClick(scaleDown = 0.97f) {
                                            if (!isCheckingVerification) {
                                                errorMessage = null
                                                isCheckingVerification = true
                                                authManager.checkEmailVerificationStatus(
                                                    name = nameInput.trim(),
                                                    email = emailInput.trim()
                                                ) { isVerified, err ->
                                                    isCheckingVerification = false
                                                    if (isVerified) {
                                                        Toast.makeText(context, "Email verified! Welcome to EventPass", Toast.LENGTH_SHORT).show()
                                                        onSignInSuccess()
                                                    } else {
                                                        errorMessage = err ?: "Email not verified yet. Please check your inbox and tap the link."
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("verify_email_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EditorialBlack,
                                        contentColor = PureWhite
                                    )
                                ) {
                                    if (isCheckingVerification) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = PureWhite,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("CHECKING STATUS...", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PureWhite)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "I'VE VERIFIED MY EMAIL",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite,
                                            letterSpacing = 1.0.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Resend verification link
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        authManager.resendVerificationEmail { success, err ->
                                            if (success) {
                                                Toast.makeText(context, "Verification email resent! Please check inbox and spam.", Toast.LENGTH_LONG).show()
                                            } else {
                                                errorMessage = err ?: "Failed to resend verification email."
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("resend_verification_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = EditorialBlack
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Resend Verification Email", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                TextButton(
                                    onClick = {
                                        clearAuthInputs()
                                        currentScreenState = AuthScreenState.SIGN_IN
                                    }
                                ) {
                                    Text("Back to Sign In", color = EditorialGray500, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                AuthScreenState.FORGOT_PASSWORD -> {
                    // SCREEN 4: Dedicated Forgot Password Page (Centered vertically)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 20.dp)
                    ) {
                        // Top Back Button
                        IconButton(
                            onClick = {
                                resetErrorMessage = null
                                clearAuthInputs()
                                currentScreenState = AuthScreenState.SIGN_IN
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EditorialGray50)
                                .testTag("forgot_password_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Sign In",
                                tint = EditorialBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Center card
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(1.dp, EditorialGray100, RoundedCornerShape(24.dp)),
                                colors = CardDefaults.cardColors(containerColor = EditorialGray50),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(EditorialGray100),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LockReset,
                                            contentDescription = "Reset Password",
                                            tint = EditorialBlack,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text(
                                        text = "Forgot Password?",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = EditorialBlack,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "Enter the email associated with your account and we'll send you a password reset link.",
                                        fontSize = 12.sp,
                                        color = EditorialGray500,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 16.sp
                                    )

                                    Spacer(modifier = Modifier.height(24.dp))

                                    OutlinedTextField(
                                        value = resetEmailInput,
                                        onValueChange = {
                                            resetEmailInput = it
                                            resetErrorMessage = null
                                            resetEmailSentSuccess = false
                                        },
                                        placeholder = {
                                            Text(
                                                text = "Email",
                                                color = EditorialGray400,
                                                fontSize = 14.sp
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Email,
                                                contentDescription = "Email",
                                                tint = EditorialGray500,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { focusManager.clearFocus() }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("reset_email_field"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = EditorialBlack,
                                            unfocusedTextColor = EditorialBlack,
                                            focusedPlaceholderColor = EditorialGray400,
                                            unfocusedPlaceholderColor = EditorialGray400,
                                            focusedBorderColor = EditorialBlack,
                                            unfocusedBorderColor = EditorialGray200,
                                            focusedContainerColor = PureWhite,
                                            unfocusedContainerColor = PureWhite,
                                            cursorColor = EditorialBlack
                                        )
                                    )

                                    if (resetErrorMessage != null) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = resetErrorMessage ?: "",
                                            color = AlertRed,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    if (resetEmailSentSuccess) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EmeraldLight)
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Password reset email sent! Check your inbox (and Spam/Junk folder) and follow the instructions to reset your password.",
                                                color = EmeraldDark,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(24.dp))

                                    Button(
                                        onClick = {
                                            val cleanEmail = resetEmailInput.trim()
                                            if (cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                                                resetErrorMessage = "Please enter a valid email address"
                                            } else {
                                                resetErrorMessage = null
                                                isSendingResetEmail = true
                                                authManager.sendPasswordResetEmail(cleanEmail) { success, err ->
                                                    isSendingResetEmail = false
                                                    if (success) {
                                                        resetEmailSentSuccess = true
                                                        Toast.makeText(context, "Reset link sent! Please check inbox and spam.", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        resetErrorMessage = err ?: "Failed to send reset email. Please check your email address."
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isSendingResetEmail,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("send_reset_email_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EditorialBlack,
                                            contentColor = PureWhite
                                        )
                                    ) {
                                        if (isSendingResetEmail) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = PureWhite,
                                                strokeWidth = 2.5.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("SENDING LINK...", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PureWhite)
                                        } else {
                                            Text("SEND RESET LINK", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PureWhite, letterSpacing = 1.0.sp)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    TextButton(
                                        onClick = {
                                            resetErrorMessage = null
                                            currentScreenState = AuthScreenState.SIGN_IN
                                        }
                                    ) {
                                        Text("Back to Sign In", color = EditorialGray500, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
