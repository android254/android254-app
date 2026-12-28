import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { notFound } from "./http.ts";
import { loadMemberSummaries } from "./connections.ts";
import { loadMembers } from "./people.ts";
import { failOn } from "./supabase.ts";

export const talkColumns =
  "id, member_id, title, format, abstract, outline, level, prior_speaking, is_first_time_speaker, material_links, " +
  "own_role, preferred_month, status, last_saved_at, submitted_at, edited_at, " +
  "slot:sessions(id, starts_at, event:events(id, title, venue:venues(name))), " +
  "talk_submission_topics(topic_id), panel_invites(member_id, role, status, expires_at, sent_at)";

type InviteRow = { member_id: string; role: string; status: string; expires_at: string; sent_at: string };

export type TalkRow = {
  id: string;
  member_id: string;
  title: string;
  format: string;
  abstract: string;
  outline: string;
  level: string | null;
  prior_speaking: string;
  is_first_time_speaker: boolean;
  material_links: string[];
  own_role: string;
  preferred_month: string | null;
  status: string;
  last_saved_at: string;
  submitted_at: string | null;
  edited_at: string | null;
  slot: { id: string; starts_at: string; event: { id: string; title: string; venue: { name: string } | null } } | null;
  talk_submission_topics: { topic_id: string }[];
  panel_invites: InviteRow[];
};

type MemberJson = Awaited<ReturnType<typeof loadMembers>>[number];

const iso = (value: string) => new Date(value).toISOString();

export function inviteStatus(invite: { status: string; expires_at: string }): string {
  return invite.status === "PENDING" && new Date(invite.expires_at).getTime() <= Date.now() ? "EXPIRED" : invite.status;
}

export function lastChangedAt(row: { last_saved_at: string; edited_at: string | null }): number {
  return Math.max(new Date(row.last_saved_at).getTime(), row.edited_at ? new Date(row.edited_at).getTime() : 0);
}

function toStatus(row: TalkRow) {
  switch (row.status) {
    case "SUBMITTED":
      return { type: "SUBMITTED", at: iso(row.submitted_at!), editedAt: row.edited_at ? iso(row.edited_at) : null };
    case "ACCEPTED":
      return {
        type: "ACCEPTED",
        submittedAt: iso(row.submitted_at!),
        slot: row.slot
          ? {
            eventId: row.slot.event.id,
            sessionId: row.slot.id,
            eventTitle: row.slot.event.title,
            startsAt: iso(row.slot.starts_at),
            venueName: row.slot.event.venue?.name ?? "Online",
          }
          : null,
      };
    case "DECLINED":
      return { type: "DECLINED", submittedAt: iso(row.submitted_at!) };
    default:
      return { type: "DRAFT", lastSavedAt: iso(row.last_saved_at) };
  }
}

export function toTalkSubmission(row: TalkRow, members: Map<string, MemberJson>) {
  const invites = [...(row.panel_invites ?? [])].sort((a, b) => a.sent_at.localeCompare(b.sent_at));
  return {
    id: row.id,
    title: row.title,
    format: row.format,
    abstract: row.abstract,
    outline: row.outline,
    level: row.level,
    topicIds: (row.talk_submission_topics ?? []).map((it) => it.topic_id).sort(),
    priorSpeaking: row.prior_speaking,
    isFirstTimeSpeaker: row.is_first_time_speaker,
    materialLinks: row.material_links ?? [],
    panelists: invites.flatMap((invite) => {
      const member = members.get(invite.member_id);
      return member ? [toPanelInvite(invite, member)] : [];
    }),
    ownRole: row.own_role,
    preferredMonth: row.preferred_month?.slice(0, 7) ?? null,
    status: toStatus(row),
  };
}

export function toPanelInvite(invite: { role: string; status: string; expires_at: string }, member: MemberJson) {
  return { member, role: invite.role, expiresAt: iso(invite.expires_at), status: inviteStatus(invite) };
}

export async function loadTalkSubmissions(client: SupabaseClient, rows: TalkRow[]) {
  const ids = [...new Set(rows.flatMap((row) => (row.panel_invites ?? []).map((invite) => invite.member_id)))];
  const members = new Map((await loadMembers(client, ids)).map((member) => [member.id, member]));
  return rows.map((row) => toTalkSubmission(row, members));
}

export async function loadTalkSubmission(client: SupabaseClient, memberId: string, id: string) {
  const { data, error } = await client.from("talk_submissions").select(talkColumns).eq("id", id).eq("member_id", memberId)
    .maybeSingle();
  failOn(error);
  if (!data) {
    throw notFound("No talk with that ID.");
  }
  return (await loadTalkSubmissions(client, [data as unknown as TalkRow]))[0];
}

type Summary = { id: string; displayName: string; githubHandle: string; avatarUrl: string | null };

type InvitationRow = {
  talk: { id: string; member_id: string; title: string; format: string; own_role: string; topicIds: string[] };
  viewerId: string;
  invites: { member_id: string; role: string; status: string; expires_at: string }[];
  summaries: Map<string, Summary>;
};

export function toPanelInvitation(row: InvitationRow) {
  const mine = row.invites.find((invite) => invite.member_id === row.viewerId)!;
  const others = row.invites.filter((invite) => {
    const status = inviteStatus(invite);
    return invite.member_id === row.viewerId || status === "PENDING" || status === "ACCEPTED";
  });
  const submitter = row.summaries.get(row.talk.member_id)!;
  return {
    submissionId: row.talk.id,
    title: row.talk.title,
    format: row.talk.format,
    topicIds: row.talk.topicIds,
    invitedBy: submitter,
    expiresAt: iso(mine.expires_at),
    myStatus: inviteStatus(mine),
    myRole: mine.role,
    speakers: [
      { member: submitter, role: row.talk.own_role, status: "ACCEPTED" },
      ...others.flatMap((invite) => {
        const member = row.summaries.get(invite.member_id);
        return member ? [{ member, role: invite.role, status: inviteStatus(invite) }] : [];
      }),
    ],
  };
}

export async function loadPanelInvitation(client: SupabaseClient, viewerId: string, submissionId: string) {
  const own = await client.from("panel_invites").select("member_id").eq("submission_id", submissionId).eq("member_id", viewerId)
    .maybeSingle();
  failOn(own.error);
  const talk = await client
    .from("talk_submissions")
    .select("id, member_id, title, format, own_role, talk_submission_topics(topic_id)")
    .eq("id", submissionId)
    .maybeSingle();
  failOn(talk.error);
  if (!own.data || !talk.data) {
    throw notFound("You are not invited to that panel.");
  }
  const talkRow = talk.data as unknown as {
    id: string;
    member_id: string;
    title: string;
    format: string;
    own_role: string;
    talk_submission_topics: { topic_id: string }[];
  };
  const all = await client.rpc("talk_panel_invites", { p_id: submissionId });
  failOn(all.error);
  const invites = all.data as InviteRow[];
  const summaries = await loadMemberSummaries(client, [talkRow.member_id, ...invites.map((invite) => invite.member_id)]);
  return toPanelInvitation({
    talk: { ...talkRow, topicIds: talkRow.talk_submission_topics.map((it) => it.topic_id).sort() },
    viewerId,
    invites,
    summaries,
  });
}
