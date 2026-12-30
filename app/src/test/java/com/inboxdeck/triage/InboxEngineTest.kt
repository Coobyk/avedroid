package com.inboxdeck.triage

import com.inboxdeck.model.Importance
import com.inboxdeck.model.MailThread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class InboxEngineTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 29)

    private fun thread(
        id: String,
        sender: String = "a@example.com",
        importance: Importance = Importance.NORMAL,
        daysAgo: Long = 1,
        subject: String = "Subject $id",
        body: String = "Body $id",
    ) = MailThread(
        id = id,
        subject = subject,
        fromName = sender.substringBefore('@'),
        fromEmail = sender,
        dateEpochMs = today.minusDays(daysAgo).toEpochDay() * 86_400_000L,
        snippet = body,
        body = body,
        importance = importance,
    )

    @Test
    fun load_pushesLowImportanceToGroupAndKeepsRestInStack() {
        val state = InboxEngine.load(
            listOf(
                thread("normal", importance = Importance.NORMAL, daysAgo = 1),
                thread("low", importance = Importance.LOW, daysAgo = 0),
                thread("high", importance = Importance.HIGH, daysAgo = 5),
            ),
        )
        assertEquals(listOf("high", "normal"), state.stack)
        assertEquals(listOf("low"), state.lowImportance)
    }

    @Test
    fun swipeRight_marksDone_andUndoRestores() {
        val state = InboxEngine.load(listOf(thread("a"), thread("b")))
        val after = InboxEngine.swipe(state, "a", SwipeDirection.RIGHT)
        assertEquals(listOf("b"), after.stack)
        assertEquals(listOf("a"), after.done)

        val undone = InboxEngine.undo(after)
        assertEquals(state.stack, undone.stack)
        assertTrue(undone.done.isEmpty())
    }

    @Test
    fun swipeLeft_addsTodoWithNoDueDate() {
        val state = InboxEngine.load(listOf(thread("a")))
        val after = InboxEngine.swipe(state, "a", SwipeDirection.LEFT)
        assertTrue(after.stack.isEmpty())
        assertEquals(1, after.todo.size)
        assertEquals("a", after.todo.first().threadId)
        assertNull(after.todo.first().dueDate)
        assertEquals(1, InboxEngine.todoBuckets(after, today).noDate.size)
    }

    @Test
    fun swipeDown_trashes() {
        val state = InboxEngine.load(listOf(thread("a")))
        val after = InboxEngine.swipe(state, "a", SwipeDirection.DOWN)
        assertEquals(listOf("a"), after.trash)
        assertTrue(after.stack.isEmpty())
    }

    @Test
    fun setImportanceLow_movesThreadIntoLowImportanceGroup() {
        val state = InboxEngine.load(listOf(thread("a"), thread("b")))
        val after = InboxEngine.setImportance(state, "a", Importance.LOW)
        assertFalse("a" in after.stack)
        assertEquals(listOf("a"), after.lowImportance)
    }

    @Test
    fun setImportanceHigh_movesThreadToTopOfStack() {
        val state = InboxEngine.load(listOf(thread("a", daysAgo = 1), thread("b", daysAgo = 5)))
        val after = InboxEngine.setImportance(state, "b", Importance.HIGH)
        assertEquals("b", after.stack.first())
    }

    @Test
    fun muteSender_removesAllThreadsFromThatSender() {
        val state = InboxEngine.load(
            listOf(
                thread("a1", sender = "news@x.com"),
                thread("a2", sender = "news@x.com"),
                thread("b", sender = "me@y.com"),
            ),
        )
        val after = InboxEngine.muteSender(state, "news@x.com")
        assertEquals(listOf("b"), after.stack)
        assertTrue("news@x.com" in after.mutedSenders)
    }

    @Test
    fun returnDueTodos_pullsDueAndOverdueTodosBackToStack() {
        var state = InboxEngine.load(listOf(thread("a"), thread("b"), thread("c")))
        state = InboxEngine.markTodo(state, "a")
        state = InboxEngine.markTodo(state, "b")
        state = InboxEngine.markTodo(state, "c")
        state = InboxEngine.setDueDate(state, "a", today.minusDays(1))
        state = InboxEngine.setDueDate(state, "b", today)
        state = InboxEngine.setDueDate(state, "c", today.plusDays(2))

        val after = InboxEngine.returnDueTodos(state, today)
        assertEquals(listOf("a", "b"), after.stack.take(2))
        assertEquals(listOf("c"), after.todo.map { it.threadId })
    }

    @Test
    fun catchUpUndated_onlyRunsOnFriday() {
        var state = InboxEngine.load(listOf(thread("a")))
        state = InboxEngine.markTodo(state, "a")

        val onMonday = LocalDate.of(2026, 12, 28)
        assertEquals(DayOfWeek.MONDAY, onMonday.dayOfWeek)
        val monday = InboxEngine.catchUpUndated(state, onMonday, enabled = true)
        assertTrue(monday.stack.isEmpty())

        val onFriday = LocalDate.of(2026, 1, 2)
        assertEquals(DayOfWeek.FRIDAY, onFriday.dayOfWeek)
        val friday = InboxEngine.catchUpUndated(state, onFriday, enabled = true)
        assertEquals(listOf("a"), friday.stack)
        assertTrue(friday.todo.isEmpty())
    }

    @Test
    fun lowImportanceGroups_groupsBySender_andUnsubscribeRemovesThem() {
        val state = InboxEngine.load(
            listOf(
                thread("n1", sender = "news@x.com", importance = Importance.LOW),
                thread("n2", sender = "news@x.com", importance = Importance.LOW),
                thread("p1", sender = "promo@y.com", importance = Importance.LOW),
            ),
        )
        val groups = InboxEngine.lowImportanceGroups(state)
        assertEquals(2, groups.size)
        assertEquals(2, groups.first { it.senderKey == "news@x.com" }.threads.size)

        val after = InboxEngine.unsubscribe(state, "news@x.com")
        assertEquals(setOf("n1", "n2"), after.done.toSet())
        assertEquals(listOf("p1"), after.lowImportance)
        assertTrue("news@x.com" in after.mutedSenders)
    }

    @Test
    fun groupDone_marksEverythingInTheGroupDone() {
        val state = InboxEngine.load(
            listOf(
                thread("n1", sender = "news@x.com", importance = Importance.LOW),
                thread("p1", sender = "promo@y.com", importance = Importance.LOW),
            ),
        )
        val after = InboxEngine.groupDone(state)
        assertTrue(after.lowImportance.isEmpty())
        assertEquals(2, after.done.size)
        assertNotNull(after.undo)
    }

    @Test
    fun groupBreakout_returnsGroupedThreadsToStack() {
        val state = InboxEngine.load(
            listOf(
                thread("n1", sender = "news@x.com", importance = Importance.LOW),
                thread("b", sender = "me@y.com"),
            ),
        )
        val after = InboxEngine.groupBreakout(state)
        assertTrue(after.lowImportance.isEmpty())
        assertEquals(listOf("n1", "b"), after.stack)
    }

    @Test
    fun search_matchesSubjectSenderAndBody() {
        val state = InboxEngine.load(
            listOf(
                thread("a", subject = "Invoice for December", body = "please pay"),
                thread("b", subject = "Holiday photos", body = "invoice attached somewhere"),
                thread("c", subject = "Lunch", body = "tomorrow?"),
            ),
        )
        assertEquals(setOf("a", "b"), InboxEngine.search(state, "invoice").map { it.id }.toSet())
    }

    @Test
    fun restore_putsThreadBackAtTopOfStack() {
        var state = InboxEngine.load(listOf(thread("a"), thread("b")))
        state = InboxEngine.markDone(state, "a")
        state = InboxEngine.restore(state, "a")
        assertEquals(listOf("a", "b"), state.stack)
        assertTrue(state.done.isEmpty())
    }
}
