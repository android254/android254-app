import { invalid } from "./http.ts";
import { failOn, serviceClient } from "./supabase.ts";

const bucket = "avatars";
const maxBytes = 1024 * 1024;

// The local stack's functions see an address that only works inside Docker.
const publicUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace("http://kong:8000", "http://127.0.0.1:54321");

const startsWith = (bytes: Uint8Array, start: number[], at = 0) => start.every((byte, index) => bytes[at + index] === byte);

function photoType(bytes: Uint8Array): { type: string; extension: string } | null {
  if (startsWith(bytes, [0xff, 0xd8, 0xff])) {
    return { type: "image/jpeg", extension: "jpg" };
  }
  if (startsWith(bytes, [0x89, 0x50, 0x4e, 0x47])) {
    return { type: "image/png", extension: "png" };
  }
  if (startsWith(bytes, [0x52, 0x49, 0x46, 0x46]) && startsWith(bytes, [0x57, 0x45, 0x42, 0x50], 8)) {
    return { type: "image/webp", extension: "webp" };
  }
  return null;
}

async function setAvatarUrl(memberId: string, avatarUrl: string | null) {
  const { error } = await serviceClient().from("members").update({ avatar_url: avatarUrl }).eq("id", memberId);
  failOn(error);
}

export async function savePhoto(memberId: string, req: Request) {
  if (Number(req.headers.get("Content-Length") ?? 0) > maxBytes) {
    throw invalid("photo", "Use a photo of up to 1 MB.");
  }
  const bytes = new Uint8Array(await req.arrayBuffer());
  if (bytes.length > maxBytes) {
    throw invalid("photo", "Use a photo of up to 1 MB.");
  }
  const kind = photoType(bytes);
  if (!kind) {
    throw invalid("photo", "Use a JPEG, PNG or WebP photo.");
  }
  // A new name each time, so nobody keeps seeing a cached old photo.
  const path = `${memberId}/${crypto.randomUUID()}.${kind.extension}`;
  const { error } = await serviceClient().storage.from(bucket).upload(path, bytes, { contentType: kind.type });
  failOn(error);
  await setAvatarUrl(memberId, `${publicUrl}/storage/v1/object/public/${bucket}/${path}`);
  await deletePhotos(memberId, path);
}

export async function restoreGithubPhoto(memberId: string) {
  const { data, error } = await serviceClient().auth.admin.getUserById(memberId);
  failOn(error);
  const github = data.user?.identities?.find(({ provider }) => provider === "github");
  const address = github?.identity_data?.avatar_url;
  await setAvatarUrl(memberId, typeof address === "string" && address ? address : null);
  await deletePhotos(memberId);
}

export async function deletePhotos(memberId: string, except?: string) {
  const files = serviceClient().storage.from(bucket);
  const { data, error } = await files.list(memberId);
  failOn(error);
  const paths = (data ?? []).map(({ name }) => `${memberId}/${name}`).filter((path) => path !== except);
  if (paths.length > 0) {
    failOn((await files.remove(paths)).error);
  }
}
