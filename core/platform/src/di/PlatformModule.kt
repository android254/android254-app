package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.push.FirebaseConfig
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Koin bindings for `core/platform`. `appModule` includes the result. Pass a [firebaseConfig] to switch FCM on, which is
 * Android only; with null, `PushTokenSource` is `NoPushTokenSource`. The app-wide Coil `ImageLoader` factory is installed
 * directly by `App()` (via `newImageLoader`), not bound here. `ShareService` is bound per platform by [shareModule].
 */
fun platformModule(firebaseConfig: FirebaseConfig? = null): Module =
    module {
        includes(pushTokenModule(firebaseConfig), shareModule())
    }

/** The `PushTokenSource` binding for this platform. Android uses FCM when [firebaseConfig] is set; iOS always has none. */
internal expect fun pushTokenModule(firebaseConfig: FirebaseConfig?): Module
