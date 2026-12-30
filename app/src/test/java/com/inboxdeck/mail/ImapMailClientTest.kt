package com.inboxdeck.mail

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Properties
import javax.mail.Session
import javax.mail.internet.MimeMessage

class ImapMailClientTest {

    private fun message(raw: String): MimeMessage =
        MimeMessage(Session.getInstance(Properties()), ByteArrayInputStream(raw.toByteArray()))

    @Test
    fun prefersPlainTextPartInMultipartAlternative() {
        val raw = """
            From: Alice <alice@example.com>
            Subject: Hi
            MIME-Version: 1.0
            Content-Type: multipart/alternative; boundary="b"

            --b
            Content-Type: text/plain; charset=UTF-8

            Hello plain
            --b
            Content-Type: text/html; charset=UTF-8

            <p>Hello <b>html</b></p>
            --b--
        """.trimIndent()
        val client = ImapMailClient("me@example.com", "pw")
        assertEquals("Hello plain", client.extractText(message(raw)).trim())
    }

    @Test
    fun fallsBackToHtmlAndStripsTags() {
        val raw = """
            From: Alice <alice@example.com>
            Subject: Hi
            MIME-Version: 1.0
            Content-Type: text/html; charset=UTF-8

            <html><body><p>Hello <b>there</b></p><p>Line two</p></body></html>
        """.trimIndent()
        val client = ImapMailClient("me@example.com", "pw")
        val text = client.extractText(message(raw))
        assertEquals("Hello there\nLine two", text.lines().filter { it.isNotBlank() }.joinToString("\n") { it.trim() })
    }
}
