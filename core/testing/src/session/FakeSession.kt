package ke.kotlinke.android254.core.testing.session

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.repository.AuthState
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The viewer's session for the fake repositories. Every fake with guest rules reads its [state], so one instance is
 * shared across them: setting the state here changes what all of them allow.
 *
 * Seed it through [initial] to start as someone else, such as `FakeSession(AuthState.Guest)` to test guest behaviour.
 *
 * @param initial the state the session starts in. Defaults to signed in as [Fixtures.me].
 */
class FakeSession(
    initial: AuthState = AuthState.SignedIn(Fixtures.me.id),
) {
    private val mutableState = MutableStateFlow(initial)

    /** The viewer's current [AuthState]. Emits the latest value on every [set]. */
    val state: StateFlow<AuthState> = mutableState.asStateFlow()

    /** The signed-in member's ID, or null when the viewer is signed out or browsing as a guest. */
    val signedInMemberId: MemberId?
        get() = (mutableState.value as? AuthState.SignedIn)?.memberId

    /**
     * Replaces the viewer's state.
     *
     * @param state the new state, such as `AuthState.Guest` or `AuthState.SignedIn(memberId)`.
     */
    fun set(state: AuthState) {
        mutableState.value = state
    }
}
