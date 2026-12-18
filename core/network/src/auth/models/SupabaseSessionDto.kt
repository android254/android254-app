package ke.kotlinke.android254.core.network.auth.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Serializable
data class SupabaseSessionDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Long,
    @SerialName("expires_at") val expiresAt: Long? = null,
    val user: SupabaseUserDto,
) {
    // Supabase normally sends expires_at; fall back to expires_in when it doesn't.
    fun toAuthTokens(now: Instant = Clock.System.now()): AuthTokensDto =
        AuthTokensDto(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAt = expiresAt?.let(Instant::fromEpochSeconds) ?: (now + expiresIn.seconds),
            memberId = user.id,
            isAnonymous = user.isAnonymous,
            email = user.email?.ifBlank { null },
        )
}

@Serializable
data class SupabaseUserDto(
    val id: String,
    @SerialName("is_anonymous") val isAnonymous: Boolean = false,
    val email: String? = null,
)
