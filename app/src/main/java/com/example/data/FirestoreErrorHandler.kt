package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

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

fun Throwable.friendlyMessage(isHindi: Boolean): String {
    val causes = generateSequence(this) { it.cause }
    val fsErr = causes.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
    return when (fsErr?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            if (isHindi) "इस कार्य की अनुमति नहीं है। कृपया सही खाते से लॉग इन करें।"
            else "Permission denied. Please ensure you are signed in with an authorized account."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            if (isHindi) "इंटरनेट या सर्वर उपलब्ध नहीं है। कृपया पुनः प्रयास करें।"
            else "Network unavailable. Please check your connection and try again."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            if (isHindi) "डेटा नहीं मिला।" else "Requested record not found."
        else -> localizedMessage?.takeIf { it.isNotBlank() }
            ?: if (isHindi) "कुछ त्रुटि हुई। कृपया पुनः प्रयास करें।"
            else "Something went wrong. Please try again."
    }
}
