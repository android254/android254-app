import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { ApiError } from "./http.ts";
import { failOn } from "./supabase.ts";

export type DescriptionFormat = "PLAIN" | "MARKDOWN";
export type TaggedMember = { name: string; isLinked: boolean };

type DescriptionRow = { id: string; description: string; description_format: DescriptionFormat };
type TagRow = { event_id: string; member_id: string; display_name: string; is_linked: boolean };

// The database saves a tag without the name.
const savedTag = /\[@\]\(member:([0-9a-f-]{36})\)/g;

const escapeMarkdown = (text: string) => text.replace(/[\\`*_[\]<>]/g, "\\$&");

export function nameTags(markdown: string, members: Map<string, TaggedMember>): string {
  return markdown.replace(savedTag, (_, id: string) => {
    const member = members.get(id);
    if (!member) {
      return "Former member";
    }
    const name = `@${escapeMarkdown(member.name)}`;
    return member.isLinked ? `[${name}](member:${id})` : name;
  });
}

// Each description as it's sent, by event ID.
export async function readableDescriptions(client: SupabaseClient, rows: DescriptionRow[], forEditing = false) {
  const tagged = rows.filter((row) => row.description_format === "MARKDOWN" && row.description.includes("[@](member:"));
  const byEvent = new Map<string, Map<string, TaggedMember>>();
  if (tagged.length > 0) {
    const { data, error, status } = await client.rpc("event_tagged_members", {
      p_event_ids: tagged.map((row) => row.id),
      p_for_editing: forEditing,
    });
    if (status === 401) {
      throw new ApiError("UNAUTHORIZED", "The session is not valid.");
    }
    failOn(error);
    for (const tag of (data ?? []) as TagRow[]) {
      const members = byEvent.get(tag.event_id) ?? new Map<string, TaggedMember>();
      byEvent.set(tag.event_id, members.set(tag.member_id, { name: tag.display_name, isLinked: tag.is_linked }));
    }
  }
  return new Map(
    rows.map((row) => [
      row.id,
      row.description_format === "MARKDOWN" ? nameTags(row.description, byEvent.get(row.id) ?? new Map()) : row.description,
    ]),
  );
}

// For places that can't show formatting, such as a calendar.
export function plainText(markdown: string): string {
  const kept: string[] = [];
  // Set aside what the steps below mustn't touch, such as an underscore in an address.
  const keep = (text: string) => `\uE000${kept.push(text) - 1}\uE001`;
  return markdown
    .replace(/[\uE000\uE001]/g, "")
    .replace(/\\([!-/:-@[-`{-~])/g, (_, character: string) => keep(character))
    .replace(/\[([^\]]*)\]\(member:[0-9a-f-]{36}\)/g, "$1")
    .replace(/\[([^\]]*)\]\((https?:\/\/[^\s)]+)\)/g, (_, label: string, url: string) =>
      label === url ? keep(url) : `${label} (${keep(url)})`)
    .replace(/https?:\/\/[^\s)\uE000]+/g, (url) => keep(url))
    .replace(/^ {0,3}#{1,6}[ \t]+/gm, "")
    .replace(/^([ \t]*)[-*+][ \t]+/gm, "$1• ")
    .replace(/(\*\*|__)(?=\S)(.+?)(?<=\S)\1/g, "$2")
    .replace(/(?<![\w*])\*(?=\S)(.+?)(?<=\S)\*(?![\w*])/g, "$1")
    .replace(/(?<!\w)_(?=\S)(.+?)(?<=\S)_(?!\w)/g, "$1")
    .replace(/\uE000(\d+)\uE001/g, (_, index: string) => kept[Number(index)]);
}
