package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.AppLanguage
import com.example.data.network.YouTubeApiException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object NetworkErrorHelper {

    fun isInternetAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun offlineMessage(language: AppLanguage): String =
        if (language == AppLanguage.HINDI) {
            "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया Wi-Fi या मोबाइल डेटा चालू करके पुनः प्रयास करें।"
        } else {
            "No internet connection detected. Please check your Wi-Fi or mobile data and try again."
        }

    fun toFriendlyErrorMessage(throwable: Throwable, language: AppLanguage): String {
        val hi = language == AppLanguage.HINDI
        val causes = generateSequence(throwable) { it.cause }.toList()

        if (causes.any {
                it is UnknownHostException ||
                    it is ConnectException ||
                    it is FirebaseNetworkException
            }
        ) {
            return offlineMessage(language)
        }

        if (causes.any { it is SocketTimeoutException || it is RequestTimeoutException }) {
            return if (hi) {
                "सर्वर से जवाब आने में समय लग रहा है (Timeout)। कृपया नेटवर्क जांचकर दोबारा प्रयास करें।"
            } else {
                "The request timed out. Please check your connection and try again."
            }
        }

        if (causes.any { it is QuotaExceededException }) {
            return if (hi) {
                "AI अनुरोध सीमा अभी पूरी हो गई है। कृपया कुछ देर बाद पुनः प्रयास करें।"
            } else {
                "AI quota limit reached right now. Please wait a moment and try again."
            }
        }

        val authRecent = causes.filterIsInstance<FirebaseAuthRecentLoginRequiredException>().firstOrNull()
        if (authRecent != null) {
            return if (hi) {
                "सुरक्षा के लिए कृपया अपने Google अकाउंट से दोबारा साइन-इन करके खाता हटाने की पुष्टि करें।"
            } else {
                "For security, please re-verify with Google Sign-In to complete account deletion."
            }
        }

        val firestoreErr = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (firestoreErr != null) {
            return when (firestoreErr.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE -> offlineMessage(language)
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> if (hi) {
                    "डेटाबेस कनेक्शन टाइमआउट हो गया। कृपया दोबारा प्रयास करें।"
                } else {
                    "Database connection timed out. Please try again."
                }
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> if (hi) {
                    "अनुमति अस्वीकृत: केवल आपका अपना खाता ही यह डेटा एक्सेस कर सकता है।"
                } else {
                    "Permission denied: only the signed-in owner can access this data."
                }
                else -> firestoreErr.localizedMessage ?: if (hi) {
                    "डेटा सहेजने में समस्या आई। कृपया पुनः प्रयास करें।"
                } else {
                    "Unable to save data right now. Please try again."
                }
            }
        }

        val ytErr = causes.filterIsInstance<YouTubeApiException>().firstOrNull()
        if (ytErr != null) {
            return ytErr.message
        }

        if (causes.any { it is IOException }) {
            val msg = throwable.localizedMessage.orEmpty()
            if (msg.contains("Unable to resolve host", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true) ||
                msg.contains("failed to connect", ignoreCase = true)
            ) {
                return offlineMessage(language)
            }
        }

        val raw = throwable.localizedMessage.orEmpty()
        return when {
            raw.contains("network", ignoreCase = true) ||
                raw.contains("unable to resolve host", ignoreCase = true) ||
                raw.contains("failed to connect", ignoreCase = true) -> offlineMessage(language)
            raw.isNotBlank() -> raw
            hi -> "कुछ गड़बड़ हो गई। कृपया थोड़ी देर बाद पुनः प्रयास करें।"
            else -> "Something went wrong. Please try again."
        }
    }
}
