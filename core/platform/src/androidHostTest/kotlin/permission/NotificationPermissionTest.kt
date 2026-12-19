package ke.kotlinke.android254.core.platform.permission

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.push.NoPushTokenSource
import ke.kotlinke.android254.core.platform.push.PushTokenSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationPermissionTest {
    private val context: Context = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = shadowOf(context.getSystemService(NotificationManager::class.java))

    @Test
    fun withNotificationsOnTheStatusIsGranted() {
        notifications.setNotificationsEnabled(true)

        assertEquals(NotificationPermissionStatus.Granted, notificationPermissionStatus(context, PushOn))
    }

    @Test
    fun withNotificationsOffTheStatusIsNotGranted() {
        notifications.setNotificationsEnabled(false)

        assertEquals(NotificationPermissionStatus.NotGranted, notificationPermissionStatus(context, PushOn))
    }

    @Test
    fun aBuildWithoutPushHasNothingToAskFor() {
        notifications.setNotificationsEnabled(false)

        assertEquals(NotificationPermissionStatus.Unavailable, notificationPermissionStatus(context, NoPushTokenSource))
    }

    private object PushOn : PushTokenSource {
        override val tokens: Flow<String?> = emptyFlow()

        override suspend fun deleteToken(): DomainResult<Boolean> = DomainResult.Success(true)
    }
}
