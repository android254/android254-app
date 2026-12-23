import { invalid, json } from "../_shared/http.ts";
import { nextCursor, readPage } from "../_shared/paging.ts";
import { loadMember, loadMembers } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, requireMember } from "../_shared/supabase.ts";

const maxLimit = 100;

serveEndpoints("members", [
  { method: "GET", path: "/members", handler: searchMembers },
  { method: "GET", path: "/members/directory", handler: listDirectory },
  { method: "GET", path: "/members/:memberId", handler: getMemberProfile },
]);

async function getMemberProfile(req: Request, { memberId }: Params) {
  const { client } = await requireMember(req);
  return json(await loadMember(client, memberId));
}

async function searchMembers(req: Request) {
  const { client } = await requireMember(req);
  const params = new URL(req.url).searchParams;
  const query = (params.get("q") ?? "").trim();
  if (query.length < 2) {
    throw invalid("q", "Search for at least 2 characters.");
  }
  const page = readPage(params, maxLimit);
  const { data, error } = await client.rpc("search_members", {
    p_query: query.slice(0, 80),
    p_limit: page.limit + 1,
    p_offset: page.offset,
  });
  failOn(error);
  const rows = (data ?? []) as { id: string }[];
  return json({
    items: await loadMembers(client, rows.slice(0, page.limit).map((row) => row.id)),
    nextCursor: nextCursor(page, rows.length),
  });
}

async function listDirectory(req: Request) {
  const { client } = await requireMember(req);
  const params = new URL(req.url).searchParams;
  const page = readPage(params, maxLimit);
  const { data, error } = await client.rpc("member_directory", {
    p_query: (params.get("q") ?? "").trim().slice(0, 80),
    p_tag: params.get("tag") || null,
    p_open_to_work: params.get("openToWork") === "true",
    p_offset: page.offset,
    p_limit: page.limit + 1,
  });
  failOn(error);
  const rows = (data ?? []) as { member_id: string }[];
  return json({
    items: await loadMembers(client, rows.slice(0, page.limit).map((row) => row.member_id)),
    nextCursor: nextCursor(page, rows.length),
  });
}
