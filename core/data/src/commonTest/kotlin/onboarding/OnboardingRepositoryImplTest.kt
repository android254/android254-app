package ke.kotlinke.android254.core.data.onboarding

import ke.kotlinke.android254.core.data.support.FakeMembersApi
import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class OnboardingRepositoryImplTest : RobolectricTests() {
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "onboarding-${Random.nextLong()}.preferences_pb"
    private val preferences = createAppPreferences(preferencesPath)
    private val auth = TestAuthRepository(AuthDomain.SignedIn(MemberId(MEMBER)))
    private val membersApi = FakeMembersApi()
    private val repository = OnboardingRepositoryImpl(auth, membersApi, preferences)

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun aMemberWhoNeverFinishedOnboardingIsNotDone() =
        runTest {
            membersApi.getMeReplies.enqueue(NetworkResult.Success(member(MEMBER, onboarded = false)))

            assertFalse(repository.onboardingDone.first())
        }

    @Test
    fun aMemberWhoFinishedOnAnotherPhoneIsDone() =
        runTest {
            membersApi.getMeReplies.enqueue(NetworkResult.Success(member(MEMBER, onboarded = true)))

            assertTrue(repository.onboardingDone.first())
            assertEquals(MEMBER, preferences.onboardedMemberId.first())
        }

    @Test
    fun aMemberWhoFinishedOnThisPhoneIsDoneWithoutAskingTheServer() =
        runTest {
            preferences.setOnboardedMemberId(MEMBER)

            assertTrue(repository.onboardingDone.first())
            assertEquals(0, membersApi.getMeReplies.received)
        }

    @Test
    fun anotherAccountOnThePhoneStillGetsOnboarding() =
        runTest {
            preferences.setOnboardedMemberId("someone-else")
            membersApi.getMeReplies.enqueue(NetworkResult.Success(member(MEMBER, onboarded = false)))

            assertFalse(repository.onboardingDone.first())
        }

    @Test
    fun anUnreachableServerMeansNotDone() =
        runTest {
            membersApi.getMeReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))

            assertFalse(repository.onboardingDone.first())
        }

    @Test
    fun aGuestIsNeverOnboarded() =
        runTest {
            auth.state.value = AuthDomain.Guest

            assertFalse(repository.onboardingDone.first())
            assertEquals(0, membersApi.getMeReplies.received)
        }

    @Test
    fun completingOnboardingSavesItOnTheServerAndMarksItDone() =
        runTest {
            membersApi.completeOnboardingReplies.enqueue(NetworkResult.Success(member(MEMBER, onboarded = true)))

            assertEquals(DomainResult.Success(true), repository.completeOnboarding())
            assertTrue(repository.onboardingDone.first())
        }

    @Test
    fun aFailedSaveIsReportedAndOnboardingIsNotDone() =
        runTest {
            membersApi.completeOnboardingReplies.enqueue(NetworkResult.Failure(NetworkError.Unreachable))
            membersApi.getMeReplies.enqueue(NetworkResult.Success(member(MEMBER, onboarded = false)))

            assertEquals(DomainResult.Failure(DomainError.Network), repository.completeOnboarding())
            assertFalse(repository.onboardingDone.first())
        }

    private fun member(
        id: String,
        onboarded: Boolean,
    ): MemberDto =
        MemberDto(
            id = id,
            displayName = "Wanjiru Kamau",
            githubHandle = "wkamau",
            avatarUrl = null,
            headline = null,
            bio = null,
            homeChapterId = null,
            followedChapterIds = emptyList(),
            topicIds = emptyList(),
            links = emptyList(),
            openToWork = false,
            joinedOn = LocalDate(2026, 11, 22),
            onboardingCompletedAt = Instant.parse("2026-11-22T08:40:00Z").takeIf { onboarded },
        )

    private class TestAuthRepository(
        initial: AuthDomain,
    ) : AuthRepository {
        val state = MutableStateFlow(initial)

        override val auth: Flow<AuthDomain> = state

        override suspend fun githubSignInUrl(): DomainResult<String> = DomainResult.Success("")

        override suspend fun githubLinkUrl(): DomainResult<String> = DomainResult.Success("")

        override suspend fun completeGithubSignIn(code: String): DomainResult<Boolean> = DomainResult.Success(true)

        override suspend fun continueAsGuest(): DomainResult<Boolean> = DomainResult.Success(true)

        override suspend fun signOut(): DomainResult<Boolean> = DomainResult.Success(true)
    }

    private companion object {
        const val MEMBER = "member-1"
    }
}
