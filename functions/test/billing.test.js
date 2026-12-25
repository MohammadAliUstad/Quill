// Plans, the daily limit and the Firestore rules, against the Firestore emulator (npm test).
// Google Play is faked: `play` holds what it answers for each purchase token.
const { test, beforeEach, mock } = require("node:test");
const assert = require("node:assert/strict");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, Timestamp } = require("firebase-admin/firestore");
const { GoogleAuth } = require("google-auth-library");

const PROJECT = "demo-quill";
initializeApp({ projectId: PROJECT });
const db = getFirestore();

const { withQuota, syncPurchase, isPro } = require("../lib/billing/account");
const { verifySubscription, onPlayNotification } = require("../lib/billing/functions");

const HOUR = 3600_000;
const iso = (offset) => new Date(Date.now() + offset).toISOString();
let play, acknowledged, playIsDown;

const sub = (over = {}) => ({
  subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
  acknowledgementState: "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED",
  lineItems: [{ productId: "quill_pro_monthly", expiryTime: iso(720 * HOUR) }],
  ...over,
});
const boughtBy = (uid) => ({ externalAccountIdentifiers: { obfuscatedExternalAccountId: uid } });

mock.method(GoogleAuth.prototype, "request", async ({ url, method }) => {
  if (playIsDown) throw Object.assign(new Error("down"), { response: { status: 503 } });
  const token = decodeURIComponent(url.split("/tokens/")[1].replace(":acknowledge", ""));
  if (method === "POST") return void acknowledged.push(token);
  if (!play[token]) throw Object.assign(new Error("gone"), { response: { status: 404 } });
  return { data: play[token] };
});

const clear = () =>
  fetch(`http://${process.env.FIRESTORE_EMULATOR_HOST}/emulator/v1/projects/${PROJECT}/databases/(default)/documents`, { method: "DELETE" });
beforeEach(async () => { await clear(); play = {}; acknowledged = []; playIsDown = false; });

const account = async (uid) => (await db.doc(`accounts/${uid}`).get()).data();
const ask = (uid, cost = 1) => withQuota(uid, cost, async () => "answer");
const limitReached = (e) => e.code === "resource-exhausted" && e.details?.reason === "daily_limit";
const notify = (body) => onPlayNotification.run({ data: { message: { json: body } } });

test("a free account gets 5 a day, and requests sent together don't get more", async () => {
  const results = await Promise.allSettled(Array.from({ length: 12 }, () => ask("free")));
  assert.equal(results.filter((r) => r.status === "fulfilled").length, 5);
  assert.ok(results.filter((r) => r.status === "rejected").every((r) => limitReached(r.reason)));
});

test("a subscriber gets 50, and is back to 5 once the plan is gone", async () => {
  play.t = sub(boughtBy("pro"));
  await syncPurchase("t", "pro");
  for (let i = 0; i < 50; i++) await ask("pro");
  await assert.rejects(ask("pro"), limitReached);

  play.t.subscriptionState = "SUBSCRIPTION_STATE_EXPIRED";
  await syncPurchase("t");
  await db.doc("accounts/pro").update({ used: 4 });
  await ask("pro");
  await assert.rejects(ask("pro"), limitReached);
});

test("a failed answer costs nothing, a picture takes what's left, a new day starts over", async () => {
  await assert.rejects(withQuota("u", 1, async () => { throw new Error("Gemini"); }), /Gemini/);
  assert.equal((await account("u")).used, 0);
  await ask("u", 3);
  await ask("u", 3);
  assert.equal((await account("u")).used, 5);
  await assert.rejects(ask("u", 0), limitReached);
  await db.doc("accounts/u").update({ day: "2020-01-01" });
  await ask("u");
  assert.equal((await account("u")).used, 1);
});

test("calls that cost nothing are bounded too", async () => {
  await ask("u", 0);
  await db.doc("accounts/u").update({ calls: 200 });
  await assert.rejects(ask("u", 0), (e) => e.code === "resource-exhausted" && !e.details);
});

test("only a paid, unexpired Pro purchase gives Pro", async () => {
  const cases = {
    made_up: undefined,
    pending: sub({ subscriptionState: "SUBSCRIPTION_STATE_PENDING" }),
    hold: sub({ subscriptionState: "SUBSCRIPTION_STATE_ON_HOLD" }),
    paused: sub({ subscriptionState: "SUBSCRIPTION_STATE_PAUSED" }),
    expired: sub({ subscriptionState: "SUBSCRIPTION_STATE_EXPIRED" }),
    ran_out: sub({ lineItems: [{ productId: "quill_pro_monthly", expiryTime: iso(-HOUR) }] }),
    other_product: sub({ lineItems: [{ productId: "x", expiryTime: iso(HOUR) }] }),
  };
  for (const [token, answer] of Object.entries(cases)) {
    if (answer) play[token] = answer;
    await syncPurchase(token, "u");
    assert.equal(await isPro("u"), false, token);
  }
  for (const state of ["ACTIVE", "IN_GRACE_PERIOD", "CANCELED"]) {
    play[state] = sub({ subscriptionState: `SUBSCRIPTION_STATE_${state}` });
    await syncPurchase(state, `u-${state}`);
    assert.equal(await isPro(`u-${state}`), true, state);
  }
});

test("a purchase serves one account only", async () => {
  play.a = sub(boughtBy("alice"));
  play.promo = sub();
  await assert.rejects(syncPurchase("a", "bob"), { code: "permission-denied" });
  await syncPurchase("promo", "alice");
  await assert.rejects(syncPurchase("promo", "bob"), { code: "permission-denied" });
  assert.equal(await isPro("bob"), false);
  // A plan change made in Play and claimed by another account takes Pro with it
  play.changed = sub({ linkedPurchaseToken: "promo" });
  await syncPurchase("changed", "bob");
  assert.deepEqual([await isPro("alice"), await isPro("bob")], [false, true]);
});

test("a renewal, a refund and Play being down", async () => {
  play.t = sub({ ...boughtBy("u"), acknowledgementState: "ACKNOWLEDGEMENT_STATE_PENDING" });
  await syncPurchase("t", "u");
  assert.deepEqual(acknowledged, ["t"]);
  const set = (plan) => db.doc("accounts/u").update(plan);

  await set({ "plan.expiresAt": Timestamp.fromMillis(Date.now() - 1000) });
  await ask("u"); // Renewed: Play has a later date
  assert.equal(await isPro("u"), true);

  playIsDown = true;
  await set({ "plan.checkedAt": Timestamp.fromMillis(0) });
  await ask("u"); // Still paid up as far as is known
  assert.equal(await isPro("u"), true);
  await set({ "plan.expiresAt": Timestamp.fromMillis(Date.now() - 1000) });
  await ask("u");
  assert.equal(await isPro("u"), false);
  playIsDown = false;
  await ask("u");
  assert.equal(await isPro("u"), true);

  play.t = sub({ ...boughtBy("u"), subscriptionState: "SUBSCRIPTION_STATE_EXPIRED" });
  await set({ "plan.checkedAt": Timestamp.fromMillis(0) });
  await ask("u"); // Refunded, and the daily recheck finds out
  assert.equal(await isPro("u"), false);
});

test("Play's notifications give and take Pro without the app", async () => {
  play.t = sub(boughtBy("u"));
  await notify({ subscriptionNotification: { purchaseToken: "t" } });
  assert.equal(await isPro("u"), true);
  play.t.subscriptionState = "SUBSCRIPTION_STATE_EXPIRED";
  await notify({ voidedPurchaseNotification: { purchaseToken: "t", productType: 1 } });
  assert.equal(await isPro("u"), false);
  await notify({ testNotification: { version: "1.0" } });
});

test("every Aira function refuses strangers, huge requests and a spent allowance", async () => {
  process.env.GEMINI_API_KEY = "unused";
  const auth = { uid: "spent", token: {} };
  await db.doc("accounts/spent").set({ day: new Date().toISOString().slice(0, 10), used: 5 });
  const functions = {
    ...require("../lib/ai/chat/bookChat"), ...require("../lib/ai/chat/generalChat"),
    ...require("../lib/ai/chat/quickChat"), ...require("../lib/ai/intent/detectIntent"),
    ...require("../lib/ai/image/visualizeScene"),
  };
  assert.equal(Object.keys(functions).length, 5);
  for (const fn of Object.values(functions)) {
    await assert.rejects(fn.run({ data: {} }), { code: "unauthenticated" });
    await assert.rejects(fn.run({ auth, data: { query: "x".repeat(500_001) } }), { code: "invalid-argument" });
    await assert.rejects(fn.run({ auth, data: { query: "hi" } }), limitReached);
  }
  await assert.rejects(verifySubscription.run({ data: { purchaseToken: "t" } }), { code: "unauthenticated" });
  await assert.rejects(verifySubscription.run({ auth, data: {} }), { code: "invalid-argument" });
});

test("the app can read its own account and write nothing that counts", async () => {
  await ask("me");
  const b64 = (o) => Buffer.from(JSON.stringify(o)).toString("base64url");
  const now = Math.floor(Date.now() / 1000);
  const jwt = `${b64({ alg: "none", typ: "JWT" })}.${b64({ sub: "me", user_id: "me", aud: PROJECT, iss: `https://securetoken.google.com/${PROJECT}`, iat: now, exp: now + 3600 })}.`;
  const call = async (method, path) =>
    (await fetch(`http://${process.env.FIRESTORE_EMULATOR_HOST}/v1/projects/${PROJECT}/databases/(default)/documents/${path}`, {
      method, headers: { Authorization: `Bearer ${jwt}`, "Content-Type": "application/json" },
      body: method === "PATCH" ? JSON.stringify({ fields: { used: { integerValue: 0 } } }) : undefined,
    })).status;
  assert.equal(await call("GET", "accounts/me"), 200);
  assert.equal(await call("PATCH", "accounts/me"), 403);
  assert.equal(await call("DELETE", "accounts/me"), 403);
  assert.equal(await call("GET", "accounts/other"), 403);
  assert.equal(await call("PATCH", "purchases/t"), 403);
  assert.equal(await call("PATCH", "users/me/library/book"), 200);
  assert.equal(await call("PATCH", "users/other/library/book"), 403);
});
