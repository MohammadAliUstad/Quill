package com.yugentech.quill.quota.model

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneOffset

private const val CHECK_EVERY_MILLIS = 60_000L

/**
 * The quota's day, the UTC one as on the server, and each new one as it starts. It's looked at
 * every minute rather than waited for: a long delay stands still while the phone sleeps.
 */
fun quotaDays(): Flow<String> = flow {
    while (true) {
        emit(LocalDate.now(ZoneOffset.UTC).toString())
        delay(CHECK_EVERY_MILLIS)
    }
}.distinctUntilChanged()
