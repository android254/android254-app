package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class AuthMappersTest {
    private fun tokens(isAnonymous: Boolean) =
        AuthTokensDto(
            accessToken = "access",
            refreshToken = "refresh",
            expiresAt = Instant.parse("2030-01-01T00:00:00Z"),
            memberId = "member-1",
            isAnonymous = isAnonymous,
        )

    @Test
    fun `no tokens is SignedOut`() {
        assertEquals(AuthDomain.SignedOut, null.toAuthDomain())
    }

    @Test
    fun `anonymous tokens are Guest`() {
        assertEquals(AuthDomain.Guest, tokens(isAnonymous = true).toAuthDomain())
    }

    @Test
    fun `member tokens are SignedIn with the member id`() {
        assertEquals(AuthDomain.SignedIn(MemberId("member-1")), tokens(isAnonymous = false).toAuthDomain())
    }

    @Test
    fun `a rejected sign-in code is a validation error on the code`() {
        listOf(
            NetworkError.NotFound,
            NetworkError.Validation(field = null, message = null),
            NetworkError.Unknown(status = 400, message = null),
            NetworkError.Unknown(status = 422, message = null),
        ).forEach { error ->
            val mapped = assertIs<DomainError.Validation>(error.toSignInError(), "$error")
            assertEquals(SIGN_IN_CODE_FIELD, mapped.field)
        }
    }

    @Test
    fun `transport and server errors keep their usual mapping`() {
        assertEquals(DomainError.Network, NetworkError.Unreachable.toSignInError())
        assertIs<DomainError.Unknown>(NetworkError.Server(status = 503, message = null).toSignInError())
        assertIs<DomainError.Unknown>(NetworkError.Unknown(status = null, message = null).toSignInError())
    }
}
