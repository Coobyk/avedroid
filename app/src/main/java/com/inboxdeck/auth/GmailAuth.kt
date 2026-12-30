package com.inboxdeck.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class GmailTokens(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtMs: Long,
    val email: String?,
)

/**
 * Gmail OAuth via AppAuth (PKCE, no client secret). The redirect URI is
 * handled by AppAuth's RedirectUriReceiverActivity, configured with the
 * `appAuthRedirectScheme` manifest placeholder (com.inboxdeck).
 */
object GmailAuth {

    val scopes = listOf(
        "https://www.googleapis.com/auth/gmail.modify",
        "https://www.googleapis.com/auth/gmail.send",
        "openid",
        "email",
    )

    fun buildAuthIntent(context: Context, clientId: String): Intent {
        val config = AuthorizationServiceConfiguration(
            Uri.parse("https://accounts.google.com/o/oauth2/v2/auth"),
            Uri.parse("https://oauth2.googleapis.com/token"),
        )
        val request = AuthorizationRequest.Builder(
            config,
            clientId,
            ResponseTypeValues.CODE,
            Uri.parse("com.inboxdeck:/oauth2redirect"),
        )
            .setScopes(scopes)
            .setPrompt("consent select_account")
            .setAdditionalParameters(mapOf("access_type" to "offline"))
            .build()
        val service = AuthorizationService(context)
        return service.getAuthorizationRequestIntent(request)
    }

    suspend fun exchangeCode(context: Context, data: Intent, clientId: String): GmailTokens? {
        val response = AuthorizationResponse.fromIntent(data) ?: return null
        val service = AuthorizationService(context)
        return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            service.performTokenRequest(response.createTokenExchangeRequest()) { tokenResponse: TokenResponse?, _ ->
                if (tokenResponse?.accessToken == null) {
                    cont.resumeWith(Result.success(null))
                } else {
                    cont.resumeWith(
                        Result.success(
                            GmailTokens(
                                accessToken = tokenResponse.accessToken!!,
                                refreshToken = tokenResponse.refreshToken,
                                expiresAtMs = System.currentTimeMillis() + (tokenResponse.accessTokenExpirationTime ?: 3600_000L),
                                email = emailFromIdToken(tokenResponse.idToken),
                            )
                        )
                    )
                }
                service.dispose()
            }
        }
    }

    /** Refresh an expired access token using the stored refresh token. */
    suspend fun refreshAccessToken(refreshToken: String, clientId: String): GmailTokens? {
        val client = OkHttpClient()
        val body = ("client_id=${Uri.encode(clientId)}" +
            "&refresh_token=${Uri.encode(refreshToken)}" +
            "&grant_type=refresh_token").toRequestBody("application/x-www-form-urlencoded".toMediaType())
        val request = Request.Builder()
            .url("https://oauth2.googleapis.com/token")
            .post(body)
            .build()
        return runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val json = JSONObject(resp.body?.string().orEmpty())
                GmailTokens(
                    accessToken = json.getString("access_token"),
                    refreshToken = refreshToken,
                    expiresAtMs = System.currentTimeMillis() + json.optLong("expires_in", 3600L) * 1000L,
                    email = null,
                )
            }
        }.getOrNull()
    }

    private fun emailFromIdToken(idToken: String?): String? {
        if (idToken.isNullOrBlank()) return null
        val parts = idToken.split('.')
        if (parts.size < 2) return null
        return runCatching {
            val payload = String(android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE))
            JSONObject(payload).optString("email").ifBlank { null }
        }.getOrNull()
    }
}
