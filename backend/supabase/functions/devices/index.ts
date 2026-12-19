import { invalid, json, notFound, readJson } from "../_shared/http.ts";
import { loadMe } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, requireMember } from "../_shared/supabase.ts";

const platforms = new Set(["ANDROID", "IOS"]);
const maxTokenLength = 4096;
const uuidPattern = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;

serveEndpoints("devices", [
  { method: "POST", path: "/devices", handler: registerDevice },
  { method: "DELETE", path: "/devices/:id", handler: removeDevice },
]);

async function registerDevice(req: Request) {
  const { client, memberId } = await requireMember(req);
  await loadMe(client, memberId);
  const { token, platform } = await readJson(req);
  if (typeof token !== "string" || token.length === 0 || token.length > maxTokenLength) {
    throw invalid("token", "token is required.");
  }
  if (typeof platform !== "string" || !platforms.has(platform)) {
    throw invalid("platform", "platform must be ANDROID or IOS.");
  }
  const { data, error } = await client.rpc("register_device", { p_token: token, p_platform: platform });
  failOn(error);
  return json({ id: data });
}

async function removeDevice(req: Request, { id }: Params) {
  const { client, memberId } = await requireMember(req);
  if (!uuidPattern.test(id)) {
    throw notFound("No device with that ID.");
  }
  const { data, error } = await client.from("devices").delete().eq("id", id).eq("member_id", memberId).select("id");
  failOn(error);
  if ((data ?? []).length === 0) {
    throw notFound("No device with that ID.");
  }
  return new Response(null, { status: 204 });
}
