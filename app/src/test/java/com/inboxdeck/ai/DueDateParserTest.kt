package com.inboxdeck.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DueDateParserTest {

    private val today = LocalDate.of(2026, 12, 29) // Tuesday

    @Test
    fun parsesTomorrow() {
        assertEquals(today.plusDays(1), DueDateParser.parse("Please send it tomorrow", today))
    }

    @Test
    fun parsesWeekday() {
        assertEquals(LocalDate.of(2027, 1, 1), DueDateParser.parse("due by Friday", today))
    }

    @Test
    fun parsesInNDays() {
        assertEquals(today.plusDays(3), DueDateParser.parse("let me know in 3 days", today))
    }

    @Test
    fun parsesMonthDay() {
        assertEquals(LocalDate.of(2027, 1, 5), DueDateParser.parse("the deadline is January 5", today))
    }

    @Test
    fun returnsNullWhenNoDate() {
        assertNull(DueDateParser.parse("thanks for your help", today))
    }
}
