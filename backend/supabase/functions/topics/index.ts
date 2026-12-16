import { invalid, json } from "../_shared/http.ts";
import { topicColumns, topicJson } from "../_shared/people.ts";
import { serveEndpoints } from "../_shared/router.ts";
import { failOn, publicClient } from "../_shared/supabase.ts";

const categories = new Set(["STACK", "ARCHITECTURE", "EMERGING"]);

serveEndpoints("topics", [
  { method: "GET", path: "/topics", handler: listTopics },
]);

async function listTopics(req: Request) {
  const category = new URL(req.url).searchParams.get("category");
  if (category !== null && !categories.has(category)) {
    throw invalid("category", "category must be STACK, ARCHITECTURE or EMERGING.");
  }
  let query = publicClient().from("topics").select(topicColumns).eq("is_custom", false).order("name");
  if (category !== null) {
    query = query.eq("category", category);
  }
  const { data, error } = await query;
  failOn(error);
  return json({ items: (data ?? []).map(topicJson) });
}
