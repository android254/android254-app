import {
  failOnConnection,
  isMemberId,
  loadMemberSummaries,
  toConnection,
  toConnectionRequest,
  toConnectionState,
} from "../_shared/connections.ts";
import { invalid, json, notFound, readJson } from "../_shared/http.ts";
import { idempotent } from "../_shared/idempotency.ts";
import { jobExists } from "../_shared/jobs.ts";
import { nextCursor, readPage } from "../_shared/paging.ts";
import { chapterExists, loadMe, loadMembers, topicColumns, topicJson } from "../_shared/people.ts";
import { deletePhotos, restoreGithubPhoto, savePhoto } from "../_shared/photos.ts";
import { loadMeetupToRate } from "../_shared/ratings.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import {
  lastChangedAt,
  loadPanelInvitation,
  loadTalkSubmission,
  loadTalkSubmissions,
  talkColumns,
  type TalkRow,
  toPanelInvite,
} from "../_shared/talks.ts";
import { failOn, type MemberContext, requireMember, serviceClient } from "../_shared/supabase.ts";

const linkTypes = new Set(["GITHUB", "LINKEDIN", "X", "WEBSITE", "OTHER"]);
const maxTopics = 50;
const maxNewTopics = 10;
const maxNotifications = 100;
const notificationSettingsColumns = "meetup_reminders, events, rsvps, saved_sessions";
const maxConnections = 100;
const maxTalkSubmissions = 100;
const uuidPattern = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i;
const validationErrorCode = "AN422";

type RequestRow = { memberId: string; note: string | null; sentAt: string; sharedTopics: string[] };

serveEndpoints("me", [
  { method: "GET", path: "/me", handler: getMyProfile },
  { method: "PUT", path: "/me", handler: updateMyProfile },
  { method: "DELETE", path: "/me", handler: deleteMyAccount },
  { method: "PUT", path: "/me/photo", handler: setMyPhoto },
  { method: "DELETE", path: "/me/photo", handler: removeMyPhoto },
  { method: "PUT", path: "/me/home-chapter", handler: setMyHomeChapter },
  { method: "PUT", path: "/me/chapters/:chapterId/follow", handler: followChapter },
  { method: "DELETE", path: "/me/chapters/:chapterId/follow", handler: unfollowChapter },
  { method: "GET", path: "/me/topics", handler: listMyTopics },
  { method: "PUT", path: "/me/topics", handler: replaceMyTopics },
  { method: "PUT", path: "/me/onboarding", handler: markOnboardingComplete },
  { method: "GET", path: "/me/activity", handler: getMyActivity },
  { method: "GET", path: "/me/saved-jobs", handler: listMySavedJobs },
  { method: "PUT", path: "/me/saved-jobs/:id", handler: saveJob },
  { method: "DELETE", path: "/me/saved-jobs/:id", handler: unsaveJob },
  { method: "GET", path: "/me/saved-sessions", handler: listMySavedSessions },
  { method: "PUT", path: "/me/saved-sessions/:id", handler: saveSession },
  { method: "DELETE", path: "/me/saved-sessions/:id", handler: unsaveSession },
  { method: "GET", path: "/me/connections", handler: listMyConnections },
  { method: "POST", path: "/me/connections", handler: connectByCode },
  { method: "GET", path: "/me/connections/:memberId", handler: getConnectionState },
  { method: "DELETE", path: "/me/connections/:memberId", handler: removeConnection },
  { method: "GET", path: "/me/blocks", handler: listMyBlocks },
  { method: "POST", path: "/me/blocks/:memberId", handler: blockMember },
  { method: "DELETE", path: "/me/blocks/:memberId", handler: unblockMember },
  { method: "GET", path: "/me/connection-requests", handler: listMyConnectionRequests },
  { method: "POST", path: "/me/connection-requests/:memberId", handler: sendConnectionRequest },
  { method: "DELETE", path: "/me/connection-requests/:memberId", handler: withdrawConnectionRequest },
  { method: "POST", path: "/me/connection-requests/:memberId/accept", handler: acceptConnectionRequest },
  { method: "POST", path: "/me/connection-requests/:memberId/ignore", handler: ignoreConnectionRequest },
  { method: "POST", path: "/me/connection-requests/:memberId/restore", handler: restoreConnectionRequest },
  { method: "GET", path: "/me/network", handler: getMyNetwork },
  { method: "GET", path: "/me/suggested-members", handler: listSuggestedMembers },
  { method: "GET", path: "/me/connection-code", handler: getMyConnectionCode },
  { method: "POST", path: "/me/connection-code/reset", handler: resetMyConnectionCode },
  { method: "GET", path: "/me/meetup-to-rate", handler: getMeetupToRate },
  { method: "GET", path: "/me/talk-months", handler: listTalkMonths },
  { method: "GET", path: "/me/talk-submissions", handler: listMyTalkSubmissions },
  { method: "GET", path: "/me/talk-submissions/:id", handler: getTalkSubmission },
  { method: "PUT", path: "/me/talk-submissions/:id", handler: saveTalkSubmission },
  { method: "DELETE", path: "/me/talk-submissions/:id", handler: deleteTalkSubmission },
  { method: "POST", path: "/me/talk-submissions/:id/submit", handler: submitTalkSubmission },
  { method: "POST", path: "/me/talk-submissions/:id/panelists", handler: invitePanelist },
  { method: "DELETE", path: "/me/talk-submissions/:id/panelists/me", handler: leavePanel },
  { method: "GET", path: "/me/panel-invites/:submissionId", handler: getPanelInvitation },
  { method: "POST", path: "/me/panel-invites/:submissionId/response", handler: respondToPanelInvitation },
  { method: "GET", path: "/me/notifications", handler: listMyNotifications },
  { method: "POST", path: "/me/notifications/read-all", handler: markAllNotificationsRead },
  { method: "POST", path: "/me/notifications/:id/read", handler: markNotificationRead },
  { method: "GET", path: "/me/notification-settings", handler: getMyNotificationSettings },
  { method: "PUT", path: "/me/notification-settings", handler: updateMyNotificationSettings },
]);

async function signedInMember(req: Request): Promise<MemberContext> {
  const context = await requireMember(req);
  await loadMe(context.client, context.memberId);
  return context;
}

async function listSuggestedMembers(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("suggested_members", { p_limit: 10 });
  failOn(error);
  const rows = (data ?? []) as { member_id: string }[];
  return json({ items: await loadMembers(client, rows.map((row) => row.member_id)) });
}

async function getMyProfile(req: Request) {
  const { client, memberId } = await signedInMember(req);
  return json(await loadMe(client, memberId));
}

async function updateMyProfile(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const body = await readJson(req);
  const displayName = optionalText(body, "displayName", 80);
  if (!displayName) {
    throw invalid("displayName", "Enter a name.");
  }
  if (typeof (body.openToWork ?? false) !== "boolean") {
    throw invalid("openToWork", "openToWork must be true or false.");
  }
  const { error } = await client
    .from("members")
    .update({
      display_name: displayName,
      headline: optionalText(body, "headline", 120),
      bio: optionalText(body, "bio", 1000),
      links: profileLinks(body),
      open_to_work: body.openToWork ?? false,
      ...(body.location === undefined ? {} : { location: optionalText(body, "location", 80) }),
      ...optionalFlag(body, "showInNetwork", "show_in_network"),
      ...optionalFlag(body, "openToCollaborate", "open_to_collaborate"),
      ...optionalFlag(body, "acceptsMentees", "accepts_mentees"),
    })
    .eq("id", memberId);
  failOn(error);
  return json(await loadMe(client, memberId));
}

async function deleteMyAccount(req: Request) {
  const { client, memberId } = await requireMember(req);
  await deletePhotos(memberId);
  const { error } = await client.rpc("delete_my_account");
  failOn(error);
  return new Response(null, { status: 204 });
}

async function setMyPhoto(req: Request) {
  const { client, memberId } = await signedInMember(req);
  await savePhoto(memberId, req);
  return json(await loadMe(client, memberId));
}

async function removeMyPhoto(req: Request) {
  const { client, memberId } = await signedInMember(req);
  await restoreGithubPhoto(memberId);
  return json(await loadMe(client, memberId));
}

async function setMyHomeChapter(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const chapterId = (await readJson(req)).chapterId;
  if (typeof chapterId !== "string" || chapterId.length === 0) {
    throw invalid("chapterId", "chapterId is required.");
  }
  const chapter = await chapterExists(client, chapterId);
  if (!chapter) {
    throw notFound("No chapter with that ID.");
  }
  if (chapter.kind !== "CITY") {
    throw invalid("chapterId", "Only a city chapter can be a home chapter.");
  }
  const { error } = await client.from("members").update({ home_chapter_id: chapterId }).eq("id", memberId);
  failOn(error);
  return json(await loadMe(client, memberId));
}

async function followChapter(req: Request, { chapterId }: Params) {
  const { client, memberId } = await signedInMember(req);
  await requireChapter(client, chapterId);
  const { error } = await client
    .from("member_followed_chapters")
    .upsert({ member_id: memberId, chapter_id: chapterId }, { onConflict: "member_id,chapter_id", ignoreDuplicates: true });
  failOn(error);
  return json(await loadMe(client, memberId));
}

async function unfollowChapter(req: Request, { chapterId }: Params) {
  const { client, memberId } = await signedInMember(req);
  await requireChapter(client, chapterId);
  const { error } = await client.from("member_followed_chapters").delete().eq("member_id", memberId).eq("chapter_id", chapterId);
  failOn(error);
  return json(await loadMe(client, memberId));
}

async function listMyTopics(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const { data, error } = await client.from("member_topics").select(`topics(${topicColumns})`).eq("member_id", memberId);
  failOn(error);
  const items = (data ?? []).map((row) => topicJson((row as unknown as { topics: Parameters<typeof topicJson>[0] }).topics));
  return json({ items });
}

async function listMySavedJobs(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const { data, error } = await client.from("saved_jobs").select("job_id").eq("member_id", memberId);
  failOn(error);
  return json({ items: (data ?? []).map((row: { job_id: string }) => row.job_id) });
}

async function saveJob(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  if (!(await jobExists(client, id))) {
    throw notFound("No job with that ID.");
  }
  const { error } = await client
    .from("saved_jobs")
    .upsert({ member_id: memberId, job_id: id }, { onConflict: "member_id,job_id", ignoreDuplicates: true });
  failOn(error);
  return new Response(null, { status: 204 });
}

async function unsaveJob(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  if (!(await jobExists(client, id))) {
    throw notFound("No job with that ID.");
  }
  const { error } = await client.from("saved_jobs").delete().eq("member_id", memberId).eq("job_id", id);
  failOn(error);
  return new Response(null, { status: 204 });
}

async function listMySavedSessions(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const { data, error } = await client.from("saved_sessions").select("session_id").eq("member_id", memberId);
  failOn(error);
  return json({ items: (data ?? []).map((row: { session_id: string }) => row.session_id) });
}

async function saveSession(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  await requireSession(client, id);
  const { error } = await client
    .from("saved_sessions")
    .upsert({ member_id: memberId, session_id: id }, { onConflict: "member_id,session_id", ignoreDuplicates: true });
  failOn(error);
  return new Response(null, { status: 204 });
}

async function unsaveSession(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  await requireSession(client, id);
  const { error } = await client.from("saved_sessions").delete().eq("member_id", memberId).eq("session_id", id);
  failOn(error);
  return new Response(null, { status: 204 });
}

async function requireSession(client: MemberContext["client"], id: string) {
  const { data, error } = await client.from("sessions").select("id").eq("id", id).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No session with that ID.");
  }
}

async function replaceMyTopics(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const body = await readJson(req);
  const ids = body.topicIds;
  if (!Array.isArray(ids) || ids.some((id) => typeof id !== "string") || ids.length > maxTopics) {
    throw invalid("topicIds", `topicIds must be a list of at most ${maxTopics} topic IDs.`);
  }
  const newTopics = body.newTopics ?? [];
  if (!Array.isArray(newTopics) || newTopics.some((name) => typeof name !== "string") || newTopics.length > maxNewTopics) {
    throw invalid("newTopics", `newTopics must be a list of at most ${maxNewTopics} names.`);
  }
  const unique = [...new Set(ids as string[])];
  if (unique.length > 0) {
    const { data, error } = await client.from("topics").select("id").in("id", unique);
    failOn(error);
    if ((data ?? []).length !== unique.length) {
      throw invalid("topicIds", "An unknown topic was selected.");
    }
  }
  const { error } = await client.rpc("set_my_topics", { p_topic_ids: unique, p_new_topics: newTopics });
  if (error?.code === validationErrorCode) {
    throw invalid(error.details, error.message);
  }
  failOn(error);
  return json(await loadMe(client, memberId));
}

async function markOnboardingComplete(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const { error } = await client
    .from("members")
    .update({ onboarding_completed_at: new Date().toISOString() })
    .eq("id", memberId)
    .is("onboarding_completed_at", null);
  failOn(error);
  return json(await loadMe(client, memberId));
}

async function getMyActivity(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const [badges, earned] = await Promise.all([
    client.from("badges").select("id, name, locked_text, earned_text, icon").order("position"),
    client.from("member_badges").select("badge_id, earned_at").eq("member_id", memberId),
  ]);
  failOn(badges.error);
  failOn(earned.error);
  const earnedAt = new Map((earned.data ?? []).map((row) => [row.badge_id, new Date(row.earned_at).toISOString()]));
  // Check-ins and mentorship have no tables yet, so nothing has been recorded for any member.
  return json({
    season: Number(new Intl.DateTimeFormat("en", { year: "numeric", timeZone: "Africa/Nairobi" }).format(new Date())),
    meetupsAttended: 0,
    sessionsAttended: 0,
    topicsExplored: 0,
    topicCounts: [],
    mentorship: { mentorCount: 0, requestCount: 0 },
    badges: (badges.data ?? []).map((badge) => ({
      id: badge.id,
      name: badge.name,
      description: earnedAt.has(badge.id) ? badge.earned_text : badge.locked_text,
      icon: badge.icon,
      earnedAt: earnedAt.get(badge.id) ?? null,
    })),
  });
}

async function listMyConnections(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const page = readPage(new URL(req.url).searchParams, maxConnections);
  const { data, error } = await client
    .from("connections")
    .select("member_a, member_b, connected_at")
    .or(`member_a.eq.${memberId},member_b.eq.${memberId}`)
    .order("connected_at", { ascending: false })
    .order("member_a")
    .order("member_b")
    .range(page.offset, page.offset + page.limit);
  failOn(error);
  const rows = data ?? [];
  const shown = rows.slice(0, page.limit);
  const otherIds = shown.map((row) => (row.member_a === memberId ? row.member_b : row.member_a) as string);
  const members = await loadMembers(client, otherIds);
  const byId = new Map(members.map((member) => [member.id, member]));
  return json({
    items: shown.flatMap((row, index) => {
      const member = byId.get(otherIds[index]);
      return member ? [toConnection({ member, connectedAt: row.connected_at })] : [];
    }),
    nextCursor: nextCursor(page, rows.length),
  });
}

async function getConnectionState(req: Request, { memberId: otherId }: Params) {
  const { client, memberId } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("No member with that ID.");
  }
  const member = await client.from("members").select("id").eq("id", otherId).maybeSingle();
  failOn(member.error);
  if (!member.data) {
    throw notFound("No member with that ID.");
  }
  const first = memberId < otherId ? memberId : otherId;
  const second = memberId < otherId ? otherId : memberId;
  const { data, error } = await client
    .from("connections")
    .select("connected_at")
    .eq("member_a", first)
    .eq("member_b", second)
    .maybeSingle();
  failOn(error);
  const { data: requests, error: requestError } = await client
    .from("connection_requests")
    .select("requester_id, recipient_id, note, status, created_at")
    .or(
      `and(requester_id.eq.${memberId},recipient_id.eq.${otherId}),and(requester_id.eq.${otherId},recipient_id.eq.${memberId})`,
    );
  failOn(requestError);
  const sent = (requests ?? []).find((row) => row.requester_id === memberId);
  const received = (requests ?? []).find((row) => row.requester_id === otherId && row.status === "PENDING");
  return json(
    toConnectionState({
      connectedAt: data?.connected_at ?? null,
      sentAt: sent?.created_at ?? null,
      request: received ? await loadConnectionRequest(client, memberId, otherId, received.note, received.created_at) : null,
    }),
  );
}

async function loadConnectionRequest(
  client: MemberContext["client"],
  viewerId: string,
  requesterId: string,
  note: string | null,
  sentAt: string,
) {
  const [member] = await loadMembers(client, [requesterId]);
  const { data, error } = await client
    .from("member_topics")
    .select("member_id, topic_id, topics(name)")
    .in("member_id", [viewerId, requesterId]);
  failOn(error);
  const rows = data ?? [];
  const viewerTopics = new Set(rows.filter((row) => row.member_id === viewerId).map((row) => row.topic_id));
  const sharedTopics = rows
    .flatMap((row) => {
      const topic = row.topics as unknown as { name: string } | null;
      return row.member_id === requesterId && viewerTopics.has(row.topic_id) && topic ? [topic.name] : [];
    })
    .sort();
  return toConnectionRequest({ member, note, sentAt, sharedTopics });
}

async function listMyConnectionRequests(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("my_connection_requests");
  failOn(error);
  const result = data as { received: RequestRow[]; sentCount: number };
  const members = await loadMembers(client, result.received.map((row) => row.memberId));
  const byId = new Map(members.map((member) => [member.id, member]));
  return json({
    received: result.received.flatMap((row) => {
      const member = byId.get(row.memberId);
      return member
        ? [toConnectionRequest({ member, note: row.note, sentAt: row.sentAt, sharedTopics: row.sharedTopics })]
        : [];
    }),
    sentCount: result.sentCount,
  });
}

async function sendConnectionRequest(req: Request, { memberId: otherId }: Params) {
  const context = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("No member with that ID.");
  }
  const note = (await readJson(req)).note;
  if (note !== undefined && note !== null && typeof note !== "string") {
    throw invalid("note", "note must be text or null.");
  }
  return idempotent(req, context, async () => {
    const { data, error } = await context.client.rpc("send_connection_request", {
      p_member_id: otherId,
      p_note: note ?? null,
    });
    failOnConnection(error);
    const [row] = data as { state: string; at: string }[];
    return json(
      toConnectionState({
        connectedAt: row.state === "CONNECTED" ? row.at : null,
        sentAt: row.state === "REQUEST_SENT" ? row.at : null,
        request: null,
      }),
      201,
    );
  });
}

async function withdrawConnectionRequest(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("You have no request to that member.");
  }
  const { error } = await client.rpc("withdraw_connection_request", { p_member_id: otherId });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function acceptConnectionRequest(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("That member has not asked to connect.");
  }
  const { data, error } = await client.rpc("accept_connection_request", { p_member_id: otherId });
  failOnConnection(error);
  return respondWithConnection(client, (data as { member_id: string; connected_at: string }[])[0]);
}

async function ignoreConnectionRequest(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("That member has no pending request to you.");
  }
  const { error } = await client.rpc("ignore_connection_request", { p_member_id: otherId });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function restoreConnectionRequest(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("That member has no ignored request to you.");
  }
  const { error } = await client.rpc("restore_connection_request", { p_member_id: otherId });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function respondWithConnection(client: MemberContext["client"], row: { member_id: string; connected_at: string }) {
  const [member] = await loadMembers(client, [row.member_id]);
  return json(toConnection({ member, connectedAt: row.connected_at }), 201);
}

async function connectByCode(req: Request) {
  const context = await signedInMember(req);
  const body = await readJson(req);
  const payload = body.qrPayload;
  if (typeof payload !== "string" || payload.length === 0) {
    throw invalid("qrPayload", "qrPayload is required.");
  }
  return idempotent(req, context, async () => {
    const { data, error } = await context.client.rpc("connect_by_code", { p_payload: payload });
    failOnConnection(error);
    return respondWithConnection(context.client, (data as { member_id: string; connected_at: string }[])[0]);
  });
}

async function removeConnection(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("You are not connected to that member.");
  }
  const { error } = await client.rpc("remove_connection", { p_member_id: otherId });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function blockMember(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("No member with that ID.");
  }
  const { error } = await client.rpc("block_member", { p_member_id: otherId });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function unblockMember(req: Request, { memberId: otherId }: Params) {
  const { client } = await signedInMember(req);
  if (!isMemberId(otherId)) {
    throw notFound("You have not blocked that member.");
  }
  const { error } = await client.rpc("unblock_member", { p_member_id: otherId });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function listMyBlocks(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("my_blocks");
  failOnConnection(error);
  const rows = (data ?? []) as { member_id: string }[];
  const summaries = await loadMemberSummaries(serviceClient(), rows.map((row) => row.member_id));
  return json({
    items: rows.flatMap((row) => {
      const member = summaries.get(row.member_id);
      return member ? [member] : [];
    }),
  });
}

async function getMyNetwork(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("my_network");
  failOnConnection(error);
  const network = data as {
    connectionCount: number;
    sharedTopicCount: number;
    members: { memberId: string; sharedTopics: number }[];
    links: { a: string; b: string }[];
  };
  const summaries = await loadMemberSummaries(client, network.members.map((it) => it.memberId));
  return json({
    connectionCount: network.connectionCount,
    sharedTopicCount: network.sharedTopicCount,
    members: network.members.flatMap((it) => {
      const member = summaries.get(it.memberId);
      return member ? [{ member, sharedTopics: it.sharedTopics }] : [];
    }),
    links: network.links,
  });
}

async function getMyConnectionCode(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("my_connection_code");
  failOnConnection(error);
  return json({ qrPayload: data });
}

async function resetMyConnectionCode(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("reset_my_connection_code");
  failOnConnection(error);
  return json({ qrPayload: data });
}

async function getMeetupToRate(req: Request) {
  const { client } = await signedInMember(req);
  return json({ meetup: await loadMeetupToRate(client) });
}

async function listTalkMonths(req: Request) {
  const { client } = await signedInMember(req);
  const { data, error } = await client.rpc("open_talk_months");
  failOn(error);
  return json({ items: data ?? [] });
}

async function listMyTalkSubmissions(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const page = readPage(new URL(req.url).searchParams, maxTalkSubmissions);
  const { data, error } = await client.from("talk_submissions").select(talkColumns).eq("member_id", memberId);
  failOn(error);
  const rows = ((data ?? []) as unknown as TalkRow[]).sort((a, b) => lastChangedAt(b) - lastChangedAt(a) || a.id.localeCompare(b.id));
  const fetched = rows.slice(page.offset, page.offset + page.limit + 1);
  return json({
    items: await loadTalkSubmissions(client, fetched.slice(0, page.limit)),
    nextCursor: nextCursor(page, fetched.length),
  });
}

async function getTalkSubmission(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  return json(await loadTalkSubmission(client, memberId, id));
}

async function saveTalkSubmission(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  const body = await readJson(req);
  const { error } = await client.rpc("save_talk_submission", { p_submission: { ...body, id } });
  failOnConnection(error);
  return json(await loadTalkSubmission(client, memberId, id));
}

async function deleteTalkSubmission(req: Request, { id }: Params) {
  const { client } = await signedInMember(req);
  const { error } = await client.rpc("delete_talk_submission", { p_id: id });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function submitTalkSubmission(req: Request, { id }: Params) {
  const context = await signedInMember(req);
  return idempotent(req, context, async () => {
    const { error } = await context.client.rpc("submit_talk_submission", { p_id: id });
    failOnConnection(error);
    return json(await loadTalkSubmission(context.client, context.memberId, id));
  });
}

async function invitePanelist(req: Request, { id }: Params) {
  const context = await signedInMember(req);
  const body = await readJson(req);
  if (typeof body.memberId !== "string" || !isMemberId(body.memberId)) {
    throw invalid("memberId", "No member with that ID.");
  }
  if (typeof body.role !== "string") {
    throw invalid("role", "Pick a role.");
  }
  return idempotent(req, context, async () => {
    const { data, error } = await context.client.rpc("invite_panelist", {
      p_id: id,
      p_member_id: body.memberId,
      p_role: body.role,
    });
    failOnConnection(error);
    const invite = data as { member_id: string; role: string; status: string; expires_at: string };
    const [member] = await loadMembers(context.client, [invite.member_id]);
    return json(toPanelInvite(invite, member), 201);
  });
}

async function leavePanel(req: Request, { id }: Params) {
  const { client } = await signedInMember(req);
  const { error } = await client.rpc("leave_panel", { p_id: id });
  failOnConnection(error);
  return new Response(null, { status: 204 });
}

async function getPanelInvitation(req: Request, { submissionId }: Params) {
  const { client, memberId } = await signedInMember(req);
  return json(await loadPanelInvitation(client, memberId, submissionId));
}

async function respondToPanelInvitation(req: Request, { submissionId }: Params) {
  const { client, memberId } = await signedInMember(req);
  const { accept } = await readJson(req);
  if (typeof accept !== "boolean") {
    throw invalid("accept", "accept must be true or false.");
  }
  const { error } = await client.rpc("respond_to_panel_invite", { p_id: submissionId, p_accept: accept });
  failOnConnection(error);
  return json(await loadPanelInvitation(client, memberId, submissionId));
}

async function listMyNotifications(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const page = readPage(new URL(req.url).searchParams, maxNotifications);
  const { data, error } = await client
    .from("notifications")
    .select("id, type, title, body, target, read_at, created_at")
    .eq("member_id", memberId)
    .order("created_at", { ascending: false })
    .order("id")
    .range(page.offset, page.offset + page.limit);
  failOn(error);
  const rows = data ?? [];
  return json({
    items: rows.slice(0, page.limit).map((row) => ({
      id: row.id,
      type: row.type,
      title: row.title,
      body: row.body,
      createdAt: new Date(row.created_at).toISOString(),
      isRead: row.read_at !== null,
      target: row.target,
    })),
    nextCursor: nextCursor(page, rows.length),
  });
}

async function markNotificationRead(req: Request, { id }: Params) {
  const { client, memberId } = await signedInMember(req);
  if (!uuidPattern.test(id)) {
    throw notFound("No notification with that ID.");
  }
  const { data, error } = await client
    .from("notifications")
    .update({ read_at: new Date().toISOString() })
    .eq("id", id)
    .eq("member_id", memberId)
    .select("id");
  failOn(error);
  if ((data ?? []).length === 0) {
    throw notFound("No notification with that ID.");
  }
  return new Response(null, { status: 204 });
}

async function markAllNotificationsRead(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const { error } = await client
    .from("notifications")
    .update({ read_at: new Date().toISOString() })
    .eq("member_id", memberId)
    .is("read_at", null);
  failOn(error);
  return new Response(null, { status: 204 });
}

async function getMyNotificationSettings(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const { data, error } = await client
    .from("notification_settings")
    .select(notificationSettingsColumns)
    .eq("member_id", memberId)
    .maybeSingle();
  failOn(error);
  return json(notificationSettingsJson(data));
}

type NotificationSettingsRow = { meetup_reminders: boolean; events: boolean; rsvps: boolean; saved_sessions: boolean };

function notificationSettingsJson(row: NotificationSettingsRow | null) {
  return {
    meetupReminders: row?.meetup_reminders ?? true,
    events: row?.events ?? true,
    rsvps: row?.rsvps ?? true,
    savedSessions: row?.saved_sessions ?? true,
  };
}

async function updateMyNotificationSettings(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const body = await readJson(req);
  const { meetupReminders, events } = body;
  if (typeof meetupReminders !== "boolean") {
    throw invalid("meetupReminders", "meetupReminders must be true or false.");
  }
  if (typeof events !== "boolean") {
    throw invalid("events", "events must be true or false.");
  }
  // Versions from before a switch existed leave it out, which keeps what was saved.
  const { data, error } = await client
    .from("notification_settings")
    .upsert({
      member_id: memberId,
      meetup_reminders: meetupReminders,
      events,
      ...optionalFlag(body, "rsvps", "rsvps"),
      ...optionalFlag(body, "savedSessions", "saved_sessions"),
      updated_at: new Date().toISOString(),
    })
    .select(notificationSettingsColumns)
    .single();
  failOn(error);
  return json(notificationSettingsJson(data));
}

async function requireChapter(client: MemberContext["client"], chapterId: string) {
  if (!(await chapterExists(client, chapterId))) {
    throw notFound("No chapter with that ID.");
  }
}

function optionalText(body: Record<string, unknown>, field: string, max: number): string | null {
  const value = body[field];
  if (value === undefined || value === null) {
    return null;
  }
  if (typeof value !== "string") {
    throw invalid(field, `${field} must be text.`);
  }
  const trimmed = value.trim();
  if (trimmed.length > max) {
    throw invalid(field, `${field} can be at most ${max} characters.`);
  }
  return trimmed.length === 0 ? null : trimmed;
}

function optionalFlag(body: Record<string, unknown>, field: string, column: string): Record<string, boolean> {
  const value = body[field];
  if (value === undefined) {
    return {};
  }
  if (typeof value !== "boolean") {
    throw invalid(field, `${field} must be true or false.`);
  }
  return { [column]: value };
}

function profileLinks(body: Record<string, unknown>) {
  const value = body.links ?? [];
  if (!Array.isArray(value) || value.length > 10) {
    throw invalid("links", "links must be a list of at most 10 links.");
  }
  return value.map((link) => {
    const type = (link as Record<string, unknown>)?.type;
    const url = (link as Record<string, unknown>)?.url;
    if (typeof type !== "string" || !linkTypes.has(type)) {
      throw invalid("links", "A link has an unknown type.");
    }
    if (typeof url !== "string" || url.length > 500 || !isWebUrl(url)) {
      throw invalid("links", "A link URL must start with http:// or https://.");
    }
    return { type, url };
  });
}

function isWebUrl(value: string): boolean {
  try {
    const url = new URL(value);
    return (url.protocol === "https:" || url.protocol === "http:") && url.hostname.length > 0;
  } catch {
    return false;
  }
}
