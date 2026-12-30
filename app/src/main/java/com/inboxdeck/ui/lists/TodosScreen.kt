package com.inboxdeck.ui.lists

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inboxdeck.triage.InboxEngine
import com.inboxdeck.triage.TodoItem
import com.inboxdeck.ui.AppViewModel
import com.inboxdeck.ui.components.EmptyState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dueFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

@Composable
fun TodosScreen(vm: AppViewModel, onOpenThread: (String) -> Unit) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    val buckets = InboxEngine.todoBuckets(inbox, today)
    val total = buckets.size

    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Text("Todos", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                "$total · Due date",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
        }

        if (buckets.isEmpty) {
            EmptyState(
                title = "No todos",
                subtitle = "Swipe a card left or tap Todo to park it here. Add a due date and it comes back to your stack.",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                if (buckets.dueToday.isNotEmpty()) {
                    item { SectionLabel("Due today") }
                    items(buckets.dueToday, key = { it.threadId }) { item ->
                        TodoRow(vm, item, onOpenThread, Modifier.animateItem())
                    }
                }
                if (buckets.upcoming.isNotEmpty()) {
                    item { SectionLabel("Upcoming") }
                    items(buckets.upcoming, key = { it.threadId }) { item ->
                        TodoRow(vm, item, onOpenThread, Modifier.animateItem())
                    }
                }
                if (buckets.noDate.isNotEmpty()) {
                    item { SectionLabel("No specific due date") }
                    items(buckets.noDate, key = { it.threadId }) { item ->
                        TodoRow(vm, item, onOpenThread, Modifier.animateItem())
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun TodoRow(vm: AppViewModel, item: TodoItem, onOpenThread: (String) -> Unit, modifier: Modifier = Modifier) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val thread = inbox.thread(item.threadId) ?: return
    var menu by remember { mutableStateOf(false) }

    Surface(
        onClick = { onOpenThread(thread.id) },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
            Column(Modifier.weight(1f)) {
                Text(thread.subject, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(thread.senderLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    val due = item.dueDate
                    if (due != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(dueFormatter.format(due), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                    }
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, contentDescription = "More") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Due today") }, onClick = { vm.setDueDate(thread.id, LocalDate.now()); menu = false })
                    DropdownMenuItem(text = { Text("Due tomorrow") }, onClick = { vm.setDueDate(thread.id, LocalDate.now().plusDays(1)); menu = false })
                    DropdownMenuItem(text = { Text("Due next week") }, onClick = { vm.setDueDate(thread.id, LocalDate.now().plusWeeks(1)); menu = false })
                    DropdownMenuItem(text = { Text("No due date") }, onClick = { vm.setDueDate(thread.id, null); menu = false })
                    DropdownMenuItem(text = { Text("Move back to Stack") }, onClick = { vm.restore(thread.id); menu = false })
                }
            }
        }
    }
}

@Composable
fun DoneScreen(vm: AppViewModel, onOpenThread: (String) -> Unit) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val done = inbox.doneThreads()
    val trash = inbox.trash.mapNotNull { inbox.thread(it) }

    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Text("Done", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${done.size} marked done", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
        if (done.isEmpty() && trash.isEmpty()) {
            EmptyState("Nothing here yet", "Emails you swipe right land here.", Modifier.weight(1f))
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                if (done.isNotEmpty()) {
                    item { SectionLabel("Marked done") }
                    items(done, key = { it.id }) { thread ->
                        Surface(
                            onClick = { onOpenThread(thread.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(thread.subject, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(thread.senderLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                }
                                IconButton(onClick = { vm.restore(thread.id) }) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Restore", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                if (trash.isNotEmpty()) {
                    item { SectionLabel("Trash") }
                    items(trash, key = { "trash-${it.id}" }) { thread ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(thread.subject, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(thread.senderLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                                }
                                Text(
                                    "Restore",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clickable { vm.restore(thread.id) }.padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(vm: AppViewModel, onOpenThread: (String) -> Unit, onBack: () -> Unit) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val results = remember(query, inbox.threads) { InboxEngine.search(inbox, query) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
            Text("Search", fontSize = 28.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Close", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onBack() }.padding(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search all accounts") },
            singleLine = true,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(results, key = { it.id }) { thread ->
                Column(
                    Modifier.fillMaxWidth().clickable { onOpenThread(thread.id) }.padding(vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(thread.senderLabel, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(thread.dateLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    Text(thread.subject, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(thread.snippet, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
