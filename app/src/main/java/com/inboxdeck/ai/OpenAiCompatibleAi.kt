package com.inboxdeck.ai

import com.inboxdeck.model.MailThread
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Minimal OpenAI-compatible chat completions client. Works with OpenAI,
 * OpenRouter, a local llama.cpp server, etc. Configured in Settings -> AI.
 */
class OpenAiCompatibleAi(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
    private val fallback: AiService = HeuristicAi(),
) : AiService {

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    override suspend fun ask(thread: MailThread, question: String): String =
        complete(PromptBuilder.askMessages(thread, question))
            ?: fallback.ask(thread, question)

    override suspend fun draftReply(thread: MailThread, points: String): String =
        complete(PromptBuilder.replyMessages(thread, points))
            ?: fallback.draftReply(thread, points)

    override suspend fun extractDueDate(text: String, today: LocalDate): LocalDate? =
        DueDateParser.parse(text, today)

    private fun complete(messages: List<ChatMessage>): String? {
        if (apiKey.isBlank() || model.isBlank()) return null
        val endpoint = baseUrl.trimEnd('/') + "/chat/completions"
        val payload = buildJsonObject {
            put("model", model)
            put("temperature", 0.4)
            put("messages", buildJsonArray {
                messages.forEach { m ->
                    add(buildJsonObject {
                        put("role", m.role)
                        put("content", m.content)
                    })
                }
            })
        }
        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string() ?: return@use null
                val root = json.parseToJsonElement(body) as JsonObject
                val choices: JsonArray = root["choices"]?.jsonArray ?: return@use null
                val first = choices.firstOrNull()?.jsonObject ?: return@use null
                first["message"]?.jsonObject?.get("content")?.jsonPrimitive?.content?.trim()
            }
        }.getOrNull()
    }
}
