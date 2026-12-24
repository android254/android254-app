import { invalid, json } from "../_shared/http.ts";
import { type JobRow, jobColumns, loadJob, toJob } from "../_shared/jobs.ts";
import { nextCursor, readPage } from "../_shared/paging.ts";
import { type Params, serveEndpoints } from "../_shared/router.ts";
import { failOn, publicClient } from "../_shared/supabase.ts";

const maxLimit = 100;
const workModes = ["ONSITE", "REMOTE", "HYBRID"];
const employmentTypes = ["FULL_TIME", "PART_TIME", "CONTRACT", "INTERNSHIP"];

serveEndpoints("jobs", [
  { method: "GET", path: "/jobs", handler: searchJobs },
  { method: "GET", path: "/jobs/:id", handler: getJob },
]);

function allowed(params: URLSearchParams, field: string, values: string[]): string[] {
  const requested = params.getAll(field);
  const unknown = requested.find((it) => !values.includes(it));
  if (unknown !== undefined) {
    throw invalid(field, `${field} must be one of ${values.join(", ")}.`);
  }
  return requested;
}

async function searchJobs(req: Request) {
  const client = publicClient();
  const params = new URL(req.url).searchParams;
  const workMode = allowed(params, "workMode", workModes);
  const employmentType = allowed(params, "employmentType", employmentTypes);
  const topics = params.getAll("topic");
  if (topics.length > 0) {
    const { data, error } = await client.from("topics").select("id").in("id", topics);
    failOn(error);
    const known = new Set((data ?? []).map((row: { id: string }) => row.id));
    if (topics.some((it) => !known.has(it))) {
      throw invalid("topic", "topic must be an existing topic ID.");
    }
  }
  const featuredOnly = params.get("featuredOnly");
  if (featuredOnly !== null && featuredOnly !== "true" && featuredOnly !== "false") {
    throw invalid("featuredOnly", "featuredOnly must be true or false.");
  }
  const page = readPage(params, maxLimit);

  let query = client.from("jobs").select(
    topics.length > 0 ? `${jobColumns}, topic_filter:job_topics!inner(topic_id)` : jobColumns,
    { count: "exact" },
  );
  const text = (params.get("q") ?? "").replace(/[,()"\\%*_]/g, " ").trim();
  if (text.length > 0) {
    query = query.or(`title.ilike.*${text}*,company.ilike.*${text}*`);
  }
  if (workMode.length > 0) {
    query = query.in("work_mode", workMode);
  }
  if (employmentType.length > 0) {
    query = query.in("employment_type", employmentType);
  }
  if (topics.length > 0) {
    query = query.in("topic_filter.topic_id", topics);
  }
  if (featuredOnly === "true") {
    query = query.eq("placement", "FEATURED");
  }
  const { data, error, count } = await query
    .order("placement", { ascending: true })
    .order("posted_at", { ascending: false })
    .order("id")
    .range(page.offset, page.offset + page.limit);
  failOn(error);
  const rows = (data ?? []) as unknown as JobRow[];
  return json({
    items: rows.slice(0, page.limit).map(toJob),
    nextCursor: nextCursor(page, rows.length),
    totalCount: count ?? 0,
  });
}

async function getJob(_req: Request, { id }: Params) {
  return json(await loadJob(publicClient(), id));
}
