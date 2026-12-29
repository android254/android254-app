import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { notFound } from "./http.ts";
import { isMemberId } from "./connections.ts";
import { failOn } from "./supabase.ts";

export const memberColumns =
  "id, display_name, github_handle, avatar_url, headline, bio, home_chapter_id, links, open_to_work, joined_on, " +
  "onboarding_completed_at, location, show_in_network, open_to_collaborate, accepts_mentees, is_speaker, " +
  "member_followed_chapters(chapter_id), member_topics(topic_id, topics(id, name, category, description, is_custom)), " +
  "organisers(member_id)";

type MemberRow = {
  id: string;
  display_name: string;
  github_handle: string;
  avatar_url: string | null;
  headline: string | null;
  bio: string | null;
  home_chapter_id: string | null;
  links: { type: string; url: string }[];
  open_to_work: boolean;
  joined_on: string;
  onboarding_completed_at: string | null;
  location: string | null;
  show_in_network: boolean;
  open_to_collaborate: boolean;
  accepts_mentees: boolean;
  is_speaker: boolean;
  member_followed_chapters?: { chapter_id: string }[];
  member_topics?: { topic_id: string; topics: TopicRow | null }[];
  organisers: { member_id: string } | null;
};

export type TopicRow = { id: string; name: string; category: string | null; description: string | null; is_custom: boolean };

export function memberJson(row: MemberRow) {
  const customTopics = (row.member_topics ?? []).flatMap((it) => (it.topics?.is_custom ? [topicJson(it.topics)] : []));
  const tags = [
    ...(row.is_speaker ? [{ id: "speaker", label: "Speaker" }] : []),
    ...(row.accepts_mentees ? [{ id: "mentor", label: "Mentor" }] : []),
    ...(row.open_to_collaborate ? [{ id: "collaborate", label: "Open to collaborate" }] : []),
  ];
  return {
    id: row.id,
    displayName: row.display_name,
    githubHandle: row.github_handle,
    avatarUrl: row.avatar_url,
    headline: row.headline,
    bio: row.bio,
    homeChapterId: row.home_chapter_id,
    followedChapterIds: (row.member_followed_chapters ?? []).map((it) => it.chapter_id).sort(),
    topicIds: (row.member_topics ?? []).map((it) => it.topic_id).sort(),
    customTopics: customTopics.sort((a, b) => a.name.localeCompare(b.name)),
    links: row.links ?? [],
    tags,
    location: row.location,
    showInNetwork: row.show_in_network,
    openToCollaborate: row.open_to_collaborate,
    acceptsMentees: row.accepts_mentees,
    openToWork: row.open_to_work,
    joinedOn: row.joined_on,
    onboardingCompletedAt: row.onboarding_completed_at ? new Date(row.onboarding_completed_at).toISOString() : null,
    isOrganiser: row.organisers !== null,
  };
}

export function topicJson(row: TopicRow) {
  return { id: row.id, name: row.name, category: row.category, description: row.description, isCustom: row.is_custom };
}

export const topicColumns = "id, name, category, description, is_custom";

export async function loadMember(client: SupabaseClient, id: string) {
  if (!isMemberId(id)) {
    throw notFound("No member with that ID.");
  }
  const { data, error } = await client.from("members").select(memberColumns).eq("id", id).maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No member with that ID.");
  }
  return memberJson(data as unknown as MemberRow);
}

export async function loadMembers(client: SupabaseClient, ids: string[]) {
  if (ids.length === 0) {
    return [];
  }
  const { data, error } = await client.from("members").select(memberColumns).in("id", ids);
  failOn(error);
  const byId = new Map((data as unknown as MemberRow[]).map((row) => [row.id, memberJson(row)]));
  return ids.flatMap((id) => (byId.has(id) ? [byId.get(id)!] : []));
}

export async function loadMe(client: SupabaseClient, memberId: string) {
  const { data, error } = await client.from("members").select("id").eq("id", memberId).maybeSingle();
  failOn(error);
  if (!data) {
    const ensured = await client.rpc("ensure_my_member");
    failOn(ensured.error);
  }
  return loadMember(client, memberId);
}

export async function chapterExists(client: SupabaseClient, id: string): Promise<{ kind: string } | null> {
  const { data, error } = await client.from("chapters").select("kind").eq("id", id).maybeSingle();
  failOn(error);
  return data as { kind: string } | null;
}
