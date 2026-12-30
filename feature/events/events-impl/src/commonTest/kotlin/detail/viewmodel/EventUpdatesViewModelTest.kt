package ke.kotlinke.android254.feature.events.impl.detail.viewmodel

import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.testing.fakes.FakeEventUpdateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class EventUpdatesViewModelTest {
    private val eventId = EventId("event-1")
    private val update = EventUpdateDomain("update-0", "We moved to Hall B", Instant.parse("2027-01-23T06:14:00Z"))
    private val repository = FakeEventUpdateRepository(mapOf(eventId to listOf(update)))

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `updates show with their time in Nairobi`() {
        val viewModel = EventUpdatesViewModel(eventId, repository)

        viewModel.onEvent(EventUpdatesEvent.Shown)

        assertEquals(listOf(EventUpdate("update-0", "We moved to Hall B", "23 Jan, 9:14 AM")), viewModel.state.value.updates)
    }

    @Test
    fun `a new update appears only while the page is open`() =
        runTest {
            val viewModel = EventUpdatesViewModel(eventId, repository)
            viewModel.onEvent(EventUpdatesEvent.Shown)

            repository.send(eventId, "Tea is ready", "key-1")
            assertEquals(
                listOf("Tea is ready", "We moved to Hall B"),
                viewModel.state.value.updates
                    .map { it.text },
            )

            viewModel.onEvent(EventUpdatesEvent.Hidden)
            repository.send(eventId, "Photo time", "key-2")
            assertEquals(2, viewModel.state.value.updates.size)
        }
}
