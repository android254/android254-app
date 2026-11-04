package ke.kotlinke.android254.di

/**
 * The backend origin the app talks to, without `/v1`. A placeholder until the real host is set: `docs/api/contract.md`
 * names no host, only the `/v1` base path.
 */
object BackendConfig {
    const val BASE_URL = "https://api.example.com"

    /**
     * Whether background sync and resend are scheduled. Off while repositories still read fakes, so no work runs against
     * fake data. The change that moves `EventRepository` to its real class flips this to `true`.
     */
    const val BACKGROUND_WORK_ENABLED = false
}
