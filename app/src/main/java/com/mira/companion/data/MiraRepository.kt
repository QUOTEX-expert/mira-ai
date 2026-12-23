package com.mira.companion.data

import kotlinx.coroutines.flow.Flow

class MiraRepository(private val dao: MiraDao) {
    val messages: Flow<List<ChatMessage>> = dao.observeMessages()
    val memories: Flow<List<Memory>> = dao.observeMemories()
    val journal: Flow<List<JournalEntry>> = dao.observeJournal()
    val tasks: Flow<List<PlannerTask>> = dao.observeTasks()

    suspend fun addMessage(role: String, text: String) = dao.addMessage(ChatMessage(role = role, content = text))
    suspend fun recentMessages(limit: Int = 12) = dao.recentMessages(limit).reversed()
    suspend fun clearMessages() = dao.clearMessages()
    suspend fun allMemories() = dao.allMemories()
    suspend fun saveMemory(title: String, body: String, category: String = "Personal") =
        dao.saveMemory(Memory(title = title, body = body, category = category))
    suspend fun updateMemory(id: Long, title: String, body: String, category: String = "Personal") =
        dao.saveMemory(Memory(id = id, title = title, body = body, category = category))
    suspend fun deleteMemory(id: Long) = dao.deleteMemory(id)
    suspend fun clearMemories() = dao.clearMemories()
    suspend fun addJournal(title: String, body: String) =
        dao.addJournalEntry(JournalEntry(title = title, body = body))
    suspend fun addTask(title: String) = dao.addTask(PlannerTask(title = title))
    suspend fun setTaskCompleted(id: Long, completed: Boolean) = dao.setTaskCompleted(id, completed)
    suspend fun deleteTask(id: Long) = dao.deleteTask(id)
}
