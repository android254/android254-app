package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.attendance.CheckInResult
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInScannerViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the event title loads`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            assertEquals(Fixtures.meetup.title, viewModel.state.value.eventTitle)
        }

    @Test
    fun `the demo QR gives checked in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
            assertEquals(Fixtures.meTicket.entryType, result.entryType)
            assertEquals(Instant.parse("2027-01-23T06:15:00Z"), result.checkedInAt)
            assertEquals(false, viewModel.state.value.isChecking)
        }

    @Test
    fun `the outcome carries the attendee avatar`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            val checkedIn = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            val already = assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)

            assertEquals(Fixtures.me.avatarUrl, checkedIn.attendeeAvatarUrl)
            assertEquals(Fixtures.me.avatarUrl, already.attendeeAvatarUrl)
        }

    @Test
    fun `a second scan after dismissing gives already checked in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
            assertNull(viewModel.state.value.result)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            val result = assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `an unknown payload gives not on the list`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned("kke254:ticket:unknown-ZZ99ZZ"))
            runCurrent()

            assertIs<CheckInOutcome.NotOnList>(viewModel.state.value.result)
        }

    @Test
    fun `a scan while a result is showing changes nothing`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            val showing = viewModel.state.value

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.brianTicket.qrPayload))
            runCurrent()

            assertEquals(showing, viewModel.state.value)
        }

    @Test
    fun `a typed code is filtered, uppercased and capped at six`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("m4x-k7q9"))

            assertEquals("M4XK7Q", viewModel.state.value.manualCode)
        }

    @Test
    fun `check in is allowed only at six characters`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4XK7"))
            assertEquals(false, viewModel.state.value.canSubmitCode)

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4XK7Q"))
            assertEquals(true, viewModel.state.value.canSubmitCode)
        }

    @Test
    fun `type the code instead opens manual entry`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.TypeCodeClicked)

            assertEquals(true, viewModel.state.value.isManualEntryOpen)
        }

    @Test
    fun `submitting a known code gives checked in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged(Fixtures.meTicket.shortCode))

            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `submitting an unknown code gives not on the list`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("ZZ99ZZ"))

            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            assertIs<CheckInOutcome.NotOnList>(viewModel.state.value.result)
        }

    @Test
    fun `the code is empty after dismissing the result`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("ZZ99ZZ"))
            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.ResultDismissed)

            assertEquals("", viewModel.state.value.manualCode)
        }

    @Test
    fun `a payload that is not a ticket gives not a ticket`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned("https://example.com"))
            runCurrent()

            assertEquals(CheckInFailure.NotATicket, viewModel.state.value.failure)
            assertNull(viewModel.state.value.result)
        }

    @Test
    fun `a network failure can be retried to checked in`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(offline = true))
            val viewModel = viewModel(conditions = conditions)
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertEquals(CheckInFailure.Retryable, viewModel.state.value.failure)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertNull(viewModel.state.value.failure)
        }

    @Test
    fun `a lost reply followed by retry gives checked in`() =
        runTest {
            val real = FakeCheckInRepository(session = FakeSession())
            val viewModel = viewModel(checkInRepository = LostReplyOnce(real))
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertEquals(CheckInFailure.Retryable, viewModel.state.value.failure)

            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `a failed attempt after an earlier check in stays already checked in`() =
        runTest {
            val failNext = FailNext(FakeCheckInRepository(session = FakeSession()))
            val viewModel = viewModel(checkInRepository = failNext, now = "2027-01-23T07:00:00Z")
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            viewModel.onEvent(CheckInScannerEvent.ResultDismissed)

            failNext.failNext = true
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertEquals(CheckInFailure.Retryable, viewModel.state.value.failure)
            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)
        }

    @Test
    fun `a non organiser gets not organiser`() =
        runTest {
            val viewModel = viewModel(checkInRepository = FakeCheckInRepository(session = FakeSession(), organiserIds = emptySet()))
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertEquals(CheckInFailure.NotOrganiser, viewModel.state.value.failure)
        }

    @Test
    fun `dismissing a failure clears it`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned("https://example.com"))
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4XK7Q"))
            assertEquals(false, viewModel.state.value.canSubmitCode)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)

            assertNull(viewModel.state.value.failure)
            assertEquals(true, viewModel.state.value.canSubmitCode)
        }

    @Test
    fun `going offline ignores a scan and coming back clears it`() =
        runTest {
            val connectivity = FakeConnectivityMonitor()
            val viewModel = viewModel(connectivity = connectivity)
            runCurrent()

            connectivity.set(false)
            runCurrent()
            assertEquals(true, viewModel.state.value.isOffline)
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4XK7Q"))
            assertEquals(false, viewModel.state.value.canSubmitCode)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertNull(viewModel.state.value.result)
            assertEquals(false, viewModel.state.value.isChecking)

            connectivity.set(true)
            runCurrent()
            assertEquals(false, viewModel.state.value.isOffline)
            assertEquals(true, viewModel.state.value.canSubmitCode)
        }

    @Test
    fun `a scan that checks in records one scan event`() =
        runTest {
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(analytics = analytics)
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            val call = assertIs<RecordingAnalytics.Call.Track>(analytics.calls.single())
            assertEquals("check_in_completed", call.event)
            assertEquals("scan", call.properties["method"])
            assertEquals("checked_in", call.properties["result"])
            assertEquals(true, call.properties.containsKey("duration_ms"))
        }

    @Test
    fun `a failed code records code and failed without the code`() =
        runTest {
            val analytics = RecordingAnalytics()
            val repository = FailNext(FakeCheckInRepository(session = FakeSession(), conditions = FakeConditions()))
            repository.failNext = true
            val viewModel = viewModel(checkInRepository = repository, analytics = analytics)
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged(Fixtures.meTicket.shortCode))

            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            val call = assertIs<RecordingAnalytics.Call.Track>(analytics.calls.single())
            assertEquals("code", call.properties["method"])
            assertEquals("failed", call.properties["result"])
            assertEquals(false, call.properties.values.any { it.toString().contains(Fixtures.meTicket.shortCode) })
        }

    @Test
    fun `a retried code keeps the code method`() =
        runTest {
            val analytics = RecordingAnalytics()
            val repository = FailNext(FakeCheckInRepository(session = FakeSession(), conditions = FakeConditions()))
            repository.failNext = true
            val viewModel = viewModel(checkInRepository = repository, analytics = analytics)
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged(Fixtures.meTicket.shortCode))
            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            val last = assertIs<RecordingAnalytics.Call.Track>(analytics.calls.last())
            assertEquals("code", last.properties["method"])
            assertEquals("checked_in", last.properties["result"])
        }

    @Test
    fun `a failed check in shows a failure and a dismiss lets the next scan through`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertNotNull(viewModel.state.value.failure)
            assertNull(viewModel.state.value.result)
            assertFalse(viewModel.state.value.isChecking)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            assertNull(viewModel.state.value.failure)
        }

    @Test
    fun `an event that fails to load is recorded and leaves the title empty`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(eventConditions = conditions)
            runCurrent()

            assertTrue(viewModel.state.value.eventFailed)
            assertNull(viewModel.state.value.eventTitle)
        }

    private class LostReplyOnce(
        private val delegate: CheckInRepository,
    ) : CheckInRepository by delegate {
        private var lost = false

        override suspend fun checkIn(
            eventId: EventId,
            qrPayloadOrCode: String,
        ): DomainResult<CheckInResult> {
            val result = delegate.checkIn(eventId, qrPayloadOrCode)
            if (lost) {
                return result
            }
            lost = true
            return DomainResult.Failure(DomainError.Network)
        }
    }

    private class FailNext(
        private val delegate: CheckInRepository,
    ) : CheckInRepository by delegate {
        var failNext = false

        override suspend fun checkIn(
            eventId: EventId,
            qrPayloadOrCode: String,
        ): DomainResult<CheckInResult> {
            if (failNext) {
                failNext = false
                return DomainResult.Failure(DomainError.Network)
            }
            return delegate.checkIn(eventId, qrPayloadOrCode)
        }
    }

    private fun viewModel(
        now: String = "2027-01-23T06:00:00Z",
        session: FakeSession = FakeSession(),
        conditions: FakeConditions = FakeConditions(),
        eventConditions: FakeConditions = FakeConditions(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(),
        checkInRepository: CheckInRepository = FakeCheckInRepository(session = session, conditions = conditions),
        analytics: RecordingAnalytics = RecordingAnalytics(),
    ): CheckInScannerViewModel =
        CheckInScannerViewModel(
            eventId = Fixtures.meetup.id,
            eventRepository = FakeEventRepository(conditions = eventConditions),
            checkInRepository = checkInRepository,
            clock =
                object : Clock {
                    override fun now(): Instant = Instant.parse(now)
                },
            connectivityMonitor = connectivity,
            analytics = analytics,
        )
}
