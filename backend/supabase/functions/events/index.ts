import { eventExists, failOnRsvp, loadEvent, loadMyRsvp, loadSessions } from "../_shared/events.ts";
import { json, notFound } from "../_shared/http.ts";
import { idempotent } from "../_shared/idempotency.ts";
import { loadMe } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { type MemberContext, publicClient, requireMember } from "../_shared/supabase.ts";

serveEndpoints("events", [
  { method: "GET", path: "/events/:eventId", handler: getEvent },
  { method: "GET", path: "/events/:eventId/sessions", handler: listEventSessions },
  { method: "GET", path: "/events/:eventId/rsvp", handler: getMyRsvp },
  { method: "POST", path: "/events/:eventId/rsvp", handler: rsvpToEvent },
  { method: "DELETE", path: "/events/:eventId/rsvp", handler: cancelMyRsvp },
]);

async function signedInMember(req: Request): Promise<MemberContext> {
  const context = await requireMember(req);
  await loadMe(context.client, context.memberId);
  return context;
}

async function getEvent(_req: Request, { eventId }: Params) {
  return json(await loadEvent(publicClient(), eventId));
}

async function listEventSessions(_req: Request, { eventId }: Params) {
  const client = publicClient();
  if (!(await eventExists(client, eventId))) {
    throw notFound("No event with that ID.");
  }
  return json({ items: await loadSessions(client, eventId) });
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
