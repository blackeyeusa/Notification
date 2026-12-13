package com.example.service

import androidx.annotation.StringRes
import com.example.R

enum class AppFilter(@StringRes val labelResId: Int) {
    ALL(R.string.filter_all),
    MESSENGER(R.string.filter_messenger),
    WHATSAPP(R.string.filter_whatsapp),
    OTHERS(R.string.filter_others)
}

object SupportedMessagingApps {
    const val PACKAGE_WHATSAPP = "com.whatsapp"
    const val PACKAGE_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val PACKAGE_MESSENGER = "com.facebook.orca"
    const val PACKAGE_INSTAGRAM = "com.instagram.android"
    const val PACKAGE_TELEGRAM = "org.telegram.messenger"

    val TARGET_PACKAGES: Set<String> = setOf(
        PACKAGE_WHATSAPP,
        PACKAGE_WHATSAPP_BUSINESS,
        PACKAGE_MESSENGER,
        PACKAGE_INSTAGRAM,
        PACKAGE_TELEGRAM
    )

    fun resolveAppLabel(packageName: String): String = when (packageName) {
        PACKAGE_WHATSAPP -> "WhatsApp"
        PACKAGE_WHATSAPP_BUSINESS -> "WhatsApp Business"
        PACKAGE_MESSENGER -> "Messenger"
        PACKAGE_INSTAGRAM -> "Instagram"
        PACKAGE_TELEGRAM -> "Telegram"
        else -> "Chat App"
    }

    fun matchesFilter(packageName: String, filter: AppFilter): Boolean = when (filter) {
        AppFilter.ALL -> true
        AppFilter.MESSENGER -> packageName == PACKAGE_MESSENGER
        AppFilter.WHATSAPP -> packageName == PACKAGE_WHATSAPP || packageName == PACKAGE_WHATSAPP_BUSINESS
        AppFilter.OTHERS -> packageName != PACKAGE_MESSENGER &&
            packageName != PACKAGE_WHATSAPP &&
            packageName != PACKAGE_WHATSAPP_BUSINESS
    }
}
