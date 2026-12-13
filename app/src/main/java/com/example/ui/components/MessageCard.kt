package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SavedMessageEntity
import com.example.service.SupportedMessagingApps
import com.example.ui.theme.InstagramBadge
import com.example.ui.theme.MessengerBadge
import com.example.ui.theme.OtherAppBadge
import com.example.ui.theme.TelegramBadge
import com.example.ui.theme.UnsentWarningContainer
import com.example.ui.theme.UnsentWarningContainerDark
import com.example.ui.theme.UnsentWarningContent
import com.example.ui.theme.UnsentWarningContentDark
import com.example.ui.theme.WhatsAppBadge
import com.example.util.TimeFormatter

@Composable
fun MessageCard(
    message: SavedMessageEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val badgeColor = appBadgeColor(message.packageName)

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("message_card_${message.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (message.wasDeletedBySender) {
                if (darkTheme) UnsentWarningContentDark.copy(alpha = 0.45f)
                else UnsentWarningContent.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppBadgeIcon(
                    packageName = message.packageName,
                    appLabel = message.appLabel
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = message.appLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeColor
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = TimeFormatter.formatFeedTimestamp(message.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (message.wasDeletedBySender) {
                Spacer(modifier = Modifier.height(8.dp))
                UnsentBadgePill()
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = message.messageText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AppBadgeIcon(
    packageName: String,
    appLabel: String,
    modifier: Modifier = Modifier
) {
    val badgeColor = appBadgeColor(packageName)
    val icon = appBadgeVector(packageName)

    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(badgeColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = appLabel,
            tint = badgeColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun UnsentBadgePill(modifier: Modifier = Modifier) {
    val darkTheme = isSystemInDarkTheme()
    val containerColor = if (darkTheme) UnsentWarningContainerDark else UnsentWarningContainer
    val contentColor = if (darkTheme) UnsentWarningContentDark else UnsentWarningContent

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.HistoryToggleOff,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(R.string.badge_unsent),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = contentColor
            )
        }
    }
}

fun appBadgeColor(packageName: String): Color = when (packageName) {
    SupportedMessagingApps.PACKAGE_WHATSAPP,
    SupportedMessagingApps.PACKAGE_WHATSAPP_BUSINESS -> WhatsAppBadge
    SupportedMessagingApps.PACKAGE_MESSENGER -> MessengerBadge
    SupportedMessagingApps.PACKAGE_INSTAGRAM -> InstagramBadge
    SupportedMessagingApps.PACKAGE_TELEGRAM -> TelegramBadge
    else -> OtherAppBadge
}

private fun appBadgeVector(packageName: String): ImageVector = when (packageName) {
    SupportedMessagingApps.PACKAGE_WHATSAPP,
    SupportedMessagingApps.PACKAGE_WHATSAPP_BUSINESS -> Icons.AutoMirrored.Filled.Chat
    SupportedMessagingApps.PACKAGE_MESSENGER -> Icons.Filled.ChatBubble
    SupportedMessagingApps.PACKAGE_INSTAGRAM -> Icons.Filled.CameraAlt
    SupportedMessagingApps.PACKAGE_TELEGRAM -> Icons.AutoMirrored.Filled.Send
    else -> Icons.Filled.Forum
}
