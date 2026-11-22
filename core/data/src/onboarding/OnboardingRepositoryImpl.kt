package ke.kotlinke.android254.core.data.onboarding

import ke.kotlinke.android254.core.data.sync.suspendRunCatching
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import kotlinx.coroutines.flow.Flow

internal class OnboardingRepositoryImpl(
    private val appPreferences: AppPreferences,
) : OnboardingRepository {
    override val onboardingDone: Flow<Boolean> = appPreferences.onboardingDone

    override suspend fun completeOnboarding(): DomainResult<Boolean> =
        suspendRunCatching { appPreferences.setOnboardingDone(true) }
            .fold(
                onSuccess = { DomainResult.Success(true) },
                onFailure = { DomainResult.Failure(DomainError.Unknown(it.message)) },
            )
}
