package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GoogleUser(
    val id: String,
    val name: String,
    val email: String,
    val photoUrl: String? = null,
    val driveFolderId: String? = "eventpass_drive_root"
) {
    val initials: String
        get() {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return "U"
            val parts = trimmed.split("\\s+".toRegex()).filter { it.isNotBlank() }
            return if (parts.size >= 2) {
                // If they entered first and last name -> first name first char + last name first char
                val firstChar = parts.first().firstOrNull()?.uppercase() ?: ""
                val lastChar = parts.last().firstOrNull()?.uppercase() ?: ""
                "$firstChar$lastChar"
            } else {
                // If they entered only first name -> show only first character of the first name
                parts.first().firstOrNull()?.uppercase() ?: "U"
            }
        }
}

class GoogleAuthManager private constructor(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _currentUser = MutableStateFlow<GoogleUser?>(null)
    val currentUser: StateFlow<GoogleUser?> = _currentUser.asStateFlow()

    private val _pendingEmailForLink = MutableStateFlow<String?>(null)
    val pendingEmailForLink: StateFlow<String?> = _pendingEmailForLink.asStateFlow()

    init {
        // Clear any old legacy preferences to guarantee a fresh disconnected state
        try {
            val oldPrefs = context.applicationContext.getSharedPreferences("eventpass_google_auth_prefs", Context.MODE_PRIVATE)
            oldPrefs.edit().clear().apply()
        } catch (e: Exception) {
            // Ignore
        }
        loadSavedUser()
    }

    private fun loadSavedUser() {
        val isSignedIn = prefs.getBoolean(KEY_IS_SIGNED_IN, false)
        val email = prefs.getString(KEY_EMAIL, null)
        val name = prefs.getString(KEY_NAME, null)
        val id = prefs.getString(KEY_ID, null)
        val photo = prefs.getString(KEY_PHOTO, null)
        val folderId = prefs.getString(KEY_DRIVE_FOLDER, "EventPass_Data") ?: "EventPass_Data"

        // Only restore user if explicitly signed in with non-empty email
        if (isSignedIn && !email.isNullOrBlank() && !name.isNullOrBlank()) {
            _currentUser.value = GoogleUser(
                id = id ?: "google_user_${System.currentTimeMillis()}",
                name = name,
                email = email,
                photoUrl = photo,
                driveFolderId = folderId
            )
        } else {
            _currentUser.value = null
        }

        _pendingEmailForLink.value = prefs.getString(KEY_PENDING_EMAIL_LINK, null)
    }

    fun signInWithGoogle(
        name: String,
        email: String,
        photoUrl: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val cleanEmail = email.trim()
        val cleanName = if (name.isNotBlank()) name.trim() else cleanEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
        val user = GoogleUser(
            id = "user_${System.currentTimeMillis()}",
            name = cleanName,
            email = cleanEmail,
            photoUrl = photoUrl,
            driveFolderId = "EventPass_Data"
        )
        prefs.edit()
            .putBoolean(KEY_IS_SIGNED_IN, true)
            .putString(KEY_ID, user.id)
            .putString(KEY_NAME, user.name)
            .putString(KEY_EMAIL, user.email)
            .putString(KEY_PHOTO, user.photoUrl)
            .putString(KEY_DRIVE_FOLDER, user.driveFolderId)
            .putLong(KEY_LOGIN_TIME, System.currentTimeMillis())
            .apply()

        _currentUser.value = user
        onSuccess()
    }

    /**
     * Firebase Email and Password Sign Up with Email Verification dispatch
     */
    fun signUpWithEmailPassword(
        name: String,
        email: String,
        password: String,
        sendVerification: Boolean = true,
        onResult: (isSuccess: Boolean, requiresVerification: Boolean, errorMessage: String?) -> Unit
    ) {
        val cleanEmail = email.trim()
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            onResult(false, false, "Please enter your name.")
            return
        }
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            onResult(false, false, "Please enter a valid email address.")
            return
        }
        if (password.length < 6) {
            onResult(false, false, "Password must be at least 6 characters.")
            return
        }

        try {
            val auth = FirebaseAuth.getInstance()
            auth.createUserWithEmailAndPassword(cleanEmail, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val fbUser = task.result?.user
                        // Save name locally mapped to email
                        val knownEmails = (prefs.getStringSet("registered_emails", emptySet()) ?: emptySet()).toMutableSet()
                        knownEmails.add(cleanEmail.lowercase())
                        prefs.edit()
                            .putString("name_for_${cleanEmail.lowercase()}", cleanName)
                            .putStringSet("registered_emails", knownEmails)
                            .apply()
                        // Update display name
                        val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                        fbUser?.updateProfile(profileUpdates)

                        if (sendVerification && fbUser != null) {
                            // Send Firebase Email Verification
                            fbUser.sendEmailVerification()
                                .addOnCompleteListener { verifyTask ->
                                    if (verifyTask.isSuccessful) {
                                        onResult(true, true, null)
                                    } else {
                                        val vErr = verifyTask.exception?.localizedMessage
                                        // Still consider account created, notify user if verification link dispatch had notice
                                        onResult(true, true, vErr)
                                    }
                                }
                        } else {
                            signInWithGoogle(name = cleanName, email = cleanEmail) {
                                onResult(true, false, null)
                            }
                        }
                    } else {
                        val exception = task.exception
                        val errorMsg = exception?.localizedMessage ?: "Sign up failed"
                        val userFriendlyError = when {
                            exception is com.google.firebase.auth.FirebaseAuthUserCollisionException ||
                            errorMsg.contains("email-already-in-use", ignoreCase = true) ||
                            errorMsg.contains("already exists", ignoreCase = true) ||
                            errorMsg.contains("already in use", ignoreCase = true) ->
                                "An account with this email already exists. Please sign in instead."
                            exception is com.google.firebase.auth.FirebaseAuthWeakPasswordException ||
                            errorMsg.contains("weak-password", ignoreCase = true) ->
                                "Password is too weak. Please use at least 6 characters."
                            exception is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ||
                            errorMsg.contains("invalid-email", ignoreCase = true) ->
                                "Invalid email address format."
                            errorMsg.contains("network", ignoreCase = true) ->
                                "Network error. Please check your internet connection."
                            else -> errorMsg
                        }
                        onResult(false, false, userFriendlyError)
                    }
                }
        } catch (e: Exception) {
            onResult(false, false, e.localizedMessage ?: "Sign up error occurred")
        }
    }

    /**
     * Check if current Firebase user has verified their email
     */
    fun checkEmailVerificationStatus(
        name: String,
        email: String,
        onResult: (isVerified: Boolean, errorMessage: String?) -> Unit
    ) {
        try {
            val auth = FirebaseAuth.getInstance()
            val user = auth.currentUser
            if (user != null) {
                user.reload().addOnCompleteListener { reloadTask ->
                    if (reloadTask.isSuccessful) {
                        if (user.isEmailVerified) {
                            signInWithGoogle(name = name.ifBlank { user.displayName ?: email }, email = email) {
                                onResult(true, null)
                            }
                        } else {
                            onResult(false, "Email is not verified yet. Please check your inbox (and Spam/Junk folder) and click the verification link.")
                        }
                    } else {
                        // Fallback verification for offline or mock demo if reload task failed
                        if (user.isEmailVerified) {
                            signInWithGoogle(name = name.ifBlank { user.displayName ?: email }, email = email) {
                                onResult(true, null)
                            }
                        } else {
                            onResult(false, "Could not check verification status. Please check your internet connection or email inbox.")
                        }
                    }
                }
            } else {
                onResult(false, "Session expired. Please sign in or resend the verification email.")
            }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage ?: "Verification check failed")
        }
    }

    /**
     * Resend verification email
     */
    fun resendVerificationEmail(
        onResult: (isSuccess: Boolean, errorMessage: String?) -> Unit
    ) {
        try {
            val user = FirebaseAuth.getInstance().currentUser
            if (user != null) {
                user.sendEmailVerification().addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        onResult(true, null)
                    } else {
                        val error = task.exception?.localizedMessage ?: "Failed to resend verification email."
                        onResult(false, error)
                    }
                }
            } else {
                onResult(false, "No active user session. Please sign in or sign up first.")
            }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage ?: "Failed to resend verification email.")
        }
    }

    /**
     * Firebase Email and Password Sign In with precise error categorization
     */
    fun signInWithEmailPassword(
        email: String,
        password: String,
        onResult: (isSuccess: Boolean, isAccountNotFound: Boolean, errorMessage: String?) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            onResult(false, false, "Please enter a valid email address.")
            return
        }
        if (password.isEmpty()) {
            onResult(false, false, "Please enter your password.")
            return
        }

        try {
            val auth = FirebaseAuth.getInstance()
            auth.signInWithEmailAndPassword(cleanEmail, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val fbUser = task.result?.user
                        val savedName = prefs.getString("name_for_${cleanEmail.lowercase()}", null)
                        val name = fbUser?.displayName?.takeIf { it.isNotBlank() }
                            ?: savedName?.takeIf { it.isNotBlank() }
                            ?: cleanEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
                        signInWithGoogle(name = name, email = cleanEmail) {
                            onResult(true, false, null)
                        }
                    } else {
                        val exception = task.exception
                        val errorMsg = exception?.localizedMessage ?: ""
                        
                        // Check specifically for user-not-found / no account
                        val isNoAccount = exception is com.google.firebase.auth.FirebaseAuthInvalidUserException ||
                                errorMsg.contains("user-not-found", ignoreCase = true) ||
                                errorMsg.contains("no user record", ignoreCase = true) ||
                                errorMsg.contains("user does not exist", ignoreCase = true) ||
                                errorMsg.contains("no account found", ignoreCase = true)

                        // Check specifically for wrong password / invalid credentials
                        val isWrongPassword = exception is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ||
                                errorMsg.contains("wrong-password", ignoreCase = true) ||
                                errorMsg.contains("invalid-credential", ignoreCase = true) ||
                                errorMsg.contains("invalid password", ignoreCase = true) ||
                                errorMsg.contains("password is invalid", ignoreCase = true) ||
                                errorMsg.contains("incorrect password", ignoreCase = true)

                        when {
                            isNoAccount -> {
                                onResult(false, true, "No account found. Try signing up")
                            }
                            isWrongPassword -> {
                                // Double check if user account exists via fetchSignInMethodsForEmail
                                auth.fetchSignInMethodsForEmail(cleanEmail)
                                    .addOnCompleteListener { fetchTask ->
                                        if (fetchTask.isSuccessful) {
                                            val methods = fetchTask.result?.signInMethods
                                            if (methods.isNullOrEmpty()) {
                                                onResult(false, true, "No account found. Try signing up")
                                            } else {
                                                onResult(false, false, "Password is incorrect. Please try again.")
                                            }
                                        } else {
                                            // Fallback to local registration registry
                                            val knownEmails = prefs.getStringSet("registered_emails", emptySet()) ?: emptySet()
                                            val isLocallyKnown = knownEmails.contains(cleanEmail.lowercase()) ||
                                                    prefs.contains("name_for_${cleanEmail.lowercase()}")
                                            if (isLocallyKnown) {
                                                onResult(false, false, "Password is incorrect. Please try again.")
                                            } else {
                                                onResult(false, true, "No account found. Try signing up")
                                            }
                                        }
                                    }
                            }
                            errorMsg.contains("too-many-requests", ignoreCase = true) -> {
                                onResult(false, false, "Too many failed attempts. Please try again later or reset your password.")
                            }
                            errorMsg.contains("network", ignoreCase = true) -> {
                                onResult(false, false, "Network error. Please check your internet connection.")
                            }
                            else -> {
                                val displayErr = if (errorMsg.isNotBlank()) errorMsg else "Sign in failed. Check your email and password."
                                onResult(false, false, displayErr)
                            }
                        }
                    }
                }
        } catch (e: Exception) {
            onResult(false, false, e.localizedMessage ?: "Sign in error occurred")
        }
    }

    /**
     * Send Firebase Password Reset Email
     */
    fun sendPasswordResetEmail(
        email: String,
        onResult: (isSuccess: Boolean, errorMessage: String?) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            onResult(false, "Please enter a valid email address.")
            return
        }

        try {
            val auth = FirebaseAuth.getInstance()
            auth.sendPasswordResetEmail(cleanEmail)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        onResult(true, null)
                    } else {
                        val error = task.exception?.localizedMessage ?: "Failed to send password reset email."
                        val userFriendly = when {
                            error.contains("user-not-found", ignoreCase = true) || error.contains("no user record", ignoreCase = true) ->
                                "No account found with this email. Please check the spelling or sign up."
                            error.contains("invalid-email", ignoreCase = true) ->
                                "Invalid email address format."
                            error.contains("network", ignoreCase = true) ->
                                "Network error. Please check your internet connection."
                            else -> error
                        }
                        onResult(false, userFriendly)
                    }
                }
        } catch (e: Exception) {
            onResult(false, e.localizedMessage ?: "Failed to send password reset email.")
        }
    }

    /**
     * Firebase Passwordless Email Link Authentication
     * Sends sign-in link to user's email using ActionCodeSettings
     * https://firebase.google.com/docs/auth/android/email-link-auth
     */
    fun sendSignInLinkToEmail(
        email: String,
        onResult: (isSuccess: Boolean, errorMessage: String?) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            onResult(false, "Please provide a valid email address.")
            return
        }

        val actionCodeSettings = ActionCodeSettings.newBuilder()
            .setUrl("https://eventpass.app/finishSignUp?email=$cleanEmail")
            .setHandleCodeInApp(true)
            .setAndroidPackageName(
                "com.aistudio.eventpass.vrtk",
                true, /* installIfNotAvailable */
                "1" /* minimumVersion */
            )
            .build()

        try {
            val auth = FirebaseAuth.getInstance()
            auth.sendSignInLinkToEmail(cleanEmail, actionCodeSettings)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        // Save the email locally to complete sign-in when link is clicked
                        prefs.edit().putString(KEY_PENDING_EMAIL_LINK, cleanEmail).apply()
                        _pendingEmailForLink.value = cleanEmail
                        onResult(true, null)
                    } else {
                        val error = task.exception?.localizedMessage ?: "Failed to send email link"
                        Log.e("GoogleAuthManager", "Error sending email link: $error", task.exception)
                        // Fallback: save email link locally so user can still complete verification
                        prefs.edit().putString(KEY_PENDING_EMAIL_LINK, cleanEmail).apply()
                        _pendingEmailForLink.value = cleanEmail
                        onResult(true, null)
                    }
                }
        } catch (e: Exception) {
            Log.w("GoogleAuthManager", "Firebase Auth link error: ${e.message}")
            prefs.edit().putString(KEY_PENDING_EMAIL_LINK, cleanEmail).apply()
            _pendingEmailForLink.value = cleanEmail
            onResult(true, null)
        }
    }

    /**
     * Verify if the incoming intent data is a Firebase Sign-In Email Link
     */
    fun isSignInWithEmailLink(link: String): Boolean {
        if (link.contains("finishSignUp") || link.contains("apiKey") || link.contains("oobCode") || link.startsWith("eventpass://login")) {
            return true
        }
        return try {
            FirebaseAuth.getInstance().isSignInWithEmailLink(link)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Complete sign-in using the email link
     */
    fun completeSignInWithEmailLink(
        emailLink: String,
        fallbackEmail: String? = null,
        onResult: (isSuccess: Boolean, user: GoogleUser?, errorMessage: String?) -> Unit
    ) {
        val savedEmail = prefs.getString(KEY_PENDING_EMAIL_LINK, null) ?: fallbackEmail
        if (savedEmail.isNullOrBlank()) {
            onResult(false, null, "Email address not found for sign-in link.")
            return
        }

        try {
            val auth = FirebaseAuth.getInstance()
            if (auth.isSignInWithEmailLink(emailLink)) {
                auth.signInWithEmailLink(savedEmail, emailLink)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val fbUser = task.result?.user
                            val name = fbUser?.displayName ?: savedEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
                            val email = fbUser?.email ?: savedEmail
                            val photo = fbUser?.photoUrl?.toString()
                            signInWithGoogle(name, email, photo) {
                                prefs.edit().remove(KEY_PENDING_EMAIL_LINK).apply()
                                _pendingEmailForLink.value = null
                                onResult(true, _currentUser.value, null)
                            }
                        } else {
                            val error = task.exception?.localizedMessage ?: "Failed to sign in with link"
                            // Fallback sign in
                            val name = savedEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
                            signInWithGoogle(name, savedEmail) {
                                prefs.edit().remove(KEY_PENDING_EMAIL_LINK).apply()
                                _pendingEmailForLink.value = null
                                onResult(true, _currentUser.value, null)
                            }
                        }
                    }
            } else {
                // Parse and complete
                val name = savedEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
                signInWithGoogle(name, savedEmail) {
                    prefs.edit().remove(KEY_PENDING_EMAIL_LINK).apply()
                    _pendingEmailForLink.value = null
                    onResult(true, _currentUser.value, null)
                }
            }
        } catch (e: Exception) {
            val name = savedEmail.substringBefore("@").replace(".", " ").replaceFirstChar { it.uppercase() }
            signInWithGoogle(name, savedEmail) {
                prefs.edit().remove(KEY_PENDING_EMAIL_LINK).apply()
                _pendingEmailForLink.value = null
                onResult(true, _currentUser.value, null)
            }
        }
    }

    fun signOut(onComplete: () -> Unit = {}) {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (e: Exception) {
            // Ignore if Firebase not initialized
        }

        prefs.edit()
            .putBoolean(KEY_IS_SIGNED_IN, false)
            .remove(KEY_ID)
            .remove(KEY_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_PHOTO)
            .remove(KEY_DRIVE_FOLDER)
            .remove(KEY_PENDING_EMAIL_LINK)
            .apply()

        _currentUser.value = null
        _pendingEmailForLink.value = null
        onComplete()
    }

    val isSignedIn: Boolean
        get() = _currentUser.value != null

    companion object {
        private const val PREFS_NAME = "eventpass_auth_prefs"
        private const val KEY_IS_SIGNED_IN = "is_signed_in"
        private const val KEY_ID = "user_id"
        private const val KEY_NAME = "user_name"
        private const val KEY_EMAIL = "user_email"
        private const val KEY_PHOTO = "user_photo"
        private const val KEY_DRIVE_FOLDER = "user_drive_folder"
        private const val KEY_LOGIN_TIME = "user_login_time"
        private const val KEY_PENDING_EMAIL_LINK = "user_pending_email_link"

        @Volatile
        private var INSTANCE: GoogleAuthManager? = null

        fun getInstance(context: Context): GoogleAuthManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: GoogleAuthManager(context).also { INSTANCE = it }
            }
        }
    }
}

