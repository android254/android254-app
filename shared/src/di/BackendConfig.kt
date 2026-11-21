package ke.kotlinke.android254.di

/**
 * The backend origin the app talks to, without `/v1`. A placeholder until the real host is set: `docs/api/contract.md`
 * names no host, only the `/v1` base path.
 */
object BackendConfig {
    const val BASE_URL = "https://api.example.com"

    /**
     * Placeholder Supabase project, unused while `AuthRepository` is bound to its fake. The next step reads the real URL
     * and publishable key from `androidApp/assets/supabase.properties` instead.
     */
    const val SUPABASE_URL = "https://example.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = ""

    /**
     * Whether background sync and resend are scheduled. Off while repositories still read fakes, so no work runs against
     * fake data. The change that moves `EventRepository` to its real class flips this to `true`.
     */
    const val BACKGROUND_WORK_ENABLED = false
}
