package ke.kotlinke.android254.di

/**
 * The backend origin the app talks to, without `/v1`. A placeholder until the real host is set: `docs/api/contract.md`
 * names no host, only the `/v1` base path.
 */
object BackendConfig {
    const val BASE_URL = "https://api.example.com"
}
