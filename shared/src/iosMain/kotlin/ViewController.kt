package ke.kotlinke.android254

import androidx.compose.ui.window.ComposeUIViewController
import ke.kotlinke.android254.demo.AFTER_MEETUP_ARGUMENT
import ke.kotlinke.android254.demo.DEMO_MODE_ARGUMENT
import ke.kotlinke.android254.demo.EVENT_DAY_ARGUMENT
import ke.kotlinke.android254.demo.enableDemoMode
import ke.kotlinke.android254.di.initKoinForIos
import ke.kotlinke.android254.monitoring.initSentry
import ke.kotlinke.android254.monitoring.sentryRelease
import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import ke.kotlinke.android254.navigation.handleDeepLink as routeDeepLink

@OptIn(ExperimentalNativeApi::class)
fun viewController(): UIViewController {
    val bundle = NSBundle.mainBundle
    val versionName = (bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String).orEmpty()
    val versionCode = (bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String).orEmpty()
    initSentry(
        isDebug = Platform.isDebugBinary,
        release = sentryRelease(versionName = versionName, versionCode = versionCode),
    )
    initKoinForIos()
    if (Platform.isDebugBinary && NSUserDefaults.standardUserDefaults.boolForKey(DEMO_MODE_ARGUMENT)) {
        enableDemoMode(
            eventDay = NSUserDefaults.standardUserDefaults.boolForKey(EVENT_DAY_ARGUMENT),
            afterMeetup = NSUserDefaults.standardUserDefaults.boolForKey(AFTER_MEETUP_ARGUMENT),
        )
    }
    return ComposeUIViewController {
        App()
    }
}

/** Forwards an `android254://` URL from SwiftUI. Starts Koin first, so it is safe before [viewController] runs. */
fun handleDeepLink(url: String) {
    initKoinForIos()
    routeDeepLink(url)
}
