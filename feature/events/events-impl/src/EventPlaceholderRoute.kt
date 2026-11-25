package ke.kotlinke.android254.feature.events.impl

import androidx.compose.runtime.Composable
import ke.kotlinke.android254.feature.events.impl.detail.EventDetailRoute

@Composable
internal fun EventPlaceholderRoute(eventId: String) {
    EventDetailRoute(eventId)
}
