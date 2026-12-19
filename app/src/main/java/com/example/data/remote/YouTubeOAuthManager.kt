package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface YouTubeAuthOutcome {
    data class Authorized(val accessToken: String) : YouTubeAuthOutcome
    data class NeedsConsentResolution(val pendingIntentSender: IntentSender) : YouTubeAuthOutcome
    data class Failed(val message: String) : YouTubeAuthOutcome
}

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

class YouTubeOAuthManager(
    private val revokeApi: GoogleOAuthRevokeApi
) {
    companion object {
        private const val TAG = "YouTubeOAuth"
        const val SCOPE_YOUTUBE_READONLY = "https://www.googleapis.com/auth/youtube.readonly"
        const val SCOPE_YT_ANALYTICS_READONLY = "https://www.googleapis.com/auth/yt-analytics.readonly"
    }

    @Volatile
    var currentAccessToken: String? = null
        private set

    suspend fun requestYouTubeAuthorization(context: Context): YouTubeAuthOutcome {
        val activity = context.findHostActivity()
            ?: return YouTubeAuthOutcome.Failed("Unable to launch YouTube OAuth without an Activity context.")

        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(
                    listOf(
                        Scope(SCOPE_YOUTUBE_READONLY),
                        Scope(SCOPE_YT_ANALYTICS_READONLY)
                    )
                )
                .build()

            val result: AuthorizationResult = Identity.getAuthorizationClient(activity)
                .authorize(request)
                .await()

            if (result.hasResolution()) {
                val intentSender = result.pendingIntent?.intentSender
                if (intentSender != null) {
                    YouTubeAuthOutcome.NeedsConsentResolution(intentSender)
                } else {
                    YouTubeAuthOutcome.Failed("YouTube OAuth consent intent was missing.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    currentAccessToken = token
                    YouTubeAuthOutcome.Authorized(token)
                } else {
                    YouTubeAuthOutcome.Failed("Authorization completed without returning an access token.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "YouTube OAuth authorization failed", e)
            YouTubeAuthOutcome.Failed(
                e.localizedMessage ?: "YouTube OAuth authorization could not be completed. Check Google Cloud OAuth consent configuration."
            )
        }
    }

    fun handleAuthorizationResultIntent(context: Context, data: Intent?): YouTubeAuthOutcome {
        val activity = context.findHostActivity()
            ?: return YouTubeAuthOutcome.Failed("Missing Activity context for YouTube OAuth result.")
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                currentAccessToken = token
                YouTubeAuthOutcome.Authorized(token)
            } else {
                YouTubeAuthOutcome.Failed("YouTube OAuth permission was not granted.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse YouTube OAuth result intent", e)
            YouTubeAuthOutcome.Failed(e.localizedMessage ?: "YouTube OAuth consent cancelled or failed.")
        }
    }

    suspend fun revokeAndClearToken(): Result<Unit> {
        val token = currentAccessToken
        currentAccessToken = null
        if (token.isNullOrBlank()) {
            return Result.success(Unit)
        }
        return withContext(Dispatchers.IO) {
            try {
                revokeApi.revokeToken(token)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Token revocation request failed; cleared local session token.", e)
                Result.success(Unit)
            }
        }
    }
}
