package ke.kotlinke.android254.core.platform.push

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PushNotificationsTest {
    private val context: Context = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))
    private val title = "You're off the waitlist"
    private val body = "A spot opened up"
    private val notificationId = "ntf_01"
    private val target = """{"type":"EVENT","id":"evt_01"}"""

    @BeforeTest
    fun setUp() {
        val launcher = ComponentName(context.packageName, "Launcher")
        val packages = shadowOf(context.packageManager)
        packages.addActivityIfNotPresent(launcher)
        packages.addIntentFilterForActivity(launcher, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
        createEventsChannel(context, "Meetups and events")
    }

    @Test
    fun aPushIsShownAndOpensItsTarget() {
        show(mapOf(PUSH_NOTIFICATION_ID to notificationId, PUSH_TARGET to target))

        val shown = notifications.allNotifications.single()
        assertEquals(title, shown.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(body, shown.extras.getString(Notification.EXTRA_TEXT))
        val intent = shadowOf(shown.contentIntent).savedIntent
        assertEquals(notificationId, intent.getStringExtra(PUSH_NOTIFICATION_ID))
        assertEquals(target, intent.getStringExtra(PUSH_TARGET))
    }

    @Test
    fun theSamePushTwiceShowsOnce() {
        repeat(2) { show(mapOf(PUSH_NOTIFICATION_ID to notificationId)) }

        assertEquals(1, notifications.size())
    }

    @Test
    fun aPushWithoutAnIdIsNotShown() {
        show(emptyMap())

        assertEquals(0, notifications.size())
    }

    private fun show(data: Map<String, String>) = showPush(context, title, body, data)
}
