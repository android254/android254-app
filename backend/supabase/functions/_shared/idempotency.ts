import { invalid, json } from "./http.ts";
import { failOn, type MemberContext } from "./supabase.ts";

export function idempotencyKey(req: Request): string | null {
  const key = req.headers.get("Idempotency-Key")?.trim() ?? "";
  if (key.length > 200) {
    throw invalid(null, "The Idempotency-Key header is too long.");
  }
  return key.length === 0 ? null : key;
}

export async function idempotent(
  req: Request,
  { client, memberId }: MemberContext,
  write: () => Promise<Response>,
): Promise<Response> {
  const key = idempotencyKey(req);
  if (key === null) {
    return write();
  }
  const stored = await client
    .from("idempotency_keys")
    .select("status, response")
    .eq("member_id", memberId)
    .eq("key", key)
    .maybeSingle();
  failOn(stored.error);
  if (stored.data) {
    return json(stored.data.response, stored.data.status);
  }
  const response = await write();
  const body = await response.clone().json();
  const saved = await client
    .from("idempotency_keys")
    .insert({ member_id: memberId, key, status: response.status, response: body });
  if (saved.error && saved.error.code !== "23505") {
    failOn(saved.error);
  }
  return response;
}
