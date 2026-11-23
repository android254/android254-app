import { loadSession } from "../_shared/events.ts";
import { json } from "../_shared/http.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { publicClient } from "../_shared/supabase.ts";

serveEndpoints("sessions", [
  { method: "GET", path: "/sessions/:sessionId", handler: getSession },
]);

async function getSession(_req: Request, { sessionId }: Params) {
  return json(await loadSession(publicClient(), sessionId));
}
