import { CallableOptions, HttpsError, onCall } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";
import { withQuota } from "../billing/account";

const geminiKey = defineSecret("GEMINI_API_KEY");

/** Far above the longest chapter with its passages; it's here to stop a request made to cost money. */
const MAX_REQUEST_CHARS = 500_000;

/**
 * A callable that uses Gemini. Every one is made with this, so none can be reached without an
 * account, a query to spend and a request of a sensible size.
 *
 * [cost] is how many of the day's queries it takes. 0 is for a step on the way to an answer: it
 * takes none, but still needs one left.
 */
export const airaFunction = <T>(
  cost: number,
  handler: (data: any, geminiKey: string) => Promise<T>,
  options: CallableOptions = {}
) =>
  onCall({ ...options, secrets: [geminiKey] }, async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Login required");
    }
    const data = request.data ?? {};
    if (JSON.stringify(data).length > MAX_REQUEST_CHARS) {
      throw new HttpsError("invalid-argument", "Request is too long");
    }
    return withQuota(request.auth.uid, cost, () => handler(data, geminiKey.value()));
  });
