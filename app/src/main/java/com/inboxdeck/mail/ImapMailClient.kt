package com.inboxdeck.mail

import com.inboxdeck.model.MailMessage
import com.inboxdeck.model.MailThread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties
import javax.mail.Flags
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import javax.mail.search.FlagTerm

/**
 * Gmail sign-in with an app password over IMAP/SMTP.
 *
 * This works without a Google Cloud project: the user creates an app
 * password at https://myaccount.google.com/apppasswords and pastes it here.
 */
class ImapMailClient(
    private val email: String,
    private val password: String,
) {

    private val imapHost = "imap.gmail.com"
    private val smtpHost = "smtp.gmail.com"

    private fun imapProperties(): Properties = Properties().apply {
        put("mail.store.protocol", "imaps")
        put("mail.imaps.host", imapHost)
        put("mail.imaps.port", "993")
        put("mail.imaps.ssl.enable", "true")
        put("mail.imaps.connectiontimeout", "15000")
        put("mail.imaps.timeout", "20000")
    }

    /** Fetches recent inbox threads. Throws on auth/network failure. */
    suspend fun fetchInbox(maxResults: Int = 40): List<MailThread> = withContext(Dispatchers.IO) {
        val session = Session.getInstance(imapProperties())
        val store = session.getStore("imaps")
        store.connect(imapHost, email, password)
        try {
            val inbox = store.getFolder("INBOX")
            inbox.open(javax.mail.Folder.READ_ONLY)
            val messages = inbox.messages
            val recent = (messages.size - maxResults).coerceAtLeast(0)
            val out = mutableListOf<MailThread>()
            for (i in messages.size - 1 downTo recent) {
                val message = messages[i]
                out += message.toThread(uid = message.uid())
            }
            out
        } finally {
            runCatching { store.close() }
        }
    }

    suspend fun sendReply(thread: MailThread, body: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val props = Properties().apply {
                put("mail.smtp.host", smtpHost)
                put("mail.smtp.port", "465")
                put("mail.smtp.ssl.enable", "true")
                put("mail.smtp.auth", "true")
            }
            val session = Session.getInstance(props)
            val message = MimeMessage(session)
            message.setFrom(InternetAddress(email))
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(thread.fromEmail))
            val subject = if (thread.subject.startsWith("Re:", ignoreCase = true)) thread.subject else "Re: ${thread.subject}"
            message.setSubject(subject)
            message.setText(body)
            Transport.send(message, email, password)
            true
        }.getOrDefault(false)
    }

    /** Verifies the credentials without fetching the whole inbox. */
    suspend fun verify(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val session = Session.getInstance(imapProperties())
            val store = session.getStore("imaps")
            store.connect(imapHost, email, password)
            runCatching { store.close() }
            true
        }.getOrDefault(false)
    }

    private fun Message.uid(): String {
        val uid = runCatching {
            val folder = (this.folder as? javax.mail.UIDFolder)?.getUID(this)
            if (folder != null && folder > 0) folder.toString() else null
        }.getOrNull()
        return "imap-" + (uid ?: this.messageNumber.toString())
    }

    private fun Message.toThread(uid: String): MailThread {
        val fromAddress = runCatching { from?.firstOrNull() as? InternetAddress }.getOrNull()
        val to = runCatching {
            (getRecipients(Message.RecipientType.TO)?.firstOrNull() as? InternetAddress)?.address.orEmpty()
        }.getOrDefault("")
        val bodyText = runCatching { extractText(this) }.getOrDefault("")
        val dateMs = runCatching { (receivedDate ?: sentDate)?.time ?: System.currentTimeMillis() }
            .getOrDefault(System.currentTimeMillis())
        val flags = runCatching { flags }.getOrNull()
        val fromName = fromAddress?.personal?.takeIf { it.isNotBlank() } ?: fromAddress?.address?.substringBefore('@').orEmpty()
        val fromEmail = fromAddress?.address.orEmpty()
        val subject = runCatching { subject }.getOrNull().orEmpty().ifBlank { "(no subject)" }
        val body = bodyText.trim()
        return MailThread(
            id = uid,
            accountId = "imap",
            subject = subject,
            fromName = fromName,
            fromEmail = fromEmail,
            to = to,
            dateEpochMs = dateMs,
            snippet = body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().take(120),
            body = body,
            unread = flags?.contains(Flags.Flag.SEEN) == false,
            starred = flags?.contains(Flags.Flag.FLAGGED) == true,
            messages = listOf(
                MailMessage(
                    id = uid,
                    fromName = fromName,
                    fromEmail = fromEmail,
                    to = to,
                    dateEpochMs = dateMs,
                    body = body,
                ),
            ),
        )
    }

    internal fun extractText(part: Part): String {
        if (part.isMimeType("text/plain")) {
            return (part.content as? String).orEmpty()
        }
        if (part.isMimeType("text/html")) {
            return stripHtml((part.content as? String).orEmpty())
        }
        if (part.isMimeType("multipart/*")) {
            val multipart = part.content as? Multipart ?: return ""
            var html: String? = null
            for (i in 0 until multipart.count) {
                val bodyPart = multipart.getBodyPart(i)
                if (bodyPart.isMimeType("text/plain")) {
                    val text = extractText(bodyPart)
                    if (text.isNotBlank()) return text
                }
                if (bodyPart.isMimeType("multipart/*")) {
                    val text = extractText(bodyPart)
                    if (text.isNotBlank()) return text
                }
                if (bodyPart.isMimeType("text/html") && html == null) {
                    html = extractText(bodyPart)
                }
            }
            return html.orEmpty()
        }
        return ""
    }

    private fun stripHtml(html: String): String = html
        .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("(?i)</p>"), "\n")
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}
