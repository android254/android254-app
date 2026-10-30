package ke.kotlinke.android254.monitoring

import io.sentry.kotlin.multiplatform.Sentry

private const val SENTRY_DSN =
    "https://7d6b6368780942b8ad8aa9e0d82f29cb@o4510557187604480.ingest.de.sentry.io/4512344186093648"

private const val SENTRY_APP_ID = "ke.kotlinke.android254"

/**
 * Builds the release string Sentry uses to match events to a build: `ke.kotlinke.android254@<versionName>+<versionCode>`.
 */
fun sentryRelease(
    versionName: String,
    versionCode: String,
): String = "$SENTRY_APP_ID@$versionName+$versionCode"

/**
 * The Sentry environment for a build: `development` for debug builds, `production` for release builds.
 */
fun sentryEnvironment(isDebug: Boolean): String =
    if (isDebug) {
        "development"
    } else {
        "production"
    }

/**
 * The share of transactions Sentry keeps. Debug builds keep all of them so tracing is visible while
 * developing; release builds keep 20% to hold event volume and cost down.
 */
fun sentryTracesSampleRate(isDebug: Boolean): Double =
    if (isDebug) {
        1.0
    } else {
        0.2
    }

/**
 * Starts Sentry for errors and tracing. Call it first thing at app start on every platform.
 *
 * Safe to call more than once: it only initialises the SDK while it is still disabled.
 * On Android the SDK gets its context from its own content provider, so no Context is passed here.
 *
 * @param isDebug true for debug builds (environment "development"), false for release builds ("production").
 * @param release the value for `options.release`, built with [sentryRelease] from the platform's version.
 */
fun initSentry(
    isDebug: Boolean,
    release: String,
) {
    if (Sentry.isEnabled()) {
        return
    }
    Sentry.init { options ->
        options.dsn = SENTRY_DSN
        options.environment = sentryEnvironment(isDebug)
        // Set explicitly on every platform. The KMP SDK copies this value onto Android over the
        // release the Android SDK would derive, so leaving it unset would clear it there.
        options.release = release
        options.tracesSampleRate = sentryTracesSampleRate(isDebug)
        // PII stays off until the privacy policy decides otherwise.
        options.sendDefaultPii = false
    }
}

/**
 * Reports an exception to Sentry, such as one a toast action throws.
 */
fun reportError(throwable: Throwable) {
    Sentry.captureException(throwable)
}
