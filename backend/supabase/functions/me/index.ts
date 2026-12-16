import { invalid, json, notFound, readJson } from "../_shared/http.ts";
import { chapterExists, loadMe, topicColumns, topicJson } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, type MemberContext, requireMember } from "../_shared/supabase.ts";

const linkTypes = new Set(["GITHUB", "LINKEDIN", "X", "WEBSITE", "OTHER"]);
const maxTopics = 50;
const maxNewTopics = 10;
const validationErrorCode = "AN422";

serveEndpoints("me", [
  { method: "GET", path: "/me", handler: getMyProfile },
  { method: "PUT", path: "/me", handler: updateMyProfile },
  { method: "DELETE", path: "/me", handler: deleteMyAccount },
  { method: "PUT", path: "/me/home-chapter", handler: setMyHomeChapter },
  { method: "PUT", path: "/me/chapters/:chapterId/follow", handler: followChapter },
  { method: "DELETE", path: "/me/chapters/:chapterId/follow", handler: unfollowChapter },
  { method: "GET", path: "/me/topics", handler: listMyTopics },
  { method: "PUT", path: "/me/topics", handler: replaceMyTopics },
  { method: "PUT", path: "/me/onboarding", handler: markOnboardingComplete },
  { method: "GET", path: "/me/activity", handler: getMyActivity },
]);

async function signedInMember(req: Request): Promise<MemberContext> {
  const context = await requireMember(req);
  await loadMe(context.client, context.memberId);
  return context;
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
  const { client } = await requireMember(req);
  const { error } = await client.rpc("delete_my_account");
  failOn(error);
  return new Response(null, { status: 204 });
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
