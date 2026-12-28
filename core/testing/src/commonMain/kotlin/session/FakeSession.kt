package ke.kotlinke.android254.core.testing.session

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The viewer's session for the fake repositories. Every fake with guest rules reads its [state], so one instance is
 * shared across them: setting the state here changes what all of them allow.
 *
 * Seed it through [initial] to start as someone else, such as `FakeSession(AuthDomain.Guest)` to test guest behaviour.
 *
 * @param initial the state the session starts in. Defaults to signed in as [Fixtures.me].
 */
class FakeSession(
    initial: AuthDomain = AuthDomain.SignedIn(Fixtures.me.id),
) {
    private val mutableState = MutableStateFlow(initial)

    /** The viewer's current [AuthDomain]. Emits the latest value on every [set]. */
    val state: StateFlow<AuthDomain> = mutableState.asStateFlow()

    /** The signed-in member's ID, or null when the viewer is signed out or browsing as a guest. */
    val signedInMemberId: MemberId?
        get() = (mutableState.value as? AuthDomain.SignedIn)?.memberId

    /**
     * Replaces the viewer's state.
     *
     * @param state the new state, such as `AuthDomain.Guest` or `AuthDomain.SignedIn(memberId)`.
     */
    fun set(state: AuthDomain) {
        mutableState.value = state
    }
}
