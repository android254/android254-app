package ke.kotlinke.android254.di

import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

val appModule =
    module {
        single(named("appName")) { "Android254" }
    }

/** Starts Koin with [appModule]. Safe to call again: it only starts Koin when it isn't running yet. */
fun initKoin() {
    if (KoinPlatformTools.defaultContext().getOrNull() == null) {
        startKoin { modules(appModule) }
    }
}
