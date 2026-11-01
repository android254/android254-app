package ke.kotlinke.android254.core.network.auth

import kotlinx.serialization.Serializable

/**
 * The body of `POST /v1/auth/github/token`: the one-time GitHub code from the callback, with the redirect URI it was
 * issued for.
 *
 * @property code the `code` query value the backend redirected back with.
 * @property redirectUri the same redirect URI the sign-in URL was built with.
 */
@Serializable
data class GitHubTokenRequestDto(
    val code: String,
    val redirectUri: String,
)

/**
 * The body of `POST /v1/auth/sign-out`.
 *
 * @property refreshToken the refresh token to revoke.
 */
@Serializable
data class SignOutRequestDto(
    val refreshToken: String,
)
