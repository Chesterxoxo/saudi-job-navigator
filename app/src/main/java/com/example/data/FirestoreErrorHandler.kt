package com.example.data

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

/**
 * Produces diagnostic information without logging user identifiers, document paths,
 * email addresses, or raw provider error messages that may contain personal data.
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType
): String {
    val causes = generateSequence(exception) { it.cause }
    val firestoreError = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val errorCode = firestoreError?.code?.name?.lowercase() ?: "unknown"
    val safeMessage = "Firestore operation failed"

    Log.e(
        "FirestoreError",
        "$safeMessage: operation=${operationType.value}, code=$errorCode"
    )

    return JSONObject()
        .put("error", safeMessage)
        .put("operationType", operationType.value)
        .put("code", errorCode)
        .toString()
}
