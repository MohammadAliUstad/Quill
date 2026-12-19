package com.yugentech.quill.utils

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import timber.log.Timber

class ReleaseTree : Timber.Tree() {

    override fun log(
        priority: Int,
        tag: String?, message: String,
        t: Throwable?
    ) {
        if (priority == Log.VERBOSE || priority == Log.DEBUG || priority == Log.INFO) {
            return
        }

        // Work stopped because its screen closed or its job was cancelled isn't a problem to report.
        // A timeout is, though it counts as a cancellation too
        if (t is CancellationException && t !is TimeoutCancellationException) return

        val crashlytics = FirebaseCrashlytics.getInstance()

        crashlytics.log(message)

        if (t != null) {
            crashlytics.recordException(t)
        }
    }
}