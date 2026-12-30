package com.inboxdeck.gmail

import android.util.Base64
import com.inboxdeck.model.MailMessage
import com.inboxdeck.model.MailThread
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** Thin Gmail REST client: list/read threads, archive, mark read, reply. */
class GmailApi(
    private val tokenProvider: suspend () -> String?,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val base = "https://gmail.googleapis.com/gmail/v1/users/me"

    suspend fun fetchInbox(maxResults: Int = 50): List<MailThread> {
        val token = tokenProvider() ?: return emptyList()
        val listUrl = "$base/threads?labelIds=INBOX&maxResults=$maxResults"
        val listBody = get(token, listUrl) ?: return emptyList()
        val ids = (json.parseToJsonElement(listBody).jsonObject["threads"] as? JsonArray)
            ?.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content }
            .orEmpty()
        return ids.mapNotNull { id -> fetchThread(token, id) }
    }

    suspend fun fetchThread(token: String, id: String): MailThread? {
        val body = get(token, "$base/threads/$id?format=full") ?: return null
        val root = json.parseToJsonElement(body).jsonObject
        val messages = (root["messages"] as? JsonArray)?.mapNotNull { parseMessage(it.jsonObject) }.orEmpty()
        if (messages.isEmpty()) return null
        val latest = messages.last()
        val headers = headerMap(root["messages"]!!.jsonArray.last().jsonObject)
        val subject = headers["subject"].orEmpty().ifBlank { "(no subject)" }
        val from = parseAddress(headers["from"].orEmpty())
        val to = parseAddress(headers["to"].orEmpty()).second
        val labels = (root["labelIds"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.content } ?: emptyList()
        return MailThread(
            id = root["id"]?.jsonPrimitive?.content ?: id,
            accountId = "gmail",
            subject = subject,
            fromName = from.first,
            fromEmail = from.second,
            to = to,
            dateEpochMs = latest.dateEpochMs,
            snippet = root["snippet"]?.jsonPrimitive?.content.orEmpty(),
            body = latest.body,
            unread = "UNREAD" in labels,
            starred = "STARRED" in labels,
            labels = labels,
            messages = messages,
        )
    }

    suspend fun modifyThread(id: String, addLabels: List<String> = emptyList(), removeLabels: List<String> = emptyList()): Boolean {
        val token = tokenProvider() ?: return false
        val payload = buildString {
            append("{\"addLabelIds\":[")
            append(addLabels.joinToString(",") { "\"$it\"" })
            append("],\"removeLabelIds\":[")
            append(removeLabels.joinToString(",") { "\"$it\"" })
            append("]}")
        }
        val request = Request.Builder()
            .url("$base/threads/$id/modify")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching { client.newCall(request).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    suspend fun sendReply(thread: MailThread, body: String, fromEmail: String): Boolean {
        val token = tokenProvider() ?: return false
        val subject = if (thread.subject.startsWith("Re:", ignoreCase = true)) thread.subject else "Re: ${thread.subject}"
        val raw = buildString {
            append("From: $fromEmail\r\n")
            append("To: ${thread.fromName} <${thread.fromEmail}>\r\n")
            append("Subject: $subject\r\n")
            append("In-Reply-To: ${thread.messages.lastOrNull()?.id.orEmpty()}\r\n")
            append("Content-Type: text/plain; charset=UTF-8\r\n\r\n")
            append(body)
        }
        val encoded = Base64.encodeToString(raw.toByteArray(), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val payload = "{\"raw\":\"$encoded\",\"threadId\":\"${thread.id}\"}"
        val request = Request.Builder()
            .url("$base/messages/send")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching { client.newCall(request).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    private fun get(token: String, url: String): String? {
        val request = Request.Builder().url(url).addHeader("Authorization", "Bearer $token").build()
        return runCatching {
            client.newCall(request).execute().use { resp -> if (resp.isSuccessful) resp.body?.string() else null }
        }.getOrNull()
    }

    private fun parseMessage(obj: JsonObject): MailMessage? {
        val headers = headerMap(obj)
        val from = parseAddress(headers["from"].orEmpty())
        val to = parseAddress(headers["to"].orEmpty()).second
        val body = extractBody(obj["payload"]?.jsonObject)
            ?: obj["snippet"]?.jsonPrimitive?.content.orEmpty()
        val dateMs = runCatching {
            ZonedDateTime.parse(headers["date"]).toInstant().toEpochMilli()
        }.getOrDefault(System.currentTimeMillis())
        return MailMessage(
            id = obj["id"]?.jsonPrimitive?.content.orEmpty(),
            fromName = from.first,
            fromEmail = from.second,
            to = to,
            dateEpochMs = dateMs,
            body = body,
        )
    }

    private fun headerMap(obj: JsonObject): Map<String, String> {
        val list = obj["payload"]?.jsonObject?.get("headers") as? JsonArray ?: return emptyMap()
        return list.associate { h ->
            val o = h.jsonObject
            o["name"]?.jsonPrimitive?.content.orEmpty().lowercase() to o["value"]?.jsonPrimitive?.content.orEmpty()
        }
    }

    private fun extractBody(payload: JsonObject?): String? {
        if (payload == null) return null
        val mime = payload["mimeType"]?.jsonPrimitive?.content.orEmpty()
        val data = payload["body"]?.jsonObject?.get("data")?.jsonPrimitive?.content
        if (data != null && mime == "text/plain") {
            return String(Base64.decode(data, Base64.URL_SAFE or Base64.NO_WRAP))
        }
        val parts = payload["parts"] as? JsonArray
        if (parts != null) {
            for (p in parts) {
                val o = p.jsonObject
                val pm = o["mimeType"]?.jsonPrimitive?.content.orEmpty()
                if (pm == "text/plain") {
                    val d = o["body"]?.jsonObject?.get("data")?.jsonPrimitive?.content
                    if (d != null) return String(Base64.decode(d, Base64.URL_SAFE or Base64.NO_WRAP))
                }
            }
            for (p in parts) {
                extractBody(p.jsonObject)?.let { return it }
            }
        }
        return null
    }

    private fun parseAddress(value: String): Pair<String, String> {
        val v = value.trim()
        val match = Regex("""(.*?)<([^>]+)>""").matchEntire(v)
        return if (match != null) {
            match.groupValues[1].trim().trim('"') to match.groupValues[2].trim()
        } else {
            v to v
        }
    }
}
