package ke.kotlinke.android254.core.network.auth

import kotlinx.serialization.Serializable

/**
 * The body of `POST /v1/auth/refresh` (`{ "refreshToken": "..." }` in the contract).
 *
 * @property refreshToken the refresh token to exchange for a new token pair.
 */
@Serializable
data class RefreshRequestDto(
    val refreshToken: String,
)
