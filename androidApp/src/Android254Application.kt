package ke.kotlinke.android254

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.core.content.pm.PackageInfoCompat
import ke.kotlinke.android254.analytics.initKoinWithPostHog
import ke.kotlinke.android254.analytics.initPostHog
import ke.kotlinke.android254.di.initKoinWithContext
import ke.kotlinke.android254.monitoring.initSentry
import ke.kotlinke.android254.monitoring.sentryRelease
import ke.kotlinke.android254.work.Sync

class Android254Application : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val packageInfo: PackageInfo = packageManager.getPackageInfo(packageName, 0)
        initSentry(
            isDebug = isDebug,
            release =
                sentryRelease(
                    versionName = packageInfo.versionName.orEmpty(),
                    versionCode = PackageInfoCompat.getLongVersionCode(packageInfo).toString(),
                ),
        )
        val posthogStarted = initPostHog(applicationContext, isDebug)
        if (posthogStarted) {
            initKoinWithPostHog(applicationContext)
        } else {
            initKoinWithContext(applicationContext)
        }
        Sync.initialize(applicationContext)
    }
}
