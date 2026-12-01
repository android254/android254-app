import { invalid, json, notFound, readJson } from "../_shared/http.ts";
import { chapterExists, loadMe, topicColumns, topicJson } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, type MemberContext, requireMember } from "../_shared/supabase.ts";

const linkTypes = new Set(["GITHUB", "LINKEDIN", "X", "WEBSITE", "OTHER"]);
const maxTopics = 50;

serveEndpoints("me", [
  { method: "GET", path: "/me", handler: getMyProfile },
  { method: "PUT", path: "/me", handler: updateMyProfile },
  { method: "PUT", path: "/me/home-chapter", handler: setMyHomeChapter },
  { method: "PUT", path: "/me/chapters/:chapterId/follow", handler: followChapter },
  { method: "DELETE", path: "/me/chapters/:chapterId/follow", handler: unfollowChapter },
  { method: "GET", path: "/me/topics", handler: listMyTopics },
  { method: "PUT", path: "/me/topics", handler: replaceMyTopics },
  { method: "PUT", path: "/me/onboarding", handler: markOnboardingComplete },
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
    })
    .eq("id", memberId);
  failOn(error);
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

async function replaceMyTopics(req: Request) {
  const { client, memberId } = await signedInMember(req);
  const ids = (await readJson(req)).topicIds;
  if (!Array.isArray(ids) || ids.some((id) => typeof id !== "string") || ids.length > maxTopics) {
    throw invalid("topicIds", `topicIds must be a list of at most ${maxTopics} topic IDs.`);
  }
  const unique = [...new Set(ids as string[])];
  if (unique.length > 0) {
    const { data, error } = await client.from("topics").select("id").in("id", unique);
    failOn(error);
    if ((data ?? []).length !== unique.length) {
      throw invalid("topicIds", "An unknown topic was selected.");
    }
  }
  const { error } = await client.rpc("set_my_topics", { p_topic_ids: unique });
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
