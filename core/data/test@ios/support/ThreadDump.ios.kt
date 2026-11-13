package ke.kotlinke.android254.core.data.support

/** Unverified: iOS tests are deferred (Xcode uninstalled). Kotlin/Native has no cross-thread stack dump. */
actual fun threadDump(): String = "Thread dump is not available on iOS."
