package ke.kotlinke.android254.feature.checkin.impl.scanner.viewmodel

import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.attendance.CheckInSummary
import ke.kotlinke.android254.core.domain.auth.models.AuthDomain
import ke.kotlinke.android254.core.domain.connectivity.ConnectivityMonitor
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.repository.CheckInRepository
import ke.kotlinke.android254.core.domain.repository.EventRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.platform.vibration.VibrationPattern
import ke.kotlinke.android254.core.platform.vibration.VibrationService
import ke.kotlinke.android254.core.testing.analytics.RecordingAnalytics
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.FakeConditionsState
import ke.kotlinke.android254.core.testing.connectivity.FakeConnectivityMonitor
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInRepository
import ke.kotlinke.android254.core.testing.fakes.FakeEventRepository
import ke.kotlinke.android254.core.testing.fakes.FakeVibrationService
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.testing.session.FakeSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInScannerViewModelTest {
    private val clock = MutableClock()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the count loads and rises after a check in`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            assertEquals(0, viewModel.state.value.checkedIn)
            assertEquals(Fixtures.meetup.attendees.totalCount, viewModel.state.value.totalAttendees)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertEquals(1, viewModel.state.value.checkedIn)
        }

    @Test
    fun `a count the viewer may not read stays unknown`() =
        runTest {
            val viewModel = viewModel(session = FakeSession(AuthDomain.Guest))
            runCurrent()

            assertNull(viewModel.state.value.checkedIn)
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
            assertFalse(viewModel.state.value.isChecking)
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
            clock.advance(3.seconds)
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
            clock.advance(3.seconds)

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
            assertFalse(viewModel.state.value.canSubmitCode)

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4XK7Q"))
            assertTrue(viewModel.state.value.canSubmitCode)
        }

    @Test
    fun `manual entry opens and closes`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))
            assertTrue(viewModel.state.value.isManualEntryOpen)

            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)
            assertFalse(viewModel.state.value.isManualEntryOpen)
        }

    @Test
    fun `enter code opens the quick sheet when the camera works and the full screen when it does not`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))
            assertEquals(ManualEntryMode.Quick, viewModel.state.value.manualEntry)

            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)
            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = false))
            assertEquals(ManualEntryMode.Full, viewModel.state.value.manualEntry)
        }

    @Test
    fun `growing the quick sheet keeps a half typed code`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4X"))

            viewModel.onEvent(CheckInScannerEvent.ManualEntryExpanded)

            assertEquals(ManualEntryMode.Full, viewModel.state.value.manualEntry)
            assertEquals("M4X", viewModel.state.value.manualCode)
        }

    @Test
    fun `entering another code after a quick result starts clean on the full screen`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            submitCode(viewModel, Fixtures.meTicket.shortCode)
            assertTrue(viewModel.state.value.showsManualResult)

            viewModel.onEvent(CheckInScannerEvent.ManualEntryExpanded)

            assertEquals(ManualEntryMode.Full, viewModel.state.value.manualEntry)
            assertNull(viewModel.state.value.manualResult)
        }

    @Test
    fun `growing the quick sheet keeps a rejected code and its message`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            submitCode(viewModel, "ZZ99ZZ")

            viewModel.onEvent(CheckInScannerEvent.ManualEntryExpanded)

            assertEquals(CheckInOutcome.NotOnList, viewModel.state.value.manualResult)
            assertEquals("ZZ99ZZ", viewModel.state.value.manualCode)
        }

    @Test
    fun `growing does not reopen manual entry once it is closed`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.ManualEntryExpanded)

            assertFalse(viewModel.state.value.isManualEntryOpen)
        }

    @Test
    fun `typing the next code clears the last person`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            submitCode(viewModel, Fixtures.meTicket.shortCode)

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged(""))
            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.manualResult)

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("B"))
            assertNull(viewModel.state.value.manualResult)
        }

    @Test
    fun `recent check ins list scanned and typed people once, newest first`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)
            submitCode(viewModel, Fixtures.brianTicket.shortCode)
            typeAndSubmit(viewModel, Fixtures.brianTicket.shortCode)
            typeAndSubmit(viewModel, "ZZ99ZZ")

            assertEquals(
                listOf(Fixtures.brianTicket.attendeeName, Fixtures.meTicket.attendeeName),
                viewModel.state.value.recentCheckIns
                    .map { it.attendeeName },
            )
        }

    @Test
    fun `a ticket in view is not read while a code is being typed`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertNull(viewModel.state.value.result)
            assertTrue(viewModel.state.value.isManualEntryOpen)
        }

    @Test
    fun `a scan that finishes after manual entry opens shows its result on the scanner`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(latency = 1.seconds)))
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))
            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("M4X"))

            advanceUntilIdle()

            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertFalse(viewModel.state.value.isManualEntryOpen)
        }

    @Test
    fun `codes can be typed one after another without reopening manual entry`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            submitCode(viewModel, Fixtures.meTicket.shortCode)

            val first = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.manualResult)
            assertEquals(Fixtures.meTicket.attendeeName, first.attendeeName)
            assertTrue(viewModel.state.value.isManualEntryOpen)
            assertEquals("", viewModel.state.value.manualCode)
            assertNull(viewModel.state.value.result)

            typeAndSubmit(viewModel, Fixtures.brianTicket.shortCode)

            val second = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.manualResult)
            assertEquals(Fixtures.brianTicket.attendeeName, second.attendeeName)
        }

    @Test
    fun `the same code can be submitted again straight away`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            submitCode(viewModel, Fixtures.meTicket.shortCode)

            typeAndSubmit(viewModel, Fixtures.meTicket.shortCode)

            assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.manualResult)
        }

    @Test
    fun `an unknown code stays in the field and editing it clears the message`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()

            submitCode(viewModel, "ZZ99ZZ")

            assertEquals(CheckInOutcome.NotOnList, viewModel.state.value.manualResult)
            assertEquals("ZZ99ZZ", viewModel.state.value.manualCode)
            assertTrue(viewModel.state.value.isManualEntryOpen)

            viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged("ZZ99Z"))
            assertNull(viewModel.state.value.manualResult)
        }

    @Test
    fun `a failed typed check in keeps the code and manual entry open`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network)))
            runCurrent()

            submitCode(viewModel, Fixtures.meTicket.shortCode)

            assertEquals(CheckInFailure.Connection, viewModel.state.value.manualFailure)
            assertNull(viewModel.state.value.failure)
            assertTrue(viewModel.state.value.isManualEntryOpen)
            assertEquals(Fixtures.meTicket.shortCode, viewModel.state.value.manualCode)
        }

    @Test
    fun `trying a code again clears the old message while it is checked`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(latency = 1.seconds)))
            submitCode(viewModel, "ZZ99ZZ")
            advanceUntilIdle()
            assertEquals(CheckInOutcome.NotOnList, viewModel.state.value.manualResult)

            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)

            assertTrue(viewModel.state.value.isChecking)
            assertNull(viewModel.state.value.manualResult)
        }

    @Test
    fun `closing manual entry clears the last person`() =
        runTest {
            val viewModel = viewModel()
            runCurrent()
            submitCode(viewModel, Fixtures.meTicket.shortCode)

            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)
            viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))

            assertNull(viewModel.state.value.manualResult)
            assertEquals("", viewModel.state.value.manualCode)
        }

    @Test
    fun `a typed check in that finishes after manual entry closes shows its result`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(latency = 1.seconds)))
            submitCode(viewModel, Fixtures.meTicket.shortCode)
            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)

            advanceUntilIdle()

            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertFalse(viewModel.state.value.isManualEntryOpen)
        }

    @Test
    fun `a typed check in that fails after manual entry closes leaves no code behind`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds, writeFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            submitCode(viewModel, Fixtures.meTicket.shortCode)
            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)
            advanceUntilIdle()
            assertEquals(CheckInFailure.Connection, viewModel.state.value.failure)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)

            assertEquals("", viewModel.state.value.manualCode)
        }

    @Test
    fun `a scanned ticket still in view is not read again after a typed code`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)
            clock.advance(5.seconds)
            submitCode(viewModel, Fixtures.brianTicket.shortCode)
            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertNull(viewModel.state.value.result)
        }

    @Test
    fun `a failed check in shows a failure and a dismiss lets the next scan through`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network)))
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertEquals(CheckInFailure.Connection, viewModel.state.value.failure)
            assertNull(viewModel.state.value.result)
            assertFalse(viewModel.state.value.isChecking)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            assertNull(viewModel.state.value.failure)
        }

    @Test
    fun `a ticket still in view after the result is dismissed is not read again`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)

            repeat(4) {
                clock.advance(2.seconds)
                viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
                runCurrent()

                assertNull(viewModel.state.value.result)
            }

            clock.advance(3.seconds)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertIs<CheckInOutcome.AlreadyCheckedIn>(viewModel.state.value.result)
        }

    @Test
    fun `a different ticket is accepted as soon as the result is dismissed`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.brianTicket.qrPayload))
            runCurrent()

            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.brianTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `a ticket that is not on the list is not read again while in view`() =
        runTest {
            val viewModel = viewModel()
            scanAndDismiss(viewModel, "kke254:ticket:unknown-ZZ99ZZ")

            clock.advance(2.seconds)
            viewModel.onEvent(CheckInScannerEvent.QrScanned("kke254:ticket:unknown-ZZ99ZZ"))
            runCurrent()

            assertNull(viewModel.state.value.result)
        }

    @Test
    fun `a ticket whose check in failed can be scanned again at once`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            assertEquals(CheckInFailure.Connection, viewModel.state.value.failure)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertEquals(CheckInFailure.Connection, viewModel.state.value.failure)
        }

    @Test
    fun `an event that fails to load says the count failed, and a retry loads it`() =
        runTest {
            var attempts = 0
            val events = FakeEventRepository()
            val viewModel =
                viewModel(
                    eventRepository =
                        eventRepository {
                            if (attempts++ == 0) {
                                flowOf(DomainResult.Failure(DomainError.Network))
                            } else {
                                events.observeEvent(it)
                            }
                        },
                )
            runCurrent()
            assertTrue(viewModel.state.value.countFailed)
            assertNull(viewModel.state.value.totalAttendees)

            viewModel.onEvent(CheckInScannerEvent.CountRetried)
            runCurrent()

            assertFalse(viewModel.state.value.countFailed)
            assertEquals(Fixtures.meetup.attendees.totalCount, viewModel.state.value.totalAttendees)
        }

    @Test
    fun `a summary that fails to load says the count failed`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            runCurrent()

            assertTrue(viewModel.state.value.countFailed)
            assertNull(viewModel.state.value.checkedIn)
        }

    @Test
    fun `an event flow that throws says the count failed`() =
        runTest {
            val viewModel = viewModel(eventRepository = eventRepository { flow { error("boom") } })
            runCurrent()

            assertTrue(viewModel.state.value.countFailed)
        }

    @Test
    fun `a count already shown is kept when a later read fails`() =
        runTest {
            val events = MutableStateFlow<DomainResult<Event>>(DomainResult.Success(Fixtures.meetup))
            val viewModel = viewModel(eventRepository = eventRepository { events })
            runCurrent()

            events.value = DomainResult.Failure(DomainError.Network)
            runCurrent()

            assertFalse(viewModel.state.value.countFailed)
            assertEquals(Fixtures.meetup.attendees.totalCount, viewModel.state.value.totalAttendees)
        }

    @Test
    fun `each failed scan says what went wrong`() =
        runTest {
            val expected =
                mapOf(
                    DomainError.Network to CheckInFailure.Connection,
                    DomainError.Unknown(null) to CheckInFailure.Server,
                    DomainError.Unauthorized to CheckInFailure.SignedOut,
                    DomainError.Forbidden to CheckInFailure.NotOrganiser,
                    DomainError.NotFound to CheckInFailure.EventNotFound,
                    DomainError.Conflict(null) to CheckInFailure.OnlineEvent,
                )

            val shown =
                expected.keys.associateWith { error ->
                    val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(writeFailure = error)))
                    viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
                    runCurrent()
                    viewModel.state.value.failure
                }

            assertEquals<Map<out DomainError, CheckInFailure?>>(expected, shown)
        }

    @Test
    fun `a QR code that is not a ticket says so, and dismissing it lets the next scan through`() =
        runTest {
            val viewModel = viewModel()

            viewModel.onEvent(CheckInScannerEvent.QrScanned("https://example.com"))
            runCurrent()
            assertEquals(CheckInFailure.NotATicket, viewModel.state.value.failure)

            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
        }

    @Test
    fun `a QR code that is not a ticket is not read again while it stays in view`() =
        runTest {
            val viewModel = viewModel()
            viewModel.onEvent(CheckInScannerEvent.QrScanned("https://example.com"))
            runCurrent()
            viewModel.onEvent(CheckInScannerEvent.FailureDismissed)

            clock.advance(2.seconds)
            viewModel.onEvent(CheckInScannerEvent.QrScanned("https://example.com"))
            runCurrent()

            assertNull(viewModel.state.value.failure)
        }

    @Test
    fun `trying a failed scan again checks the same ticket in`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            conditions.set(FakeConditionsState())
            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            assertNull(viewModel.state.value.failure)
            val result = assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
            assertEquals(Fixtures.meTicket.attendeeName, result.attendeeName)
        }

    @Test
    fun `a typed code that failed after the sheet closed can be tried again`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(latency = 1.seconds, writeFailure = DomainError.Network))
            val viewModel = viewModel(checkInConditions = conditions)
            submitCode(viewModel, Fixtures.meTicket.shortCode)
            viewModel.onEvent(CheckInScannerEvent.ManualEntryDismissed)
            advanceUntilIdle()
            assertEquals(CheckInFailure.Connection, viewModel.state.value.failure)

            conditions.set(FakeConditionsState())
            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            advanceUntilIdle()

            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
        }

    @Test
    fun `a failure that trying again cannot fix ignores a retry`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden))
            val viewModel = viewModel(checkInConditions = conditions)
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            conditions.set(FakeConditionsState())
            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            assertEquals(CheckInFailure.NotOrganiser, viewModel.state.value.failure)
            assertNull(viewModel.state.value.result)
        }

    @Test
    fun `a typed code that ends check in closes the sheet and says why`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Forbidden)))

            submitCode(viewModel, Fixtures.meTicket.shortCode)

            assertFalse(viewModel.state.value.isManualEntryOpen)
            assertEquals(CheckInFailure.NotOrganiser, viewModel.state.value.failure)
        }

    @Test
    fun `a server problem with a typed code stays in the sheet and keeps the code`() =
        runTest {
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Unknown(null))))

            submitCode(viewModel, Fixtures.meTicket.shortCode)

            assertEquals(CheckInFailure.Server, viewModel.state.value.manualFailure)
            assertEquals(Fixtures.meTicket.shortCode, viewModel.state.value.manualCode)
            assertTrue(viewModel.state.value.canSubmitCode)
        }

    @Test
    fun `a typed code the server cannot read counts as not on the list`() =
        runTest {
            val error = DomainError.Validation(field = null, reason = "malformed")
            val analytics = RecordingAnalytics()
            val viewModel = viewModel(checkInConditions = FakeConditions(FakeConditionsState(writeFailure = error)), analytics = analytics)

            submitCode(viewModel, "ZZ99ZZ")

            val call = assertIs<RecordingAnalytics.Call.Track>(analytics.calls.single())
            assertEquals("not_on_list", call.properties["result"])

            assertEquals(CheckInOutcome.NotOnList, viewModel.state.value.manualResult)
            assertEquals("ZZ99ZZ", viewModel.state.value.manualCode)
        }

    @Test
    fun `offline pauses scanning and typed check ins until the connection is back`() =
        runTest {
            val connectivity = FakeConnectivityMonitor(initial = false)
            val viewModel = viewModel(connectivityMonitor = connectivity)

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            submitCode(viewModel, Fixtures.meTicket.shortCode)
            assertTrue(viewModel.state.value.isOffline)
            assertFalse(viewModel.state.value.canSubmitCode)
            assertNull(viewModel.state.value.result)
            assertNull(viewModel.state.value.manualResult)

            connectivity.set(true)
            viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
            runCurrent()

            assertFalse(viewModel.state.value.isOffline)
            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.manualResult)
        }

    @Test
    fun `a count that could not load is loaded again when the connection returns`() =
        runTest {
            val connectivity = FakeConnectivityMonitor(initial = false)
            val repository =
                object : CheckInRepository by FakeCheckInRepository(session = FakeSession()) {
                    override fun observeSummary(eventId: EventId): Flow<DomainResult<CheckInSummary>> =
                        connectivity.isOnline.take(1).map { online ->
                            if (online) {
                                DomainResult.Success(CheckInSummary(eventId = eventId, checkedIn = 7, capacity = null))
                            } else {
                                DomainResult.Failure(DomainError.Network)
                            }
                        }
                }
            val viewModel = viewModel(checkInRepository = repository, connectivityMonitor = connectivity)
            runCurrent()
            assertTrue(viewModel.state.value.countFailed)

            connectivity.set(true)
            runCurrent()

            assertFalse(viewModel.state.value.countFailed)
            assertEquals(7, viewModel.state.value.checkedIn)
        }

    @Test
    fun `a failure stays on screen when it is tried again offline`() =
        runTest {
            val connectivity = FakeConnectivityMonitor()
            val viewModel =
                viewModel(
                    checkInConditions = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network)),
                    connectivityMonitor = connectivity,
                )
            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()
            connectivity.set(false)

            viewModel.onEvent(CheckInScannerEvent.RetryClicked)
            runCurrent()

            assertEquals(CheckInFailure.Connection, viewModel.state.value.failure)
        }

    @Test
    fun `each check in reports its method, result and duration, and never the code`() =
        runTest {
            val analytics = RecordingAnalytics()
            val conditions = FakeConditions()
            val viewModel = viewModel(checkInConditions = conditions, analytics = analytics)

            scanAndDismiss(viewModel, Fixtures.meTicket.qrPayload)
            conditions.set(FakeConditionsState(writeFailure = DomainError.Network))
            submitCode(viewModel, Fixtures.meTicket.shortCode)

            assertEquals(
                listOf<RecordingAnalytics.Call>(
                    RecordingAnalytics.Call.Track("check_in_completed", mapOf("method" to "scan", "result" to "checked_in", "duration_ms" to 0L)),
                    RecordingAnalytics.Call.Track("check_in_completed", mapOf("method" to "code", "result" to "failed", "duration_ms" to 0L)),
                ),
                analytics.calls,
            )
        }

    @Test
    fun `someone checked in gets the accepted vibration, scanned or typed`() =
        runTest {
            val scanned = vibrationsOf { onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload)) }
            val typed = vibrationsOf { submitCode(this, Fixtures.meTicket.shortCode) }

            assertEquals(listOf(VibrationPattern.Accepted), scanned)
            assertEquals(listOf(VibrationPattern.Accepted), typed)
        }

    @Test
    fun `anyone not let in gets the needs attention vibration, scanned or typed`() =
        runTest {
            val noConnection = FakeConditions(FakeConditionsState(writeFailure = DomainError.Network))

            val notATicket = vibrationsOf { onEvent(CheckInScannerEvent.QrScanned("https://example.com")) }
            val notOnList = vibrationsOf { submitCode(this, "ZZZZZZ") }
            val failed = vibrationsOf(noConnection) { onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload)) }
            val again =
                vibrationsOf {
                    scanAndDismiss(this, Fixtures.meTicket.qrPayload)
                    submitCode(this, Fixtures.meTicket.shortCode)
                }

            assertEquals(listOf(VibrationPattern.NeedsAttention), notATicket)
            assertEquals(listOf(VibrationPattern.NeedsAttention), notOnList)
            assertEquals(listOf(VibrationPattern.NeedsAttention), failed)
            assertEquals(listOf(VibrationPattern.Accepted, VibrationPattern.NeedsAttention), again)
        }

    @Test
    fun `a phone that can't vibrate still checks people in`() =
        runTest {
            val vibrationService = FakeVibrationService().apply { failWith = DomainError.NotFound }
            val viewModel = viewModel(vibrationService = vibrationService)
            runCurrent()

            viewModel.onEvent(CheckInScannerEvent.QrScanned(Fixtures.meTicket.qrPayload))
            runCurrent()

            assertIs<CheckInOutcome.CheckedIn>(viewModel.state.value.result)
        }

    private fun TestScope.vibrationsOf(
        conditions: FakeConditions = FakeConditions(),
        action: CheckInScannerViewModel.() -> Unit,
    ): List<VibrationPattern> {
        val vibrationService = FakeVibrationService()
        val viewModel = viewModel(checkInConditions = conditions, vibrationService = vibrationService)
        runCurrent()
        viewModel.action()
        runCurrent()
        return vibrationService.played
    }

    private fun TestScope.scanAndDismiss(
        viewModel: CheckInScannerViewModel,
        payload: String,
    ) {
        runCurrent()
        viewModel.onEvent(CheckInScannerEvent.QrScanned(payload))
        runCurrent()
        viewModel.onEvent(CheckInScannerEvent.ResultDismissed)
    }

    private fun eventRepository(observe: (EventId) -> Flow<DomainResult<Event>>): EventRepository =
        object : EventRepository by FakeEventRepository() {
            override fun observeEvent(id: EventId): Flow<DomainResult<Event>> = observe(id)
        }

    private fun TestScope.submitCode(
        viewModel: CheckInScannerViewModel,
        code: String,
    ) {
        viewModel.onEvent(CheckInScannerEvent.EnterCodeClicked(canScan = true))
        typeAndSubmit(viewModel, code)
    }

    private fun TestScope.typeAndSubmit(
        viewModel: CheckInScannerViewModel,
        code: String,
    ) {
        viewModel.onEvent(CheckInScannerEvent.ManualCodeChanged(code))
        viewModel.onEvent(CheckInScannerEvent.ManualCodeSubmitted)
        runCurrent()
    }

    private fun viewModel(
        session: FakeSession = FakeSession(),
        eventRepository: EventRepository = FakeEventRepository(),
        checkInConditions: FakeConditions = FakeConditions(),
        connectivityMonitor: ConnectivityMonitor = FakeConnectivityMonitor(),
        analytics: Analytics = RecordingAnalytics(),
        vibrationService: VibrationService = FakeVibrationService(),
        checkInRepository: CheckInRepository = FakeCheckInRepository(session = session, conditions = checkInConditions),
    ): CheckInScannerViewModel =
        CheckInScannerViewModel(
            eventId = Fixtures.meetup.id,
            eventRepository = eventRepository,
            checkInRepository = checkInRepository,
            clock = clock,
            connectivityMonitor = connectivityMonitor,
            analytics = analytics,
            vibrationService = vibrationService,
        )

    private class MutableClock : Clock {
        private var current = Instant.parse("2027-01-23T06:00:00Z")

        override fun now(): Instant = current

        fun advance(duration: Duration) {
            current += duration
        }
    }
}
