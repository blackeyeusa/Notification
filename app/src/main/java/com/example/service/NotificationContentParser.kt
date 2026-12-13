package com.example.service

import android.app.Notification

object NotificationContentParser {

    sealed interface ParseResult {
        data class SaveMessage(
            val packageName: String,
            val appLabel: String,
            val senderName: String,
            val messageText: String,
            val timestamp: Long
        ) : ParseResult

        data class MarkSenderUnsent(
            val packageName: String,
            val senderName: String
        ) : ParseResult

        data object Ignore : ParseResult
    }

    private val deletedMessageMarkers = listOf(
        "this message was deleted",
        "you deleted this message",
        "this message has been deleted",
        "message unsent",
        "unsent a message",
        "deleted this message"
    )

    private val systemNoiseExactOrPrefix = listOf(
        "checking for new messages",
        "waiting for this message",
        "backup in progress",
        "restoring messages",
        "whatsapp web is currently active",
        "incoming voice call",
        "incoming video call",
        "ongoing voice call",
        "ongoing video call",
        "missed voice call",
        "missed video call",
        "calling",
        "ringing",
        "is typing",
        "typing...",
        "recording audio",
        "recording voice message",
        "tap for more info",
        "running in the background"
    )

    private val summaryCountRegex = Regex(
        pattern = """^(\d+\s+(new\s+)?messages?(\s+from\s+\d+\s+chats?)?|you have \d+ new messages?)$""",
        option = RegexOption.IGNORE_CASE
    )

    private val ignoredCategories = setOf(
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE,
        Notification.CATEGORY_SYSTEM
    )

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String?,
        conversationTitle: String?,
        lastMessagingSender: String?,
        lastMessagingText: String?,
        flags: Int,
        category: String?,
        postTime: Long
    ): ParseResult {
        if (packageName !in SupportedMessagingApps.TARGET_PACKAGES) {
            return ParseResult.Ignore
        }

        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0 ||
            (flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        ) {
            return ParseResult.Ignore
        }

        if (category != null && category in ignoredCategories) {
            return ParseResult.Ignore
        }

        val rawSender = resolveSender(
            title = title,
            conversationTitle = conversationTitle,
            lastMessagingSender = lastMessagingSender
        )
        val rawBody = resolveMessageBody(
            text = text,
            bigText = bigText,
            lastMessagingText = lastMessagingText
        )

        if (rawSender.isBlank() || rawBody.isBlank()) {
            return ParseResult.Ignore
        }

        val normalizedBody = rawBody.lowercase()
        if (deletedMessageMarkers.any { marker -> normalizedBody.contains(marker) }) {
            return ParseResult.MarkSenderUnsent(
                packageName = packageName,
                senderName = rawSender
            )
        }

        val appLabel = SupportedMessagingApps.resolveAppLabel(packageName)
        if (isSystemOrSummaryNoise(rawSender, rawBody, appLabel)) {
            return ParseResult.Ignore
        }

        val safeTimestamp = if (postTime > 0L) postTime else System.currentTimeMillis()
        return ParseResult.SaveMessage(
            packageName = packageName,
            appLabel = appLabel,
            senderName = rawSender,
            messageText = rawBody,
            timestamp = safeTimestamp
        )
    }

    private fun resolveSender(
        title: String?,
        conversationTitle: String?,
        lastMessagingSender: String?
    ): String {
        val cleanMessagingSender = lastMessagingSender?.trim().orEmpty()
        val cleanConversationTitle = conversationTitle?.trim().orEmpty()
        val cleanTitle = title?.trim().orEmpty()

        return when {
            cleanMessagingSender.isNotEmpty() &&
                cleanConversationTitle.isNotEmpty() &&
                !cleanMessagingSender.equals(cleanConversationTitle, ignoreCase = true) -> {
                "$cleanMessagingSender • $cleanConversationTitle"
            }
            cleanMessagingSender.isNotEmpty() -> cleanMessagingSender
            cleanTitle.isNotEmpty() -> cleanTitle
            else -> cleanConversationTitle
        }
    }

    private fun resolveMessageBody(
        text: String?,
        bigText: String?,
        lastMessagingText: String?
    ): String {
        val cleanMessagingText = lastMessagingText?.trim().orEmpty()
        val cleanBigText = bigText?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()

        return when {
            cleanMessagingText.isNotEmpty() -> cleanMessagingText
            cleanBigText.isNotEmpty() -> cleanBigText
            else -> cleanText
        }
    }

    private fun isSystemOrSummaryNoise(sender: String, body: String, appLabel: String): Boolean {
        val normalizedBody = body.trim().lowercase()
        val normalizedSender = sender.trim().lowercase()

        if (summaryCountRegex.matches(normalizedBody)) {
            return true
        }

        if (systemNoiseExactOrPrefix.any { noise ->
                normalizedBody == noise || normalizedBody.startsWith("$noise ")
            }
        ) {
            return true
        }

        if (normalizedSender == appLabel.lowercase() &&
            (normalizedBody.contains("new message") || normalizedBody.contains("checking"))
        ) {
            return true
        }

        return false
    }
}
