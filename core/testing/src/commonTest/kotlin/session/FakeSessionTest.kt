package ke.kotlinke.android254.core.testing.session

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FakeSessionTest {
    @Test
    fun `set guest makes state guest and leaves no signed-in member`() {
        val session = FakeSession()

        session.set(AuthDomain.Guest)

        assertEquals(AuthDomain.Guest, session.state.value)
        assertNull(session.signedInMemberId)
    }
}
