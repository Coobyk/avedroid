package com.inboxdeck.triage

import com.inboxdeck.model.Importance
import com.inboxdeck.model.MailThread
import java.time.DayOfWeek
import java.time.LocalDate

enum class SwipeDirection { LEFT, RIGHT, DOWN }

data class TodoItem(val threadId: String, val dueDate: LocalDate? = null)

data class SenderGroup(
    val senderKey: String,
    val senderName: String,
    val senderEmail: String,
    val threads: List<MailThread>,
)

data class TodoBuckets(
    val dueToday: List<TodoItem> = emptyList(),
    val upcoming: List<TodoItem> = emptyList(),
    val noDate: List<TodoItem> = emptyList(),
) {
    val isEmpty: Boolean get() = dueToday.isEmpty() && upcoming.isEmpty() && noDate.isEmpty()
    val size: Int get() = dueToday.size + upcoming.size + noDate.size
}

/**
 * Pure inbox triage state machine. Every mutation returns a new [InboxState]
 * and keeps a single-level undo snapshot for the last swipe-style action.
 */
data class InboxState(
    val threads: List<MailThread> = emptyList(),
    /** Thread ids remaining in the card stack, top of stack first. */
    val stack: List<String> = emptyList(),
    /** Later/Todo queue. */
    val todo: List<TodoItem> = emptyList(),
    /** Most recently done first. */
    val done: List<String> = emptyList(),
    val trash: List<String> = emptyList(),
    val mutedSenders: Set<String> = emptySet(),
    /** Thread ids parked in the low-importance group card. */
    val lowImportance: List<String> = emptyList(),
    val undo: InboxState? = null,
    val undoLabel: String? = null,
) {
    fun thread(id: String): MailThread? = threads.firstOrNull { it.id == id }
    fun stackThreads(): List<MailThread> = stack.mapNotNull { thread(it) }
    fun doneThreads(): List<MailThread> = done.mapNotNull { thread(it) }
    val current: MailThread? get() = stack.firstOrNull()?.let { thread(it) }
}

object InboxEngine {

    fun load(threads: List<MailThread>): InboxState {
        val sorted = threads.sortedWith(
            compareByDescending<MailThread> { it.pinned }
                .thenBy { importanceRank(it.importance) }
                .thenByDescending { it.dateEpochMs }
        )
        val stack = sorted.filter { it.importance != Importance.LOW }.map { it.id }
        val low = sorted.filter { it.importance == Importance.LOW }.map { it.id }
        return InboxState(threads = threads, stack = stack, lowImportance = low)
    }

    private fun importanceRank(i: Importance): Int = when (i) {
        Importance.HIGH -> 0
        Importance.NORMAL -> 1
        Importance.LOW -> 2
    }

    private fun withUndo(state: InboxState, label: String): InboxState =
        state.copy(undo = state.copy(undo = null, undoLabel = null), undoLabel = label)

    fun undo(state: InboxState): InboxState = state.undo ?: state

    fun swipe(state: InboxState, id: String, direction: SwipeDirection): InboxState = when (direction) {
        SwipeDirection.RIGHT -> markDone(state, id)
        SwipeDirection.LEFT -> markTodo(state, id)
        SwipeDirection.DOWN -> trash(state, id)
    }

    fun markDone(state: InboxState, id: String): InboxState {
        if (id !in state.stack && id !in state.lowImportance) return state
        val next = withUndo(state, "Done")
        return next.copy(
            stack = next.stack - id,
            lowImportance = next.lowImportance - id,
            done = listOf(id) + next.done,
            todo = next.todo.filterNot { it.threadId == id },
        )
    }

    fun markTodo(state: InboxState, id: String, dueDate: LocalDate? = null): InboxState {
        if (id !in state.stack) return state
        val next = withUndo(state, "Todo")
        val existing = next.todo.firstOrNull { it.threadId == id }
        return next.copy(
            stack = next.stack - id,
            todo = if (existing != null) {
                next.todo.map { if (it.threadId == id) it.copy(dueDate = dueDate ?: it.dueDate) else it }
            } else {
                next.todo + TodoItem(id, dueDate)
            },
        )
    }

    fun trash(state: InboxState, id: String): InboxState {
        if (id !in state.stack && id !in state.lowImportance) return state
        val next = withUndo(state, "Trash")
        return next.copy(
            stack = next.stack - id,
            lowImportance = next.lowImportance - id,
            trash = listOf(id) + next.trash,
            todo = next.todo.filterNot { it.threadId == id },
        )
    }

    fun muteSender(state: InboxState, senderKey: String): InboxState {
        val next = withUndo(state, "Muted")
        val affected = next.stack.filter { state.thread(it)?.senderKey == senderKey }.toSet()
        return next.copy(
            stack = next.stack.filterNot { it in affected },
            mutedSenders = next.mutedSenders + senderKey,
        )
    }

    fun restore(state: InboxState, id: String): InboxState {
        val thread = state.thread(id) ?: return state
        val clean = state.copy(
            stack = state.stack - id,
            todo = state.todo.filterNot { it.threadId == id },
            done = state.done - id,
            trash = state.trash - id,
            lowImportance = state.lowImportance - id,
            undo = null,
            undoLabel = null,
        )
        return when (thread.importance) {
            Importance.LOW -> clean.copy(lowImportance = listOf(id) + clean.lowImportance)
            else -> clean.copy(stack = listOf(id) + clean.stack)
        }
    }

    fun setImportance(state: InboxState, id: String, importance: Importance): InboxState {
        val threads = state.threads.map { if (it.id == id) it.copy(importance = importance) else it }
        val base = state.copy(threads = threads, undo = null, undoLabel = null)
        return when (importance) {
            Importance.LOW -> base.copy(
                stack = base.stack - id,
                lowImportance = listOf(id) + base.lowImportance.filterNot { it == id },
            )
            else -> base.copy(
                stack = listOf(id) + base.stack.filterNot { it == id },
                lowImportance = base.lowImportance - id,
            )
        }
    }

    fun setStarred(state: InboxState, id: String, starred: Boolean): InboxState =
        state.copy(threads = state.threads.map { if (it.id == id) it.copy(starred = starred) else it })

    fun setPinned(state: InboxState, id: String, pinned: Boolean): InboxState {
        val threads = state.threads.map { if (it.id == id) it.copy(pinned = pinned) else it }
        return state.copy(
            threads = threads,
            stack = if (pinned) listOf(id) + state.stack.filterNot { it == id } else state.stack,
        )
    }

    fun setDueDate(state: InboxState, id: String, due: LocalDate?): InboxState =
        state.copy(todo = state.todo.map { if (it.threadId == id) it.copy(dueDate = due) else it })

    /** Dated todos whose due date has arrived go back to the top of the stack. */
    fun returnDueTodos(state: InboxState, today: LocalDate): InboxState {
        val due = state.todo.filter { it.dueDate != null && !it.dueDate.isAfter(today) }
        if (due.isEmpty()) return state
        val dueIds = due.map { it.threadId }
        return state.copy(
            stack = dueIds + state.stack.filterNot { it in dueIds },
            todo = state.todo.filterNot { it.threadId in dueIds },
        )
    }

    /** On the catch-up day, undated todos get one more pass in the stack. */
    fun catchUpUndated(state: InboxState, today: LocalDate, enabled: Boolean): InboxState {
        if (!enabled || today.dayOfWeek != DayOfWeek.FRIDAY) return state
        val undated = state.todo.filter { it.dueDate == null }.map { it.threadId }
        if (undated.isEmpty()) return state
        return state.copy(
            stack = undated + state.stack.filterNot { it in undated },
            todo = state.todo.filterNot { it.dueDate == null },
        )
    }

    fun todoBuckets(state: InboxState, today: LocalDate): TodoBuckets {
        val items = state.todo.filter { state.thread(it.threadId) != null }
        return TodoBuckets(
            dueToday = items.filter { it.dueDate != null && !it.dueDate.isAfter(today) }
                .sortedBy { it.dueDate },
            upcoming = items.filter { it.dueDate != null && it.dueDate.isAfter(today) }
                .sortedBy { it.dueDate },
            noDate = items.filter { it.dueDate == null },
        )
    }

    fun lowImportanceGroups(state: InboxState): List<SenderGroup> =
        state.lowImportance
            .mapNotNull { state.thread(it) }
            .groupBy { it.senderKey }
            .map { (key, threads) ->
                val sorted = threads.sortedByDescending { it.dateEpochMs }
                SenderGroup(key, sorted.first().fromName, sorted.first().fromEmail, sorted)
            }
            .sortedByDescending { it.threads.maxOf { t -> t.dateEpochMs } }

    /** Everything in the low-importance card is marked done. */
    fun groupDone(state: InboxState): InboxState {
        if (state.lowImportance.isEmpty()) return state
        val next = withUndo(state, "Done")
        return next.copy(
            done = next.lowImportance + next.done,
            lowImportance = emptyList(),
        )
    }

    /** Move the grouped emails back into the stack one by one. */
    fun groupBreakout(state: InboxState): InboxState =
        state.copy(stack = state.lowImportance + state.stack, lowImportance = emptyList())

    /** Unsubscribe from a sender inside the low-importance card. */
    fun unsubscribe(state: InboxState, senderKey: String): InboxState {
        val affected = state.lowImportance.filter { state.thread(it)?.senderKey == senderKey }
        if (affected.isEmpty()) return state
        return state.copy(
            lowImportance = state.lowImportance.filterNot { it in affected },
            done = affected + state.done,
            mutedSenders = state.mutedSenders + senderKey,
        )
    }

    fun search(state: InboxState, query: String): List<MailThread> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return state.threads.filter { t ->
            t.subject.lowercase().contains(q) ||
                t.fromName.lowercase().contains(q) ||
                t.fromEmail.lowercase().contains(q) ||
                t.snippet.lowercase().contains(q) ||
                t.body.lowercase().contains(q)
        }.sortedByDescending { it.dateEpochMs }
    }
}
