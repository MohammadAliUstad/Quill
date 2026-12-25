package com.yugentech.quill.quota.manager

import com.yugentech.quill.bookDetails.repository.BookDetailsRepository
import com.yugentech.quill.domain.AuthRepository
import com.yugentech.quill.domain.BillingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Sets billing up for whoever is signed in, for as long as the app runs: tells it which account
 * that is and asks Play what it owns. Also queues any downloaded book whose index for Aira isn't
 * finished. Every account's books are indexed, Pro or not.
 */
class GlobalSyncManager(
    private val authRepository: AuthRepository,
    private val billingRepository: BillingRepository,
    private val bookRepository: BookDetailsRepository
) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        startObserving()
    }

    private fun startObserving() {
        applicationScope.launch {

            // collectLatest: everything below stops when the account changes
            authRepository.authState.collectLatest { user ->
                // A guest has no account for Pro to belong to
                if (user == null || user.isGuest) {
                    billingRepository.setUserId(null)
                    return@collectLatest
                }
                val userId = user.uid

                // From here isPro is this account's: the last known, until the server's answer is in
                billingRepository.setUserId(userId)
                billingRepository.startConnection()

                coroutineScope {
                    launch { billingRepository.refreshPurchases() }
                    // Books whose indexing failed or was cut short (the app closed, the phone
                    // restarted) get queued again, so they don't stay unready for Aira
                    launch { bookRepository.indexUnfinishedBooks() }
                }
            }
        }
    }
}
