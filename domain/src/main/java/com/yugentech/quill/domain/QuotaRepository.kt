package com.yugentech.quill.domain

import kotlinx.coroutines.flow.StateFlow

/**
 * What's left of Aira's daily queries, for showing. The Cloud Functions do the counting and
 * refuse a query over the limit, whatever the app thinks.
 */
interface QuotaRepository {
    val remainingQueries: StateFlow<Int>
    val canSendQuery: StateFlow<Boolean>
}
