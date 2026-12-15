package ke.kotlinke.android254.di

import ke.kotlinke.android254.core.network.auth.models.SupabaseConfig

/**
 * Where the backend lives. The `/v1` API is served by the Supabase project's Edge Functions, so its origin is
 * [functionsUrl] of the project URL, and `NetworkConfig` adds `/v1`.
 */
object BackendConfig {
    /** The API origin for a Supabase project URL: `https://<ref>.supabase.co` → `https://<ref>.supabase.co/functions`. */
    fun functionsUrl(supabaseUrl: String): String = "${supabaseUrl.trimEnd('/')}/functions"

    /** Used by release builds when `supabase.properties` is missing, i.e. `scripts/supabase-key.sh` wasn't run. */
    const val SUPABASE_URL = "https://example.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = ""

    const val STAGING_SUPABASE_URL = "https://rwboreklayxvslsliztx.supabase.co"
    const val STAGING_SUPABASE_PUBLISHABLE_KEY = "sb_publishable_gyALw5JmZ5cYBXTdpcyPhQ_aA4Mz8JW"

    fun fallbackSupabaseConfig(isDebug: Boolean): SupabaseConfig =
        if (isDebug) {
            SupabaseConfig(url = STAGING_SUPABASE_URL, publishableKey = STAGING_SUPABASE_PUBLISHABLE_KEY)
        } else {
            SupabaseConfig(url = SUPABASE_URL, publishableKey = SUPABASE_PUBLISHABLE_KEY)
        }

    /**
     * Whether background sync and resend are scheduled. Off while repositories still read fakes, so no work runs against
     * fake data. The change that moves `EventRepository` to its real class flips this to `true`.
     */
    const val BACKGROUND_WORK_ENABLED = false
}
