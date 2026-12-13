package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedMessageDao {

    @Query("SELECT * FROM saved_messages ORDER BY timestamp DESC, id DESC")
    fun observeAllMessages(): Flow<List<SavedMessageEntity>>

    @Query("SELECT COUNT(*) FROM saved_messages")
    fun observeMessageCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM saved_messages")
    suspend fun getMessageCount(): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM saved_messages
            WHERE packageName = :packageName
              AND senderName = :senderName
              AND messageText = :messageText
              AND timestamp BETWEEN :minTimestamp AND :maxTimestamp
        )
        """
    )
    suspend fun existsRecentDuplicate(
        packageName: String,
        senderName: String,
        messageText: String,
        minTimestamp: Long,
        maxTimestamp: Long
    ): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: SavedMessageEntity): Long

    @Query(
        """
        DELETE FROM saved_messages
        WHERE id NOT IN (
            SELECT id FROM saved_messages
            ORDER BY timestamp DESC, id DESC
            LIMIT :maxLimit
        )
        """
    )
    suspend fun trimToLimit(maxLimit: Int)

    @Query(
        """
        UPDATE saved_messages
        SET wasDeletedBySender = 1
        WHERE id = (
            SELECT id FROM saved_messages
            WHERE packageName = :packageName AND senderName = :senderName
            ORDER BY timestamp DESC, id DESC
            LIMIT 1
        )
        """
    )
    suspend fun markLatestFromSenderUnsent(packageName: String, senderName: String)

    @Query("DELETE FROM saved_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_messages")
    suspend fun clearAll()

    @Transaction
    suspend fun insertWithFifoLimit(
        message: SavedMessageEntity,
        maxLimit: Int,
        duplicateWindowMs: Long = 120_000L
    ): Boolean {
        val safeLimit = maxLimit.coerceAtLeast(1)
        val isDuplicate = existsRecentDuplicate(
            packageName = message.packageName,
            senderName = message.senderName,
            messageText = message.messageText,
            minTimestamp = message.timestamp - duplicateWindowMs,
            maxTimestamp = message.timestamp + duplicateWindowMs
        )
        if (isDuplicate) return false

        insert(message)
        trimToLimit(safeLimit)
        return true
    }
}
