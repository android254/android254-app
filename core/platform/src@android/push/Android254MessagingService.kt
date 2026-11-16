package ke.kotlinke.android254.core.platform.push

import com.google.firebase.messaging.FirebaseMessagingService

/**
 * Hands each FCM token refresh to [FcmTokenRefreshes]. androidApp's manifest registers it, with `exported="false"`.
 * Auto-init is off there too, so nothing starts until a [FirebaseConfig] is supplied.
 */
class Android254MessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        FcmTokenRefreshes.publish(token)
    }
}
