import { publicImageUrl, readImage } from "./images.ts";
import { failOn, serviceClient } from "./supabase.ts";

const bucket = "avatars";

async function setAvatarUrl(memberId: string, avatarUrl: string | null) {
  const { error } = await serviceClient().from("members").update({ avatar_url: avatarUrl }).eq("id", memberId);
  failOn(error);
}

export async function savePhoto(memberId: string, req: Request) {
  const photo = await readImage(req, "photo", 1);
  // A new name each time, so nobody keeps seeing a cached old photo.
  const path = `${memberId}/${crypto.randomUUID()}.${photo.extension}`;
  const { error } = await serviceClient().storage.from(bucket).upload(path, photo.bytes, { contentType: photo.type });
  failOn(error);
  await setAvatarUrl(memberId, publicImageUrl(bucket, path));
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
