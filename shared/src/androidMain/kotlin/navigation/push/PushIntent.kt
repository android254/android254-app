package ke.kotlinke.android254.navigation.push

import android.content.Intent
import ke.kotlinke.android254.core.platform.push.PUSH_NOTIFICATION_ID
import ke.kotlinke.android254.core.platform.push.PUSH_TARGET

fun handlePushIntent(intent: Intent) {
    // Reopening the app from Recents sends the old intent again.
    val fromRecents = (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
    if (!fromRecents) {
        handlePush(intent.getStringExtra(PUSH_NOTIFICATION_ID), intent.getStringExtra(PUSH_TARGET))
    }
}
