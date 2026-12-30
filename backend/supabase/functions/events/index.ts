import { eventExists, failOnRsvp, loadEvent, loadMyRsvp, loadSessions } from "../_shared/events.ts";
import { json, notFound, readJson } from "../_shared/http.ts";
import { idempotencyKey, idempotent } from "../_shared/idempotency.ts";
import { readPage } from "../_shared/paging.ts";
import { loadMe } from "../_shared/people.ts";
import { loadFeedback, loadMyRatings, saveRatings } from "../_shared/ratings.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { callerClient, type MemberContext, publicClient, requireMember } from "../_shared/supabase.ts";
import { checkIn, loadCheckInSummary, loadMyTicket, loadRecentCheckIns, undoLastCheckIn } from "../_shared/tickets.ts";
import { loadUpdates } from "../_shared/updates.ts";

const maxCheckInsPage = 100;

serveEndpoints("events", [
  { method: "GET", path: "/events/:eventId", handler: getEvent },
  { method: "GET", path: "/events/:eventId/sessions", handler: listEventSessions },
  { method: "GET", path: "/events/:eventId/updates", handler: listUpdates },
  { method: "GET", path: "/events/:eventId/rsvp", handler: getMyRsvp },
  { method: "POST", path: "/events/:eventId/rsvp", handler: rsvpToEvent },
  { method: "DELETE", path: "/events/:eventId/rsvp", handler: cancelMyRsvp },
  { method: "GET", path: "/events/:eventId/ticket", handler: getMyTicket },
  { method: "POST", path: "/events/:eventId/check-ins", handler: checkInAttendee },
  { method: "POST", path: "/events/:eventId/check-ins/undo", handler: undoCheckIn },
  { method: "GET", path: "/events/:eventId/check-ins/recent", handler: listRecentCheckIns },
  { method: "GET", path: "/events/:eventId/check-in-summary", handler: getCheckInSummary },
  { method: "GET", path: "/events/:eventId/rating", handler: getMyRatings },
  { method: "PUT", path: "/events/:eventId/rating", handler: rateEvent },
  { method: "GET", path: "/events/:eventId/feedback", handler: getEventFeedback },
]);

async function signedInMember(req: Request): Promise<MemberContext> {
  const context = await requireMember(req);
  await loadMe(context.client, context.memberId);
  return context;
}

async function getEvent(req: Request, { eventId }: Params) {
  return json(await loadEvent(publicClient(), eventId, callerClient(req)));
}

async function listEventSessions(_req: Request, { eventId }: Params) {
  const client = publicClient();
  if (!(await eventExists(client, eventId))) {
    throw notFound("No event with that ID.");
  }
  return json({ items: await loadSessions(client, eventId) });
}

async function listUpdates(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  if (!(await eventExists(client, eventId))) {
    throw notFound("No event with that ID.");
  }
  return json({ items: await loadUpdates(client, eventId) });
}

async function getMyRsvp(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await loadMyRsvp(client, eventId));
}

async function rsvpToEvent(req: Request, { eventId }: Params) {
  const context = await signedInMember(req);
  return idempotent(req, context, async () => {
    const { error } = await context.client.rpc("rsvp_to_event", { p_event_id: eventId });
    failOnRsvp(error);
    return json(await loadMyRsvp(context.client, eventId));
  });
}

async function cancelMyRsvp(req: Request, { eventId }: Params) {
  const context = await signedInMember(req);
  return idempotent(req, context, async () => {
    const { error } = await context.client.rpc("cancel_rsvp", { p_event_id: eventId });
    failOnRsvp(error);
    return json(await loadMyRsvp(context.client, eventId));
  });
}

async function getMyTicket(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await loadMyTicket(client, eventId));
}

async function checkInAttendee(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await checkIn(client, eventId, await readJson(req), idempotencyKey(req)));
}

async function undoCheckIn(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await undoLastCheckIn(client, eventId, idempotencyKey(req)));
}

async function listRecentCheckIns(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  const page = readPage(new URL(req.url).searchParams, maxCheckInsPage);
  return json(await loadRecentCheckIns(client, eventId, page));
}

async function getCheckInSummary(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await loadCheckInSummary(client, eventId));
}

async function getMyRatings(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await loadMyRatings(client, eventId));
}

async function rateEvent(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await saveRatings(client, eventId, await readJson(req)));
}

async function getEventFeedback(req: Request, { eventId }: Params) {
  const { client } = await signedInMember(req);
  return json(await loadFeedback(client, eventId, null));
}
