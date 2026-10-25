package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.ids.MemberId

/** Whether the viewer is signed out, browsing as a guest, or signed in as a member. */
sealed interface AuthState {
    /** No session is stored. The viewer must sign in or continue as a guest. */
    data object SignedOut : AuthState

    /** The viewer is browsing without an account. */
    data object Guest : AuthState

    /**
     * The viewer is signed in.
     *
     * @property memberId the signed-in member's ID.
     */
    data class SignedIn(
        val memberId: MemberId,
    ) : AuthState
}
