package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.push.FirebaseConfig
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Koin bindings for `core/platform`. `appModule` includes the result. Pass a [firebaseConfig] to switch FCM on, which is
 * Android only; with null, `PushTokenSource` is `NoPushTokenSource`. The app-wide Coil `ImageLoader` factory is installed
 * directly by `App()` (via `newImageLoader`), not bound here.
 * `ShareService` is bound per platform by [shareModule]. `CalendarService` and its ICS builder are bound per platform by
 * [calendarModule]. `ClipboardService` is bound per platform by [clipboardModule], and `AppVersionReader` by
 * [appVersionModule]. The app-wide `Clock` is bound here.
 */
fun platformModule(firebaseConfig: FirebaseConfig? = null): Module =
    module {
        single<Clock> { Clock.System }
        includes(pushTokenModule(firebaseConfig), shareModule(), calendarModule(), clipboardModule(), appVersionModule())
    }

/** The `PushTokenSource` binding for this platform. Android uses FCM when [firebaseConfig] is set; iOS always has none. */
internal expect fun pushTokenModule(firebaseConfig: FirebaseConfig?): Module
