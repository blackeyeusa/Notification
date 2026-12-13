package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PurnoDatabase
import com.example.data.local.SavedMessageDao
import com.example.data.local.SavedMessageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PurnoDatabaseFifoTest {

    private lateinit var database: PurnoDatabase
    private lateinit var dao: SavedMessageDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PurnoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.savedMessageDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `insertWithFifoLimit keeps newest messages and trims oldest`() = runTest {
        val baseTime = 1_700_000_000_000L
        for (i in 1..5) {
            dao.insertWithFifoLimit(
                message = SavedMessageEntity(
                    packageName = "com.whatsapp",
                    appLabel = "WhatsApp",
                    senderName = "Sender $i",
                    messageText = "Message $i",
                    timestamp = baseTime + i * 1_000L
                ),
                maxLimit = 3
            )
        }

        val saved = dao.observeAllMessages().first()
        assertEquals(3, saved.size)
        assertEquals("Message 5", saved[0].messageText)
        assertEquals("Message 4", saved[1].messageText)
        assertEquals("Message 3", saved[2].messageText)
    }

    @Test
    fun `insertWithFifoLimit ignores duplicate notifications in short window`() = runTest {
        val ts = 1_700_000_000_000L
        val firstInserted = dao.insertWithFifoLimit(
            message = SavedMessageEntity(
                packageName = "com.facebook.orca",
                appLabel = "Messenger",
                senderName = "Nadia",
                messageText = "Are you free?",
                timestamp = ts
            ),
            maxLimit = 100
        )
        val duplicateInserted = dao.insertWithFifoLimit(
            message = SavedMessageEntity(
                packageName = "com.facebook.orca",
                appLabel = "Messenger",
                senderName = "Nadia",
                messageText = "Are you free?",
                timestamp = ts + 5_000L
            ),
            maxLimit = 100
        )

        assertTrue(firstInserted)
        assertFalse(duplicateInserted)
        assertEquals(1, dao.getMessageCount())
    }

    @Test
    fun `markLatestFromSenderUnsent preserves original message text`() = runTest {
        dao.insertWithFifoLimit(
            message = SavedMessageEntity(
                packageName = "com.whatsapp",
                appLabel = "WhatsApp",
                senderName = "Tariq",
                messageText = "Secret code is 4829",
                timestamp = 1_700_000_010_000L
            ),
            maxLimit = 100
        )

        dao.markLatestFromSenderUnsent(
            packageName = "com.whatsapp",
            senderName = "Tariq"
        )

        val saved = dao.observeAllMessages().first()
        assertEquals(1, saved.size)
        assertEquals("Secret code is 4829", saved[0].messageText)
        assertTrue(saved[0].wasDeletedBySender)
    }
}
