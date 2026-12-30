package com.inboxdeck.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.inboxdeck.ai.AiService
import com.inboxdeck.ai.HeuristicAi
import com.inboxdeck.ai.OpenAiCompatibleAi
import com.inboxdeck.auth.GmailAuth
import com.inboxdeck.auth.GmailTokens
import com.inboxdeck.data.Settings
import com.inboxdeck.data.AppTheme
import com.inboxdeck.data.BuiltInThemes
import com.inboxdeck.data.LauncherManager
import com.inboxdeck.data.SettingsStore
import com.inboxdeck.data.ThemeRepository
import com.inboxdeck.gmail.GmailApi
import com.inboxdeck.mail.ImapMailClient
import com.inboxdeck.model.Importance
import com.inboxdeck.model.MailThread
import com.inboxdeck.triage.InboxEngine
import com.inboxdeck.triage.InboxState
import com.inboxdeck.triage.SwipeDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AiUiState(
    val loading: Boolean = false,
    val answer: String? = null,
    val draft: String? = null,
    val error: String? = null,
    val sending: Boolean = false,
    val sent: Boolean = false,
)

data class SignInState(
    val inProgress: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
)

data class ThemeInstallState(
    val loading: Boolean = false,
    val error: String? = null,
    val success: String? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val themeRepository = ThemeRepository(application)

    val settings: StateFlow<Settings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val _inbox = MutableStateFlow(InboxState())
    val inbox: StateFlow<InboxState> = _inbox.asStateFlow()

    private val _signedIn = MutableStateFlow(false)
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    private val _ai = MutableStateFlow(AiUiState())
    val ai: StateFlow<AiUiState> = _ai.asStateFlow()

    private val _usingGmail = MutableStateFlow(false)
    val usingGmail: StateFlow<Boolean> = _usingGmail.asStateFlow()

    private val _signIn = MutableStateFlow(SignInState())
    val signIn: StateFlow<SignInState> = _signIn.asStateFlow()

    private val _themes = MutableStateFlow(BuiltInThemes.all)
    val themes: StateFlow<List<AppTheme>> = _themes.asStateFlow()

    val theme: StateFlow<AppTheme> = combine(settings, _themes) { s, list ->
        list.firstOrNull { it.id == s.themeId } ?: BuiltInThemes.InboxDeck
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BuiltInThemes.InboxDeck)

    private val _themeInstall = MutableStateFlow(ThemeInstallState())
    val themeInstall: StateFlow<ThemeInstallState> = _themeInstall.asStateFlow()

    private val gmailApi: GmailApi = GmailApi(tokenProvider = { gmailAccessToken() })

    init {
        _themes.value = themeRepository.all()
        viewModelScope.launch {
            applyDailyRoutines()
            val stored = settingsStore.settings.first()
            LauncherManager.apply(getApplication(), themeRepository.byId(stored.themeId).launcher)
            if (!stored.imapEmail.isNullOrBlank() && !stored.imapPassword.isNullOrBlank()) {
                _signedIn.value = true
                loadImapInbox(stored.imapEmail, stored.imapPassword)
            } else if (!stored.gmailAccessToken.isNullOrBlank()) {
                _signedIn.value = true
                loadGmailInbox()
            }
        }
    }

    private suspend fun gmailAccessToken(): String? {
        val s = settings.first()
        val token = s.gmailAccessToken ?: return null
        if (s.gmailTokenExpiryMs > System.currentTimeMillis() + 60_000) return token
        val refresh = s.gmailRefreshToken ?: return token
        val refreshed = GmailAuth.refreshAccessToken(refresh, s.googleClientId) ?: return token
        settingsStore.update {
            it.copy(gmailAccessToken = refreshed.accessToken, gmailTokenExpiryMs = refreshed.expiresAtMs)
        }
        return refreshed.accessToken
    }

    private fun aiService(): AiService {
        val s = settings.value
        return if (s.aiApiKey.isBlank() || s.aiModel.isBlank()) {
            HeuristicAi()
        } else {
            OpenAiCompatibleAi(s.aiBaseUrl, s.aiApiKey, s.aiModel, HeuristicAi())
        }
    }

    private suspend fun applyDailyRoutines() {
        val s = settings.first()
        val today = LocalDate.now()
        val state = _inbox.value
        var next = state
        if (s.returnDueTodos) next = InboxEngine.returnDueTodos(next, today)
        next = InboxEngine.catchUpUndated(next, today, s.fridayCatchUp)
        if (next !== state) _inbox.value = next
    }

    // ---- Triage actions -------------------------------------------------

    fun swipe(id: String, direction: SwipeDirection) {
        _inbox.value = InboxEngine.swipe(_inbox.value, id, direction)
    }

    fun markDone(id: String) {
        _inbox.value = InboxEngine.markDone(_inbox.value, id)
    }

    fun markTodo(id: String) {
        _inbox.value = InboxEngine.markTodo(_inbox.value, id)
    }

    fun trash(id: String) {
        _inbox.value = InboxEngine.trash(_inbox.value, id)
    }

    fun undo() {
        _inbox.value = InboxEngine.undo(_inbox.value)
    }

    fun restore(id: String) {
        _inbox.value = InboxEngine.restore(_inbox.value, id)
    }

    fun setImportance(id: String, importance: Importance) {
        _inbox.value = InboxEngine.setImportance(_inbox.value, id, importance)
    }

    fun toggleStar(id: String) {
        val thread = _inbox.value.thread(id) ?: return
        _inbox.value = InboxEngine.setStarred(_inbox.value, id, !thread.starred)
    }

    fun togglePin(id: String) {
        val thread = _inbox.value.thread(id) ?: return
        _inbox.value = InboxEngine.setPinned(_inbox.value, id, !thread.pinned)
    }

    fun muteSender(senderKey: String) {
        _inbox.value = InboxEngine.muteSender(_inbox.value, senderKey)
    }

    fun setDueDate(id: String, due: LocalDate?) {
        _inbox.value = InboxEngine.setDueDate(_inbox.value, id, due)
    }

    fun groupDone() {
        _inbox.value = InboxEngine.groupDone(_inbox.value)
    }

    fun groupBreakout() {
        _inbox.value = InboxEngine.groupBreakout(_inbox.value)
    }

    fun unsubscribe(senderKey: String) {
        _inbox.value = InboxEngine.unsubscribe(_inbox.value, senderKey)
    }

    // ---- Gmail ----------------------------------------------------------

    private suspend fun loadImapInbox(email: String, password: String) {
        val threads = runCatching { ImapMailClient(email, password).fetchInbox(40) }.getOrNull()
        if (threads != null) {
            _inbox.value = InboxEngine.load(threads)
            _usingGmail.value = true
        }
    }

    fun loadGmailInbox() {
        viewModelScope.launch {
            val stored = settingsStore.settings.first()
            val threads = if (!stored.imapEmail.isNullOrBlank() && !stored.imapPassword.isNullOrBlank()) {
                runCatching { ImapMailClient(stored.imapEmail, stored.imapPassword).fetchInbox(40) }.getOrNull()
            } else {
                runCatching { gmailApi.fetchInbox(40) }.getOrNull()
            }
            if (threads != null) {
                _inbox.value = InboxEngine.load(threads)
                _usingGmail.value = true
            }
        }
    }

    /** Sign in to Gmail with an app password (IMAP/SMTP, no OAuth client needed). */
    fun signInWithAppPassword(email: String, password: String) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        if (trimmedEmail.isBlank() || trimmedPassword.isBlank()) {
            _signIn.value = SignInState(error = "Enter your Gmail address and app password.")
            return
        }
        _signIn.value = SignInState(inProgress = true)
        viewModelScope.launch {
            val threads = runCatching { ImapMailClient(trimmedEmail, trimmedPassword).fetchInbox(40) }.getOrNull()
            if (threads == null) {
                _signIn.value = SignInState(
                    error = "Sign-in failed. Use your full Gmail address and a 16-character app password (not your Google password).",
                )
            } else {
                settingsStore.update {
                    it.copy(
                        imapEmail = trimmedEmail,
                        imapPassword = trimmedPassword,
                        gmailAccountEmail = trimmedEmail,
                    )
                }
                _inbox.value = InboxEngine.load(threads)
                _usingGmail.value = true
                _signedIn.value = true
                _signIn.value = SignInState(success = true)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    imapEmail = null,
                    imapPassword = null,
                    gmailAccountEmail = null,
                    gmailAccessToken = null,
                    gmailRefreshToken = null,
                    gmailTokenExpiryMs = 0L,
                )
            }
            _signIn.value = SignInState()
            _inbox.value = InboxState()
            _usingGmail.value = false
            _signedIn.value = false
        }
    }

    /** Seeds the inbox in UI tests without touching the network or DataStore. */
    fun signInForTest(threads: List<MailThread>) {
        _inbox.value = InboxEngine.load(threads)
        _usingGmail.value = true
        _signedIn.value = true
    }

    fun clearSignInState() {
        _signIn.value = SignInState()
    }

    // ---- Themes ---------------------------------------------------------

    fun installTheme(zipBytes: ByteArray) {
        _themeInstall.value = ThemeInstallState(loading = true)
        viewModelScope.launch {
            val result = themeRepository.install(zipBytes)
            result.fold(
                onSuccess = { theme ->
                    _themes.value = themeRepository.all()
                    settingsStore.update { it.copy(themeId = theme.id) }
                    LauncherManager.apply(getApplication(), theme.launcher)
                    _themeInstall.value = ThemeInstallState(success = "Installed \"${theme.name}\"")
                },
                onFailure = { error ->
                    _themeInstall.value = ThemeInstallState(error = error.message ?: "Invalid theme file")
                },
            )
        }
    }

    fun clearThemeInstallState() {
        _themeInstall.value = ThemeInstallState()
    }

    fun selectTheme(id: String) {
        LauncherManager.apply(getApplication(), themeRepository.byId(id).launcher)
        viewModelScope.launch { settingsStore.update { it.copy(themeId = id) } }
    }

    fun deleteTheme(id: String) {
        viewModelScope.launch {
            themeRepository.remove(id)
            _themes.value = themeRepository.all()
            val current = settingsStore.settings.first().themeId
            if (current == id) {
                LauncherManager.apply(getApplication(), null)
                settingsStore.update { it.copy(themeId = "default") }
            }
        }
    }

    fun refresh() {
        if (_usingGmail.value) loadGmailInbox()
    }

    fun onGmailConnected(tokens: GmailTokens) {
        viewModelScope.launch {
            settingsStore.update {
                it.copy(
                    gmailAccountEmail = tokens.email ?: "Gmail",
                    gmailAccessToken = tokens.accessToken,
                    gmailRefreshToken = tokens.refreshToken ?: it.gmailRefreshToken,
                    gmailTokenExpiryMs = tokens.expiresAtMs,
                )
            }
            _signedIn.value = true
            loadGmailInbox()
        }
    }

    // ---- AI -------------------------------------------------------------

    fun resetAi() {
        _ai.value = AiUiState()
    }

    fun ask(thread: MailThread, question: String) {
        _ai.value = AiUiState(loading = true)
        viewModelScope.launch {
            val result = runCatching { aiService().ask(thread, question) }
            _ai.value = AiUiState(
                loading = false,
                answer = result.getOrNull(),
                error = result.exceptionOrNull()?.message,
            )
        }
    }

    fun draftReply(thread: MailThread, points: String) {
        _ai.value = AiUiState(loading = true)
        viewModelScope.launch {
            val result = runCatching { aiService().draftReply(thread, points) }
            _ai.value = AiUiState(
                loading = false,
                draft = result.getOrNull(),
                error = result.exceptionOrNull()?.message,
            )
        }
    }

    fun sendReply(thread: MailThread, body: String) {
        _ai.value = _ai.value.copy(sending = true)
        viewModelScope.launch {
            val stored = settingsStore.settings.first()
            val ok = if (_usingGmail.value) {
                if (!stored.imapEmail.isNullOrBlank() && !stored.imapPassword.isNullOrBlank()) {
                    ImapMailClient(stored.imapEmail, stored.imapPassword).sendReply(thread, body)
                } else {
                    gmailApi.sendReply(thread, body, stored.gmailAccountEmail.orEmpty())
                }
            } else {
                // offline: nothing to send
                true
            }
            _ai.value = _ai.value.copy(sending = false, sent = ok)
            if (ok) markDone(thread.id)
        }
    }

    // ---- Settings -------------------------------------------------------

    fun updateSettings(transform: (Settings) -> Settings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }
}
