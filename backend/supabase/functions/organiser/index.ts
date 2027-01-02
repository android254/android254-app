import { eventColumns, type EventRow, eventsJson, instant, loadSessions, venueJson } from "../_shared/events.ts";
import { ApiError, invalid, json, notFound, readJson } from "../_shared/http.ts";
import { idempotencyKey, idempotent } from "../_shared/idempotency.ts";
import { copyPoster, deletePosters, removePoster, savePoster } from "../_shared/posters.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, type MemberContext, requireMember } from "../_shared/supabase.ts";
import { loadUpdates, updateJson, type UpdateRow } from "../_shared/updates.ts";

serveEndpoints("organiser", [
  { method: "GET", path: "/organiser/team", handler: listTeam },
  { method: "GET", path: "/organiser/venues", handler: listVenues },
  { method: "GET", path: "/organiser/events", handler: listManagedEvents },
  { method: "POST", path: "/organiser/events", handler: createEvent },
  { method: "GET", path: "/organiser/events/:eventId", handler: getManagedEvent },
  { method: "PUT", path: "/organiser/events/:eventId", handler: updateEvent },
  { method: "DELETE", path: "/organiser/events/:eventId", handler: removeEvent },
  { method: "POST", path: "/organiser/events/:eventId/publish", handler: publishEvent },
  { method: "POST", path: "/organiser/events/:eventId/cancel", handler: cancelEvent },
  { method: "POST", path: "/organiser/events/:eventId/announce", handler: announceEvent },
  { method: "GET", path: "/organiser/events/:eventId/updates", handler: listSentUpdates },
  { method: "POST", path: "/organiser/events/:eventId/updates", handler: sendUpdate },
  { method: "GET", path: "/organiser/events/:eventId/sessions", handler: listProgramme },
  { method: "POST", path: "/organiser/events/:eventId/sessions", handler: addSession },
  { method: "PUT", path: "/organiser/events/:eventId/sessions/:sessionId", handler: updateSession },
  { method: "DELETE", path: "/organiser/events/:eventId/sessions/:sessionId", handler: removeSession },
  { method: "POST", path: "/organiser/events/:eventId/sessions/:sessionId/place", handler: placeSession },
  { method: "POST", path: "/organiser/events/:eventId/breaks", handler: addBreak },
  { method: "PUT", path: "/organiser/events/:eventId/breaks/:breakId", handler: updateBreak },
  { method: "DELETE", path: "/organiser/events/:eventId/breaks/:breakId", handler: removeBreak },
  { method: "PUT", path: "/organiser/events/:eventId/sessions/:sessionId/times", handler: changeTimes },
  { method: "PUT", path: "/organiser/events/:eventId/on-now", handler: startSession },
  { method: "DELETE", path: "/organiser/events/:eventId/on-now", handler: followPlannedTimes },
  { method: "POST", path: "/organiser/events/:eventId/on-now/alert", handler: answerTimeAlert },
  { method: "PUT", path: "/organiser/events/:eventId/poster", handler: setPoster },
  { method: "DELETE", path: "/organiser/events/:eventId/poster", handler: clearPoster },
]);

const managedColumns = `${eventColumns}, created_by, announced_at`;

type ManagedRow = EventRow & { created_by: string | null; announced_at: string | null };

function failOnOrganiser(error: { code?: string; message: string; details?: string } | null) {
  switch (error?.code) {
    case undefined:
      return failOn(error);
    case "AN422":
      throw invalid(error?.details || null, error!.message);
    case "P0002":
      throw notFound(error!.message);
    case "23505":
      throw new ApiError("CONFLICT", error!.message);
    case "42501":
      throw new ApiError("FORBIDDEN", error!.message);
    default:
      throw new Error(error!.message);
  }
}

async function requireOrganiser(req: Request): Promise<MemberContext> {
  const context = await requireMember(req);
  const { data, error } = await context.client.rpc("is_organiser");
  failOn(error);
  if (data !== true) {
    throw new ApiError("FORBIDDEN", "Only organisers can do this.");
  }
  return context;
}

async function requireManager(req: Request, eventId: string): Promise<MemberContext> {
  const context = await requireOrganiser(req);
  const { data, error } = await context.client.rpc("manages_event", { p_event_id: eventId });
  failOn(error);
  if (data !== true) {
    throw notFound("No meetup of yours with that ID.");
  }
  return context;
}

async function managedJson({ client, memberId }: MemberContext, rows: ManagedRow[]) {
  const [events, run] = await Promise.all([eventsJson(client, rows, client, true), client.rpc("run_event_ids")]);
  failOn(run.error);
  const runIds = new Set<string>(run.data ?? []);
  return events.map((event, index) => ({
    ...event,
    createdByMe: rows[index].created_by === memberId,
    canRun: runIds.has(rows[index].id),
    announcedAt: rows[index].announced_at === null ? null : new Date(rows[index].announced_at!).toISOString(),
  }));
}

async function loadManaged(context: MemberContext, eventId: string) {
  const { data, error } = await context.client.from("events").select(managedColumns).eq("id", eventId).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No meetup of yours with that ID.");
  }
  return (await managedJson(context, [data as unknown as ManagedRow]))[0];
}

const list = (value: unknown) => (Array.isArray(value) ? value.filter((it) => typeof it === "string") : []);

async function eventBody(req: Request) {
  const body = await readJson(req);
  return {
    event: { ...body, topicIds: list(body.topicIds), organiserIds: list(body.organiserIds) },
    copiedFrom: typeof body.copiedFromEventId === "string" ? body.copiedFromEventId : null,
  };
}

async function listTeam(req: Request) {
  const { client } = await requireOrganiser(req);
  const { data, error } = await client.rpc("organiser_team");
  failOnOrganiser(error);
  const rows = (data ?? []) as { id: string; display_name: string; github_handle: string; avatar_url: string | null }[];
  return json({
    items: rows.map((row) => ({
      id: row.id,
      displayName: row.display_name,
      githubHandle: row.github_handle,
      avatarUrl: row.avatar_url,
    })),
  });
}

async function listVenues(req: Request) {
  const { client } = await requireOrganiser(req);
  const { data, error } = await client.rpc("organiser_venues");
  failOn(error);
  const rows = (data ?? []) as {
    id: string;
    name: string;
    address: string;
    directions: string | null;
    wifi_network: string | null;
    wifi_password: string | null;
    map_url: string | null;
  }[];
  return json({
    items: rows.map(({ wifi_network: network, wifi_password: password, ...venue }) =>
      venueJson(venue, network && password ? { network, password } : null)
    ),
  });
}

async function listManagedEvents(req: Request) {
  const context = await requireOrganiser(req);
  const ids = await context.client.rpc("managed_event_ids");
  failOn(ids.error);
  if (ids.data.length === 0) {
    return json({ items: [] });
  }
  const { data, error } = await context.client
    .from("events")
    .select(managedColumns)
    .in("id", ids.data)
    .order("starts_at", { ascending: false })
    .order("id")
    .limit(200);
  failOn(error);
  return json({ items: await managedJson(context, (data ?? []) as unknown as ManagedRow[]) });
}

async function getManagedEvent(req: Request, { eventId }: Params) {
  return json(await loadManaged(await requireManager(req, eventId), eventId));
}

async function createEvent(req: Request) {
  const context = await requireOrganiser(req);
  return idempotent(req, context, async () => {
    const { event, copiedFrom } = await eventBody(req);
    const { data, error } = await context.client.rpc("save_event", { p_event_id: null, p_event: event });
    failOnOrganiser(error);
    if (copiedFrom) {
      const { data: mayCopy, error: copyError } = await context.client.rpc("manages_event", { p_event_id: copiedFrom });
      failOn(copyError);
      if (mayCopy === true) {
        await copyPoster(copiedFrom, data);
      }
    }
    return json(await loadManaged(context, data), 201);
  });
}

async function updateEvent(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { event } = await eventBody(req);
  const { error } = await context.client.rpc("save_event", { p_event_id: eventId, p_event: event });
  failOnOrganiser(error);
  return json(await loadManaged(context, eventId));
}

async function removeEvent(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("remove_event", { p_event_id: eventId });
  failOnOrganiser(error);
  await deletePosters(eventId);
  return new Response(null, { status: 204 });
}

async function publishEvent(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("publish_event", { p_event_id: eventId });
  failOnOrganiser(error);
  return json(await loadManaged(context, eventId));
}

async function cancelEvent(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("cancel_event", { p_event_id: eventId });
  failOnOrganiser(error);
  return json(await loadManaged(context, eventId));
}

async function announceEvent(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { data, error } = await context.client.rpc("announce_event", { p_event_id: eventId });
  failOnOrganiser(error);
  return json({ event: await loadManaged(context, eventId), notifiedCount: data });
}

async function listSentUpdates(req: Request, { eventId }: Params) {
  const { client } = await requireManager(req, eventId);
  const [items, audience] = await Promise.all([
    loadUpdates(client, eventId),
    client.rpc("event_audience_count", { p_event_id: eventId }),
  ]);
  failOn(audience.error);
  return json({ items, audienceCount: audience.data ?? 0 });
}

async function sendUpdate(req: Request, { eventId }: Params) {
  const { client } = await requireManager(req, eventId);
  const { text } = await readJson(req);
  const { data, error } = await client.rpc("send_event_update", {
    p_event_id: eventId,
    p_body: typeof text === "string" ? text : null,
    p_request_key: idempotencyKey(req),
  });
  failOnOrganiser(error);
  const row = (data as (UpdateRow & { notified_count: number })[])[0];
  return json({ update: updateJson(row), notifiedCount: row.notified_count }, 201);
}

async function programmeJson({ client }: MemberContext, eventId: string, status = 200) {
  return json({ items: await loadSessions(client, eventId) }, status);
}

async function listProgramme(req: Request, { eventId }: Params) {
  return programmeJson(await requireManager(req, eventId), eventId);
}

async function addSession(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  return idempotent(req, context, async () => {
    const { error } = await context.client.rpc("save_session", {
      p_event_id: eventId,
      p_session_id: null,
      p_session: await readJson(req),
    });
    failOnOrganiser(error);
    return programmeJson(context, eventId, 201);
  });
}

async function updateSession(req: Request, { eventId, sessionId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("save_session", {
    p_event_id: eventId,
    p_session_id: sessionId,
    p_session: await readJson(req),
  });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

async function removeSession(req: Request, { eventId, sessionId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("remove_session", { p_event_id: eventId, p_session_id: sessionId });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

async function placeSession(req: Request, { eventId, sessionId }: Params) {
  const context = await requireManager(req, eventId);
  const { before, after } = await readJson(req);
  const other = before ?? after;
  if (typeof other !== "string") {
    throw invalid("before", "Say which session it goes before or after.");
  }
  const { error } = await context.client.rpc("place_session", {
    p_event_id: eventId,
    p_session_id: sessionId,
    p_other_id: other,
    p_before: other === before,
  });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

async function readBreak(req: Request) {
  const { title, minutes, after } = await readJson(req);
  return {
    fields: {
      p_title: typeof title === "string" ? title : null,
      p_minutes: Number.isInteger(minutes) && Math.abs(minutes as number) < 1_000 ? minutes : null,
    },
    after: typeof after === "string" ? after : null,
  };
}

async function addBreak(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  return idempotent(req, context, async () => {
    const { fields, after } = await readBreak(req);
    const { error } = await context.client.rpc("add_break", { p_event_id: eventId, p_after_id: after, ...fields });
    failOnOrganiser(error);
    return programmeJson(context, eventId, 201);
  });
}

async function updateBreak(req: Request, { eventId, breakId }: Params) {
  const context = await requireManager(req, eventId);
  const { fields } = await readBreak(req);
  const { error } = await context.client.rpc("update_break", { p_event_id: eventId, p_break_id: breakId, ...fields });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

async function removeBreak(req: Request, { eventId, breakId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("remove_break", { p_event_id: eventId, p_break_id: breakId });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

type Times = { endsAt: string; items: { id: string; startsAt: string; endsAt: string }[] };

function timesJson({ endsAt, items }: Times) {
  return json({
    endsAt: instant(endsAt),
    items: items.map((it) => ({ id: it.id, startsAt: instant(it.startsAt), endsAt: instant(it.endsAt) })),
  });
}

async function startSession(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { sessionId, moveTimes, preview } = await readJson(req);
  if (typeof sessionId !== "string") {
    throw invalid("sessionId", "Say which session is on now.");
  }
  const { data, error } = await context.client.rpc("start_session", {
    p_event_id: eventId,
    p_session_id: sessionId,
    p_move: moveTimes === true,
    p_preview: preview === true,
  });
  failOnOrganiser(error);
  return preview === true ? timesJson(data as Times) : programmeJson(context, eventId);
}

function readTime(value: unknown, field: string): string {
  if (typeof value !== "string" || Number.isNaN(Date.parse(value))) {
    throw invalid(field, "Use a valid time.");
  }
  return new Date(value).toISOString();
}

async function changeTimes(req: Request, { eventId, sessionId }: Params) {
  const context = await requireManager(req, eventId);
  const { startsAt, endsAt, previousStartsAt, previousEndsAt, moveLater, preview } = await readJson(req);
  const { data, error } = await context.client.rpc("change_session_times", {
    p_event_id: eventId,
    p_session_id: sessionId,
    p_was_starts: readTime(previousStartsAt, "previousStartsAt"),
    p_was_ends: readTime(previousEndsAt, "previousEndsAt"),
    p_starts: readTime(startsAt, "startsAt"),
    p_ends: readTime(endsAt, "endsAt"),
    p_move_later: moveLater !== false,
    p_preview: preview === true,
  });
  failOnOrganiser(error);
  return preview === true ? timesJson(data as Times) : programmeJson(context, eventId);
}

async function answerTimeAlert(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { alertId, addMinutes } = await readJson(req);
  if (typeof alertId !== "string") {
    throw invalid("alertId", "Say which alert this answers.");
  }
  if (addMinutes !== undefined && addMinutes !== null && !Number.isInteger(addMinutes)) {
    throw invalid("addMinutes", "Add 5 or 10 minutes.");
  }
  const { error } = await context.client.rpc("answer_time_alert", {
    p_event_id: eventId,
    p_alert: alertId,
    p_add_minutes: addMinutes ?? null,
  });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

async function followPlannedTimes(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  const { error } = await context.client.rpc("follow_planned_times", { p_event_id: eventId });
  failOnOrganiser(error);
  return programmeJson(context, eventId);
}

async function setPoster(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  await savePoster(eventId, req);
  return json(await loadManaged(context, eventId));
}

async function clearPoster(req: Request, { eventId }: Params) {
  const context = await requireManager(req, eventId);
  await removePoster(eventId);
  return json(await loadManaged(context, eventId));
}
