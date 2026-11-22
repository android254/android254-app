package ke.kotlinke.android254.demo

import ke.kotlinke.android254.core.domain.auth.AuthRepository
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.testing.fakes.FakeAuthRepository
import ke.kotlinke.android254.core.testing.fakes.FakeOnboardingRepository
import org.koin.core.Koin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

const val DEMO_MODE_ARGUMENT = "demo"

class DemoModeSwitch {
    var enabled: Boolean = false
        private set

    fun enable() {
        enabled = true
    }
}

// Only auth and onboarding are overridden here: their real classes are internal to core/data. Members, chapters and
// topics read DemoModeSwitch in repositoryModule, since a second Koin definition of them in shared clashes on iOS.
internal val demoModule =
    module {
        // Lambdas: the fakes have defaulted parameters, so no constructor reference resolves them.
        single<AuthRepository> { FakeAuthRepository(get(), conditions = get()) }
        single<OnboardingRepository> { FakeOnboardingRepository(done = true, conditions = get()) }
    }

private var demoModeKoin: Koin? = null

fun enableDemoMode() {
    val koin = KoinPlatformTools.defaultContext().get()
    if (demoModeKoin !== koin) {
        koin.get<DemoModeSwitch>().enable()
        koin.loadModules(listOf(demoModule), allowOverride = true)
        demoModeKoin = koin
    }
}
