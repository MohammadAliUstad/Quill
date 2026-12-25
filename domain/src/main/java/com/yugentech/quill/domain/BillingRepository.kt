package com.yugentech.quill.domain

import android.app.Activity
import com.android.billingclient.api.ProductDetails
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface BillingRepository {
    /**
     * Whether the signed-in account has Pro, as the server has it after checking with Google Play,
     * or as last known on this phone until that's in. For showing only: the server applies the plan.
     */
    val isPro: StateFlow<Boolean>
    val subProducts: StateFlow<List<ProductDetails>>
    val tipProducts: StateFlow<List<ProductDetails>>
    val billingEvents: Flow<BillingEvent>
    fun startConnection()

    /** The signed-in account's ID, or null. [isPro] is that account's by the time this returns. */
    fun setUserId(userId: String?)
    fun launchSubscriptionFlow(activity: Activity, basePlanId: String, userId: String)
    fun launchTipFlow(activity: Activity, productId: String)

    /** Shows Play's own message when a renewal payment has failed, so the user can fix it. */
    fun showPaymentMessages(activity: Activity)

    /** Asks Play again what's owned. Returns whether the account has Pro, or null if that couldn't be found out. */
    suspend fun refreshPurchases(): Boolean?
    suspend fun restorePurchases(userId: String): Boolean?
}
