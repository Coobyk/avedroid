package com.inboxdeck.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Appearance { SYSTEM, LIGHT, DARK }
enum class SwipeDirectionSetting { DEFAULT, REVERSED }
enum class DefaultReplyAction { REPLY, REPLY_ALL }

data class Settings(
    val appearance: Appearance = Appearance.SYSTEM,
    val swipeDirection: SwipeDirectionSetting = SwipeDirectionSetting.DEFAULT,
    val leftHanded: Boolean = false,
    val zenMode: Boolean = false,
    val notifications: Boolean = true,
    val defaultReplyAction: DefaultReplyAction = DefaultReplyAction.REPLY,
    val addSignature: Boolean = true,
    val returnDueTodos: Boolean = true,
    val fridayCatchUp: Boolean = true,
    val gmailAccountEmail: String? = null,
    val imapEmail: String? = null,
    val imapPassword: String? = null,
    val gmailAccessToken: String? = null,
    val gmailRefreshToken: String? = null,
    val gmailTokenExpiryMs: Long = 0L,
    val aiBaseUrl: String = "https://api.openai.com/v1",
    val aiModel: String = "",
    val aiApiKey: String = "",
    val googleClientId: String = "",
    val themeId: String = "default",
)

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val appearance = stringPreferencesKey("appearance")
        val swipeDirection = stringPreferencesKey("swipe_direction")
        val leftHanded = booleanPreferencesKey("left_handed")
        val zenMode = booleanPreferencesKey("zen_mode")
        val notifications = booleanPreferencesKey("notifications")
        val defaultReplyAction = stringPreferencesKey("default_reply_action")
        val addSignature = booleanPreferencesKey("add_signature")
        val returnDueTodos = booleanPreferencesKey("return_due_todos")
        val fridayCatchUp = booleanPreferencesKey("friday_catch_up")
        val gmailAccountEmail = stringPreferencesKey("gmail_account_email")
        val imapEmail = stringPreferencesKey("imap_email")
        val imapPassword = stringPreferencesKey("imap_password")
        val gmailAccessToken = stringPreferencesKey("gmail_access_token")
        val gmailRefreshToken = stringPreferencesKey("gmail_refresh_token")
        val gmailTokenExpiryMs = stringPreferencesKey("gmail_token_expiry_ms")
        val aiBaseUrl = stringPreferencesKey("ai_base_url")
        val aiModel = stringPreferencesKey("ai_model")
        val aiApiKey = stringPreferencesKey("ai_api_key")
        val googleClientId = stringPreferencesKey("google_client_id")
        val themeId = stringPreferencesKey("theme_id")
    }

    val settings: Flow<Settings> = context.settingsDataStore.data.map { p ->
        Settings(
            appearance = p[Keys.appearance]?.let { runCatching { Appearance.valueOf(it) }.getOrNull() } ?: Appearance.SYSTEM,
            swipeDirection = p[Keys.swipeDirection]?.let { runCatching { SwipeDirectionSetting.valueOf(it) }.getOrNull() } ?: SwipeDirectionSetting.DEFAULT,
            leftHanded = p[Keys.leftHanded] ?: false,
            zenMode = p[Keys.zenMode] ?: false,
            notifications = p[Keys.notifications] ?: true,
            defaultReplyAction = p[Keys.defaultReplyAction]?.let { runCatching { DefaultReplyAction.valueOf(it) }.getOrNull() } ?: DefaultReplyAction.REPLY,
            addSignature = p[Keys.addSignature] ?: true,
            returnDueTodos = p[Keys.returnDueTodos] ?: true,
            fridayCatchUp = p[Keys.fridayCatchUp] ?: true,
            gmailAccountEmail = p[Keys.gmailAccountEmail],
            imapEmail = p[Keys.imapEmail],
            imapPassword = p[Keys.imapPassword],
            gmailAccessToken = p[Keys.gmailAccessToken],
            gmailRefreshToken = p[Keys.gmailRefreshToken],
            gmailTokenExpiryMs = p[Keys.gmailTokenExpiryMs]?.toLongOrNull() ?: 0L,
            aiBaseUrl = p[Keys.aiBaseUrl] ?: "https://api.openai.com/v1",
            aiModel = p[Keys.aiModel] ?: "",
            aiApiKey = p[Keys.aiApiKey] ?: "",
            googleClientId = p[Keys.googleClientId] ?: "",
            themeId = p[Keys.themeId] ?: "default",
        )
    }

    suspend fun update(transform: (Settings) -> Settings) {
        context.settingsDataStore.edit { prefs ->
            val current = Settings(
                appearance = prefs[Keys.appearance]?.let { runCatching { Appearance.valueOf(it) }.getOrNull() } ?: Appearance.SYSTEM,
                swipeDirection = prefs[Keys.swipeDirection]?.let { runCatching { SwipeDirectionSetting.valueOf(it) }.getOrNull() } ?: SwipeDirectionSetting.DEFAULT,
                leftHanded = prefs[Keys.leftHanded] ?: false,
                zenMode = prefs[Keys.zenMode] ?: false,
                notifications = prefs[Keys.notifications] ?: true,
                defaultReplyAction = prefs[Keys.defaultReplyAction]?.let { runCatching { DefaultReplyAction.valueOf(it) }.getOrNull() } ?: DefaultReplyAction.REPLY,
                addSignature = prefs[Keys.addSignature] ?: true,
                returnDueTodos = prefs[Keys.returnDueTodos] ?: true,
                fridayCatchUp = prefs[Keys.fridayCatchUp] ?: true,
                gmailAccountEmail = prefs[Keys.gmailAccountEmail],
                imapEmail = prefs[Keys.imapEmail],
                imapPassword = prefs[Keys.imapPassword],
                gmailAccessToken = prefs[Keys.gmailAccessToken],
                gmailRefreshToken = prefs[Keys.gmailRefreshToken],
                gmailTokenExpiryMs = prefs[Keys.gmailTokenExpiryMs]?.toLongOrNull() ?: 0L,
                aiBaseUrl = prefs[Keys.aiBaseUrl] ?: "https://api.openai.com/v1",
                aiModel = prefs[Keys.aiModel] ?: "",
                aiApiKey = prefs[Keys.aiApiKey] ?: "",
                googleClientId = prefs[Keys.googleClientId] ?: "",
                themeId = prefs[Keys.themeId] ?: "default",
            )
            val next = transform(current)
            prefs[Keys.appearance] = next.appearance.name
            prefs[Keys.swipeDirection] = next.swipeDirection.name
            prefs[Keys.leftHanded] = next.leftHanded
            prefs[Keys.zenMode] = next.zenMode
            prefs[Keys.notifications] = next.notifications
            prefs[Keys.defaultReplyAction] = next.defaultReplyAction.name
            prefs[Keys.addSignature] = next.addSignature
            prefs[Keys.returnDueTodos] = next.returnDueTodos
            prefs[Keys.fridayCatchUp] = next.fridayCatchUp
            next.gmailAccountEmail?.let { prefs[Keys.gmailAccountEmail] = it }
            next.imapEmail?.let { prefs[Keys.imapEmail] = it }
            next.imapPassword?.let { prefs[Keys.imapPassword] = it }
            next.gmailAccessToken?.let { prefs[Keys.gmailAccessToken] = it }
            next.gmailRefreshToken?.let { prefs[Keys.gmailRefreshToken] = it }
            prefs[Keys.gmailTokenExpiryMs] = next.gmailTokenExpiryMs.toString()
            prefs[Keys.aiBaseUrl] = next.aiBaseUrl
            prefs[Keys.aiModel] = next.aiModel
            prefs[Keys.aiApiKey] = next.aiApiKey
            prefs[Keys.googleClientId] = next.googleClientId
            prefs[Keys.themeId] = next.themeId
        }
    }
}
