package ke.kotlinke.android254.core.platform.di

import ke.kotlinke.android254.core.platform.push.FirebaseConfigSource
import ke.kotlinke.android254.core.platform.push.PushArrivals
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Koin bindings for `core/platform`. `appModule` includes the result. The app binds a [FirebaseConfigSource]. FCM is on when it
 * loads a config, which is Android only; otherwise `PushTokenSource` is `NoPushTokenSource`. The app-wide Coil `ImageLoader` factory is installed
 * directly by `App()` (via `newImageLoader`), not bound here.
 * `ShareService` is bound per platform by [shareModule]. `CalendarService` and its ICS builder are bound per platform by
 * [calendarModule]. `ClipboardService` is bound per platform by [clipboardModule], `VibrationService` by
 * [vibrationModule], and `AppVersionReader` by [appVersionModule]. The app-wide `Clock` is bound here.
 */
fun platformModule(): Module =
    module {
        single<Clock> { Clock.System }
        singleOf(::PushArrivals)
        includes(pushTokenModule(), shareModule(), calendarModule(), clipboardModule(), vibrationModule(), appVersionModule())
    }

/** The `PushTokenSource` binding for this platform. Android uses FCM when [FirebaseConfigSource] loads a config; iOS always has none. */
internal expect fun pushTokenModule(): Module
