package com.example.data.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Sanitizes Firestore errors so PII (emails, UIDs, provider details, internal paths)
 * is never leaked to Logcat or returned in release builds.
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    if (BuildConfig.DEBUG) {
        val code = (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName
        Log.e("FirestoreError", "op=${operationType.value} code=$code path=$path msg=${rootError.message}")
    }

    return when ((rootError as? FirebaseFirestoreException)?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied."
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Authentication required."
        FirebaseFirestoreException.Code.UNAVAILABLE -> "Network unavailable. Please try again."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "Request timed out. Please try again."
        else -> "Unable to complete request. Please try again."
    }
}

fun Throwable.unwrapFirestoreError(): Throwable {
    val firestoreError = generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    return firestoreError ?: this
}
