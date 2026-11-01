package ke.kotlinke.android254.core.network.auth

import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * The token pair the backend issues on sign-in and refresh (`AuthTokens` in the contract).
 *
 * @property accessToken sent as the `Authorization: Bearer` header on member calls.
 * @property refreshToken exchanged at `auth/refresh` for a new pair once the access token expires.
 * @property expiresAt when [accessToken] stops being valid.
 * @property memberId the signed-in member's id.
 */
@Serializable
data class AuthTokensDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Instant,
    val memberId: String,
)
