package com.mira.companion.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mira.companion.data.AiClient
import com.mira.companion.data.ChatMessage
import com.mira.companion.data.CompanionPreferences
import com.mira.companion.data.MiraRepository
import com.mira.companion.data.MiraSettings
import com.mira.companion.data.SecureKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class MiraViewModel(
    private val repository: MiraRepository,
    private val settings: MiraSettings,
    private val keyStore: SecureKeyStore,
    private val aiClient: AiClient,
) : ViewModel() {
    val messages = repository.messages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val memories = repository.memories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val journal = repository.journal.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val preferences: StateFlow<CompanionPreferences> =
        settings.preferences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompanionPreferences())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice
    fun showNotice(value: String) { _notice.value = value }
    fun clearNotice() { _notice.value = null }

    fun sendMessage(text: String) {
        val prompt = text.trim()
        if (prompt.isEmpty() || _busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                val priorMessages = repository.recentMessages()
                repository.addMessage("user", prompt)
                val savedMemories = repository.allMemories()
                val words = prompt.lowercase().split(Regex("\\W+")).filter { it.length > 2 }.toSet()
                val relevant = savedMemories
                    .map { memory -> memory to words.count { word ->
                        memory.title.contains(word, ignoreCase = true) || memory.body.contains(word, ignoreCase = true)
                    } }
                    .filter { it.second > 0 }
                    .sortedByDescending { it.second }
                    .take(5)
                    .map { it.first }
                val answer = aiClient.reply(
                    prompt = prompt,
                    personality = preferences.value.personality,
                    language = preferences.value.language,
                    memories = relevant,
                    history = priorMessages,
                    apiKey = withContext(Dispatchers.IO) { keyStore.readApiKey() },
                    endpoint = preferences.value.endpoint,
                    model = preferences.value.model,
                )
                repository.addMessage("assistant", answer)
            } catch (error: Exception) {
                val message = error.message?.takeIf(String::isNotBlank) ?: "Unknown provider or storage error."
                repository.addMessage("assistant", "I couldn't complete that request: $message")
            } finally {
                _busy.value = false
            }
        }
    }

    fun setPersonality(value: String) = launch { settings.setPersonality(value) }
    fun setLanguage(value: String) = launch { settings.setLanguage(value) }
    fun setVoiceSpeed(value: Float) = launch { settings.setVoiceSpeed(value) }
    fun clearConversation() = launch {
        repository.clearMessages()
        _notice.value = "Conversation history cleared."
    }

    fun clearMemories() = launch {
        repository.clearMemories()
        _notice.value = "All saved memories deleted."
    }

    fun saveMemory(title: String, body: String) = launch {
        require(title.isNotBlank() && body.isNotBlank()) { "Enter both a title and a detail." }
        repository.saveMemory(title.trim(), body.trim())
        _notice.value = "Memory saved on this device."
    }

    fun updateMemory(id: Long, title: String, body: String) = launch {
        require(title.isNotBlank() && body.isNotBlank()) { "Enter both a title and a detail." }
        repository.updateMemory(id, title.trim(), body.trim())
        _notice.value = "Memory updated."
    }

    fun deleteMemory(id: Long) = launch { repository.deleteMemory(id) }

    fun saveJournal(title: String, body: String) = launch {
        require(title.isNotBlank() && body.isNotBlank()) { "Enter a title and diary entry." }
        repository.addJournal(title.trim(), body.trim())
        _notice.value = "Diary entry saved on this device."
    }

    fun addTask(title: String) = launch {
        require(title.isNotBlank()) { "Enter a task first." }
        repository.addTask(title.trim())
    }

    fun toggleTask(id: Long, completed: Boolean) = launch { repository.setTaskCompleted(id, completed) }
    fun deleteTask(id: Long) = launch { repository.deleteTask(id) }

    fun saveProvider(endpoint: String, model: String, apiKey: String) = launch {
        require(endpoint.startsWith("https://", ignoreCase = true)) { "Use an HTTPS endpoint." }
        require(endpoint.contains('.')) { "Enter a valid provider endpoint." }
        require(model.isNotBlank()) { "Enter a model name." }
        withContext(Dispatchers.IO) {
            if (apiKey.isNotBlank()) keyStore.saveApiKey(apiKey.trim())
        }
        settings.setEndpoint(endpoint.trim())
        settings.setModel(model.trim())
        _notice.value = if (apiKey.isBlank()) {
            "Provider settings saved. Your existing key was not changed."
        } else {
            "Provider settings and encrypted API key saved on this device."
        }
    }

    fun removeProviderKey() = launch {
        withContext(Dispatchers.IO) { keyStore.clearApiKey() }
        _notice.value = "Saved provider key removed."
    }

    suspend fun exportPrivateData(): String {
        val all = JSONArray()
        messages.value.forEach {
            all.put(JSONObject().put("type", "message").put("role", it.role)
                .put("content", it.content).put("createdAt", it.createdAt))
        }
        memories.value.forEach {
            all.put(JSONObject().put("type", "memory").put("title", it.title)
                .put("content", it.body).put("category", it.category).put("updatedAt", it.updatedAt))
        }
        journal.value.forEach {
            all.put(JSONObject().put("type", "diary").put("title", it.title)
                .put("content", it.body).put("createdAt", it.createdAt))
        }
        return JSONObject().put("app", "MIRA AI").put("exportedAt", System.currentTimeMillis())
            .put("items", all).toString(2)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }
                .onFailure { _notice.value = it.message ?: "The requested action could not be completed." }
        }
    }
}

class MiraViewModelFactory(
    private val repository: MiraRepository,
    private val settings: MiraSettings,
    private val keyStore: SecureKeyStore,
) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(MiraViewModel::class.java))
        return MiraViewModel(repository, settings, keyStore, AiClient()) as T
    }
}
