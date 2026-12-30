import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { failOnRsvp } from "./events.ts";
import { ApiError, invalid, notFound } from "./http.ts";
import { nextCursor, type Page } from "./paging.ts";

type TicketRow = {
  id: string;
  event_id: string;
  attendee_name: string;
  entry_type: string;
  hall: string | null;
  qr_payload: string;
  short_code: string;
  checked_in_at: string | null;
};

type SummaryRow = { event_id: string; checked_in: number; capacity: number | null };

function failAtDoor(error: { code?: string; message: string } | null) {
  switch (error?.code) {
    case "42501":
      throw new ApiError("FORBIDDEN", error!.message);
    case "P0002":
      throw notFound(error!.message);
    case "22023":
      throw invalid("value", error!.message);
    case "23505":
      throw new ApiError("CONFLICT", error!.message);
    default:
      if (error) {
        throw new Error(error.message);
      }
  }
}

export async function loadMyTicket(client: SupabaseClient, eventId: string) {
  const { data, error } = await client.rpc("my_ticket", { p_event_id: eventId });
  failOnRsvp(error);
  const row = (data as TicketRow[])[0];
  return {
    id: row.id,
    eventId: row.event_id,
    attendeeName: row.attendee_name,
    entryType: row.entry_type,
    hall: row.hall,
    floor: null,
    qrPayload: row.qr_payload,
    shortCode: row.short_code,
    checkedInAt: row.checked_in_at,
  };
}

export async function checkIn(client: SupabaseClient, eventId: string, code: Record<string, unknown>, key: string | null) {
  const { data, error } = await client.rpc("check_in", {
    p_event_id: eventId,
    p_type: typeof code.type === "string" ? code.type : "",
    p_value: typeof code.value === "string" ? code.value : "",
    p_key: key,
  });
  failAtDoor(error);
  return data;
}

export async function undoLastCheckIn(client: SupabaseClient, eventId: string, key: string | null) {
  const { data, error } = await client.rpc("undo_last_check_in", { p_event_id: eventId, p_key: key });
  failAtDoor(error);
  return data;
}

export async function loadCheckInSummary(client: SupabaseClient, eventId: string) {
  const { data, error } = await client.rpc("check_in_summary", { p_event_id: eventId });
  failAtDoor(error);
  const row = (data as SummaryRow[])[0];
  return { eventId: row.event_id, checkedIn: row.checked_in, capacity: row.capacity };
}

export async function loadRecentCheckIns(client: SupabaseClient, eventId: string, page: Page) {
  const { data, error } = await client.rpc("recent_check_ins", {
    p_event_id: eventId,
    p_limit: page.limit + 1,
    p_offset: page.offset,
  });
  failAtDoor(error);
  const rows = (data ?? []) as unknown[];
  return { items: rows.slice(0, page.limit), nextCursor: nextCursor(page, rows.length) };
}
