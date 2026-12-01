package ke.kotlinke.android254.core.testing.fakes

import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.call
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeOnboardingRepository(
    done: Boolean = false,
    private val conditions: FakeConditions = FakeConditions(),
) : OnboardingRepository {
    private val doneState = MutableStateFlow(done)

    override val onboardingDone: Flow<Boolean> = doneState

    override suspend fun completeOnboarding(): DomainResult<Boolean> =
        conditions.call {
            doneState.value = true
            DomainResult.Success(true)
        }
}
