import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { type DescriptionFormat, readableDescriptions } from "./descriptions.ts";
import { ApiError, invalid, notFound } from "./http.ts";
import { topicColumns, topicJson, type TopicRow } from "./people.ts";
import { failOn } from "./supabase.ts";

const sponsorColumns = "id, name, logo_url, website_url, description";

export const eventColumns =
  "id, chapter_id, title, description, description_format, starts_at, ends_at, doors_open_at, location_type, join_url, " +
  "capacity, status, cover_image_url, venue:venues(id, name, address, directions, map_url), " +
  `event_sponsors(role, sponsor:sponsors(${sponsorColumns})), event_topics(topic:topics(${topicColumns}))`;

export const sessionColumns =
  "id, event_id, title, description, format, starts_at, ends_at, stage, room, poll_open, " +
  `poll_sponsor:sponsors(${sponsorColumns}), ` +
  "session_speakers(position, speaker:speakers(id, name, headline, company, avatar_url, bio, member_id))";

type SponsorRow = { id: string; name: string; logo_url: string; website_url: string | null; description: string | null };

type VenueRow = {
  id: string;
  name: string;
  address: string;
  directions: string | null;
  map_url: string | null;
};

type Wifi = { network: string; password: string };

export type EventRow = {
  id: string;
  chapter_id: string;
  title: string;
  description: string;
  description_format: DescriptionFormat;
  starts_at: string;
  ends_at: string;
  doors_open_at: string;
  location_type: "IN_PERSON" | "ONLINE";
  join_url: string | null;
  capacity: number | null;
  status: string;
  cover_image_url: string | null;
  venue: VenueRow | null;
  event_sponsors: { role: string; sponsor: SponsorRow }[];
  event_topics: { topic: TopicRow | null }[];
};

type SpeakerRow = {
  id: string;
  name: string;
  headline: string | null;
  company: string | null;
  avatar_url: string | null;
  bio: string | null;
  member_id: string | null;
};

type SessionRow = {
  id: string;
  event_id: string;
  title: string;
  description: string;
  format: string;
  starts_at: string;
  ends_at: string;
  stage: "UPCOMING" | "LIVE" | "ENDED" | null;
  room: string | null;
  poll_open: boolean | null;
  poll_sponsor: SponsorRow | null;
  session_speakers: { position: number; speaker: SpeakerRow }[];
};

type OrganiserRow = { event_id: string; id: string; display_name: string; github_handle: string; avatar_url: string | null };

type Counts = { going_count: number; session_count: number };

export const instant = (value: string) => new Date(value).toISOString().replace(/\.\d{3}Z$/, "Z");

function sponsorJson(row: SponsorRow) {
  return {
    id: row.id,
    name: row.name,
    logoUrl: row.logo_url,
    websiteUrl: row.website_url,
    description: row.description,
  };
}

export function venueJson(venue: VenueRow, wifi: Wifi | null) {
  return {
    id: venue.id,
    name: venue.name,
    address: venue.address,
    directions: venue.directions,
    wifi,
    mapUrl: venue.map_url,
  };
}

function locationJson(row: EventRow, wifi: Wifi | null) {
  if (row.location_type === "ONLINE" || !row.venue) {
    return { type: "ONLINE", joinUrl: row.join_url };
  }
  return { type: "IN_PERSON", venue: venueJson(row.venue, wifi) };
}

function eventJson(
  row: EventRow,
  description: string,
  counts: Counts | undefined,
  organisers: OrganiserRow[],
  wifi: Wifi | null,
) {
  return {
    id: row.id,
    chapterId: row.chapter_id,
    title: row.title,
    description,
    descriptionFormat: row.description_format,
    startsAt: instant(row.starts_at),
    endsAt: instant(row.ends_at),
    doorsOpenAt: instant(row.doors_open_at),
    location: locationJson(row, wifi),
    capacity: row.capacity,
    goingCount: counts?.going_count ?? 0,
    sessionCount: counts?.session_count ?? 0,
    status: row.status,
    sponsors: [...row.event_sponsors]
      .sort((a, b) => a.sponsor.name.localeCompare(b.sponsor.name))
      .map((it) => ({ sponsor: sponsorJson(it.sponsor), role: it.role })),
    coverImageUrl: row.cover_image_url,
    topics: row.event_topics
      .flatMap(({ topic }) => (topic ? [topicJson(topic)] : []))
      .sort((a, b) => a.name.localeCompare(b.name)),
    organisers: organisers.map((it) => ({
      id: it.id,
      displayName: it.display_name,
      githubHandle: it.github_handle,
      avatarUrl: it.avatar_url,
    })),
  };
}

function sessionJson(row: SessionRow) {
  return {
    id: row.id,
    eventId: row.event_id,
    title: row.title,
    description: row.description,
    format: row.format,
    startsAt: instant(row.starts_at),
    endsAt: instant(row.ends_at),
    stage: row.stage,
    speakers: [...row.session_speakers]
      .sort((a, b) => a.position - b.position)
      .map(({ speaker }) => ({
        id: speaker.id,
        name: speaker.name,
        headline: speaker.headline,
        company: speaker.company,
        avatarUrl: speaker.avatar_url,
        bio: speaker.bio,
        memberId: speaker.member_id,
      })),
    room: row.room,
    poll: row.poll_open === null ? null : { sponsor: row.poll_sponsor ? sponsorJson(row.poll_sponsor) : null, isOpen: row.poll_open },
  };
}

// The database only gives Wi-Fi to people who are going, and to organisers. An expired token is refused, so the app
// refreshes it instead of showing the event without its Wi-Fi.
async function loadWifi(caller: SupabaseClient | null, ids: { p_event_ids: string[] }) {
  if (!caller) {
    return new Map<string, Wifi>();
  }
  const { data, error, status } = await caller.rpc("my_event_wifi", ids);
  if (status === 401) {
    throw new ApiError("UNAUTHORIZED", "The session is not valid.");
  }
  failOn(error);
  const rows = (data ?? []) as ({ event_id: string } & Wifi)[];
  return new Map(rows.map(({ event_id, network, password }) => [event_id, { network, password }]));
}

export async function eventsJson(
  client: SupabaseClient,
  rows: EventRow[],
  caller: SupabaseClient | null,
  forEditing = false,
) {
  if (rows.length === 0) {
    return [];
  }
  const ids = { p_event_ids: rows.map((row) => row.id) };
  const [counted, organised, wifi, descriptions] = await Promise.all([
    client.rpc("event_counts", ids),
    client.rpc("event_organiser_summaries", ids),
    loadWifi(caller, ids),
    readableDescriptions(caller ?? client, rows, forEditing),
  ]);
  failOn(counted.error);
  failOn(organised.error);
  const counts = new Map(((counted.data ?? []) as ({ event_id: string } & Counts)[]).map((it) => [it.event_id, it]));
  const organisers = (organised.data ?? []) as OrganiserRow[];
  return rows.map((row) =>
    eventJson(
      row,
      descriptions.get(row.id) ?? row.description,
      counts.get(row.id),
      organisers.filter((it) => it.event_id === row.id),
      wifi.get(row.id) ?? null,
    )
  );
}

export async function loadEvent(client: SupabaseClient, id: string, caller: SupabaseClient | null) {
  const { data, error } = await client.from("events").select(eventColumns).eq("id", id).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No event with that ID.");
  }
  return (await eventsJson(client, [data as unknown as EventRow], caller))[0];
}

export async function eventExists(client: SupabaseClient, id: string): Promise<boolean> {
  const { data, error } = await client.from("events").select("id").eq("id", id).maybeSingle();
  failOn(error);
  return data !== null;
}

export async function loadSessions(client: SupabaseClient, eventId: string) {
  const { data, error } = await client
    .from("sessions")
    .select(sessionColumns)
    .eq("event_id", eventId)
    .order("starts_at")
    .order("id");
  failOn(error);
  return ((data ?? []) as unknown as SessionRow[]).map(sessionJson);
}

export async function loadSession(client: SupabaseClient, id: string) {
  const { data, error } = await client.from("sessions").select(sessionColumns).eq("id", id).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No session with that ID.");
  }
  return sessionJson(data as unknown as SessionRow);
}

type RsvpRow = { event_id: string; status: string; waitlist_position: number | null; updated_at: string };

function rsvpStatusJson(row: RsvpRow) {
  return row.status === "WAITLISTED" ? { type: "WAITLISTED", position: row.waitlist_position ?? 1 } : { type: row.status };
}

export async function loadMyRsvp(client: SupabaseClient, eventId: string) {
  const { data, error } = await client.rpc("my_rsvp", { p_event_id: eventId });
  failOnRsvp(error);
  const row = ((data ?? []) as RsvpRow[])[0];
  return { eventId: row.event_id, status: rsvpStatusJson(row), updatedAt: instant(row.updated_at) };
}

export function failOnRsvp(error: { code?: string; message: string } | null) {
  if (!error) {
    return;
  }
  switch (error.code) {
    case "P0002":
      throw notFound(error.message);
    case "22023":
      throw invalid(null, error.message);
    case "23505":
      throw new ApiError("CONFLICT", error.message);
    case "42501":
      throw new ApiError("UNAUTHORIZED", "Guests cannot do this. Sign in with GitHub.");
    default:
      throw new Error(error.message);
  }
}
