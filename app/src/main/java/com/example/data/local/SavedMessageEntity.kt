package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_messages",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["packageName", "senderName"])
    ]
)
data class SavedMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val packageName: String,
    val appLabel: String,
    val senderName: String,
    val messageText: String,
    val timestamp: Long,
    val wasDeletedBySender: Boolean = false
)
