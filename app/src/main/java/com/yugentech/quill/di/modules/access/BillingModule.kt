package com.yugentech.quill.di.modules.access

import com.yugentech.quill.billing.service.AccountService
import com.yugentech.quill.billing.service.BillingService
import com.yugentech.quill.billing.repository.BillingRepositoryImpl
import com.yugentech.quill.billing.viewmodel.SubscriptionViewModel
import com.yugentech.quill.domain.BillingRepository
import com.yugentech.quill.domain.QuotaRepository
import com.yugentech.quill.quota.repository.QuotaRepositoryImpl
import com.yugentech.quill.quota.manager.GlobalSyncManager
import com.yugentech.quill.ui.about.about.viewmodel.AboutViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val billingModule = module {

    single {
        AccountService(
            firestore = get(),
            functions = get()
        )
    }

    single {
        BillingService(
            context = androidContext(),
            accountService = get()
        )
    }

    single<BillingRepository> {
        BillingRepositoryImpl(
            service = get()
        )
    }

    // From the start, so the count is already right when a chat opens
    single<QuotaRepository>(createdAtStart = true) {
        QuotaRepositoryImpl(
            authRepository = get(),
            billingRepository = get(),
            accountService = get()
        )
    }

    single(createdAtStart = true) {
        GlobalSyncManager(
            authRepository = get(),
            billingRepository = get(),
            bookRepository = get()
        )
    }

    viewModel {
        SubscriptionViewModel(
            billingRepository = get(),
            authRepository = get()
        )
    }

    viewModel {
        AboutViewModel(
            billingRepository = get()
        )
    }
}