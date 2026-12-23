package com.mira.companion.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class ChatMessage(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String,
    val content: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "memories")
data class Memory(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String = "Personal",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "journal_entries")
data class JournalEntry(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "planner_tasks")
data class PlannerTask(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dueAt: Long? = null,
    val completed: Boolean = false,
)

@Dao
interface MiraDao {
    @Query("SELECT * FROM messages ORDER BY createdAt ASC")
    fun observeMessages(): Flow<List<ChatMessage>>

    @Query("SELECT * FROM messages ORDER BY createdAt DESC LIMIT :limit")
    suspend fun recentMessages(limit: Int): List<ChatMessage>

    @Insert
    suspend fun addMessage(message: ChatMessage)

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    fun observeMemories(): Flow<List<Memory>>

    @Query("SELECT * FROM memories ORDER BY updatedAt DESC")
    suspend fun allMemories(): List<Memory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMemory(memory: Memory): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM memories")
    suspend fun clearMemories()

    @Query("SELECT * FROM journal_entries ORDER BY createdAt DESC")
    fun observeJournal(): Flow<List<JournalEntry>>

    @Insert
    suspend fun addJournalEntry(entry: JournalEntry)

    @Query("SELECT * FROM planner_tasks ORDER BY completed ASC, dueAt ASC")
    fun observeTasks(): Flow<List<PlannerTask>>

    @Insert
    suspend fun addTask(task: PlannerTask)

    @Query("UPDATE planner_tasks SET completed = :completed WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM planner_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)
}

@Database(
    entities = [ChatMessage::class, Memory::class, JournalEntry::class, PlannerTask::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun miraDao(): MiraDao
}
