package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import org.koin.core.module.Module
import org.koin.dsl.module

/** iOS has no FCM source yet, so push is always off. */
internal actual fun pushTokenModule(): Module =
    module {
        // Lambda: NoPushTokenSource is an object, so no reference can supply it.
        single<PushTokenSource> { NoPushTokenSource }
    }
