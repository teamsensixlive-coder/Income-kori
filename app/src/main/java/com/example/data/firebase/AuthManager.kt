package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.BuildConfig
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration is missing. Please check Firebase setup.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received. Please try again.")
            }
        } catch (e: GetCredentialCancellationException) {
            if (BuildConfig.DEBUG) Log.w(AUTH_TAG, "Google Sign-In cancelled")
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            if (BuildConfig.DEBUG) Log.w(AUTH_TAG, "No Google account available")
            onAuthError("No Google account found on this device/emulator. Add a Gmail account in Settings, or tap Explore Demo Preview below.")
        } catch (e: GetCredentialProviderConfigurationException) {
            if (BuildConfig.DEBUG) Log.w(AUTH_TAG, "Credential provider unavailable")
            onAuthError("Google Sign-In service is unavailable on this device. You can use Explore Demo Preview below to view the app.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again or use Explore Demo Preview below.")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.w(AUTH_TAG, "Failed to clear credential state")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

fun signInWithEmailPassword(
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanEmail = email.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onAuthError("Please enter a valid email address.")
        return
    }
    if (password.length < 8) {
        onAuthError("Password must be at least 8 characters.")
        return
    }
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val friendly = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Email/Password sign-in is not enabled in Firebase Console yet. Please tap Continue with Google or Explore Demo Preview."
                "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND" ->
                    "Invalid email or password. Please check your details and try again."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled. Please contact support."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many failed attempts. Please wait a moment and try again."
                else -> e.localizedMessage ?: "Sign-in failed. Please try again."
            }
            onAuthError(friendly)
        } catch (e: Exception) {
            onAuthError(e.localizedMessage ?: "Unable to sign in right now. Please try again.")
        }
    }
}

fun registerWithEmailPassword(
    fullName: String,
    email: String,
    password: String,
    onAuthSuccess: (referralCodeInput: String) -> Unit,
    onAuthError: (String) -> Unit,
    referralCode: String,
    scope: CoroutineScope,
) {
    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    if (cleanName.length < 2) {
        onAuthError("Please enter your full name (at least 2 characters).")
        return
    }
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onAuthError("Please enter a valid email address.")
        return
    }
    if (password.length < 8) {
        onAuthError("Password must be at least 8 characters.")
        return
    }
    scope.launch {
        try {
            val authResult = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = authResult.user
            if (user != null) {
                try {
                    user.updateProfile(
                        UserProfileChangeRequest.Builder()
                            .setDisplayName(cleanName)
                            .build()
                    ).await()
                } catch (_: Exception) {
                    // Display name sync failure should not block account creation
                }
            }
            onAuthSuccess(referralCode.trim().uppercase())
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val friendly = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Email/Password registration is not enabled in Firebase Console yet. Please tap Continue with Google or Explore Demo Preview."
                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "An account with this email already exists. Please login instead."
                "ERROR_WEAK_PASSWORD" ->
                    "Please choose a stronger password (at least 8 characters)."
                "ERROR_INVALID_EMAIL" ->
                    "Please enter a valid email address."
                else -> e.localizedMessage ?: "Registration failed. Please try again."
            }
            onAuthError(friendly)
        } catch (e: Exception) {
            onAuthError(e.localizedMessage ?: "Unable to create account right now. Please try again.")
        }
    }
}

fun sendPasswordReset(
    email: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanEmail = email.trim()
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onError("Enter your registered email address first.")
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess("Password reset link sent to $cleanEmail.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val friendly = when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Email password reset is not enabled in Firebase Console yet. Please use Continue with Google."
                "ERROR_USER_NOT_FOUND" ->
                    "No account found with that email address."
                else -> e.localizedMessage ?: "Unable to send reset email."
            }
            onError(friendly)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Unable to send reset email right now.")
        }
    }
}

/**
 * Normalizes a valid 11-digit Bangladesh mobile number (01XXXXXXXXX) to E.164 (+8801XXXXXXXXX).
 * Returns null if invalid.
 */
fun normalizeBangladeshPhone(raw: String): String? {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.length == 11 && digits.startsWith("01") && digits[2] in '3'..'9' -> "+88$digits"
        digits.length == 13 && digits.startsWith("8801") && digits[4] in '3'..'9' -> "+$digits"
        else -> null
    }
}

/**
 * Formats a Bangladesh phone number as 01XXX-XXXXXX for masked verification subtitles.
 */
fun formatMaskedBdPhone(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val local = if (digits.startsWith("880") && digits.length >= 13) digits.drop(2) else digits
    return if (local.length == 11) {
        "${local.take(3)}XX-XXX${local.takeLast(3)}"
    } else {
        "01XXX-XXXXXX"
    }
}

/**
 * Starts real Firebase PhoneAuth SMS OTP verification.
 */
fun startPhoneVerification(
    context: Context,
    phoneRaw: String,
    resendToken: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to start SMS verification without an active screen.")
        return
    }
    val e164 = normalizeBangladeshPhone(phoneRaw) ?: run {
        onError("Enter a valid 11-digit mobile number starting with 01.")
        return
    }
    val callbacks = object : com.google.firebase.auth.PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: com.google.firebase.auth.PhoneAuthCredential) {
            scope.launch {
                try {
                    val user = Firebase.auth.currentUser
                    if (user != null) {
                        user.linkWithCredential(credential).await()
                    } else {
                        Firebase.auth.signInWithCredential(credential).await()
                    }
                    onAutoVerified()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FirebaseAuthException) {
                    if (e.errorCode == "ERROR_PROVIDER_ALREADY_LINKED" || e.errorCode == "ERROR_CREDENTIAL_ALREADY_IN_USE") {
                        onAutoVerified()
                    } else {
                        onError(e.localizedMessage ?: "Auto verification failed. Please enter the code manually.")
                    }
                } catch (e: Exception) {
                    onError(e.localizedMessage ?: "Auto verification failed. Please enter the code manually.")
                }
            }
        }

        override fun onVerificationFailed(e: com.google.firebase.FirebaseException) {
            val message = when (e) {
                is FirebaseAuthException -> when (e.errorCode) {
                    "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Phone SMS login is not enabled in Firebase Console yet. You can skip phone OTP and finish setup with Gmail."
                    "ERROR_INVALID_PHONE_NUMBER" ->
                        "Invalid Bangladesh mobile number format."
                    "ERROR_TOO_MANY_REQUESTS" ->
                        "Too many SMS attempts. Please wait a bit or continue with Gmail."
                    else -> e.localizedMessage ?: "SMS verification unavailable right now."
                }
                else -> e.localizedMessage ?: "SMS verification unavailable on this device."
            }
            onError(message)
        }

        override fun onCodeSent(
            verificationId: String,
            token: com.google.firebase.auth.PhoneAuthProvider.ForceResendingToken,
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val optionsBuilder = com.google.firebase.auth.PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(e164)
        .setTimeout(60L, java.util.concurrent.TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
    if (resendToken != null) {
        optionsBuilder.setForceResendingToken(resendToken)
    }
    try {
        com.google.firebase.auth.PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Unable to request SMS code right now.")
    }
}

/**
 * Verifies a 6-digit SMS OTP code against Firebase Auth (links to current email account if signed in).
 */
fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanCode = smsCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onError("Enter the 6-digit code sent to your phone.")
        return
    }
    scope.launch {
        try {
            val credential = com.google.firebase.auth.PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val user = Firebase.auth.currentUser
            if (user != null) {
                user.linkWithCredential(credential).await()
            } else {
                Firebase.auth.signInWithCredential(credential).await()
            }
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            val friendly = when (e.errorCode) {
                "ERROR_INVALID_VERIFICATION_CODE" -> "Incorrect 6-digit code. Please check the SMS and try again."
                "ERROR_SESSION_EXPIRED" -> "Verification code expired. Please resend a new code."
                "ERROR_PROVIDER_ALREADY_LINKED" -> {
                    onSuccess()
                    return@launch
                }
                "ERROR_CREDENTIAL_ALREADY_IN_USE" -> "This phone number is already linked to another account."
                else -> e.localizedMessage ?: "Verification failed. Please try again."
            }
            onError(friendly)
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Verification failed. Please try again.")
        }
    }
}

/**
 * Runs native Android BiometricPrompt (API 28+) without requiring FragmentActivity or extra libraries.
 */
fun launchBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    cancelLabel: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) {
        onError("Fingerprint login requires Android 9 or newer.")
        return
    }
    val activity = context.findActivity() ?: run {
        onError("Biometric prompt unavailable right now.")
        return
    }
    val biometricManager = activity.getSystemService(android.hardware.biometrics.BiometricManager::class.java)
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q && biometricManager != null) {
        val authenticators = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            @Suppress("DEPRECATION")
            android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
        val canAuth = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            biometricManager.canAuthenticate(authenticators)
        } else {
            @Suppress("DEPRECATION")
            biometricManager.canAuthenticate()
        }
        if (canAuth != android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS) {
            val msg = when (canAuth) {
                android.hardware.biometrics.BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                    "No fingerprint or screen lock enrolled on this phone."
                android.hardware.biometrics.BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                    "No fingerprint sensor detected on this device."
                else -> "Biometric login is currently unavailable on this device."
            }
            onError(msg)
            return
        }
    }

    val cancellationSignal = android.os.CancellationSignal()
    val builder = android.hardware.biometrics.BiometricPrompt.Builder(activity)
        .setTitle(title)
        .setSubtitle(subtitle)

    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        builder.setAllowedAuthenticators(
            android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK or
                android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } else {
        builder.setNegativeButton(cancelLabel, activity.mainExecutor) { _, _ -> }
    }

    try {
        builder.build().authenticate(
            cancellationSignal,
            activity.mainExecutor,
            object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Unable to open fingerprint prompt.")
    }
}


