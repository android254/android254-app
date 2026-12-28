package ke.kotlinke.android254.core.domain.onboarding

import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

interface OnboardingRepository {
    val onboardingDone: Flow<Boolean>

    suspend fun completeOnboarding(): DomainResult<Boolean>
}
