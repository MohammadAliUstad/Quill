import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { HttpsError } from "firebase-functions/v2/https";
import { acknowledge, fetchSubscription } from "./play";

/**
 * Each account's plan and today's Aira usage, in `accounts/{uid}`. Only these functions write it
 * (see firestore.rules); the app reads its own to show what's left. `purchases/{token}` remembers
 * which account a purchase belongs to, so one subscription never serves two.
 */

/** Aira queries a day. The app shows the same numbers: see QuotaLimits.kt. */
const FREE_LIMIT = 5;
const PRO_LIMIT = 50;

/**
 * Calls a day, counting the ones that cost no query: working out what a question is about, and
 * failed answers. Fifty questions take about a hundred, so only a script gets near it.
 */
const MAX_CALLS = 200;

/** A plan is checked with Play again when it runs out, and at least this often (for refunds). */
const RECHECK_MILLIS = 24 * 60 * 60 * 1000;

interface Account {
  /** The UTC day `used` and `calls` are for. */
  day?: string;
  used?: number;
  calls?: number;
  plan?: { token: string; expiresAt: Timestamp; checkedAt: Timestamp };
}

const accountRef = (uid: string) => getFirestore().collection("accounts").doc(uid);
const purchaseRef = (token: string) => getFirestore().collection("purchases").doc(token);

const hasPro = (account?: Account) =>
  account?.plan !== undefined && account.plan.expiresAt.toMillis() > Date.now();

export const isPro = async (uid: string): Promise<boolean> =>
  hasPro((await accountRef(uid).get()).data() as Account | undefined);

/**
 * Asks Play about a purchase and records the answer on the account it belongs to: the one it was
 * bought for, or for a purchase that names none, the first account to claim it.
 *
 * [claimant] is the account whose app sent the purchase; it's refused if the purchase is another's.
 */
export const syncPurchase = async (token: string, claimant?: string): Promise<void> => {
  const subscription = await fetchSubscription(token);

  await getFirestore().runTransaction(async (tx) => {
    const boundTo = (await tx.get(purchaseRef(token))).data()?.uid as string | undefined;
    const uid = subscription?.owner ?? boundTo ?? claimant;
    if (!uid) return; // Bought outside the app: claimed when the buyer next opens it
    if (claimant && uid !== claimant) {
      throw new HttpsError("permission-denied", "This subscription belongs to another account");
    }

    if (!subscription?.active) {
      const account = (await tx.get(accountRef(uid))).data() as Account | undefined;
      if (account?.plan?.token === token) tx.update(accountRef(uid), { plan: FieldValue.delete() });
      return;
    }

    // The purchase this one replaced stops counting, if another account was using it
    const replaced = subscription.replaces;
    const previousUid = replaced && (await tx.get(purchaseRef(replaced))).data()?.uid;
    if (previousUid && previousUid !== uid) {
      const previous = (await tx.get(accountRef(previousUid))).data() as Account | undefined;
      if (previous?.plan?.token === replaced) {
        tx.update(accountRef(previousUid), { plan: FieldValue.delete() });
      }
    }

    tx.set(purchaseRef(token), { uid });
    tx.set(
      accountRef(uid),
      {
        plan: {
          token,
          expiresAt: Timestamp.fromDate(subscription.expiresAt),
          checkedAt: Timestamp.now(),
        },
      },
      { merge: true }
    );
  });

  if (subscription?.active && subscription.needsAcknowledgement) {
    // Access is already given; if this fails, the next check of the purchase tries again
    await acknowledge(token).catch((error) => console.error("Acknowledge failed:", error?.message));
  }
};

const recheckPlanIfDue = async (uid: string): Promise<void> => {
  const plan = ((await accountRef(uid).get()).data() as Account | undefined)?.plan;
  if (!plan) return;
  const now = Date.now();
  if (plan.expiresAt.toMillis() > now && plan.checkedAt.toMillis() > now - RECHECK_MILLIS) return;
  // If Play can't be asked, a plan that hasn't run out still counts and one that has doesn't
  await syncPurchase(plan.token).catch((error) =>
    console.error("Couldn't recheck a plan with Play:", error?.message)
  );
};

const today = () => new Date().toISOString().slice(0, 10);

/**
 * Runs [work] if the account has queries left today, for [cost] of them (or what's left, if
 * that's less). They're taken before the work starts, so requests sent together can't all get
 * through on the last one, and given back if it fails.
 */
export const withQuota = async <T>(uid: string, cost: number, work: () => Promise<T>): Promise<T> => {
  await recheckPlanIfDue(uid);
  const day = today();
  const ref = accountRef(uid);

  const charged = await getFirestore().runTransaction(async (tx) => {
    const account = ((await tx.get(ref)).data() ?? {}) as Account;
    const isToday = account.day === day;
    const used = isToday ? account.used ?? 0 : 0;
    const calls = isToday ? account.calls ?? 0 : 0;
    const limit = hasPro(account) ? PRO_LIMIT : FREE_LIMIT;

    if (used >= limit) {
      // Older apps look for "resource-exhausted" in the message to say the limit is reached
      throw new HttpsError("resource-exhausted", "resource-exhausted: daily limit reached", {
        reason: "daily_limit",
      });
    }
    if (calls >= MAX_CALLS) throw new HttpsError("resource-exhausted", "Too many requests today");

    const charge = Math.min(cost, limit - used);
    tx.set(ref, { day, used: used + charge, calls: calls + 1 }, { merge: true });
    return charge;
  });

  try {
    return await work();
  } catch (error) {
    if (charged > 0) {
      await refund(uid, day, charged).catch((e) => console.error("Refund failed:", e?.message));
    }
    throw error;
  }
};

const refund = (uid: string, day: string, amount: number) =>
  getFirestore().runTransaction(async (tx) => {
    const account = (await tx.get(accountRef(uid))).data() as Account | undefined;
    if (account?.day !== day) return;
    tx.update(accountRef(uid), { used: Math.max(0, (account.used ?? 0) - amount) });
  });
