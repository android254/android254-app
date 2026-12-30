package ke.kotlinke.android254.demo

import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.di.initKoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.core.context.stopKoin
import org.koin.mp.KoinPlatformTools
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class DemoModeTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `demo mode signs in as the demo member with onboarding done`() =
        runTest {
            initKoin()
            enableDemoMode()
            val koin = KoinPlatformTools.defaultContext().get()

            assertEquals(AuthDomain.SignedIn(Fixtures.me.id), koin.get<AuthRepository>().auth.first())
            assertEquals(true, koin.get<OnboardingRepository>().onboardingDone.first())
            assertEquals(
                Fixtures.me.displayName,
                koin
                    .get<MemberRepository>()
                    .observeMe()
                    .first()
                    .getOrNull()
                    ?.displayName,
            )
            assertEquals(
                Fixtures.nairobi,
                koin
                    .get<ChapterRepository>()
                    .observeHomeChapter()
                    .first()
                    .getOrNull(),
            )
        }

    @Test
    fun `turning demo mode on twice keeps the same session`() =
        runTest {
            initKoin()
            enableDemoMode()
            val koin = KoinPlatformTools.defaultContext().get()
            val auth = koin.get<AuthRepository>()

            enableDemoMode()

            assertEquals(auth, koin.get<AuthRepository>())
        }

    @Test
    fun `event day demo mode runs the clock on the meetup morning`() {
        initKoin()
        enableDemoMode(eventDay = true)
        val koin = KoinPlatformTools.defaultContext().get()

        assertOnMeetupMorning(koin.get<Clock>().now())
    }

    @Test
    fun `after the meetup demo mode has a meetup waiting to be rated`() =
        runTest {
            initKoin()
            enableDemoMode(afterMeetup = true)
            val koin = KoinPlatformTools.defaultContext().get()

            assertEquals(
                Fixtures.meetup.id,
                koin
                    .get<RatingRepository>()
                    .meetupToRate()
                    .getOrNull()
                    ?.eventId,
            )
        }

    @Test
    fun `demo mode without event day keeps the system clock`() {
        initKoin()
        enableDemoMode()
        val koin = KoinPlatformTools.defaultContext().get()

        assertNotOnMeetupMorning(koin.get<Clock>().now())
    }

    @Test
    fun `a later call without event day keeps the event day clock`() {
        initKoin()
        enableDemoMode(eventDay = true)
        enableDemoMode()
        val koin = KoinPlatformTools.defaultContext().get()

        assertOnMeetupMorning(koin.get<Clock>().now())
    }

    @Test
    fun `a later call with event day keeps the system clock`() {
        initKoin()
        enableDemoMode()
        enableDemoMode(eventDay = true)
        val koin = KoinPlatformTools.defaultContext().get()

        assertNotOnMeetupMorning(koin.get<Clock>().now())
    }

    private val meetupMorning = Instant.parse("2027-01-23T06:20:00Z")

    private fun assertOnMeetupMorning(now: Instant) {
        assertTrue(now >= meetupMorning && now < meetupMorning + 1.minutes, "$now is not just after $meetupMorning")
    }

    private fun assertNotOnMeetupMorning(now: Instant) {
        assertTrue(now < meetupMorning, "$now should be the real time")
    }
}
