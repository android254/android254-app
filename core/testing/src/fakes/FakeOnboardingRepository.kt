package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeOnboardingRepository(
    done: Boolean = false,
) : OnboardingRepository {
    private val doneState = MutableStateFlow(done)

    override val onboardingDone: Flow<Boolean> = doneState

    override suspend fun completeOnboarding(): DomainResult<Boolean> {
        doneState.value = true
        return DomainResult.Success(true)
    }
}
