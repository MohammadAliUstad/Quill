package com.yugentech.quill.aira.util

import com.google.firebase.functions.FirebaseFunctionsException
import com.yugentech.quill.aira.R
import com.yugentech.quill.aira.localization.AiraStrings

object AiraErrors {
    /**
     * What to tell the reader when there's no capacity for the request, or null for any other
     * error: they've used today's queries (`details.reason = "daily_limit"`, see
     * functions/src/billing/account.ts), or Aira herself is busy, which upgrading wouldn't change.
     */
    fun limitMessage(e: Throwable): String? {
        val functionError = e as? FirebaseFunctionsException ?: return null
        if (functionError.code != FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED) return null
        val isDailyLimit = (functionError.details as? Map<*, *>)?.get("reason") == "daily_limit"
        return AiraStrings.get(if (isDailyLimit) R.string.airachat_limit else R.string.airachat_busy)
    }

    /**
     * Whether Gemini's safety filters refused the request. The Cloud Functions mark it with
     * `failed-precondition` and `details.reason = "content_blocked"` (see functions/src/core/gemini.ts).
     * Asking again gets the same answer, so it gets its own message rather than "try again".
     */
    fun isContentBlocked(e: Throwable): Boolean {
        val functionError = e as? FirebaseFunctionsException ?: return false
        if (functionError.code != FirebaseFunctionsException.Code.FAILED_PRECONDITION) return false
        return (functionError.details as? Map<*, *>)?.get("reason") == "content_blocked"
    }
}
