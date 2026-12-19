package ke.kotlinke.android254.feature.onboarding.impl

import ke.kotlinke.android254.feature.onboarding.api.AuthCallbackInbox
import ke.kotlinke.android254.feature.onboarding.impl.callback.AuthCallbackInboxImpl
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsViewModel
import ke.kotlinke.android254.feature.onboarding.impl.welcome.viewmodel.WelcomeViewModel
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val onboardingModule =
    module {
        singleOf(::AuthCallbackInboxImpl) { bind<AuthCallbackInbox>() }
        viewModelOf(::WelcomeViewModel)
        viewModelOf(::OnboardingStepsViewModel)
    }
