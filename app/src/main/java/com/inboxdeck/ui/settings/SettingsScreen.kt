package com.inboxdeck.ui.settings

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inboxdeck.auth.GmailAuth
import com.inboxdeck.data.Appearance
import com.inboxdeck.data.DefaultReplyAction
import com.inboxdeck.data.Settings
import com.inboxdeck.data.SwipeDirectionSetting
import com.inboxdeck.ui.AppViewModel
import com.inboxdeck.ui.theme.LocalThemeStrings
import com.inboxdeck.ui.components.PillButton
import com.inboxdeck.ui.components.SettingsRow
import com.inboxdeck.ui.components.SettingsToggleRow
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val signIn by vm.signIn.collectAsStateWithLifecycle()
    val signedIn by vm.signedIn.collectAsStateWithLifecycle()
    val themes by vm.themes.collectAsStateWithLifecycle()
    val themeInstall by vm.themeInstall.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showGmailDialog by remember { mutableStateOf(false) }
    var showOAuthDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    LaunchedEffect(signIn.success) {
        if (signIn.success) {
            showGmailDialog = false
            vm.clearSignInState()
        }
    }

    val themePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                }
                if (bytes != null) vm.installTheme(bytes)
            }
        }
    }

    val gmailLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        val clientId = settings.googleClientId
        if (data != null && clientId.isNotBlank()) {
            scope.launch {
                val tokens = GmailAuth.exchangeCode(context, data, clientId)
                if (tokens != null) {
                    vm.onGmailConnected(tokens)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
        ) {
            Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Done", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onBack() }.padding(8.dp))
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            SettingsSection("Account") {
                SettingsRow(
                    title = if (settings.gmailAccountEmail != null) "Gmail" else "Not signed in",
                    value = settings.gmailAccountEmail ?: "",
                )
                if (!signedIn) {
                    SettingsRow(title = "Sign in to Gmail", onClick = { showGmailDialog = true })
                } else {
                    SettingsRow(title = "Sign out", onClick = { vm.signOut() })
                }
                SettingsRow(
                    title = "Google OAuth client ID",
                    value = settings.googleClientId.ifBlank { "not set" },
                    onClick = { showOAuthDialog = true },
                )
            }

            SettingsSection("Themes") {
                themes.forEach { theme ->
                    SettingsRow(
                        title = theme.name,
                        value = if (theme.builtIn) theme.author else "imported",
                        onClick = { vm.selectTheme(theme.id) },
                        trailing = {
                            if (theme.id == settings.themeId) {
                                Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                            } else if (!theme.builtIn) {
                                Text(
                                    "Delete",
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clickable { vm.deleteTheme(theme.id) }.padding(start = 8.dp),
                                )
                            }
                        },
                    )
                }
                SettingsRow(
                    title = "Import theme (.zip)",
                    onClick = { themePicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                )
                if (themeInstall.error != null) {
                    Text(themeInstall.error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                }
                if (themeInstall.success != null) {
                    Text(themeInstall.success!!, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                }
                Text(
                    "A theme zip contains theme.json with colour hex values and an optional logo.png.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            SettingsSection("App preferences") {
                SettingsRow(
                    title = "Appearance",
                    value = settings.appearance.name.lowercase().replaceFirstChar { it.uppercase() },
                    onClick = {
                        val next = when (settings.appearance) {
                            Appearance.SYSTEM -> Appearance.LIGHT
                            Appearance.LIGHT -> Appearance.DARK
                            Appearance.DARK -> Appearance.SYSTEM
                        }
                        vm.updateSettings { it.copy(appearance = next) }
                    },
                )
                SettingsRow(
                    title = "Swipe direction",
                    value = if (settings.swipeDirection == SwipeDirectionSetting.DEFAULT) "Default" else "Reversed",
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                swipeDirection = if (it.swipeDirection == SwipeDirectionSetting.DEFAULT) SwipeDirectionSetting.REVERSED else SwipeDirectionSetting.DEFAULT,
                            )
                        }
                    },
                )
                SettingsToggleRow("Notifications", settings.notifications) { value ->
                    vm.updateSettings { it.copy(notifications = value) }
                }
                SettingsToggleRow("Left-handed layout", settings.leftHanded) { value ->
                    vm.updateSettings { it.copy(leftHanded = value) }
                }
                SettingsToggleRow("Zen mode", settings.zenMode) { value ->
                    vm.updateSettings { it.copy(zenMode = value) }
                }
                SettingsToggleRow(LocalThemeStrings.current.addSignature, settings.addSignature) { value ->
                    vm.updateSettings { it.copy(addSignature = value) }
                }
                SettingsRow(
                    title = "Default reply action",
                    value = if (settings.defaultReplyAction == DefaultReplyAction.REPLY_ALL) "Reply all" else "Reply",
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                defaultReplyAction = if (it.defaultReplyAction == DefaultReplyAction.REPLY) DefaultReplyAction.REPLY_ALL else DefaultReplyAction.REPLY,
                            )
                        }
                    },
                )
            }

            SettingsSection("Todos") {
                SettingsToggleRow(LocalThemeStrings.current.bringDatedTodos, settings.returnDueTodos) { value ->
                    vm.updateSettings { it.copy(returnDueTodos = value) }
                }
                SettingsToggleRow(LocalThemeStrings.current.weeklyCatchUp, settings.fridayCatchUp) { value ->
                    vm.updateSettings { it.copy(fridayCatchUp = value) }
                }
            }

            SettingsSection("AI") {
                SettingsRow(
                    title = "Model",
                    value = settings.aiModel.ifBlank { "Offline heuristic" },
                    onClick = { showAiDialog = true },
                )
                SettingsRow(
                    title = "Base URL",
                    value = settings.aiBaseUrl,
                    onClick = { showAiDialog = true },
                )
                SettingsRow(
                    title = "API key",
                    value = if (settings.aiApiKey.isBlank()) "not set" else "••••••",
                    onClick = { showAiDialog = true },
                )
                Text(
                    "With no model configured, Ask and Reply use the built-in offline heuristic.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            SettingsSection("About") {
                SettingsRow(title = "InboxDeck", value = "0.1.0")
                SettingsRow(title = "Independent email triage app", value = "local build")
            }
        }
    }

    if (showGmailDialog) {
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showGmailDialog = false },
            title = { Text("Sign in to Gmail") },
            text = {
                Column {
                    Text(
                        "Use a Google app password — no Google Cloud setup needed. Create one at myaccount.google.com/apppasswords.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Gmail address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("App password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (signIn.error != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(signIn.error!!, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Or use Google sign-in with an OAuth client ID →",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            showGmailDialog = false
                            showOAuthDialog = true
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.signInWithAppPassword(email, password) },
                    enabled = !signIn.inProgress,
                ) {
                    if (signIn.inProgress) Text("Signing in…") else Text("Sign in")
                }
            },
            dismissButton = { TextButton(onClick = { showGmailDialog = false }) { Text("Cancel") } },
        )
    }

    if (showOAuthDialog) {
        var clientId by remember { mutableStateOf(settings.googleClientId) }
        AlertDialog(
            onDismissRequest = { showOAuthDialog = false },
            title = { Text("Google OAuth client ID") },
            text = {
                Column {
                    Text(
                        "Create a Google Cloud OAuth client (Android, package com.inboxdeck) and paste its client ID.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = clientId,
                        onValueChange = { clientId = it },
                        label = { Text("Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateSettings { it.copy(googleClientId = clientId.trim()) }
                    showOAuthDialog = false
                    if (clientId.isNotBlank()) {
                        gmailLauncher.launch(GmailAuth.buildAuthIntent(context, clientId.trim()))
                    }
                }) { Text("Connect") }
            },
            dismissButton = { TextButton(onClick = { showOAuthDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAiDialog) {
        var baseUrl by remember { mutableStateOf(settings.aiBaseUrl) }
        var model by remember { mutableStateOf(settings.aiModel) }
        var apiKey by remember { mutableStateOf(settings.aiApiKey) }
        AlertDialog(
            onDismissRequest = { showAiDialog = false },
            title = { Text("AI (OpenAI-compatible)") },
            text = {
                Column {
                    OutlinedTextField(baseUrl, { baseUrl = it }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(model, { model = it }, label = { Text("Model") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(apiKey, { apiKey = it }, label = { Text("API key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.updateSettings { it.copy(aiBaseUrl = baseUrl.trim(), aiModel = model.trim(), aiApiKey = apiKey.trim()) }
                    showAiDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAiDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(
            title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        ) {
            Column { content() }
        }
    }
}
