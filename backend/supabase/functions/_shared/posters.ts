import { publicImageUrl, readImage } from "./images.ts";
import { failOn, serviceClient } from "./supabase.ts";

const bucket = "event-posters";

async function setPosterUrl(eventId: string, posterUrl: string | null) {
  const { error } = await serviceClient()
    .from("events")
    .update({ cover_image_url: posterUrl, updated_at: new Date().toISOString() })
    .eq("id", eventId);
  failOn(error);
}

async function posterPaths(eventId: string): Promise<string[]> {
  const { data, error } = await serviceClient().storage.from(bucket).list(eventId);
  failOn(error);
  return (data ?? []).map(({ name }) => `${eventId}/${name}`);
}

export async function savePoster(eventId: string, req: Request) {
  const poster = await readImage(req, "poster", 2);
  // A new name each time, so nobody keeps seeing a cached old poster.
  const path = `${eventId}/${crypto.randomUUID()}.${poster.extension}`;
  const { error } = await serviceClient().storage.from(bucket).upload(path, poster.bytes, { contentType: poster.type });
  failOn(error);
  await setPosterUrl(eventId, publicImageUrl(bucket, path));
  await deletePosters(eventId, path);
}

export async function removePoster(eventId: string) {
  await setPosterUrl(eventId, null);
  await deletePosters(eventId);
}

export async function copyPoster(fromEventId: string, toEventId: string) {
  const [source] = await posterPaths(fromEventId);
  if (!source) {
    return;
  }
  const path = `${toEventId}/${crypto.randomUUID()}.${source.split(".").pop()}`;
  failOn((await serviceClient().storage.from(bucket).copy(source, path)).error);
  await setPosterUrl(toEventId, publicImageUrl(bucket, path));
}

export async function deletePosters(eventId: string, except?: string) {
  const paths = (await posterPaths(eventId)).filter((path) => path !== except);
  if (paths.length > 0) {
    failOn((await serviceClient().storage.from(bucket).remove(paths)).error);
  }
}
