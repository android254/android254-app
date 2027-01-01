package ke.kotlinke.android254.feature.profile.impl.profile.viewmodel

import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberActivityRepository
import ke.kotlinke.android254.core.testing.fakes.FakeMemberRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTalkSubmissionRepository
import ke.kotlinke.android254.core.testing.fakes.FakeTopicRepository
import ke.kotlinke.android254.core.testing.fixtures.ActivityFixtures
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import ke.kotlinke.android254.feature.onboarding.api.AuthCallback
import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import ke.kotlinke.android254.feature.profile.api.EditProfileKey
import ke.kotlinke.android254.feature.profile.api.MentorshipsKey
import ke.kotlinke.android254.feature.profile.api.ProfileDebugLinks
import ke.kotlinke.android254.feature.profile.api.SettingsKey
import ke.kotlinke.android254.feature.talks.api.MyTalksKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private val STREAK_DAY = Instant.parse("2026-09-12T15:00:00Z")
private val LATER = Instant.parse("2026-12-15T09:00:00Z")

class ProfileViewModelTest {
    private val session = FakeSession()
    private val conditions = FakeConditions()
    private val inbox = TestCallbackInbox()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a signed-in member sees their name role and chapter city`() {
        val state = viewModel().state.value
        val header = assertNotNull(state.header)

        assertFalse(state.loading)
        assertEquals("Njeri Mwangi", header.name)
        assertEquals("Android engineer", header.role)
        assertEquals("Nairobi", header.location)
        assertTrue(header.organiser)
    }

    @Test
    fun `the member's own location wins over their chapter city`() {
        val header = viewModel(me = Fixtures.me.copy(location = "Thika")).state.value.header

        assertEquals("Thika", header?.location)
    }

    @Test
    fun `link chips are GitHub then LinkedIn then X`() {
        val links =
            listOf(
                ProfileLink(ProfileLinkType.X, "https://x.com/njeri"),
                ProfileLink(ProfileLinkType.LinkedIn, "https://www.linkedin.com/in/njeri"),
            )

        val header = viewModel(me = Fixtures.me.copy(links = links)).state.value.header

        assertEquals(
            listOf("https://github.com/njeri-mwangi", "https://www.linkedin.com/in/njeri", "https://x.com/njeri"),
            header?.links?.map { it.url },
        )
    }

    @Test
    fun `topics are listed highest count first`() {
        val topics = viewModel().state.value.topics

        assertEquals(
            listOf("Jetpack Compose" to 12, "Kotlin Multiplatform" to 8, "Testing & CI/CD" to 3),
            topics?.map { it.name to it.count },
        )
    }

    @Test
    fun `a member with no meetups is new and has no topic counts`() {
        val state =
            viewModel(
                me = Fixtures.me.copy(isOrganiser = false),
                activity = ActivityFixtures.newMemberActivity,
            ).state.value

        assertEquals(true, state.header?.newMember)
        assertEquals(listOf(null, null, null), state.topics?.map { it.count })
        assertTrue(state.badges.all { it.status == ProfileBadgeStatus.Locked })
    }

    @Test
    fun `the account line is the email when there is one`() {
        session.set(AuthDomain.SignedIn(Fixtures.me.id, email = "njeri@example.com"))

        assertEquals("njeri@example.com", viewModel().state.value.account)
    }

    @Test
    fun `the account line is the GitHub handle without an email`() {
        assertEquals("@njeri-mwangi", viewModel().state.value.account)
    }

    @Test
    fun `a guest sees no profile`() {
        session.set(AuthDomain.Guest)

        val state = viewModel().state.value

        assertTrue(state.guest)
        assertNull(state.header)
        assertFalse(state.loading)
    }

    @Test
    fun `a guest who signs in stays a guest and opens the GitHub link page`() =
        runTest {
            session.set(AuthDomain.Guest)
            val viewModel = viewModel()

            viewModel.onEvent(ProfileEvent.SignInClicked)

            assertEquals(ProfileEffect.OpenUrl(FakeAuthRepository.LINK_URL), viewModel.effects.flow.first())
            assertEquals(AuthDomain.Guest, session.state.value)
            assertFalse(viewModel.state.value.signingIn)
        }

    @Test
    fun `a guest back from GitHub sees their profile`() {
        session.set(AuthDomain.Guest)
        val viewModel = viewModel()
        viewModel.onEvent(ProfileEvent.Shown)

        inbox.send(AuthCallback.Code("abc"))

        assertFalse(viewModel.state.value.guest)
        assertEquals(
            "Njeri Mwangi",
            viewModel.state.value.header
                ?.name,
        )
    }

    @Test
    fun `a guest whose GitHub account is already a member opens the normal sign-in`() =
        runTest {
            session.set(AuthDomain.Guest)
            val viewModel = viewModel()
            viewModel.onEvent(ProfileEvent.Shown)

            inbox.send(AuthCallback.AccountExists)

            assertEquals(ProfileEffect.OpenUrl(FakeAuthRepository.SIGN_IN_URL), viewModel.effects.flow.first())
        }

    @Test
    fun `a guest whose sign-in fails sees a message`() =
        runTest {
            session.set(AuthDomain.Guest)
            val viewModel = viewModel()
            viewModel.onEvent(ProfileEvent.Shown)

            inbox.send(AuthCallback.Error("access_denied"))

            assertEquals(ProfileEffect.ShowMessage(ProfileMessage.SignInFailed), viewModel.effects.flow.first())
            assertTrue(viewModel.state.value.guest)
        }

    @Test
    fun `a sign-in answer waits until the profile is on screen`() {
        session.set(AuthDomain.Guest)
        val viewModel = viewModel()
        viewModel.onEvent(ProfileEvent.Shown)
        viewModel.onEvent(ProfileEvent.Hidden)

        inbox.send(AuthCallback.Code("abc"))
        assertTrue(viewModel.state.value.guest)

        viewModel.onEvent(ProfileEvent.Shown)
        assertFalse(viewModel.state.value.guest)
    }

    @Test
    fun `a failed profile shows an error and Retry loads it`() {
        conditions.set(FakeConditionsState(readFailure = DomainError.Network))
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.failed)
        assertTrue(viewModel.state.value.offline)

        conditions.set(FakeConditionsState(readFailure = DomainError.Unknown(null)))
        viewModel.onEvent(ProfileEvent.RetryClicked)
        assertTrue(viewModel.state.value.failed)
        assertFalse(viewModel.state.value.offline)

        conditions.set(FakeConditionsState())
        viewModel.onEvent(ProfileEvent.RetryClicked)

        assertFalse(viewModel.state.value.failed)
        assertNotNull(viewModel.state.value.header)
    }

    @Test
    fun `a failed activity keeps the profile and shows no numbers`() {
        val activityConditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))

        val state = viewModel(activityConditions = activityConditions).state.value

        assertTrue(state.activityFailed)
        assertTrue(state.activityOffline)
        assertNotNull(state.header)
        assertNull(state.journey)
        assertTrue(state.badges.isEmpty())
    }

    @Test
    fun `an activity the server refuses is not blamed on the connection`() {
        val activityConditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Unknown(null)))

        val state = viewModel(activityConditions = activityConditions).state.value

        assertTrue(state.activityFailed)
        assertFalse(state.activityOffline)
    }

    @Test
    fun `a new badge waits until it is on screen then unlocks once`() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val streak = ActivityFixtures.streakBadge.id
            val viewModel = viewModel(seenBadges = setOf(ActivityFixtures.firstMeetupBadge.id))
            advanceTimeBy(1.seconds)
            assertEquals(ProfileBadgeStatus.ReadyToUnlock, viewModel.statusOf(streak))

            viewModel.onEvent(ProfileEvent.BadgeShown(streak))
            advanceTimeBy(1.seconds)
            assertEquals(ProfileBadgeStatus.Unlocking, viewModel.statusOf(streak))

            advanceTimeBy(5.seconds)
            assertEquals(ProfileBadgeStatus.Earned, viewModel.statusOf(streak))
        }

    @Test
    fun `only a badge earned today says so`() {
        val streak = ActivityFixtures.streakBadge.id

        assertTrue(
            viewModel(now = STREAK_DAY)
                .state.value.badges
                .first { it.id == streak }
                .earnedToday,
        )
        assertFalse(
            viewModel(now = LATER)
                .state.value.badges
                .first { it.id == streak }
                .earnedToday,
        )
    }

    @Test
    fun `signing out ends the session`() {
        viewModel().onEvent(ProfileEvent.SignOutClicked)

        assertEquals(AuthDomain.SignedOut, session.state.value)
    }

    @Test
    fun `a failed sign out keeps the session and says so`() =
        runTest {
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel()

            viewModel.onEvent(ProfileEvent.SignOutClicked)

            assertEquals(ProfileEffect.ShowMessage(ProfileMessage.SignOutFailed), viewModel.effects.flow.first())
            assertFalse(viewModel.state.value.signingOut)
            assertTrue(session.state.value is AuthDomain.SignedIn)
        }

    @Test
    fun `rows and buttons open their screens`() =
        runTest {
            val viewModel = viewModel()
            val expected =
                mapOf(
                    ProfileEvent.EditProfileClicked to EditProfileKey,
                    ProfileEvent.AllTalksClicked to MyTalksKey,
                    ProfileEvent.MentorshipsClicked to MentorshipsKey,
                    ProfileEvent.SettingsClicked to SettingsKey,
                )

            expected.forEach { (event, key) ->
                viewModel.onEvent(event)
                assertEquals(ProfileEffect.Navigate(key), viewModel.effects.flow.first())
            }
        }

    @Test
    fun `debug entries show only when they have somewhere to go`() {
        assertFalse(viewModel().state.value.showDebugMenu)
        assertTrue(viewModel(debugLinks = ProfileDebugLinks(debugMenu = SettingsKey)).state.value.showDebugMenu)
    }

    private fun ProfileViewModel.statusOf(id: BadgeId): ProfileBadgeStatus =
        state.value.badges
            .first { it.id == id }
            .status

    private fun viewModel(
        me: Member = Fixtures.me,
        activity: MemberActivityDomain = ActivityFixtures.activity,
        activityConditions: FakeConditions = conditions,
        seenBadges: Set<BadgeId> = activity.badges.map { it.id }.toSet(),
        now: Instant = LATER,
        debugLinks: ProfileDebugLinks = ProfileDebugLinks(),
    ): ProfileViewModel =
        ProfileViewModel(
            authRepository = FakeAuthRepository(session, conditions),
            callbackInbox = inbox,
            memberRepository = FakeMemberRepository(session, members = listOf(me), conditions = conditions),
            topicRepository = FakeTopicRepository(session, conditions = conditions),
            activityRepository =
                FakeMemberActivityRepository(session, activityConditions, activity = activity, seenBadgeIds = seenBadges),
            clock =
                object : Clock {
                    override fun now(): Instant = now
                },
            debugLinks = debugLinks,
            talkSubmissionRepository = FakeTalkSubmissionRepository(session, conditions = conditions),
        )

    private class TestCallbackInbox : AuthCallbackInbox {
        private val channel = Channel<AuthCallback>(Channel.BUFFERED)

        override val callbacks: Flow<AuthCallback> = channel.receiveAsFlow()

        override fun handle(uri: String): Boolean = false

        fun send(callback: AuthCallback) {
            channel.trySend(callback)
        }
    }
}
