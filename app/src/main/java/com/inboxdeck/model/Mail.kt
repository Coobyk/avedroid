package com.inboxdeck.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
enum class Importance { HIGH, NORMAL, LOW }

@Serializable
data class Attachment(
    val name: String,
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
)

@Serializable
data class MailMessage(
    val id: String,
    val fromName: String,
    val fromEmail: String,
    val to: String,
    val dateEpochMs: Long,
    val body: String,
    val attachments: List<Attachment> = emptyList(),
)

@Serializable
data class MailThread(
    val id: String,
    val accountId: String = "local",
    val subject: String,
    val fromName: String,
    val fromEmail: String,
    val to: String = "You",
    val dateEpochMs: Long,
    val snippet: String = "",
    val body: String = "",
    val unread: Boolean = true,
    val starred: Boolean = false,
    val pinned: Boolean = false,
    val importance: Importance = Importance.NORMAL,
    val labels: List<String> = emptyList(),
    val messages: List<MailMessage> = emptyList(),
) {
    val senderKey: String get() = fromEmail.lowercase(Locale.ROOT)
    val domain: String get() = fromEmail.substringAfter('@', "")
    val senderLabel: String get() = fromName.ifBlank { fromEmail }
    val dateLabel: String get() = formatMailDate(dateEpochMs)
}

private val monthDay = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val monthDayYear = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

fun formatMailDate(epochMs: Long, today: LocalDate = LocalDate.now()): String {
    val date = Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
    return if (date.year == today.year) monthDay.format(date) else monthDayYear.format(date)
}

fun dateToEpochMs(date: LocalDate, hour: Int = 9, minute: Int = 30): Long =
    date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
