package com.example.data.repository

import com.example.data.local.ChatMessageDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CustomCommandDao
import com.example.data.local.CustomCommandEntity
import com.example.data.local.MemoryDao
import com.example.data.local.MemoryEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

class SwaraVaultRepository(
    private val memoryDao: MemoryDao,
    private val chatMessageDao: ChatMessageDao,
    private val reminderDao: ReminderDao,
    private val customCommandDao: CustomCommandDao
) {
    val memories: Flow<List<MemoryEntity>> = memoryDao.observeAll()
    val messages: Flow<List<ChatMessageEntity>> = chatMessageDao.observeAll()
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAll()
    val customCommands: Flow<List<CustomCommandEntity>> = customCommandDao.observeAll()

    suspend fun getMemoriesSnapshot(): List<MemoryEntity> = memoryDao.getAllSnapshot()

    suspend fun getRecentMessages(limit: Int = 14): List<ChatMessageEntity> =
        chatMessageDao.getRecent(limit).reversed()

    suspend fun addMemory(
        title: String,
        content: String,
        category: String,
        isPinned: Boolean = false
    ): Long = memoryDao.insert(
        MemoryEntity(
            title = title.trim(),
            content = content.trim(),
            category = category,
            isPinned = isPinned
        )
    )

    suspend fun updateMemory(memory: MemoryEntity) =
        memoryDao.update(memory.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteMemory(id: Long) = memoryDao.deleteById(id)

    suspend fun clearAllMemories() = memoryDao.deleteAll()

    suspend fun addMessage(message: ChatMessageEntity): Long = chatMessageDao.insert(message)

    suspend fun updateMessage(message: ChatMessageEntity) = chatMessageDao.update(message)

    suspend fun clearChatHistory() = chatMessageDao.clearAll()

    suspend fun addReminder(title: String, notes: String, triggerAtMillis: Long): Long =
        reminderDao.insert(
            ReminderEntity(
                title = title.trim(),
                notes = notes.trim(),
                triggerAtMillis = triggerAtMillis
            )
        )

    suspend fun toggleReminderComplete(reminder: ReminderEntity) =
        reminderDao.update(reminder.copy(isCompleted = !reminder.isCompleted))

    suspend fun deleteReminder(id: Long) = reminderDao.deleteById(id)

    suspend fun getCustomCommandsSnapshot(): List<CustomCommandEntity> =
        customCommandDao.getAllSnapshot()

    suspend fun addCustomCommand(triggerPhrase: String, actionType: String, actionTarget: String) =
        customCommandDao.insert(
            CustomCommandEntity(
                triggerPhrase = triggerPhrase.trim(),
                actionType = actionType,
                actionTarget = actionTarget.trim()
            )
        )

    suspend fun deleteCustomCommand(id: Long) = customCommandDao.deleteById(id)
}
