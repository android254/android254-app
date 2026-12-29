package ke.kotlinke.android254.feature.notifications.impl.inbox

import androidx.paging.LoadState
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.feature.notifications.impl.inbox.viewmodel.NotificationsFilter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InboxMessageTest {
    private val error = LoadState.Error(IllegalStateException("server"))
    private val unreachable = LoadState.Error(DomainException(DomainError.Network))
    private val more = LoadState.NotLoading(endOfPaginationReached = false)
    private val end = LoadState.NotLoading(endOfPaginationReached = true)

    @Test
    fun `cached items show while a refresh is loading or has failed`() {
        assertNull(message(refresh = LoadState.Loading, append = more, itemCount = 3))
        assertNull(message(refresh = error, append = more, itemCount = 3))
    }

    @Test
    fun `the first load shows as loading`() {
        assertEquals(InboxMessage.Loading, message(refresh = LoadState.Loading, append = more))
    }

    @Test
    fun `a failed first load shows the error`() {
        assertEquals(InboxMessage.Error(offline = false), message(refresh = error, append = more))
        assertEquals(InboxMessage.Error(offline = true), message(refresh = unreachable, append = more))
    }

    @Test
    fun `an empty filter keeps loading until the last page`() {
        assertEquals(InboxMessage.Loading, message(refresh = more, append = more))
        assertEquals(InboxMessage.Loading, message(refresh = more, append = LoadState.Loading))
        assertEquals(InboxMessage.Error(offline = false), message(refresh = more, append = error))
        assertEquals(InboxMessage.Error(offline = true), message(refresh = more, append = unreachable))
        assertEquals(InboxMessage.Empty(NotificationsFilter.Talks), message(refresh = more, append = end))
    }

    private fun message(
        refresh: LoadState,
        append: LoadState,
        itemCount: Int = 0,
    ): InboxMessage? = inboxMessage(refresh = refresh, append = append, itemCount = itemCount, filter = NotificationsFilter.Talks)
}
