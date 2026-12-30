import { createClient, type SupabaseClient } from "npm:@supabase/supabase-js@2.49.4";
import { ApiError } from "./http.ts";

const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
const publicKey = Deno.env.get("SUPABASE_ANON_KEY") ?? Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ?? "";

function bearerToken(req: Request): string | null {
  const header = req.headers.get("Authorization") ?? "";
  const match = header.match(/^Bearer\s+(.+)$/i);
  return match ? match[1].trim() : null;
}

function clientWith(token: string | null): SupabaseClient {
  return createClient(supabaseUrl, publicKey, {
    global: { headers: token ? { Authorization: `Bearer ${token}` } : {} },
    auth: { persistSession: false, autoRefreshToken: false, detectSessionInUrl: false },
  });
}

export function publicClient(): SupabaseClient {
  return clientWith(null);
}

export function serviceClient(): SupabaseClient {
  return createClient(supabaseUrl, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "", {
    auth: { persistSession: false, autoRefreshToken: false, detectSessionInUrl: false },
  });
}

// The caller's own client on a public endpoint, or null when they aren't signed in.
export function callerClient(req: Request): SupabaseClient | null {
  const token = bearerToken(req);
  return token && token !== publicKey ? clientWith(token) : null;
}

export type MemberContext = { client: SupabaseClient; memberId: string };

export async function requireMember(req: Request): Promise<MemberContext> {
  const token = bearerToken(req);
  if (!token || token === publicKey) {
    throw new ApiError("UNAUTHORIZED", "Sign in to continue.");
  }
  const client = clientWith(token);
  const { data, error } = await client.auth.getUser(token);
  if (error || !data.user) {
    throw new ApiError("UNAUTHORIZED", "The session is not valid.");
  }
  if (data.user.is_anonymous) {
    throw new ApiError("UNAUTHORIZED", "Guests cannot do this. Sign in with GitHub.");
  }
  return { client, memberId: data.user.id };
}

export function failOn(error: { message: string } | null) {
  if (error) {
    throw new Error(error.message);
  }
}
