package ke.kotlinke.android254.core.platform.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import org.koin.mp.KoinPlatformTools

/**
 * Hands each FCM token refresh to [FcmTokenRefreshes], and shows a push that arrives while the app is open. Firebase shows the
 * others itself, except a time alert, which always comes here because its buttons need the app. androidApp's manifest registers it, with `exported="false"`. Auto-init is off there too, so nothing starts
 * until a [FirebaseConfig] is supplied.
 */
class Android254MessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        FcmTokenRefreshes.publish(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val timeAlert = timeAlertOf(message.data)
        if (timeAlert != null) {
            showTimeAlert(this, timeAlert, runBlocking { timeAlertLabels() })
        } else {
            val notification = message.notification ?: return
            showPush(this, notification.title, notification.body, message.data)
        }
        KoinPlatformTools
            .defaultContext()
            .getOrNull()
            ?.get<PushArrivals>()
            ?.publish()
    }
}
