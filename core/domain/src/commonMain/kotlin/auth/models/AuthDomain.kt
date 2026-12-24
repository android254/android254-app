package ke.kotlinke.android254.core.domain.auth.models

import ke.kotlinke.android254.core.domain.ids.MemberId

sealed interface AuthDomain {
    data object SignedOut : AuthDomain

    data object Guest : AuthDomain

    data class SignedIn(
        val memberId: MemberId,
        val email: String? = null,
    ) : AuthDomain
}
