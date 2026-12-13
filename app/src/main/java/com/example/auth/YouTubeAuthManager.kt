package com.example.auth

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object YouTubeAuthManager {

    val YOUTUBE_SCOPE_URIS = listOf(
        "https://www.googleapis.com/auth/youtube.upload",
        "https://www.googleapis.com/auth/youtube.readonly",
        "https://www.googleapis.com/auth/youtube.force-ssl"
    )

    val YOUTUBE_SCOPES: List<Scope> by lazy {
        YOUTUBE_SCOPE_URIS.map { Scope(it) }
    }

    fun createGoogleAccountPickerIntent(): Intent {
        @Suppress("DEPRECATION")
        return AccountManager.newChooseAccountIntent(
            null,
            null,
            arrayOf("com.google"),
            null,
            null,
            null,
            null
        )
    }

    suspend fun authorizeAccount(
        context: Context,
        accountEmail: String?
    ): AuthorizationResult = suspendCancellableCoroutine { cont ->
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(YOUTUBE_SCOPES)

        if (!accountEmail.isNullOrBlank()) {
            builder.setAccount(Account(accountEmail, "com.google"))
        }

        Identity.getAuthorizationClient(context)
            .authorize(builder.build())
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            .addOnFailureListener { exception ->
                if (cont.isActive) cont.resumeWithException(exception)
            }
    }

    fun getAuthorizationResultFromIntent(context: Context, data: Intent?): AuthorizationResult {
        return Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
    }

    suspend fun trySilentTokenRefresh(
        context: Context,
        accountEmail: String
    ): String? {
        if (accountEmail.isBlank() || accountEmail == "OAuth Token") return null
        return runCatching {
            val result = authorizeAccount(context, accountEmail)
            if (!result.hasResolution()) result.accessToken else null
        }.getOrNull()
    }
}
