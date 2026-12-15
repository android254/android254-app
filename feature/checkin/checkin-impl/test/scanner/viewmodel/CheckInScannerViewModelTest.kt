package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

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
import kotlin.test.assertIs
import kotlin.test.assertNull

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
            assertEquals(false, viewModel.state.value.isChecking)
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

            val result = assertIs<CheckInOutcome.NotOnList>(viewModel.state.value.result)
            assertEquals("ZZ99ZZ", result.code)
        }

    @Test
    fun `an unknown payload without a ticket code gives not on the list with no code`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned("kke254:ticket:unknown-abc"))
            runCurrent()

            val result = assertIs<CheckInOutcome.NotOnList>(viewModel.state.value.result)
            assertNull(result.code)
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
    fun `submitting an unknown code gives not on the list with the code`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("ZZ99ZZ"))

            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            val result = assertIs<CheckInOutcome.NotOnList>(viewModel.state.value.result)
            assertEquals("ZZ99ZZ", result.code)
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

    private fun viewModel(): CheckInScannerViewModel =
        CheckInScannerViewModel(
            eventId = Fixtures.meetup.id,
            eventRepository = FakeEventRepository(),
            checkInRepository = FakeCheckInRepository(session = FakeSession()),
        )
}
