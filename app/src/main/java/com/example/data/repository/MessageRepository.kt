package com.example.data.repository

import com.example.data.local.SavedMessageDao
import com.example.data.local.SavedMessageEntity
import com.example.data.preferences.RetentionPreferences
import kotlinx.coroutines.flow.Flow

class MessageRepository(
    private val dao: SavedMessageDao,
    private val preferences: RetentionPreferences
) {
    val allMessages: Flow<List<SavedMessageEntity>> = dao.observeAllMessages()

    val messageCount: Flow<Int> = dao.observeMessageCount()

    val maxMessageLimit: Flow<Int> = preferences.maxMessageLimit

    val isBatteryBannerDismissed: Flow<Boolean> = preferences.isBatteryBannerDismissed

    suspend fun saveIncomingMessage(
        packageName: String,
        appLabel: String,
        senderName: String,
        messageText: String,
        timestamp: Long
    ): Boolean {
        val currentLimit = preferences.getMaxMessageLimitOnce()
        val entity = SavedMessageEntity(
            packageName = packageName,
            appLabel = appLabel,
            senderName = senderName.trim(),
            messageText = messageText.trim(),
            timestamp = timestamp,
            wasDeletedBySender = false
        )
        return dao.insertWithFifoLimit(entity, maxLimit = currentLimit)
    }

    suspend fun markLatestFromSenderUnsent(packageName: String, senderName: String) {
        dao.markLatestFromSenderUnsent(packageName = packageName, senderName = senderName.trim())
    }

    suspend fun updateMaxMessageLimit(newLimit: Int) {
        preferences.setMaxMessageLimit(newLimit)
        dao.trimToLimit(newLimit.coerceIn(RetentionPreferences.MIN_LIMIT, RetentionPreferences.MAX_LIMIT))
    }

    suspend fun setBatteryBannerDismissed(dismissed: Boolean) {
        preferences.setBatteryBannerDismissed(dismissed)
    }

    suspend fun deleteMessageById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAllMessages() {
        dao.clearAll()
    }
}
