import { firebaseAccessToken, type Push, sendPush, type ServiceAccount } from "../_shared/firebase.ts";
import { ApiError, json } from "../_shared/http.ts";
import { serveEndpoints } from "../_shared/router.ts";
import { failOn, serviceClient } from "../_shared/supabase.ts";

type ClaimedPush = Push & { tokens: string[] };

serveEndpoints("push", [
  { method: "POST", path: "/push/send", handler: sendWaitingPushes },
]);

async function digest(value: string): Promise<string> {
  const hash = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return [...new Uint8Array(hash)].join(",");
}

async function requireSender(req: Request) {
  const expected = Deno.env.get("PUSH_SENDER_SECRET") ?? "";
  const given = req.headers.get("X-Push-Secret") ?? "";
  if (expected.length === 0 || (await digest(given)) !== (await digest(expected))) {
    throw new ApiError("UNAUTHORIZED", "Only the push job can do this.");
  }
}

async function sendWaitingPushes(req: Request) {
  await requireSender(req);
  const account: ServiceAccount = JSON.parse(Deno.env.get("FIREBASE_SERVICE_ACCOUNT") ?? "null");
  if (!account) {
    throw new Error("FIREBASE_SERVICE_ACCOUNT is not set.");
  }
  const accessToken = await firebaseAccessToken(account);
  const client = serviceClient();
  const { data, error } = await client.rpc("claim_pushes");
  failOn(error);
  const outcomes = await Promise.all(((data ?? []) as ClaimedPush[]).map(async (push) => {
    const results = await Promise.all(push.tokens.map((token) => sendPush(account.project_id, accessToken, token, push)));
    const outcome = results.includes("SENT") ? "SENT" : results.includes("FAILED") ? "RETRY" : "SKIPPED";
    const finished = await client.rpc("finish_push", {
      p_id: push.id,
      p_outcome: outcome,
      p_dead_tokens: push.tokens.filter((_, index) => results[index] === "DEAD_TOKEN"),
    });
    failOn(finished.error);
    return outcome;
  }));
  const count = (outcome: string) => outcomes.filter((it) => it === outcome).length;
  return json({ sent: count("SENT"), skipped: count("SKIPPED"), retrying: count("RETRY") });
}
