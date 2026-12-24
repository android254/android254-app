package ke.kotlinke.android254.core.data.auth

import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError

internal const val SIGN_IN_CODE_FIELD = "code"

internal fun AuthTokensDto?.toAuthDomain(): AuthDomain =
    when {
        this == null -> AuthDomain.SignedOut
        isAnonymous -> AuthDomain.Guest
        else -> AuthDomain.SignedIn(MemberId(memberId), email)
    }

internal fun NetworkError.toSignInError(): DomainError =
    when {
        this == NetworkError.NotFound ||
            this is NetworkError.Validation ||
            (this is NetworkError.Unknown && status in 400..499) -> invalidSignInCode()

        else -> toDomainError()
    }

internal fun invalidSignInCode(reason: String = "The sign-in code expired or was already used."): DomainError = DomainError.Validation(field = SIGN_IN_CODE_FIELD, reason = reason)
