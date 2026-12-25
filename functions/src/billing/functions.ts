import { HttpsError, onCall } from "firebase-functions/v2/https";
import { onMessagePublished } from "firebase-functions/v2/pubsub";
import { isPro, syncPurchase } from "./account";

/** The app has a subscription from Google Play: checks it with Play and gives the account Pro. */
export const verifySubscription = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Login required");
  }
  const token = request.data?.purchaseToken;
  if (typeof token !== "string" || !token || token.length > 1000 || token.includes("/")) {
    throw new HttpsError("invalid-argument", "purchaseToken is required");
  }
  await syncPurchase(token, request.auth.uid);
  return { isPro: await isPro(request.auth.uid) };
});

/**
 * Play's real-time notifications: a subscription was bought, renewed, cancelled, refunded or ran
 * out. They only say something changed, so Play is asked for the purchase as it is now. One that's
 * missed is caught by the daily recheck in account.ts.
 *
 * Play Console (Monetization setup) must be pointed at this topic, and
 * google-play-developer-notifications@system.gserviceaccount.com allowed to publish to it.
 */
export const onPlayNotification = onMessagePublished("play-billing", async (event) => {
  const notification = event.data.message.json;
  const token =
    notification?.subscriptionNotification?.purchaseToken ??
    // productType 1 is a subscription; tips (2) have nothing to take back
    (notification?.voidedPurchaseNotification?.productType === 1
      ? notification.voidedPurchaseNotification.purchaseToken
      : undefined);
  if (token) await syncPurchase(token);
});
