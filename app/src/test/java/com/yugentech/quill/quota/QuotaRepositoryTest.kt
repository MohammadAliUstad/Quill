package com.yugentech.quill.quota

import com.yugentech.quill.billing.service.Account
import com.yugentech.quill.billing.service.AccountService
import com.yugentech.quill.domain.AuthRepository
import com.yugentech.quill.domain.AuthUser
import com.yugentech.quill.domain.BillingRepository
import com.yugentech.quill.quota.repository.QuotaRepositoryImpl
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuotaRepositoryTest {

    private val user = MutableStateFlow<AuthUser?>(AuthUser(uid = "u", isGuest = false))
    private val isPro = MutableStateFlow(false)
    private val today = MutableStateFlow("2026-12-25")
    private val account = MutableSharedFlow<Account>(replay = 1)

    private fun TestScope.repository() = QuotaRepositoryImpl(
        authRepository = mockk<AuthRepository> { every { authState } returns user },
        billingRepository = mockk<BillingRepository> { every { isPro } returns this@QuotaRepositoryTest.isPro },
        accountService = mockk<AccountService> { every { observe("u") } returns account },
        days = today,
        scope = backgroundScope
    )

    private fun used(count: Int, day: String = "2026-12-25") =
        Account(day = day, used = count, proUntilMillis = 0, purchaseToken = null)

    @Test
    fun `queries come back when a new day starts with the app still open`() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        account.emit(used(5))
        assertFalse(repository.canSendQuery.value)

        today.value = "2026-12-26"

        assertTrue(repository.canSendQuery.value)
        assertEquals(5, repository.remainingQueries.value)
    }

    @Test
    fun `the count follows the server and the plan`() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        assertEquals(5, repository.remainingQueries.value)
        account.emit(used(2))
        assertEquals(3, repository.remainingQueries.value)
        isPro.value = true
        assertEquals(48, repository.remainingQueries.value)
        // A plan that ended after more was used than a free account has
        account.emit(used(30))
        isPro.value = false
        assertEquals(0, repository.remainingQueries.value)
    }

    @Test
    fun `no one signed in has nothing to send`() = runTest(UnconfinedTestDispatcher()) {
        val repository = repository()
        user.value = null
        assertFalse(repository.canSendQuery.value)
    }
}
