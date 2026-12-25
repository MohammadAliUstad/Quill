package com.yugentech.quill.billing.model

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import com.android.billingclient.api.ProductDetails
import java.time.Period
import java.util.Locale

/**
 * The offer to buy for [basePlanId]: a free trial when the plan has one this user can have (Play
 * lists only those), and the plain plan otherwise. The price card spells a trial out, and nothing
 * else, so an offer with a paid introductory price isn't taken without the user knowing.
 */
fun ProductDetails.offerFor(basePlanId: String): ProductDetails.SubscriptionOfferDetails? {
    val offers = subscriptionOfferDetails?.filter { it.basePlanId == basePlanId }.orEmpty()
    return offers.firstOrNull { it.trialPhase() != null } ?: offers.firstOrNull { it.offerId == null }
}

/**
 * The price [basePlanId] renews at: the last pricing phase. A free trial comes before it.
 */
fun ProductDetails.recurringPrice(basePlanId: String): String? =
    offerFor(basePlanId)?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice

/** How long the free trial on [basePlanId] lasts, in words ("7 days"), or null without one. */
fun ProductDetails.trialLength(basePlanId: String, locale: Locale): String? {
    val trial = offerFor(basePlanId)?.trialPhase() ?: return null
    val period = Period.parse(trial.billingPeriod).multipliedBy(trial.billingCycleCount)
    val measures = listOf(
        Measure(period.years, MeasureUnit.YEAR),
        Measure(period.months, MeasureUnit.MONTH),
        Measure(period.days, MeasureUnit.DAY)
    ).filter { it.number.toInt() > 0 }
    return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE).formatMeasures(*measures.toTypedArray())
}

// The free phase of an offer that has just that before the renewal price
private fun ProductDetails.SubscriptionOfferDetails.trialPhase(): ProductDetails.PricingPhase? =
    pricingPhases.pricingPhaseList.takeIf { it.size == 2 }?.first()?.takeIf { it.priceAmountMicros == 0L }
