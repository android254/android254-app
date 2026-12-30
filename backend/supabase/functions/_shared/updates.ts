import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { failOn } from "./supabase.ts";

export type UpdateRow = { id: string; body: string; created_at: string };

export function updateJson(row: UpdateRow) {
  return { id: row.id, text: row.body, sentAt: new Date(row.created_at).toISOString() };
}

export async function loadUpdates(client: SupabaseClient, eventId: string) {
  const { data, error } = await client.rpc("my_event_updates", { p_event_id: eventId });
  failOn(error);
  return ((data ?? []) as UpdateRow[]).map(updateJson);
}
