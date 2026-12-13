package com.example.util

import android.text.format.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeFormatter {

    fun formatFeedTimestamp(timestampMillis: Long): String {
        val date = Date(timestampMillis)
        return if (DateUtils.isToday(timestampMillis)) {
            SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(date)
        } else {
            SimpleDateFormat("MMM d • hh:mm a", Locale.getDefault()).format(date)
        }
    }

    fun formatDetailTimestamp(timestampMillis: Long): String {
        return SimpleDateFormat("MMM d, yyyy • hh:mm:ss a", Locale.getDefault())
            .format(Date(timestampMillis))
    }
}
