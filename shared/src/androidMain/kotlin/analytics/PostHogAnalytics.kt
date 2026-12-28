package ke.kotlinke.android254.analytics

import android.content.Context
import com.posthog.PersonProfiles
import com.posthog.PostHog
import com.posthog.android.PostHogAndroid
import com.posthog.android.PostHogAndroidConfig
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.di.androidContextModule
import ke.kotlinke.android254.di.initKoin
import ke.kotlinke.android254.di.workModule
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.IOException

private const val POSTHOG_ASSET = "posthog.properties"
private const val POSTHOG_HOST = "https://us.i.posthog.com"

/**
 * Starts PostHog for analytics on Android. Call it in `MainActivity.onCreate` after `initSentry` and before `initKoin`.
 *
 * The key comes from `posthog.properties` in the app's assets, which `scripts/posthog-key.sh` writes at build time.
 * With no key, nothing is set up and this returns `false`, so the app keeps the no-op [Analytics] binding.
 * Otherwise PostHog is set up with person profiles only for identified users, and every event carries the
 * `environment` super property (`development` for debug builds, `production` for release builds).
 *
 * @return true when PostHog was set up, false when there is no key.
 */
fun initPostHog(
    context: Context,
    isDebug: Boolean,
): Boolean {
    val key = posthogApiKey(readPostHogProperties(context)) ?: return false
    val config =
        PostHogAndroidConfig(projectToken = key, host = POSTHOG_HOST).apply {
            personProfiles = PersonProfiles.IDENTIFIED_ONLY
            // `$screen` comes only from ScreenTracker; the SDK's Activity-level screen views would duplicate it.
            captureScreenViews = false
        }
    PostHogAndroid.setup(context, config)
    val environment =
        if (isDebug) {
            "development"
        } else {
            "production"
        }
    PostHog.register("environment", environment)
    return true
}

private fun readPostHogProperties(context: Context): String? =
    try {
        context.assets
            .open(POSTHOG_ASSET)
            .bufferedReader()
            .use { it.readText() }
    } catch (error: IOException) {
        // The asset is missing in builds without a key.
        null
    }

/**
 * Starts Koin with the PostHog [Analytics] binding and the Android [context]. Call it only when [initPostHog] returned true.
 */
fun initKoinWithPostHog(context: Context) {
    initKoin(listOf(postHogModule(), androidContextModule(context), workModule))
}

private fun postHogModule(): Module =
    module {
        single<Analytics> { PostHogAnalytics() }
    }

/**
 * [Analytics] on Android, forwarding to the PostHog SDK set up by [initPostHog].
 */
class PostHogAnalytics : Analytics {
    override fun track(
        event: String,
        properties: Map<String, Any>,
    ) {
        PostHog.capture(event, properties = properties)
    }

    override fun screen(
        name: String,
        properties: Map<String, Any>,
    ) {
        PostHog.screen(name, properties = properties)
    }
}
