import { loadSession } from "../_shared/events.ts";
import { json, readJson } from "../_shared/http.ts";
import { eventOfSession, failOnRating, loadFeedback, screenComment } from "../_shared/ratings.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { publicClient, requireMember } from "../_shared/supabase.ts";

serveEndpoints("sessions", [
  { method: "GET", path: "/sessions/:sessionId", handler: getSession },
  { method: "GET", path: "/sessions/:sessionId/saves", handler: getSessionSaves },
  { method: "GET", path: "/sessions/:sessionId/feedback", handler: getSessionFeedback },
  { method: "PUT", path: "/sessions/:sessionId/feedback/comments/:commentId", handler: screenSessionComment },
]);

async function getSession(_req: Request, { sessionId }: Params) {
  return json(await loadSession(publicClient(), sessionId));
}

async function getSessionSaves(req: Request, { sessionId }: Params) {
  const { client } = await requireMember(req);
  await eventOfSession(client, sessionId);
  const { data, error } = await client.rpc("session_save_count", { p_session_id: sessionId });
  failOnRating(error);
  return json({ count: data });
}

async function getSessionFeedback(req: Request, { sessionId }: Params) {
  const { client } = await requireMember(req);
  return json(await loadFeedback(client, await eventOfSession(client, sessionId), sessionId));
}

async function screenSessionComment(req: Request, { sessionId, commentId }: Params) {
  const { client } = await requireMember(req);
  const { status } = await readJson(req);
  await screenComment(client, sessionId, commentId, status);
  return json(await loadFeedback(client, await eventOfSession(client, sessionId), sessionId));
}
