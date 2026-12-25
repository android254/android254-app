import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { ApiError, invalid, notFound } from "./http.ts";
import { loadMembers } from "./people.ts";
import { failOn } from "./supabase.ts";

const validationErrorCode = "AN422";
const uuidPattern = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

export const isMemberId = (value: string) => uuidPattern.test(value);

export function toConnection(row: { member: unknown; connectedAt: string }) {
  return { member: row.member, connectedAt: new Date(row.connectedAt).toISOString() };
}

export function toConnectionRequest(row: { member: unknown; note: string | null; sentAt: string; sharedTopics: string[] }) {
  return {
    member: row.member,
    note: row.note,
    sentAt: new Date(row.sentAt).toISOString(),
    sharedTopics: row.sharedTopics,
  };
}

export function toConnectionState(state: {
  connectedAt: string | null;
  sentAt: string | null;
  request: ReturnType<typeof toConnectionRequest> | null;
}) {
  if (state.connectedAt !== null) {
    return { type: "CONNECTED", since: new Date(state.connectedAt).toISOString() };
  }
  if (state.request !== null) {
    return { type: "REQUEST_RECEIVED", request: state.request };
  }
  if (state.sentAt !== null) {
    return { type: "REQUEST_SENT", sentAt: new Date(state.sentAt).toISOString() };
  }
  return { type: "NOT_CONNECTED" };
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

export async function loadConnectionState(client: SupabaseClient, viewerId: string, otherId: string) {
  const first = viewerId < otherId ? viewerId : otherId;
  const second = viewerId < otherId ? otherId : viewerId;
  const { data, error } = await client
    .from("connections")
    .select("connected_at")
    .eq("member_a", first)
    .eq("member_b", second)
    .maybeSingle();
  failOn(error);
  const { data: requests, error: requestError } = await client
    .from("connection_requests")
    .select("requester_id, recipient_id, note, status, created_at")
    .or(
      `and(requester_id.eq.${viewerId},recipient_id.eq.${otherId}),and(requester_id.eq.${otherId},recipient_id.eq.${viewerId})`,
    );
  failOn(requestError);
  const sent = (requests ?? []).find((row) => row.requester_id === viewerId);
  const received = (requests ?? []).find((row) => row.requester_id === otherId && row.status === "PENDING");
  return toConnectionState({
    connectedAt: data?.connected_at ?? null,
    sentAt: sent?.created_at ?? null,
    request: received ? await loadConnectionRequest(client, viewerId, otherId, received.note, received.created_at) : null,
  });
}

async function loadConnectionRequest(
  client: SupabaseClient,
  viewerId: string,
  requesterId: string,
  note: string | null,
  sentAt: string,
) {
  const [member] = await loadMembers(client, [requesterId]);
  const { data, error } = await client
    .from("member_topics")
    .select("member_id, topic_id, topics(name)")
    .in("member_id", [viewerId, requesterId]);
  failOn(error);
  const rows = data ?? [];
  const viewerTopics = new Set(rows.filter((row) => row.member_id === viewerId).map((row) => row.topic_id));
  const sharedTopics = rows
    .flatMap((row) => {
      const topic = row.topics as unknown as { name: string } | null;
      return row.member_id === requesterId && viewerTopics.has(row.topic_id) && topic ? [topic.name] : [];
    })
    .sort();
  return toConnectionRequest({ member, note, sentAt, sharedTopics });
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
