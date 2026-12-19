package ke.kotlinke.android254.feature.onboarding.impl.callback

import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthCallbackInboxImplTest {
    private val inbox = AuthCallbackInboxImpl()

    @Test
    fun `a callback with a code is taken and emits the code`() =
        runTest {
            assertTrue(inbox.handle("android254://auth/callback?code=abc-123"))
            assertEquals(AuthCallback.Code("abc-123"), inbox.callbacks.first())
        }

    @Test
    fun `an error in the query or the fragment emits the error`() =
        runTest {
            assertTrue(inbox.handle("android254://auth/callback?error=access_denied&error_description=denied"))
            assertEquals(AuthCallback.Error("access_denied"), inbox.callbacks.first())

            assertTrue(inbox.handle("android254://auth/callback#error=server_error"))
            assertEquals(AuthCallback.Error("server_error"), inbox.callbacks.first())
        }

    @Test
    fun `an error for a GitHub account that is already a member emits account exists`() =
        runTest {
            assertTrue(
                inbox.handle("android254://auth/callback?error=server_error&error_code=identity_already_exists#error=server_error"),
            )
            assertEquals(AuthCallback.AccountExists, inbox.callbacks.first())
        }

    @Test
    fun `a callback with neither emits a missing code error`() =
        runTest {
            assertTrue(inbox.handle("android254://auth/callback"))
            assertEquals(AuthCallback.Error("missing_code"), inbox.callbacks.first())
        }

    @Test
    fun `other links are left for navigation`() {
        assertFalse(inbox.handle("android254://events/item/3"))
        assertFalse(inbox.handle("android254://auth/callbackx?code=abc"))
        assertFalse(inbox.handle("https://example.com/auth/callback?code=abc"))
    }
}
