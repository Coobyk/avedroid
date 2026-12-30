package com.inboxdeck.ui.stack

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inboxdeck.data.SwipeDirectionSetting
import com.inboxdeck.model.MailThread
import com.inboxdeck.triage.InboxEngine
import com.inboxdeck.triage.SenderGroup
import com.inboxdeck.triage.SwipeDirection
import com.inboxdeck.ui.AppViewModel
import com.inboxdeck.ui.theme.LocalThemeStrings
import com.inboxdeck.ui.components.InboxDeckCard
import com.inboxdeck.ui.components.EmailCard
import com.inboxdeck.ui.components.PillButton
import com.inboxdeck.ui.components.RoundIconButton
import com.inboxdeck.ui.components.SwipeableCard
import com.inboxdeck.ui.theme.LocalAccents
import kotlinx.coroutines.launch

@Composable
fun StackScreen(
    vm: AppViewModel,
    viewAsList: Boolean,
    onToggleViewAsList: () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenReply: (MailThread) -> Unit,
    onOpenDone: () -> Unit,
) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val stack = inbox.stackThreads()
    val current = stack.firstOrNull()
    val next = stack.getOrNull(1)
    val lowGroups = InboxEngine.lowImportanceGroups(inbox)
    val undone = inbox.undoLabel

    var dragProgress by remember { mutableFloatStateOf(0f) }
    val promote = remember { Animatable(1f) }
    LaunchedEffect(current?.id) {
        dragProgress = 0f
        promote.snapTo(0.955f)
        promote.animateTo(1f, tween(170, easing = FastOutSlowInEasing))
    }

    Column(Modifier.fillMaxSize()) {
        // Top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
        ) {
            Text("New", fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(8.dp))
            if (inbox.stack.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                ) {
                    Text(
                        inbox.stack.size.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            RoundIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = "Refresh",
                size = 36.dp,
                tint = MaterialTheme.colorScheme.primary,
                border = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                container = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                onClick = { vm.refresh() },
            )
            Spacer(Modifier.weight(1f))
            PillButton(
                text = if (viewAsList) "View as Stack" else "View as List",
                icon = Icons.Rounded.List,
                onClick = onToggleViewAsList,
                height = 40.dp,
                textSize = 14,
            )
        }

        if (viewAsList) {
            ListView(vm, onOpenThread)
        } else if (current != null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
            ) {
                if (next != null) {
                    EmailCard(
                        thread = next,
                        showReplyButton = false,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .graphicsLayer {
                                val bgScale = 0.94f + 0.06f * dragProgress
                                scaleX = bgScale
                                scaleY = bgScale
                                alpha = 0.55f + 0.45f * dragProgress
                            },
                    )
                }
                androidx.compose.runtime.key(current.id) {
                    SwipeableCard(
                        onSwipe = { dir ->
                            dragProgress = 0f
                            val mapped = if (settings.swipeDirection == SwipeDirectionSetting.REVERSED) {
                                when (dir) {
                                    SwipeDirection.LEFT -> SwipeDirection.RIGHT
                                    SwipeDirection.RIGHT -> SwipeDirection.LEFT
                                    SwipeDirection.DOWN -> SwipeDirection.DOWN
                                }
                            } else dir
                            vm.swipe(current.id, mapped)
                        },
                        onDragProgress = { dragProgress = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = promote.value
                                scaleY = promote.value
                            },
                    ) { dx, dy ->
                        EmailCard(
                            thread = current,
                            dragX = dx,
                            dragY = dy,
                            onClick = { onOpenThread(current.id) },
                            onReply = { onOpenReply(current) },
                        )
                    }
                }
            }
            ActionRow(
                undoLabel = undone,
                canUndo = inbox.undo != null,
                onTrash = { vm.trash(current.id) },
                onTodo = { vm.markTodo(current.id) },
                onDone = { vm.markDone(current.id) },
                onUndo = { vm.undo() },
                leftHanded = settings.leftHanded,
            )
        } else if (lowGroups.isNotEmpty()) {
            LowImportanceCard(
                groups = lowGroups,
                onBreakout = { vm.groupBreakout() },
                onDone = { vm.groupDone() },
                onUnsubscribe = { key -> vm.unsubscribe(key) },
                modifier = Modifier.weight(1f),
            )
            ActionRow(
                undoLabel = undone,
                canUndo = inbox.undo != null,
                onTrash = {},
                onTodo = {},
                onDone = { vm.groupDone() },
                onUndo = { vm.undo() },
                trashEnabled = false,
                todoEnabled = false,
            )
        } else {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Inbox zero 🎉", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "You cleared everything in your stack.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(16.dp))
                PillButton("See Done", onClick = onOpenDone)
            }
        }
    }
}

@Composable
private fun ActionRow(
    undoLabel: String?,
    canUndo: Boolean,
    onTrash: () -> Unit,
    onTodo: () -> Unit,
    onDone: () -> Unit,
    onUndo: () -> Unit,
    trashEnabled: Boolean = true,
    todoEnabled: Boolean = true,
    leftHanded: Boolean = false,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        AnimatedVisibility(visible = undoLabel != null, enter = fadeIn(), exit = fadeOut()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                Surface(
                    onClick = onUndo,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "$undoLabel · Undo",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            val trashButton: @Composable () -> Unit = {
                RoundIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Trash",
                    onClick = onTrash,
                    enabled = trashEnabled,
                    size = 46.dp,
                )
            }
            val todoButton: @Composable () -> Unit = {
                PillButton(
                    text = "Todo",
                    icon = Icons.Rounded.Schedule,
                    onClick = onTodo,
                    enabled = todoEnabled,
                    modifier = Modifier.weight(1f),
                )
            }
            val doneButton: @Composable () -> Unit = {
                PillButton(
                    text = "Done",
                    icon = Icons.Rounded.Check,
                    onClick = onDone,
                    contentColor = LocalAccents.current.done,
                    modifier = Modifier.weight(1f),
                )
            }
            val undoButton: @Composable () -> Unit = {
                RoundIconButton(
                    icon = Icons.Rounded.Undo,
                    contentDescription = "Undo",
                    onClick = onUndo,
                    enabled = canUndo,
                    size = 46.dp,
                )
            }
            val buttons = if (leftHanded) {
                listOf(undoButton, doneButton, todoButton, trashButton)
            } else {
                listOf(trashButton, todoButton, doneButton, undoButton)
            }
            buttons.forEach { it() }
        }
    }
}

@Composable
private fun LowImportanceCard(
    groups: List<SenderGroup>,
    onBreakout: () -> Unit,
    onDone: () -> Unit,
    onUnsubscribe: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = groups.sumOf { it.threads.size }
    var selected by remember(groups) { mutableStateOf(groups.map { it.senderKey }.toSet()) }
    LazyColumn(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        item {
            InboxDeckCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text(LocalThemeStrings.current.lowPriorityGroup, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${groups.size} senders · $total emails",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    groups.forEach { group ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        ) {
                            Checkbox(
                                checked = group.senderKey in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + group.senderKey else selected - group.senderKey
                                },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(group.senderName, fontWeight = FontWeight.Medium, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(group.senderEmail, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                "Unsubscribe",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clickable { onUnsubscribe(group.senderKey) }
                                    .padding(8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton(LocalThemeStrings.current.showIndividually, onClick = onBreakout, modifier = Modifier.weight(1f))
                        PillButton(
                            "Done",
                            icon = Icons.Rounded.Check,
                            contentColor = LocalAccents.current.done,
                            onClick = onDone,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListView(vm: AppViewModel, onOpenThread: (String) -> Unit) {
    val inbox by vm.inbox.collectAsStateWithLifecycle()
    val threads = inbox.threads.sortedByDescending { it.dateEpochMs }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        items(threads, key = { it.id }) { thread ->
            Surface(
                onClick = { onOpenThread(thread.id) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.animateItem().fillMaxWidth().padding(vertical = 4.dp).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(thread.senderLabel, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(thread.dateLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    Text(thread.subject, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                    Text(thread.snippet, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
