import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { ApiError, invalid, notFound } from "./http.ts";
import { failOn } from "./supabase.ts";

const uuid = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const maxSessions = 100;

export function failOnRating(error: { code?: string; message: string; details?: string } | null) {
  switch (error?.code) {
    case "AN403":
      throw new ApiError("FORBIDDEN", error!.message);
    case "AN422":
      throw invalid(error!.details || null, error!.message);
    case "P0002":
      throw notFound(error!.message);
    case "23505":
      throw new ApiError("CONFLICT", error!.message);
    default:
      if (error) {
        throw new Error(error.message);
      }
  }
}

export async function eventOfSession(client: SupabaseClient, sessionId: string): Promise<string> {
  const { data, error } = await client.from("sessions").select("event_id").eq("id", sessionId).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No session with that ID.");
  }
  return data.event_id;
}

export async function loadMyRatings(client: SupabaseClient, eventId: string) {
  const { data, error } = await client.rpc("my_ratings", { p_event_id: eventId });
  failOnRating(error);
  return data;
}

export async function loadMeetupToRate(client: SupabaseClient) {
  const { data, error } = await client.rpc("meetup_to_rate");
  failOnRating(error);
  return data;
}

function readStars(value: unknown): number {
  if (typeof value !== "number" || !Number.isInteger(value) || value < 1 || value > 5) {
    throw invalid("stars", "Pick 1 to 5 stars.");
  }
  return value;
}

function readComment(value: unknown): string | null {
  if (value !== undefined && value !== null && typeof value !== "string") {
    throw invalid("comment", "The comment must be text.");
  }
  return value ?? null;
}

function readSessions(value: unknown) {
  if (value === undefined || value === null) {
    return [];
  }
  if (!Array.isArray(value) || value.length > maxSessions) {
    throw invalid("sessions", "Send a list of talk ratings.");
  }
  const sessions = value.map((it) => {
    if (typeof it?.sessionId !== "string") {
      throw invalid("sessions", "Each rating needs a sessionId.");
    }
    return { sessionId: it.sessionId, stars: readStars(it.stars), comment: readComment(it.comment) };
  });
  if (new Set(sessions.map((it) => it.sessionId)).size !== sessions.length) {
    throw invalid("sessions", "Rate each talk once.");
  }
  return sessions;
}

export async function saveRatings(client: SupabaseClient, eventId: string, body: Record<string, unknown>) {
  const { stars = null, firstMeetup = null } = body;
  if (firstMeetup !== null && typeof firstMeetup !== "boolean") {
    throw invalid("firstMeetup", "Use true, false or null.");
  }
  const { error } = await client.rpc("save_ratings", {
    p_event_id: eventId,
    p_stars: stars === null ? null : readStars(stars),
    p_comment: readComment(body.comment),
    p_first_meetup: firstMeetup,
    p_sessions: readSessions(body.sessions),
  });
  failOnRating(error);
  return loadMyRatings(client, eventId);
}

export async function loadFeedback(client: SupabaseClient, eventId: string, sessionId: string | null) {
  const { data, error } = await client.rpc("feedback", { p_event_id: eventId, p_session_id: sessionId });
  failOnRating(error);
  return data;
}

export async function screenComment(client: SupabaseClient, sessionId: string, commentId: string, status: unknown) {
  if (!uuid.test(commentId)) {
    throw notFound("No comment with that ID.");
  }
  const { error } = await client.rpc("screen_comment", {
    p_session_id: sessionId,
    p_comment_id: commentId,
    p_status: typeof status === "string" ? status : "",
  });
  failOnRating(error);
}
