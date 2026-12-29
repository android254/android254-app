import { calendarText } from "../_shared/icalendar.ts";
import { serveEndpoints } from "../_shared/router.ts";
import { failOn, publicClient } from "../_shared/supabase.ts";

serveEndpoints("calendar", [{ method: "GET", path: "/calendar/meetups.ics", handler: getMeetupCalendar }]);

type MeetupRow = {
  id: string;
  title: string;
  description: string;
  starts_at: string;
  ends_at: string;
  updated_at: string;
  status: string;
  join_url: string | null;
  venue: { name: string; address: string } | null;
};

async function getMeetupCalendar() {
  const { data, error } = await publicClient()
    .from("events")
    .select("id, title, description, starts_at, ends_at, updated_at, status, join_url, venue:venues(name, address)")
    .order("starts_at", { ascending: false })
    .limit(200);
  failOn(error);
  const rows = (data ?? []) as unknown as MeetupRow[];
  const text = calendarText(
    "Android254 meetups",
    rows.map((row) => ({
      id: row.id,
      title: row.title,
      description: row.description,
      startsAt: row.starts_at,
      endsAt: row.ends_at,
      updatedAt: row.updated_at,
      location: row.venue ? `${row.venue.name}, ${row.venue.address}` : "Online",
      url: row.join_url,
      isCancelled: row.status === "CANCELLED",
    })),
  );
  return new Response(text, {
    headers: { "Content-Type": "text/calendar; charset=utf-8", "Cache-Control": "public, max-age=300" },
  });
}
