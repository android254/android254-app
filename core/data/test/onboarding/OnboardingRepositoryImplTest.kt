package ke.kotlinke.android254.core.data.onboarding

import ke.kotlinke.android254.core.data.support.RobolectricTests
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.createAppPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingRepositoryImplTest : RobolectricTests() {
    private val preferencesPath = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "onboarding-${Random.nextLong()}.preferences_pb"
    private val repository = OnboardingRepositoryImpl(createAppPreferences(preferencesPath))

    @AfterTest
    fun tearDown() {
        FileSystem.SYSTEM.delete(preferencesPath, mustExist = false)
    }

    @Test
    fun onboardingStartsNotDone() =
        runTest {
            assertFalse(repository.onboardingDone.first())
        }

    @Test
    fun completingOnboardingMarksItDone() =
        runTest {
            assertEquals(DomainResult.Success(true), repository.completeOnboarding())
            assertTrue(repository.onboardingDone.first())
        }
}
