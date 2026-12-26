package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import kotlin.time.Instant

fun signedInTokens(isAnonymous: Boolean = false) =
    AuthTokensDto(
        accessToken = "access",
        refreshToken = "refresh",
        expiresAt = Instant.parse("2030-01-01T00:00:00Z"),
        memberId = "member-1",
        isAnonymous = isAnonymous,
    )
