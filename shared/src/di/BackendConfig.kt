package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

/**
 * Where the backend lives. The `/v1` API is served by the Supabase project's Edge Functions, so its origin is
 * [functionsUrl] of the project URL, and `NetworkConfig` adds `/v1`.
 */
object BackendConfig {
    /** The API origin for a Supabase project URL: `https://<ref>.supabase.co` → `https://<ref>.supabase.co/functions`. */
    fun functionsUrl(supabaseUrl: String): String = "${supabaseUrl.trimEnd('/')}/functions"

    /** Used by every build when `supabase.properties` is missing, i.e. `scripts/supabase-key.sh` wasn't run. It can't sign in. */
    val placeholderSupabaseConfig = SupabaseConfig(url = "https://example.supabase.co", publishableKey = "")

    /**
     * Whether background sync and resend are scheduled. Off while repositories still read fakes, so no work runs against
     * fake data. The change that moves `EventRepository` to its real class flips this to `true`.
     */
    const val BACKGROUND_WORK_ENABLED = false
}
