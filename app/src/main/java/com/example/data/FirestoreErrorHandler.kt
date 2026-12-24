package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreMessage(exception: Throwable): String {
    val causes = generateSequence(exception) { it.cause }
    val fsEx = causes.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
    val msg = fsEx?.message ?: exception.message.orEmpty()
    return when {
        msg.contains("Quota exceeded", ignoreCase = true) ->
            "Daily database quota reached. Please try again tomorrow."
        fsEx?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied. Please sign in again to continue."
        fsEx?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "You appear to be offline. Changes will sync when connected."
        exception is IllegalArgumentException ->
            exception.message ?: "Please check your input fields."
        else ->
            msg.ifBlank { "Unable to sync study data. Please try again." }
    }
}
