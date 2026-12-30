package com.inboxdeck.ui.detail

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inboxdeck.model.MailThread
import com.inboxdeck.ui.AppViewModel
import com.inboxdeck.ui.theme.LocalThemeStrings
import com.inboxdeck.ui.components.PillButton

private fun Context.hasRecordPermission(): Boolean =
    checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

@Composable
private fun rememberVoice(onText: (String) -> Unit): Pair<() -> Unit, () -> Unit> {
    val context = LocalContext.current
    val latestOnText by rememberUpdatedState(onText)
    val recognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val intent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
    }
    val listener = remember {
        object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let { latestOnText(it) }
            }
            override fun onResults(results: Bundle?) {
                results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.let { latestOnText(it) }
            }
        }
    }
    DisposableEffect(Unit) {
        recognizer.setRecognitionListener(listener)
        onDispose { recognizer.destroy() }
    }
    val start: () -> Unit = {
        if (!context.hasRecordPermission()) launcher.launch(Manifest.permission.RECORD_AUDIO)
        else runCatching { recognizer.startListening(intent) }.let { }
    }
    val stop: () -> Unit = {
        runCatching { recognizer.stopListening() }.let { }
    }
    return start to stop
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplySheet(vm: AppViewModel, thread: MailThread, onDismiss: () -> Unit) {
    val ai by vm.ai.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val strings = LocalThemeStrings.current
    var text by remember { mutableStateOf("") }
    var addSignature by remember { mutableStateOf(settings.addSignature) }

    LaunchedEffect(ai.draft) {
        ai.draft?.let { text = it }
    }
    LaunchedEffect(ai.sent) {
        if (ai.sent) {
            vm.resetAi()
            onDismiss()
        }
    }

    val (startVoice, stopVoice) = rememberVoice { spoken -> text = spoken }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Reply to ${thread.fromName}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(strings.replyPlaceholder) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    text = "Draft with AI",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = text.isNotBlank() && !ai.loading,
                    onClick = { vm.draftReply(thread, text) },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    startVoice()
                                    tryAwaitRelease()
                                    stopVoice()
                                },
                            )
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hold to talk", fontWeight = FontWeight.Medium)
                    }
                }
            }
            if (ai.loading) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Writing…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (ai.error != null) {
                Spacer(Modifier.height(8.dp))
                Text("AI unavailable: ${ai.error}", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.addSignature, modifier = Modifier.weight(1f), fontSize = 15.sp)
                Switch(checked = addSignature, onCheckedChange = { addSignature = it })
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val body = if (addSignature) "$text\n\n${strings.signatureSuffix}" else text
                    vm.sendReply(thread, body)
                },
                enabled = text.isNotBlank() && !ai.sending,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
            ) {
                if (ai.sending) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskSheet(vm: AppViewModel, thread: MailThread, onDismiss: () -> Unit) {
    val ai by vm.ai.collectAsStateWithLifecycle()
    var question by remember { mutableStateOf("") }
    val suggestions = listOf("What is this about?", "What do I need to do?", "When is this due?")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("Ask about this email", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                suggestions.forEach { s ->
                    PillButton(
                        text = s,
                        onClick = { question = s; vm.ask(thread, s) },
                        height = 36.dp,
                        textSize = 12,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                placeholder = { Text("Ask anything about this email") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { vm.ask(thread, question) },
                enabled = question.isNotBlank() && !ai.loading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50),
            ) { Text("Ask") }
            if (ai.loading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            ai.answer?.let { answer ->
                Spacer(Modifier.height(12.dp))
                Text(answer, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
