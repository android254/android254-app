package ke.kotlinke.android254.core.testing.session

import ke.kotlinke.android254.core.domain.repository.AuthState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FakeSessionTest {

    @Test
    fun `set guest makes state guest and leaves no signed-in member`() {
        val session = FakeSession()

        session.set(AuthState.Guest)

        assertEquals(AuthState.Guest, session.state.value)
        assertNull(session.signedInMemberId)
    }
}
