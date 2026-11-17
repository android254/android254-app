package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.push.FcmPushTokenSource
import ke.kotlinke.android254.core.platform.push.FirebaseConfig
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual fun pushTokenModule(firebaseConfig: FirebaseConfig?): Module =
    module {
        if (firebaseConfig == null) {
            // Lambda: NoPushTokenSource is an object, so no reference can supply it.
            single<PushTokenSource> { NoPushTokenSource }
        } else {
            // Lambda: the config is a call argument, not a graph type, so no reference can supply it. Context comes from the graph.
            single<PushTokenSource> { FcmPushTokenSource(get(), firebaseConfig) }
        }
    }
