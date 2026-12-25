package com.yugentech.quill.quota.repository

import com.yugentech.quill.billing.service.Account
import com.yugentech.quill.billing.service.AccountService
import com.yugentech.quill.domain.AuthRepository
import com.yugentech.quill.domain.BillingRepository
import com.yugentech.quill.domain.QuotaRepository
import com.yugentech.quill.quota.model.QuotaLimits
import com.yugentech.quill.quota.model.quotaDays
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class QuotaRepositoryImpl(
    authRepository: AuthRepository,
    billingRepository: BillingRepository,
    accountService: AccountService,
    days: Flow<String> = quotaDays(),
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : QuotaRepository {

    // What's left today for the signed-in account, or null when no one is signed in
    private val remainingToday: Flow<Int?> = authRepository.authState.flatMapLatest { user ->
        when {
            user == null -> flowOf(null)
            // Aira needs an account, so there's nothing to count for a guest
            user.isGuest -> flowOf(QuotaLimits.FREE)
            else -> combine(
                accountService.observe(user.uid).map<Account, Account?> { it }.onStart { emit(null) },
                billingRepository.isPro,
                days
            ) { account, isPro, today ->
                // A count from another day is over: today's starts with the first query
                val used = account?.takeIf { it.day == today }?.used ?: 0
                (QuotaLimits.of(isPro) - used).coerceAtLeast(0)
            }
        }
    }

    // Kept up to date all the time, not only while a screen watches: a flow that stops between
    // screens hands the next one its last value first, which could be from before a purchase
    // (out of free queries) for a moment, and the chat screen took that as the limit reached
    override val remainingQueries: StateFlow<Int> = remainingToday
        .map { it ?: 0 }
        .stateIn(scope, SharingStarted.Eagerly, QuotaLimits.FREE)

    override val canSendQuery: StateFlow<Boolean> = remainingToday
        .map { it != null && it > 0 }
        .stateIn(scope, SharingStarted.Eagerly, true)
}
