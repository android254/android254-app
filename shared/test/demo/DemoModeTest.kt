package ke.kotlinke.android254.demo

import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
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
}
