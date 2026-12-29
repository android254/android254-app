import { failOnConnection, isMemberId, loadConnectionState } from "../_shared/connections.ts";
import { invalid, json, notFound, readJson } from "../_shared/http.ts";
import { nextCursor, readPage } from "../_shared/paging.ts";
import { loadMember, loadMembers } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, requireMember } from "../_shared/supabase.ts";

const maxLimit = 100;

serveEndpoints("members", [
  { method: "GET", path: "/members", handler: searchMembers },
  { method: "GET", path: "/members/directory", handler: listDirectory },
  { method: "GET", path: "/members/by-code", handler: lookUpMemberCode },
  { method: "GET", path: "/members/:memberId", handler: getMemberProfile },
  { method: "GET", path: "/members/:memberId/talks", handler: listMemberTalks },
  { method: "POST", path: "/members/:memberId/mentorship-requests", handler: requestMentorship },
  { method: "POST", path: "/members/:memberId/reports", handler: reportMember },
]);

async function lookUpMemberCode(req: Request) {
  const { client, memberId } = await requireMember(req);
  const qrPayload = new URL(req.url).searchParams.get("qrPayload");
  if (!qrPayload) {
    throw invalid("qrPayload", "qrPayload is required.");
  }
  const { data, error } = await client.rpc("look_up_member_code", { p_payload: qrPayload });
  failOnConnection(error);
  const otherId = data as string;
  return json({
    member: await loadMember(client, otherId),
    connection: await loadConnectionState(client, memberId, otherId),
  });
}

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

async function listMemberTalks(req: Request, { memberId: otherId }: Params) {
  const { client } = await requireMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("No member with that ID.");
  }
  const member = await client.from("members").select("id").eq("id", otherId).maybeSingle();
  failOn(member.error);
  if (!member.data) {
    throw notFound("No member with that ID.");
  }
  const { data, error } = await client.rpc("member_talks", { p_member_id: otherId });
  failOn(error);
  const rows = (data ?? []) as {
    session_id: string;
    event_id: string;
    title: string;
    event_title: string;
    starts_at: string;
    minutes: number;
  }[];
  return json({
    items: rows.map((row) => ({
      sessionId: row.session_id,
      eventId: row.event_id,
      title: row.title,
      eventTitle: row.event_title,
      startsAt: new Date(row.starts_at).toISOString(),
      minutes: row.minutes,
    })),
  });
}

async function requestMentorship(req: Request, { memberId: mentorId }: Params) {
  const { client } = await requireMember(req);
  if (!isMemberId(mentorId)) {
    throw notFound("No member with that ID.");
  }
  const { error } = await client.rpc("request_mentorship", { p_mentor_id: mentorId });
  failOnConnection(error);
  return new Response(null, { status: 201 });
}

async function reportMember(req: Request, { memberId: reportedId }: Params) {
  const { client } = await requireMember(req);
  if (!isMemberId(reportedId)) {
    throw notFound("No member with that ID.");
  }
  const reason = (await readJson(req)).reason;
  const { error } = await client.rpc("report_member", {
    p_member_id: reportedId,
    p_reason: typeof reason === "string" ? reason : null,
  });
  failOnConnection(error);
  return json({}, 201);
}
