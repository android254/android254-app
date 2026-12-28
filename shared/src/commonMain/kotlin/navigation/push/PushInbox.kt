package ke.kotlinke.android254.navigation.push

import ke.kotlinke.android254.core.domain.ids.NotificationId
import ke.kotlinke.android254.core.ui.effects.EffectFlow
import ke.kotlinke.android254.core.ui.effects.Effects
import org.koin.mp.KoinPlatformTools

private val NOTIFICATION_ID_PATTERN = Regex("[A-Za-z0-9_-]{1,64}")

data class TappedPush(
    val notificationId: NotificationId,
    val target: String,
)

class PushInbox {
    private val mutableEffects = Effects<TappedPush>()

    val effects: EffectFlow<TappedPush> = mutableEffects

    // Any app can start the activity with these extras, and the ID ends up in a request path.
    fun send(
        notificationId: String?,
        target: String?,
    ) {
        if (notificationId != null && NOTIFICATION_ID_PATTERN.matches(notificationId)) {
            mutableEffects.send(TappedPush(NotificationId(notificationId), target.orEmpty()))
        }
    }
}

fun handlePush(
    notificationId: String?,
    target: String?,
) {
    KoinPlatformTools
        .defaultContext()
        .get()
        .get<PushInbox>()
        .send(notificationId, target)
}
