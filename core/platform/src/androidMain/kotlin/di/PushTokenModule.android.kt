package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.push.FcmPushTokenSource
import ke.kotlinke.android254.core.platform.push.FirebaseConfigSource
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual fun pushTokenModule(): Module =
    module {
        // Lambda: which source to build depends on whether the app supplied a config. Context comes from the graph.
        single<PushTokenSource> {
            when (val config = getOrNull<FirebaseConfigSource>()?.load()) {
                null -> NoPushTokenSource
                else -> FcmPushTokenSource(get(), config)
            }
        }
    }
