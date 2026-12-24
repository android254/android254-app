package ke.kotlinke.android254.core.network.fixtures

/** A Supabase session for a GitHub user, as the PKCE exchange and refresh return it (trimmed to the fields we read). */
internal const val GITHUB_SESSION_JSON = """
{
  "access_token": "eyJhbGciOi...",
  "token_type": "bearer",
  "expires_in": 3600,
  "expires_at": 1800000000,
  "refresh_token": "rt_8f2c",
  "user": {
    "id": "6f1c2a9e-0b7d-4c1e-9a52-3e0d5b8f7a11",
    "aud": "authenticated",
    "role": "authenticated",
    "is_anonymous": false,
    "user_metadata": { "user_name": "zawadi", "full_name": "Zawadi Otieno" }
  }
}
"""

/** A Supabase session for an anonymous (guest) user, as anonymous sign-up returns it. */
internal const val ANONYMOUS_SESSION_JSON = """
{
  "access_token": "eyJhbGciOi.anon",
  "token_type": "bearer",
  "expires_in": 3600,
  "expires_at": 1800000000,
  "refresh_token": "rt_anon",
  "user": {
    "id": "0b9e7d3c-5a41-4f2e-8c6d-1a2b3c4d5e6f",
    "aud": "authenticated",
    "role": "authenticated",
    "is_anonymous": true
  }
}
"""
