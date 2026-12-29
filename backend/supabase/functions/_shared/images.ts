import { invalid } from "./http.ts";

// The local stack's functions see an address that only works inside Docker.
const publicUrl = (Deno.env.get("SUPABASE_URL") ?? "").replace("http://kong:8000", "http://127.0.0.1:54321");

export type Image = { bytes: Uint8Array; type: string; extension: string };

const startsWith = (bytes: Uint8Array, start: number[], at = 0) => start.every((byte, index) => bytes[at + index] === byte);

function imageType(bytes: Uint8Array): { type: string; extension: string } | null {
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

export async function readImage(req: Request, field: string, maxMegabytes: number): Promise<Image> {
  const maxBytes = maxMegabytes * 1024 * 1024;
  const tooBig = () => invalid(field, `Use a ${field} of up to ${maxMegabytes} MB.`);
  if (Number(req.headers.get("Content-Length") ?? 0) > maxBytes) {
    throw tooBig();
  }
  const bytes = new Uint8Array(await req.arrayBuffer());
  if (bytes.length > maxBytes) {
    throw tooBig();
  }
  const kind = imageType(bytes);
  if (!kind) {
    throw invalid(field, `Use a JPEG, PNG or WebP ${field}.`);
  }
  return { bytes, ...kind };
}

export const publicImageUrl = (bucket: string, path: string) => `${publicUrl}/storage/v1/object/public/${bucket}/${path}`;
