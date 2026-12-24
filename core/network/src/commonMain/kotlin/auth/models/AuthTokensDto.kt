package ke.kotlinke.android254.core.network.auth.models

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class AuthTokensDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresAt: Instant,
    val memberId: String,
    val isAnonymous: Boolean = false,
    val email: String? = null,
)
