package com.mira.companion.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiClientTest {
    private val client = AiClient()

    @Test
    fun offlineCalculatorHandlesBasicArithmetic() = runBlocking {
        val answer = client.reply(
            prompt = "12 * 3",
            personality = "Best Friend",
            language = "English",
            memories = emptyList(),
            history = emptyList(),
            apiKey = null,
            endpoint = "https://api.example.com/v1/chat/completions",
            model = "test",
        )
        assertEquals("The answer is 36.0.", answer)
    }

    @Test
    fun offlineChatIsTransparentAboutProviderRequirement() = runBlocking {
        val answer = client.reply(
            prompt = "What did I tell you yesterday?",
            personality = "Girlfriend",
            language = "English",
            memories = emptyList(),
            history = emptyList(),
            apiKey = null,
            endpoint = "https://api.example.com/v1/chat/completions",
            model = "test",
        )
        assertTrue(answer.contains("offline"))
        assertTrue(answer.contains("API key"))
    }
}
