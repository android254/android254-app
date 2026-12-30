package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.ids.EventId
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.seconds

private val REFRESH_EVERY = 30.seconds

suspend fun EventRepository.keepRefreshing(eventId: EventId) {
    while (currentCoroutineContext().isActive) {
        delay(REFRESH_EVERY)
        refreshEvent(eventId)
    }
}
