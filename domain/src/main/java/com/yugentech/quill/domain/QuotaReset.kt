package com.yugentech.quill.domain

import android.content.Context
import android.text.format.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

/** When Aira's queries next reset, as a time of day here ("5:30 AM"). It's midnight UTC on the server. */
fun quotaResetTime(context: Context): String {
    val day = TimeUnit.DAYS.toMillis(1)
    val nextReset = (System.currentTimeMillis() / day + 1) * day
    return DateFormat.getTimeFormat(context).format(Date(nextReset))
}
