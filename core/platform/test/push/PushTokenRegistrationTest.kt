package ke.kotlinke.android254.core.platform.push

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakePushTokenRegistrar
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class PushTokenRegistrationTest {
    private val tokens = MutableSharedFlow<String?>(extraBufferCapacity = 16)
    private val registrar = FakePushTokenRegistrar()

    @Test
    fun aNullThenATokenRegistersTheToken() =
        runTest {
            startRegistration()

            tokens.emit(null)
            tokens.emit("t1")
            runCurrent()

            assertEquals(listOf("t1"), registrar.registered)
        }

    @Test
    fun theSameTokenTwiceRegistersOnce() =
        runTest {
            startRegistration()

            tokens.emit("t1")
            tokens.emit("t1")
            runCurrent()

            assertEquals(listOf("t1"), registrar.registered)
        }

    @Test
    fun aNewTokenAfterAnotherRegistersBoth() =
        runTest {
            startRegistration()

            tokens.emit("t1")
            tokens.emit("t2")
            runCurrent()

            assertEquals(listOf("t1", "t2"), registrar.registered)
        }

    @Test
    fun aTokenAfterAFailedRegistrationStillRegisters() =
        runTest {
            startRegistration()

            registrar.failWith = DomainError.Network
            tokens.emit("t1")
            runCurrent()
            registrar.failWith = null
            tokens.emit("t2")
            runCurrent()

            assertEquals(listOf("t2"), registrar.registered)
        }

    @Test
    fun aGuestOrSignedOutViewerRegistersNothing() =
        runTest {
            startRegistration(FakeSession(AuthDomain.Guest), flowOf("t1"))
            startRegistration(FakeSession(AuthDomain.SignedOut), flowOf("t1"))

            assertEquals(emptyList(), registrar.registered)
        }

    @Test
    fun signingOutAndInAgainRegistersTheTokenAgain() =
        runTest {
            val session = FakeSession(AuthDomain.SignedIn(MemberId("member-1")))
            startRegistration(session, flowOf("t1"))
            assertEquals(listOf("t1"), registrar.registered)

            val auth = FakeAuthRepository(session)
            auth.signOut()
            runCurrent()
            auth.completeGithubSignIn("code")
            runCurrent()

            assertEquals(listOf("t1", "t1"), registrar.registered)
        }

    @Test
    fun signingOutDeletesTheToken() =
        runTest {
            val session = FakeSession(AuthDomain.SignedIn(MemberId("member-1")))
            val source = startRegistration(session)
            assertFalse(source.deleted)

            session.set(AuthDomain.SignedOut)
            runCurrent()

            assertTrue(source.deleted)
        }

    @Test
    fun aTokenThatCannotBeDeletedOfflineIsDeletedLater() =
        runTest {
            val session = FakeSession(AuthDomain.SignedIn(MemberId("member-1")))
            val source = startRegistration(session)
            source.offline = true
            session.set(AuthDomain.SignedOut)
            runCurrent()
            assertFalse(source.deleted)

            source.offline = false
            advanceTimeBy(2.minutes)

            assertTrue(source.deleted)
        }

    @Test
    fun signingInAgainStopsDeletingTheToken() =
        runTest {
            val session = FakeSession(AuthDomain.SignedOut)
            val source = FakeTokenSource(tokens).apply { offline = true }
            startRegistration(session, source)

            session.set(AuthDomain.SignedIn(MemberId("member-1")))
            runCurrent()
            source.offline = false
            advanceTimeBy(2.minutes)

            assertFalse(source.deleted)
        }

    /** Starts [PushTokenRegistration.run] in the background scope, so it keeps collecting until the test ends. */
    private fun TestScope.startRegistration(
        session: FakeSession = FakeSession(AuthDomain.SignedIn(MemberId("member-1"))),
        source: Flow<String?> = tokens,
    ): FakeTokenSource = startRegistration(session, FakeTokenSource(source))

    private fun TestScope.startRegistration(
        session: FakeSession,
        source: FakeTokenSource,
    ): FakeTokenSource {
        val registration =
            PushTokenRegistration(
                source = source,
                registrar = registrar,
                authRepository = FakeAuthRepository(session),
            )
        backgroundScope.launch { registration.run() }
        runCurrent()
        return source
    }

    private class FakeTokenSource(
        override val tokens: Flow<String?>,
    ) : PushTokenSource {
        var offline = false
        var deleted = false
            private set

        override suspend fun deleteToken(): DomainResult<Boolean> {
            if (offline) {
                return DomainResult.Failure(DomainError.Network)
            }
            deleted = true
            return DomainResult.Success(true)
        }
    }
}
