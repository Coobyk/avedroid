package com.inboxdeck.ai

import com.inboxdeck.model.MailThread

/** Prompt construction for the Ask / Reply features. */
object PromptBuilder {

    private const val SYSTEM = """You are an email assistant. You write short, plain, human replies in the user's voice.
Never invent facts that are not in the email. Keep replies to a few sentences. No markdown, no preamble, no signature."""

    fun replyMessages(thread: MailThread, points: String): List<ChatMessage> = listOf(
        ChatMessage("system", SYSTEM),
        ChatMessage(
            "user",
            buildString {
                appendLine("Email from: ${thread.fromName} <${thread.fromEmail}>")
                appendLine("Subject: ${thread.subject}")
                appendLine()
                appendLine(thread.body.take(6000))
                appendLine()
                appendLine("Write a reply that covers these points:")
                appendLine(points)
            },
        ),
    )

    fun askMessages(thread: MailThread, question: String): List<ChatMessage> = listOf(
        ChatMessage(
            "system",
            "You answer questions about a single email. Reply in one or two sentences. If the email doesn't say, say so.",
        ),
        ChatMessage(
            "user",
            "Email from ${thread.fromName} <${thread.fromEmail}>: ${thread.subject}\n\n${thread.body.take(6000)}\n\nQuestion: $question",
        ),
    )
}
