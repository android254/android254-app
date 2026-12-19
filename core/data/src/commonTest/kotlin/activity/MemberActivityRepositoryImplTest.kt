package ke.kotlinke.android254.core.data.activity

import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.data.support.inMemoryDatabase
import ke.kotlinke.android254.core.domain.activity.models.BadgeIconDomain
import ke.kotlinke.android254.core.domain.activity.models.MemberActivityDomain
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.Android254Database
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import ke.kotlinke.android254.core.network.activity.models.BadgeDto
import ke.kotlinke.android254.core.network.activity.models.MemberActivityDto
import ke.kotlinke.android254.core.network.activity.models.MentorshipSummaryDto
import ke.kotlinke.android254.core.network.activity.models.TopicCountDto
import ke.kotlinke.android254.core.network.auth.InMemoryTokenStore
import ke.kotlinke.android254.core.network.auth.models.AuthTokensDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant

class MemberActivityRepositoryImplTest : RobolectricTests() {
    private val database: Android254Database = inMemoryDatabase()
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "activity-${Random.nextLong()}.preferences_pb"
    private val preferences = createAppPreferences(preferencesPath)
    private var reply: NetworkResult<MemberActivityDto> = NetworkResult.Success(activity(earned = setOf("first_meetup")))

    @AfterTest
    fun tearDown() {
        database.close()
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun theReplyIsShown() =
        runTest {
            val activity = repository().firstActivity()

            assertEquals(8, activity.meetupsAttended)
            assertEquals(mapOf(TopicId("top_kotlin") to 4), activity.topicCounts)
            assertEquals(1, activity.mentorshipRequestCount)
            assertEquals(listOf(BadgeIconDomain.Event, BadgeIconDomain.Other), activity.badges.map { it.icon })
        }

    @Test
    fun theLastReplyIsShownOffline() =
        runTest {
            val online = repository().firstActivity()
            reply = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(online, repository().firstActivity())
        }

    @Test
    fun withNothingStoredAFailureIsReported() =
        runTest {
            reply = NetworkResult.Failure(NetworkError.Unreachable)

            assertEquals(DomainResult.Failure(DomainError.Network), repository().observeActivity().first())
        }

    @Test
    fun badgesEarnedBeforeTheFirstLoadAreNotNew() =
        runTest {
            assertEquals(emptyList(), repository().firstActivity().newBadges())
        }

    @Test
    fun aBadgeEarnedLaterIsNewUntilItIsSeen() =
        runTest {
            val repository = repository()
            repository.markBadgesSeen(setOf(BadgeId("first_meetup")))
            reply = NetworkResult.Success(activity(earned = setOf("first_meetup", "mystery")))

            assertEquals(listOf(BadgeId("mystery")), repository.firstActivity().newBadges())

            repository.markBadgesSeen(setOf(BadgeId("mystery")))
            assertEquals(emptyList(), repository.firstActivity().newBadges())
        }

    @Test
    fun aGuestHasNoActivity() =
        runTest {
            val repository = repository(tokens(isAnonymous = true))

            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.observeActivity().first())
            assertEquals(DomainResult.Failure(DomainError.Unauthorized), repository.markBadgesSeen(emptySet()))
        }

    private fun repository(tokens: AuthTokensDto = tokens()) =
        MemberActivityRepositoryImpl(
            getMyActivity = { reply },
            memberActivityDao = database.memberActivityDao(),
            appPreferences = preferences,
            tokenStore = InMemoryTokenStore(tokens),
        )

    private suspend fun MemberActivityRepositoryImpl.firstActivity(): MemberActivityDomain = assertIs<DomainResult.Success<MemberActivityDomain>>(observeActivity().first()).value

    private fun MemberActivityDomain.newBadges(): List<BadgeId> = badges.filter { it.isNew }.map { it.id }

    private fun tokens(isAnonymous: Boolean = false) =
        AuthTokensDto(
            accessToken = "access",
            refreshToken = "refresh",
            expiresAt = Instant.parse("2026-12-31T00:00:00Z"),
            memberId = "member-1",
            isAnonymous = isAnonymous,
        )

    private fun activity(earned: Set<String>) =
        MemberActivityDto(
            season = 2027,
            meetupsAttended = 8,
            sessionsAttended = 21,
            topicsExplored = 12,
            topicCounts = listOf(TopicCountDto("top_kotlin", 4)),
            mentorship = MentorshipSummaryDto(mentorCount = 1, requestCount = 1),
            badges = listOf(badge("first_meetup", "EVENT", earned), badge("mystery", "SOMETHING_NEW", earned)),
        )

    private fun badge(
        id: String,
        icon: String,
        earned: Set<String>,
    ) = BadgeDto(
        id = id,
        name = id,
        description = "",
        icon = icon,
        earnedAt = Instant.parse("2026-06-01T00:00:00Z").takeIf { id in earned },
    )
}
