package ke.kotlinke.android254.core.data.onboarding

import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.preferences.AppPreferences
import ke.kotlinke.android254.core.network.people.MembersApi
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
internal class OnboardingRepositoryImpl(
    private val authRepository: AuthRepository,
    private val membersApi: MembersApi,
    private val appPreferences: AppPreferences,
) : OnboardingRepository {
    override val onboardingDone: Flow<Boolean> =
        authRepository.auth.flatMapLatest { auth ->
            when (auth) {
                is AuthDomain.SignedIn -> onboardingDoneFor(auth.memberId.value)
                AuthDomain.Guest, AuthDomain.SignedOut -> flowOf(false)
            }
        }

    override suspend fun completeOnboarding(): DomainResult<Boolean> =
        membersApi.completeOnboarding().toDomainResult { member ->
            appPreferences.setOnboardedMemberId(member.id)
            true
        }

    private fun onboardingDoneFor(memberId: String): Flow<Boolean> =
        flow {
            if (appPreferences.onboardedMemberId.first() != memberId) {
                val me = membersApi.getMe()
                if (me is NetworkResult.Success && me.value.onboardingCompletedAt != null) {
                    appPreferences.setOnboardedMemberId(me.value.id)
                }
            }
            emitAll(appPreferences.onboardedMemberId.map { it == memberId }.distinctUntilChanged())
        }
}
