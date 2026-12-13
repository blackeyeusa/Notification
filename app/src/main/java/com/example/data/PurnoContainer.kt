package com.example.data

import android.content.Context
import com.example.data.local.PurnoDatabase
import com.example.data.preferences.RetentionPreferences
import com.example.data.repository.MessageRepository

object PurnoContainer {
    @Volatile
    private var repository: MessageRepository? = null

    fun getMessageRepository(context: Context): MessageRepository {
        return repository ?: synchronized(this) {
            repository ?: run {
                val appContext = context.applicationContext
                val db = PurnoDatabase.getInstance(appContext)
                val prefs = RetentionPreferences(appContext)
                MessageRepository(db.savedMessageDao(), prefs).also { repository = it }
            }
        }
    }
}
