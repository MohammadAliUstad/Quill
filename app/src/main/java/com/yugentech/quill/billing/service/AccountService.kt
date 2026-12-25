package com.yugentech.quill.billing.service

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** The server's record of an account: how long its Pro lasts, and the queries used on [day] (UTC). */
data class Account(
    val day: String?,
    val used: Int,
    val proUntilMillis: Long,
    val purchaseToken: String?
)

enum class Verification { Pro, NotPro, OtherAccount, Unreachable }

/**
 * The account's plan and usage as the Cloud Functions keep them (functions/src/billing). The app
 * can only read them: the functions check purchases with Google Play and count every query
 * themselves, so nothing changed on the phone gives anyone more.
 */
class AccountService(
    private val firestore: FirebaseFirestore,
    private val functions: FirebaseFunctions
) {
    fun observe(userId: String): Flow<Account> = callbackFlow {
        val listener = firestore.collection("accounts").document(userId)
            .addSnapshotListener { doc, error ->
                if (doc == null) {
                    Timber.w(error, "Account can't be read")
                    close()
                    return@addSnapshotListener
                }
                // Offline with nothing remembered: that isn't the server saying there's no account
                if (!doc.exists() && doc.metadata.isFromCache) return@addSnapshotListener
                trySend(
                    Account(
                        day = doc.getString("day"),
                        used = doc.getLong("used")?.toInt() ?: 0,
                        proUntilMillis = doc.getTimestamp("plan.expiresAt")?.toDate()?.time ?: 0,
                        purchaseToken = doc.getString("plan.token")
                    )
                )
            }
        awaitClose { listener.remove() }
    }

    /** Has the server check a subscription with Play, record it for this account and acknowledge it. */
    suspend fun verify(purchaseToken: String): Verification = try {
        val result = functions.getHttpsCallable("verifySubscription")
            .call(mapOf("purchaseToken" to purchaseToken))
            .await()
        val isPro = (result.getData() as? Map<*, *>)?.get("isPro") == true
        if (isPro) Verification.Pro else Verification.NotPro
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "Subscription not verified")
        val code = (e as? FirebaseFunctionsException)?.code
        if (code == FirebaseFunctionsException.Code.PERMISSION_DENIED) Verification.OtherAccount
        else Verification.Unreachable
    }
}
