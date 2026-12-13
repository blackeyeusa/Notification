package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PurnoDatabase : RoomDatabase() {

    abstract fun savedMessageDao(): SavedMessageDao

    companion object {
        private const val DATABASE_NAME = "purno_vault.db"

        @Volatile
        private var instance: PurnoDatabase? = null

        fun getInstance(context: Context): PurnoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PurnoDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
