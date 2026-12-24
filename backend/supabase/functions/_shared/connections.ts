import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { ApiError, invalid, notFound } from "./http.ts";
import { failOn } from "./supabase.ts";

const validationErrorCode = "AN422";
const uuidPattern = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

export const isMemberId = (value: string) => uuidPattern.test(value);

export function toConnection(row: { member: unknown; connectedAt: string }) {
  return { member: row.member, connectedAt: new Date(row.connectedAt).toISOString() };
}

export function toConnectionState(connectedAt: string | null) {
  return connectedAt === null
    ? { type: "NOT_CONNECTED" }
    : { type: "CONNECTED", since: new Date(connectedAt).toISOString() };
}

export function failOnConnection(error: { code?: string; message: string; details?: string } | null) {
  if (!error) {
    return;
  }
  switch (error.code) {
    case validationErrorCode:
      throw invalid(error.details ?? null, error.message);
    case "P0002":
      throw notFound(error.message);
    case "23505":
      throw new ApiError("CONFLICT", error.message);
    case "42501":
      throw new ApiError("UNAUTHORIZED", "Guests cannot do this. Sign in with GitHub.");
    default:
      throw new Error(error.message);
  }
}

export async function loadMemberSummaries(client: SupabaseClient, ids: string[]) {
  if (ids.length === 0) {
    return new Map<string, { id: string; displayName: string; githubHandle: string; avatarUrl: string | null }>();
  }
  const { data, error } = await client.from("members").select("id, display_name, github_handle, avatar_url").in("id", ids);
  failOn(error);
  return new Map(
    (data ?? []).map((row) => [
      row.id as string,
      { id: row.id, displayName: row.display_name, githubHandle: row.github_handle, avatarUrl: row.avatar_url },
    ]),
  );
}
