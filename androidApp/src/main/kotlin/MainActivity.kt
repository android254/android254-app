package ke.kotlinke.android254

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import ke.kotlinke.android254.core.ui.components.LocalStagingBuild
import ke.kotlinke.android254.demo.AFTER_MEETUP_ARGUMENT
import ke.kotlinke.android254.demo.DEMO_MODE_ARGUMENT
import ke.kotlinke.android254.demo.EVENT_DAY_ARGUMENT
import ke.kotlinke.android254.demo.enableDemoMode
import ke.kotlinke.android254.navigation.handleDeepLink
import ke.kotlinke.android254.navigation.push.handlePushIntent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val isDebug = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (isDebug && intent.getBooleanExtra(DEMO_MODE_ARGUMENT, false)) {
            enableDemoMode(
                eventDay = intent.getBooleanExtra(EVENT_DAY_ARGUMENT, false),
                afterMeetup = intent.getBooleanExtra(AFTER_MEETUP_ARGUMENT, false),
            )
        }
        if (savedInstanceState == null) {
            intent.data?.toString()?.let(::handleDeepLink)
            handlePushIntent(intent)
        }
        val stagingBuild = resources.getBoolean(R.bool.staging_build)
        setContent {
            CompositionLocalProvider(LocalStagingBuild provides stagingBuild) {
                App()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.toString()?.let(::handleDeepLink)
        handlePushIntent(intent)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    AppPreview()
}
