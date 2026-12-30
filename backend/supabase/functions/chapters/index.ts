import { eventColumns, type EventRow, eventsJson } from "../_shared/events.ts";
import { json, notFound } from "../_shared/http.ts";
import { nextCursor, readPage } from "../_shared/paging.ts";
import { chapterExists, topicColumns, topicJson } from "../_shared/people.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { callerClient, failOn, publicClient } from "../_shared/supabase.ts";

serveEndpoints("chapters", [
  { method: "GET", path: "/chapters", handler: listChaptersWithMemberCounts },
  { method: "GET", path: "/chapters/:chapterId/trending-topics", handler: listTrendingTopicsInChapter },
  { method: "GET", path: "/chapters/:chapterId/events", handler: listChapterEvents },
]);

async function listChapterEvents(req: Request, { chapterId }: Params) {
  const client = publicClient();
  if (!(await chapterExists(client, chapterId))) {
    throw notFound("No chapter with that ID.");
  }
  const page = readPage(new URL(req.url).searchParams, 100);
  const { data, error } = await client
    .from("events")
    .select(eventColumns)
    .eq("chapter_id", chapterId)
    .order("starts_at")
    .order("id")
    .range(page.offset, page.offset + page.limit);
  failOn(error);
  const rows = (data ?? []) as unknown as EventRow[];
  return json({
    items: await eventsJson(client, rows.slice(0, page.limit), callerClient(req)),
    nextCursor: nextCursor(page, rows.length),
  });
}

async function listChaptersWithMemberCounts() {
  const { data, error } = await publicClient().rpc("chapters_with_counts");
  failOn(error);
  const rows = (data ?? []) as { id: string; name: string; city: string | null; kind: string; member_count: number }[];
  return json({
    items: rows.map((row) => ({ id: row.id, name: row.name, city: row.city, kind: row.kind, memberCount: row.member_count })),
  });
}

async function listTrendingTopicsInChapter(_req: Request, { chapterId }: Params) {
  const client = publicClient();
  if (!(await chapterExists(client, chapterId))) {
    throw notFound("No chapter with that ID.");
  }
  const { data, error } = await client.rpc("chapter_trending_topics", { p_chapter_id: chapterId });
  failOn(error);
  const counts = (data ?? []) as { topic_id: string; member_count: number }[];
  if (counts.length === 0) {
    return json({ items: [] });
  }
  const topics = await client.from("topics").select(topicColumns).in("id", counts.map((it) => it.topic_id));
  failOn(topics.error);
  const byId = new Map((topics.data ?? []).map((row) => [row.id, row]));
  return json({
    items: counts.flatMap((it) => {
      const topic = byId.get(it.topic_id);
      return topic ? [{ topic: topicJson(topic), count: it.member_count }] : [];
    }),
  });
}
