package com.inboxdeck.ai

import com.inboxdeck.model.MailThread
import java.time.LocalDate

interface AiService {
    /** Answer a question about a single email thread. */
    suspend fun ask(thread: MailThread, question: String): String

    /** Turn a few spoken/typed points into a full reply draft. */
    suspend fun draftReply(thread: MailThread, points: String): String

    /** Best-effort extraction of a deadline from an email. */
    suspend fun extractDueDate(text: String, today: LocalDate): LocalDate?
}
