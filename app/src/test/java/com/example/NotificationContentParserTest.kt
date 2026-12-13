package com.example

import android.app.Notification
import com.example.service.NotificationContentParser
import com.example.service.SupportedMessagingApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationContentParserTest {

    @Test
    fun `parses valid whatsapp message`() {
        val result = NotificationContentParser.parse(
            packageName = SupportedMessagingApps.PACKAGE_WHATSAPP,
            title = "Maya",
            text = "See you at 6pm",
            bigText = null,
            conversationTitle = null,
            lastMessagingSender = null,
            lastMessagingText = null,
            flags = 0,
            category = Notification.CATEGORY_MESSAGE,
            postTime = 1_700_000_000_000L
        )

        assertTrue(result is NotificationContentParser.ParseResult.SaveMessage)
        val saved = result as NotificationContentParser.ParseResult.SaveMessage
        assertEquals("Maya", saved.senderName)
        assertEquals("See you at 6pm", saved.messageText)
        assertEquals("WhatsApp", saved.appLabel)
    }

    @Test
    fun `ignores non-target packages`() {
        val result = NotificationContentParser.parse(
            packageName = "com.android.systemui",
            title = "System",
            text = "Screenshot saved",
            bigText = null,
            conversationTitle = null,
            lastMessagingSender = null,
            lastMessagingText = null,
            flags = 0,
            category = null,
            postTime = 1_700_000_000_000L
        )

        assertEquals(NotificationContentParser.ParseResult.Ignore, result)
    }

    @Test
    fun `ignores summary and ongoing call notifications`() {
        val summaryResult = NotificationContentParser.parse(
            packageName = SupportedMessagingApps.PACKAGE_WHATSAPP,
            title = "WhatsApp",
            text = "3 new messages",
            bigText = null,
            conversationTitle = null,
            lastMessagingSender = null,
            lastMessagingText = null,
            flags = 0,
            category = null,
            postTime = 1_700_000_000_000L
        )
        assertEquals(NotificationContentParser.ParseResult.Ignore, summaryResult)

        val checkingResult = NotificationContentParser.parse(
            packageName = SupportedMessagingApps.PACKAGE_WHATSAPP,
            title = "WhatsApp",
            text = "Checking for new messages",
            bigText = null,
            conversationTitle = null,
            lastMessagingSender = null,
            lastMessagingText = null,
            flags = Notification.FLAG_ONGOING_EVENT,
            category = Notification.CATEGORY_SERVICE,
            postTime = 1_700_000_000_000L
        )
        assertEquals(NotificationContentParser.ParseResult.Ignore, checkingResult)

        val callResult = NotificationContentParser.parse(
            packageName = SupportedMessagingApps.PACKAGE_MESSENGER,
            title = "Alex",
            text = "Incoming voice call",
            bigText = null,
            conversationTitle = null,
            lastMessagingSender = null,
            lastMessagingText = null,
            flags = 0,
            category = Notification.CATEGORY_CALL,
            postTime = 1_700_000_000_000L
        )
        assertEquals(NotificationContentParser.ParseResult.Ignore, callResult)
    }

    @Test
    fun `marks deleted notification without saving placeholder text`() {
        val result = NotificationContentParser.parse(
            packageName = SupportedMessagingApps.PACKAGE_WHATSAPP,
            title = "Maya",
            text = "This message was deleted",
            bigText = null,
            conversationTitle = null,
            lastMessagingSender = null,
            lastMessagingText = null,
            flags = 0,
            category = Notification.CATEGORY_MESSAGE,
            postTime = 1_700_000_005_000L
        )

        assertTrue(result is NotificationContentParser.ParseResult.MarkSenderUnsent)
        val unsent = result as NotificationContentParser.ParseResult.MarkSenderUnsent
        assertEquals("Maya", unsent.senderName)
        assertEquals(SupportedMessagingApps.PACKAGE_WHATSAPP, unsent.packageName)
    }

    @Test
    fun `formats group chat sender with conversation title`() {
        val result = NotificationContentParser.parse(
            packageName = SupportedMessagingApps.PACKAGE_TELEGRAM,
            title = "Team Sync",
            text = "Rafi: Pushing the build now",
            bigText = null,
            conversationTitle = "Team Sync",
            lastMessagingSender = "Rafi",
            lastMessagingText = "Pushing the build now",
            flags = 0,
            category = Notification.CATEGORY_MESSAGE,
            postTime = 1_700_000_005_000L
        )

        assertTrue(result is NotificationContentParser.ParseResult.SaveMessage)
        val saved = result as NotificationContentParser.ParseResult.SaveMessage
        assertEquals("Rafi • Team Sync", saved.senderName)
        assertEquals("Pushing the build now", saved.messageText)
        assertEquals("Telegram", saved.appLabel)
    }
}
