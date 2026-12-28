package ke.kotlinke.android254.core.data.support

import ke.kotlinke.android254.core.network.common.ItemsDto
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.events.EventDto
import ke.kotlinke.android254.core.network.events.EventsApi
import ke.kotlinke.android254.core.network.events.SessionDto
import ke.kotlinke.android254.core.network.people.MemberSummaryDto
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.CompletableDeferred

/**
 * A hand-written [EventsApi] for tests. Each function answers from its own queue of replies, in the order they were
 * queued. Queue a reply with an optional [CompletableDeferred] gate: the call then waits on the gate before it returns,
 * so a test can observe what was cached before the fresh reply arrives. A call with an empty queue fails the test.
 */
class FakeEventsApi : EventsApi {
    val chapterEvents = Replies<PageDto<EventDto>>("getChapterEvents")
    val event = Replies<EventDto>("getEvent")
    val attendees = Replies<PageDto<MemberSummaryDto>>("getAttendees")
    val sessions = Replies<ItemsDto<SessionDto>>("getSessions")
    val session = Replies<SessionDto>("getSession")

    override suspend fun getChapterEvents(
        chapterId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<EventDto>> = chapterEvents.next()

    override suspend fun getEvent(id: String): NetworkResult<EventDto> = event.next()

    override suspend fun getAttendees(
        eventId: String,
        cursor: String?,
        limit: Int?,
    ): NetworkResult<PageDto<MemberSummaryDto>> = attendees.next()

    override suspend fun getSessions(eventId: String): NetworkResult<ItemsDto<SessionDto>> = sessions.next()

    override suspend fun getSession(id: String): NetworkResult<SessionDto> = session.next()

    /** How many calls each function has received and how many replies each still has queued, for a timeout message. */
    fun describeReceived(): String =
        listOf(chapterEvents, event, attendees, sessions, session).joinToString(prefix = "fake API: ", separator = ", ") {
            "${it.name}(received=${it.received}, queued=${it.remaining})"
        }
}

/** The queued replies of one [FakeEventsApi] function. */
class Replies<T>(
    val name: String,
) {
    private val queue = ArrayDeque<Pair<NetworkResult<T>, CompletableDeferred<Unit>?>>()
    private var calls = 0

    /** How many replies are still queued, so a test can check that a call never happened. */
    val remaining: Int get() = queue.size

    /** How many calls have reached this function, whether or not they found a reply. */
    val received: Int get() = calls

    /** Queues [result] as the next reply. A call that receives it waits for [gate] to complete first, if one is given. */
    fun enqueue(
        result: NetworkResult<T>,
        gate: CompletableDeferred<Unit>? = null,
    ) {
        queue.addLast(result to gate)
    }

    internal suspend fun next(): NetworkResult<T> {
        calls++
        val (result, gate) = queue.removeFirstOrNull() ?: error("No reply queued for $name")
        gate?.await()
        return result
    }
}
