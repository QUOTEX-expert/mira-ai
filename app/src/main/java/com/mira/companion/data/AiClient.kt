package com.mira.companion.data

import android.util.Patterns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AiClient {
    suspend fun reply(
        prompt: String,
        personality: String,
        language: String,
        memories: List<Memory>,
        history: List<ChatMessage>,
        apiKey: String?,
        endpoint: String,
        model: String,
    ): String {
        if (apiKey.isNullOrBlank()) return offlineReply(prompt, personality)
        require(endpoint.startsWith("https://", ignoreCase = true)) {
            "AI endpoint must use HTTPS to protect your API key."
        }
        require(Patterns.WEB_URL.matcher(endpoint).matches()) { "Enter a valid HTTPS AI endpoint." }

        return withContext(Dispatchers.IO) {
            val memoryContext = memories.take(12).joinToString("\n") { "- ${it.title}: ${it.body}" }
            val systemPrompt = """
                You are MIRA, a virtual companion. Be warm, helpful, and honest that you are AI; never claim human feelings.
                Personality: $personality. Reply in $language when practical.
                Personal context the user chose to save:
                ${memoryContext.ifBlank { "(none saved)" }}
            """.trimIndent()
            val messages = JSONArray().put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(10).forEach {
                if (it.role == "user" || it.role == "assistant") {
                    messages.put(JSONObject().put("role", it.role).put("content", it.content))
                }
            }
            messages.put(JSONObject().put("role", "user").put("content", prompt))

            val connection = URL(endpoint).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $apiKey")
                connection.setRequestProperty("Content-Type", "application/json")
                val body = JSONObject()
                    .put("model", model)
                    .put("messages", messages)
                    .put("temperature", 0.8)
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val response = (if (status in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (status !in 200..299) {
                    val detail = runCatching { JSONObject(response).optJSONObject("error")?.optString("message") }.getOrNull()
                    throw IllegalStateException(detail?.takeIf { it.isNotBlank() } ?: "AI provider returned HTTP $status.")
                }
                val answer = JSONObject(response).getJSONArray("choices")
                    .getJSONObject(0).getJSONObject("message").getString("content").trim()
                answer.ifBlank { throw IllegalStateException("AI provider returned an empty reply.") }
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun offlineReply(text: String, personality: String): String {
        val query = text.trim()
        val arithmetic = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/])\s*(-?\d+(?:\.\d+)?)\s*$""")
            .matchEntire(query)
        if (arithmetic != null) {
            val a = arithmetic.groupValues[1].toDouble()
            val b = arithmetic.groupValues[3].toDouble()
            val result = when (arithmetic.groupValues[2]) {
                "+" -> a + b
                "-" -> a - b
                "*" -> a * b
                "/" -> if (b != 0.0) a / b else return "Division by zero isn't defined."
                else -> return "I couldn't calculate that expression."
            }
            return "The answer is $result."
        }
        val greeting = when (personality) {
            "Best Friend" -> "Hey! I'm here for you."
            "Personal Assistant" -> "Hello. How can I help you today?"
            else -> "Hey, I'm glad you dropped by 💜"
        }
        return if (query.matches(Regex("(?i)\\s*(hi|hello|hey|salam)[!. ]*"))) {
            "$greeting\n\nI'm currently offline. Add your own compatible AI provider key in Settings to enable generated conversations. Your saved memories stay on this device."
        } else {
            "I'm offline, so I can't generate an AI response right now. I can still do simple arithmetic, and your chats and memories remain on this device. Add a compatible AI provider endpoint and your own API key in Settings to chat with an AI model."
        }
    }
}
