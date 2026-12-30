package com.inboxdeck.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inboxdeck.model.Importance
import com.inboxdeck.model.MailThread
import com.inboxdeck.ui.AppViewModel
import com.inboxdeck.ui.theme.LocalThemeStrings
import com.inboxdeck.ui.components.RoundIconButton
import com.inboxdeck.ui.components.SenderAvatar
import com.inboxdeck.ui.components.htmlToAnnotated
import com.inboxdeck.ui.theme.LocalAccents

@Composable
fun DetailScreen(
    vm: AppViewModel,
    threadId: String,
    onBack: () -> Unit,
    openReply: Boolean = false,
) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val thread = inbox.thread(threadId)
    val context = LocalContext.current

    var showMenu by remember { mutableStateOf(false) }
    var showAsk by remember { mutableStateOf(false) }
    var showReply by remember { mutableStateOf(openReply) }
    var showForwardDialog by remember { mutableStateOf(false) }

    if (thread == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Email not found")
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        // Top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            RoundIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = onBack, size = 42.dp)
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.markDone(thread.id); onBack() }) {
                        Icon(Icons.Rounded.Check, "Done", tint = LocalAccents.current.done)
                    }
                    IconButton(onClick = { vm.markTodo(thread.id); onBack() }) {
                        Icon(Icons.Rounded.Schedule, "Todo")
                    }
                    IconButton(onClick = { vm.togglePin(thread.id) }) {
                        Icon(
                            if (thread.pinned) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            if (thread.pinned) "Unpin" else "Pin",
                        )
                    }
                    IconButton(onClick = { vm.trash(thread.id); onBack() }) {
                        Icon(Icons.Rounded.DeleteOutline, "Trash")
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box {
                RoundIconButton(Icons.Rounded.MoreHoriz, "More", onClick = { showMenu = true }, size = 42.dp)
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Important") }, onClick = { vm.setImportance(thread.id, Importance.HIGH); showMenu = false })
                    DropdownMenuItem(text = { Text(LocalThemeStrings.current.lowPriority) }, onClick = { vm.setImportance(thread.id, Importance.LOW); showMenu = false })
                    DropdownMenuItem(
                        text = { Text(if (thread.starred) "Unstar" else "Star") },
                        onClick = { vm.toggleStar(thread.id); showMenu = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Copy link to email") },
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("email", "https://mail.google.com/mail/u/0/#all/${thread.id}"))
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Mark as spam") },
                        onClick = { vm.trash(thread.id); vm.muteSender(thread.senderKey); showMenu = false; onBack() },
                    )
                    DropdownMenuItem(
                        text = { Text("Block sender") },
                        onClick = { vm.muteSender(thread.senderKey); showMenu = false },
                    )
                }
            }
        }

        // Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Text(
                text = thread.subject,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 32.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SenderAvatar(thread.fromName, thread.fromEmail, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(thread.senderLabel, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(
                        "to ${thread.to}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
                Text(thread.dateLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            }
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
            ) {
                Text(
                    text = htmlToAnnotated(thread.body.ifBlank { thread.snippet }),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(18.dp),
                )
            }
            Spacer(Modifier.height(120.dp))
        }

        // Bottom actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            RoundIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Ask",
                onClick = { showAsk = true },
                size = 48.dp,
            )
            RoundIconButton(
                icon = Icons.AutoMirrored.Rounded.Forward,
                contentDescription = "Forward",
                onClick = { showForwardDialog = true },
                size = 48.dp,
            )
            Surface(
                onClick = { showReply = true },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reply", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                    }
                    Text("Hold to talk", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                }
            }
        }
    }

    if (showReply) {
        ReplySheet(vm = vm, thread = thread, onDismiss = { showReply = false })
    }
    if (showAsk) {
        AskSheet(vm = vm, thread = thread, onDismiss = { showAsk = false })
    }
    if (showForwardDialog) {
        AlertDialog(
            onDismissRequest = { showForwardDialog = false },
            confirmButton = { TextButton(onClick = { showForwardDialog = false }) { Text("OK") } },
            title = { Text("Forward") },
            text = { Text("Forwarding is not wired up in this build yet.") },
        )
    }
}
