package com.inboxdeck.ai

import com.inboxdeck.model.MailThread
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ChatMessage(val role: String, val content: String)

/**
 * Fully offline AI stand-in. Used as a fallback when no model is
 * configured. Answers are extractive and drafts are template based.
 */
class HeuristicAi : AiService {

    override suspend fun ask(thread: MailThread, question: String): String {
        val q = question.lowercase()
        val body = thread.body.ifBlank { thread.snippet }
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val asksAction = listOf("do", "action", "need", "todo", "to do", "next").any { it in q }
        val asksWho = listOf("who", "from", "sender").any { it in q }
        val asksWhen = listOf("when", "date", "deadline", "due").any { it in q }
        return when {
            asksWho -> "This email is from ${thread.fromName} <${thread.fromEmail}>."
            asksWhen -> {
                val due = DueDateParser.parse(body, LocalDate.now())
                if (due != null) "It mentions a date: ${due.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))}." else "It doesn't mention a specific date."
            }
            asksAction -> lines.firstOrNull { l ->
                listOf("please", "verify", "confirm", "download", "click", "review", "reply").any { it in l.lowercase() }
            }?.let { "It asks you to: $it" } ?: "It looks informational — no action seems required."
            else -> "In short: ${body.replace(Regex("\\s+"), " ").take(220)}"
        }
    }

    override suspend fun draftReply(thread: MailThread, points: String): String {
        val firstName = thread.fromName.substringBefore(' ').ifBlank { "there" }
        val cleaned = points.trim().ifBlank { "Thanks for the update." }
        val sentences = cleaned.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        return buildString {
            appendLine("Hi $firstName,")
            appendLine()
            sentences.forEach { appendLine(it.let { s -> if (s.last() in ".!?") s else "$s." }) }
            appendLine()
            appendLine("Thanks,")
        }.trim()
    }

    override suspend fun extractDueDate(text: String, today: LocalDate): LocalDate? =
        DueDateParser.parse(text, today)
}

/** Small English deadline parser: "tomorrow", "by Friday", "on Dec 30", "in 3 days". */
object DueDateParser {

    private val monthNames = listOf(
        "january", "february", "march", "april", "may", "june",
        "july", "august", "september", "october", "november", "december",
    )
    private val weekdays = listOf(
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY,
    )

    fun parse(text: String, today: LocalDate): LocalDate? {
        val t = text.lowercase()
        if (Regex("\\b(today|asap|immediately)\\b").containsMatchIn(t)) return today
        if (Regex("\\btomorrow\\b").containsMatchIn(t)) return today.plusDays(1)
        Regex("\\bin (\\d+) days?\\b").find(t)?.let { return today.plusDays(it.groupValues[1].toLong()) }
        Regex("\\bnext week\\b").find(t)?.let { return today.plusWeeks(1) }
        Regex("\\b(?:by|on|due|before|until|til)\\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b")
            .find(t)?.let { m ->
                val target = weekdays.first { it.first == m.groupValues[1] }.second
                var days = (target.value - today.dayOfWeek.value + 7) % 7
                if (days == 0) days = 7
                return today.plusDays(days.toLong())
            }
        Regex("\\b(january|february|march|april|may|june|july|august|september|october|november|december)\\s+(\\d{1,2})\\b")
            .find(t)?.let { m ->
                val month = monthNames.indexOf(m.groupValues[1]) + 1
                val day = m.groupValues[2].toInt()
                if (day in 1..31) {
                    var date = LocalDate.of(today.year, month, day)
                    if (date.isBefore(today)) date = date.plusYears(1)
                    return date
                }
            }
        return null
    }
}
