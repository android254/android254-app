package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
    fun `a failed check in shows a failure and a dismiss lets the next scan through`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertTrue(viewModel.state.value.checkInFailed)
            assertNull(viewModel.state.value.result)
            assertFalse(viewModel.state.value.isChecking)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            assertFalse(viewModel.state.value.checkInFailed)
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

    private fun viewModel(
        session: FakeSession = FakeSession(),
        eventConditions: FakeConditions = FakeConditions(),
    ): CheckInScannerViewModel =
        CheckInScannerViewModel(
            eventId = Fixtures.meetup.id,
            eventRepository = FakeEventRepository(conditions = eventConditions),
            checkInRepository = FakeCheckInRepository(session = session),
        )
}
