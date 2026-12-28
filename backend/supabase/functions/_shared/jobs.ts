import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { notFound } from "./http.ts";
import { failOn } from "./supabase.ts";

export const jobColumns =
  "id, title, company, company_logo_url, location, work_mode, employment_type, seniority, status, placement, " +
  "salary_min_cents, salary_max_cents, posted_at, closes_at, apply_url, description, company_about, " +
  "sponsor:sponsors(id, name, logo_url, website_url, description), " +
  "job_responsibilities(position, title, detail), job_topics(topic_id)";

type SponsorRow = { id: string; name: string; logo_url: string; website_url: string | null; description: string | null };

export type JobRow = {
  id: string;
  title: string;
  company: string;
  company_logo_url: string | null;
  location: string;
  work_mode: string;
  employment_type: string;
  seniority: string | null;
  status: string;
  placement: "STANDARD" | "FEATURED";
  salary_min_cents: number | null;
  salary_max_cents: number | null;
  posted_at: string;
  closes_at: string | null;
  apply_url: string;
  description: string;
  company_about: string | null;
  sponsor: SponsorRow | null;
  job_responsibilities: { position: number; title: string; detail: string | null }[];
  job_topics: { topic_id: string }[];
};

const currency = "KES";

const instant = (value: string) => new Date(value).toISOString().replace(/\.\d{3}Z$/, "Z");

const money = (amountCents: number) => ({ amountCents, currency });

function placementJson(row: JobRow) {
  if (row.placement === "FEATURED" && row.sponsor) {
    return {
      type: "FEATURED",
      sponsor: {
        id: row.sponsor.id,
        name: row.sponsor.name,
        logoUrl: row.sponsor.logo_url,
        websiteUrl: row.sponsor.website_url,
        description: row.sponsor.description,
      },
    };
  }
  return { type: "STANDARD" };
}

export function toJob(row: JobRow) {
  return {
    id: row.id,
    title: row.title,
    company: row.company,
    companyLogoUrl: row.company_logo_url,
    location: row.location,
    workMode: row.work_mode,
    placement: placementJson(row),
    salaryRange: row.salary_min_cents === null || row.salary_max_cents === null
      ? null
      : { min: money(row.salary_min_cents), max: money(row.salary_max_cents) },
    status: row.status,
    postedAt: instant(row.posted_at),
    closesAt: row.closes_at === null ? null : instant(row.closes_at),
    applyUrl: row.apply_url,
    description: row.description,
    topicIds: row.job_topics.map((it) => it.topic_id).sort(),
    employmentType: row.employment_type,
    seniority: row.seniority,
    responsibilities: [...row.job_responsibilities]
      .sort((a, b) => a.position - b.position)
      .map((it) => ({ title: it.title, detail: it.detail })),
    companyAbout: row.company_about,
  };
}

export async function loadJob(client: SupabaseClient, id: string) {
  const { data, error } = await client.from("jobs").select(jobColumns).eq("id", id).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No job with that ID.");
  }
  return toJob(data as unknown as JobRow);
}

export async function jobExists(client: SupabaseClient, id: string): Promise<boolean> {
  const { data, error } = await client.from("jobs").select("id").eq("id", id).maybeSingle();
  failOn(error);
  return data !== null;
}
