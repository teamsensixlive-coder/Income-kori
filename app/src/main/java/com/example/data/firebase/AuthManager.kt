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
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google account available on device: ${e.message}", e)
            onAuthError("No Google account found on this device/emulator. Add a Gmail account in Settings, or tap Explore Demo Preview below.")
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.w(AUTH_TAG, "Google Play Services credential provider unavailable: ${e.message}", e)
            onAuthError("Google Sign-In service is unavailable on this device. You can use Explore Demo Preview below to view the app.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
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
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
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

