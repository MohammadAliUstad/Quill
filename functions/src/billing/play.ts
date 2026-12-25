import { GoogleAuth } from "google-auth-library";

/**
 * Google Play's own record of a subscription, read with the Play Developer API.
 *
 * Runs as the functions' service account, which must be invited in Play Console (Users and
 * permissions) with "View financial data" and "Manage orders and subscriptions", and the Google
 * Play Android Developer API must be enabled in the Cloud project.
 */

const PACKAGE_NAME = "com.yugentech.quill";
const PRO_PRODUCT = "quill_pro_monthly";
const API = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE_NAME}/purchases`;

const auth = new GoogleAuth({ scopes: ["https://www.googleapis.com/auth/androidpublisher"] });

/** The states that give access. A cancelled plan keeps it until it expires; hold and pause don't. */
const ENTITLED_STATES = new Set([
  "SUBSCRIPTION_STATE_ACTIVE",
  "SUBSCRIPTION_STATE_IN_GRACE_PERIOD",
  "SUBSCRIPTION_STATE_CANCELED",
]);

export interface Subscription {
  active: boolean;
  expiresAt: Date;
  /** The Quill account it was bought for. Missing when bought outside the app (a promo code, say). */
  owner?: string;
  /** The purchase this one replaced (a plan change or a resubscription), which no longer counts. */
  replaces?: string;
  needsAcknowledgement: boolean;
}

/** What Play says about a purchase token, or null when it knows no such purchase. */
export const fetchSubscription = async (token: string): Promise<Subscription | null> => {
  let data: any;
  try {
    const url = `${API}/subscriptionsv2/tokens/${encodeURIComponent(token)}`;
    data = (await auth.request<any>({ url })).data;
  } catch (error: any) {
    // A made-up token, or one that expired too long ago for Play to keep. Anything else (no
    // permission, Play down) isn't an answer about the purchase, so it's thrown.
    if ([400, 404, 410].includes(Number(error?.response?.status))) return null;
    throw error;
  }

  const pro = (data.lineItems ?? []).find((item: any) => item.productId === PRO_PRODUCT);
  const expiresAt = new Date(pro?.expiryTime ?? 0);
  return {
    active: ENTITLED_STATES.has(data.subscriptionState) && expiresAt.getTime() > Date.now(),
    expiresAt,
    owner: data.externalAccountIdentifiers?.obfuscatedExternalAccountId || undefined,
    replaces: data.linkedPurchaseToken || undefined,
    needsAcknowledgement: data.acknowledgementState === "ACKNOWLEDGEMENT_STATE_PENDING",
  };
};

/** Play refunds a purchase that isn't acknowledged within three days. */
export const acknowledge = async (token: string): Promise<void> => {
  const url = `${API}/subscriptions/${PRO_PRODUCT}/tokens/${encodeURIComponent(token)}:acknowledge`;
  await auth.request({ url, method: "POST", data: {} });
};
