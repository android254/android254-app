import { invalid, json } from "../_shared/http.ts";
import { loadMember, loadMembers } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, requireMember } from "../_shared/supabase.ts";

const defaultLimit = 20;
const maxLimit = 50;

serveEndpoints("members", [
  { method: "GET", path: "/members", handler: searchMembers },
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
  const limit = pageSize(params.get("limit"));
  const offset = pageOffset(params.get("cursor"));
  const { data, error } = await client.rpc("search_members", {
    p_query: query.slice(0, 80),
    p_limit: limit + 1,
    p_offset: offset,
  });
  failOn(error);
  const rows = (data ?? []) as { id: string }[];
  return json({
    items: await loadMembers(client, rows.slice(0, limit).map((row) => row.id)),
    nextCursor: rows.length > limit ? btoa(String(offset + limit)) : null,
  });
}

function pageSize(value: string | null): number {
  if (value === null) {
    return defaultLimit;
  }
  const limit = Number(value);
  if (!Number.isInteger(limit) || limit < 1 || limit > maxLimit) {
    throw invalid("limit", `limit must be between 1 and ${maxLimit}.`);
  }
  return limit;
}

function pageOffset(cursor: string | null): number {
  if (cursor === null || cursor.length === 0) {
    return 0;
  }
  const offset = decodeCursor(cursor);
  if (offset === null) {
    throw invalid("cursor", "The cursor is not valid.");
  }
  return offset;
}

function decodeCursor(cursor: string): number | null {
  try {
    const offset = Number(atob(cursor));
    return Number.isInteger(offset) && offset >= 0 ? offset : null;
  } catch {
    return null;
  }
}
