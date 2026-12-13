package com.example.service

import android.app.Notification
import android.app.Person
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.PurnoContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PurnoNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: Bundle.EMPTY
        val packageName = sbn.packageName ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()

        val (messagingSender, messagingText) = extractLatestMessagingEntry(extras)

        val messageTimestamp = when {
            notification.`when` > 0L -> notification.`when`
            sbn.postTime > 0L -> sbn.postTime
            else -> System.currentTimeMillis()
        }

        val parsed = NotificationContentParser.parse(
            packageName = packageName,
            title = title,
            text = text,
            bigText = bigText,
            conversationTitle = conversationTitle,
            lastMessagingSender = messagingSender,
            lastMessagingText = messagingText,
            flags = notification.flags,
            category = notification.category,
            postTime = messageTimestamp
        )

        when (parsed) {
            is NotificationContentParser.ParseResult.SaveMessage -> {
                val repo = PurnoContainer.getMessageRepository(applicationContext)
                serviceScope.launch {
                    repo.saveIncomingMessage(
                        packageName = parsed.packageName,
                        appLabel = parsed.appLabel,
                        senderName = parsed.senderName,
                        messageText = parsed.messageText,
                        timestamp = parsed.timestamp
                    )
                }
            }
            is NotificationContentParser.ParseResult.MarkSenderUnsent -> {
                val repo = PurnoContainer.getMessageRepository(applicationContext)
                serviceScope.launch {
                    repo.markLatestFromSenderUnsent(
                        packageName = parsed.packageName,
                        senderName = parsed.senderName
                    )
                }
            }
            NotificationContentParser.ParseResult.Ignore -> Unit
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Intentionally do nothing: messages removed or unsent by senders must stay saved locally.
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        requestRebind(ComponentName(this, PurnoNotificationListenerService::class.java))
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun extractLatestMessagingEntry(extras: Bundle): Pair<String?, String?> {
        val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
        } else {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.filterIsInstance<Bundle>()?.toTypedArray()
        } ?: return null to null

        val lastBundle = rawMessages.lastOrNull() ?: return null to null
        val text = lastBundle.getCharSequence("text")?.toString()

        val senderFromPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lastBundle.getParcelable("sender_person", Person::class.java)
            } else {
                lastBundle.getParcelable("sender_person")
            }
            person?.name?.toString()
        } else {
            null
        }

        val sender = senderFromPerson ?: lastBundle.getCharSequence("sender")?.toString()
        return sender to text
    }
}
