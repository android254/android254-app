package ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel

import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestDomain
import ke.kotlinke.android254.core.domain.connectionrequests.models.ConnectionRequestsDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.safety.models.ReportReasonDomain
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.fakes.FakeBlockRepository
import ke.kotlinke.android254.core.testing.fakes.FakeConnectionRequestRepository
import ke.kotlinke.android254.core.testing.fakes.FakeReportRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlin.time.Instant

class ConnectionRequestsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the requests show with their age, topics and the sent count`() =
        runTest {
            val loaded = harness(sentCount = 3).viewModel.loaded()

            assertEquals(3, loaded.sentCount)
            assertEquals(listOf("Kevin Kipkemboi", "Amani Kimani"), loaded.requests.map { it.name })
            assertEquals("2h", loaded.requests[0].age)
            assertEquals("3d", loaded.requests[1].age)
            assertEquals(listOf("Kotlin Multiplatform"), loaded.requests[0].sharedTopics)
            assertEquals("Met you at the meetup", loaded.requests[0].note)
            assertEquals("Kevin", loaded.requests[0].firstName)
        }

    @Test
    fun `no requests is a loaded state with an empty list`() =
        runTest {
            val loaded = harness(received = emptyList()).viewModel.loaded()

            assertEquals(emptyList(), loaded.requests)
        }

    @Test
    fun `a failed read is an error and retry loads once the read works`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val harness = harness(conditions = conditions)
            assertEquals(ConnectionRequestsUiState.Error(offline = true), harness.viewModel.state.value)

            conditions.set(FakeConditionsState(readFailure = DomainError.Unknown(null)))
            harness.viewModel.onEvent(ConnectionRequestsEvent.Retry)
            assertEquals(ConnectionRequestsUiState.Error(offline = false), harness.viewModel.state.value)

            conditions.set(FakeConditionsState())
            harness.viewModel.onEvent(ConnectionRequestsEvent.Retry)

            assertEquals(
                2,
                harness.viewModel
                    .loaded()
                    .requests.size,
            )
        }

    @Test
    fun `accept removes the card and says you are now connected`() =
        runTest {
            val harness = harness()
            val effect = harness.effectAfter { onEvent(ConnectionRequestsEvent.Accept(Fixtures.kevin.id)) }

            assertEquals(ConnectionRequestsEffect.NowConnected("Kevin", Fixtures.kevin.id), effect)
            assertEquals(
                listOf("Amani Kimani"),
                harness.viewModel
                    .loaded()
                    .requests
                    .map { it.name },
            )
        }

    @Test
    fun `ignore removes the card and undo brings it back`() =
        runTest {
            val harness = harness()
            val effect = harness.effectAfter { onEvent(ConnectionRequestsEvent.Ignore(Fixtures.kevin.id)) }

            assertEquals(ConnectionRequestsEffect.Ignored("Kevin", Fixtures.kevin.id), effect)
            assertEquals(
                listOf("Amani Kimani"),
                harness.viewModel
                    .loaded()
                    .requests
                    .map { it.name },
            )

            harness.viewModel.onEvent(ConnectionRequestsEvent.UndoIgnore(Fixtures.kevin.id))

            assertEquals(
                listOf("Kevin Kipkemboi", "Amani Kimani"),
                harness.viewModel
                    .loaded()
                    .requests
                    .map { it.name },
            )
        }

    @Test
    fun `report asks for a reason and send reports it`() =
        runTest {
            val harness = harness()
            harness.viewModel.onEvent(ConnectionRequestsEvent.Report(Fixtures.kevin.id))
            assertEquals(ReportModel(Fixtures.kevin.id, "Kevin"), harness.viewModel.loaded().reporting)

            harness.viewModel.onEvent(ConnectionRequestsEvent.ReasonPicked(ReportReasonDomain.Harassment))
            val effect = harness.effectAfter { onEvent(ConnectionRequestsEvent.SendReport) }

            assertEquals(ConnectionRequestsEffect.ReportSent, effect)
            assertEquals(listOf(Fixtures.kevin.id to ReportReasonDomain.Harassment), harness.reports.reported)
            assertEquals(null, harness.viewModel.loaded().reporting)
        }

    @Test
    fun `send report does nothing until a reason is picked`() =
        runTest {
            val harness = harness()
            harness.viewModel.onEvent(ConnectionRequestsEvent.Report(Fixtures.kevin.id))
            harness.viewModel.onEvent(ConnectionRequestsEvent.SendReport)

            assertEquals(emptyList(), harness.reports.reported)
            assertEquals(ReportModel(Fixtures.kevin.id, "Kevin"), harness.viewModel.loaded().reporting)
        }

    @Test
    fun `block asks first, and confirming removes the card`() =
        runTest {
            val harness = harness()
            harness.viewModel.onEvent(ConnectionRequestsEvent.Block(Fixtures.kevin.id))
            assertEquals(
                Fixtures.kevin.id,
                harness.viewModel
                    .loaded()
                    .confirmingBlock
                    ?.memberId,
            )

            val effect = harness.effectAfter { onEvent(ConnectionRequestsEvent.ConfirmBlock) }

            assertEquals(ConnectionRequestsEffect.Blocked("Kevin"), effect)
            assertEquals(listOf(Fixtures.kevin.id), harness.blocks.blocked)
            assertEquals(
                listOf("Amani Kimani"),
                harness.viewModel
                    .loaded()
                    .requests
                    .map { it.name },
            )
            assertEquals(null, harness.viewModel.loaded().confirmingBlock)
        }

    @Test
    fun `cancelling the block keeps the card`() =
        runTest {
            val harness = harness()
            harness.viewModel.onEvent(ConnectionRequestsEvent.Block(Fixtures.kevin.id))
            harness.viewModel.onEvent(ConnectionRequestsEvent.CancelBlock)

            assertEquals(null, harness.viewModel.loaded().confirmingBlock)
            assertEquals(emptyList(), harness.blocks.blocked)
            assertEquals(
                2,
                harness.viewModel
                    .loaded()
                    .requests.size,
            )
        }

    @Test
    fun `a failing accept says so and keeps the card`() =
        runTest {
            val conditions = FakeConditions()
            val harness = harness(conditions = conditions)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))

            val effect = harness.effectAfter { onEvent(ConnectionRequestsEvent.Accept(Fixtures.kevin.id)) }

            assertEquals(ConnectionRequestsEffect.ActionFailed, effect)
            val loaded = harness.viewModel.loaded()
            assertEquals(2, loaded.requests.size)
            assertEquals(false, loaded.requests[0].busy)
        }

    @Test
    fun `view opens the profile`() =
        runTest {
            val harness = harness()

            val effect = harness.effectAfter { onEvent(ConnectionRequestsEvent.View(Fixtures.kevin.id)) }

            assertEquals(ConnectionRequestsEffect.OpenProfile(Fixtures.kevin.id), effect)
        }

    private fun ConnectionRequestsViewModel.loaded(): ConnectionRequestsUiState.Loaded = assertIs<ConnectionRequestsUiState.Loaded>(state.value)

    private fun harness(
        received: List<ConnectionRequestDomain> = listOf(fromKevin, fromAmani),
        sentCount: Int = 0,
        conditions: FakeConditions = FakeConditions(),
    ): Harness {
        val session = FakeSession()
        val requests =
            FakeConnectionRequestRepository(
                session,
                requests = ConnectionRequestsDomain(received = received, sentCount = sentCount),
                conditions = conditions,
            )
        val blocks = FakeBlockRepository(session, conditions = conditions)
        val reports = FakeReportRepository(session, conditions = conditions)
        return Harness(ConnectionRequestsViewModel(requests, blocks, reports, FixedClock), blocks, reports)
    }
}

private class Harness(
    val viewModel: ConnectionRequestsViewModel,
    val blocks: FakeBlockRepository,
    val reports: FakeReportRepository,
) {
    suspend fun effectAfter(act: ConnectionRequestsViewModel.() -> Unit): ConnectionRequestsEffect {
        viewModel.act()
        return viewModel.effects.flow.first()
    }
}

private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-11-20T09:00:00Z")
}

private val fromKevin =
    ConnectionRequestDomain(
        member = Fixtures.kevin,
        note = "Met you at the meetup",
        sentAt = Instant.parse("2026-11-20T07:00:00Z"),
        sharedTopics = listOf("Kotlin Multiplatform"),
    )

private val fromAmani =
    ConnectionRequestDomain(
        member = Fixtures.amani,
        note = null,
        sentAt = Instant.parse("2026-11-17T09:00:00Z"),
        sharedTopics = emptyList(),
    )
