package ke.kotlinke.android254.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.testing.conditions.EventDayScenario
import ke.kotlinke.android254.core.testing.conditions.FakeConditions
import ke.kotlinke.android254.core.testing.conditions.RsvpScenario
import ke.kotlinke.android254.core.testing.conditions.ViewerRole
import ke.kotlinke.android254.core.testing.conditions.clockStart
import ke.kotlinke.android254.core.testing.fakes.FakeCheckInTimes
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SegmentedButton
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.SettingsRowTrailing
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

/**
 * The debug menu's Route. It reads the one [FakeConditions] that every fake shares, so a change here reaches the fakes
 * right away. Opened as a bottom sheet from Profile in debug builds.
 */
@Composable
fun DebugMenuRoute() {
    val conditions = koinInject<FakeConditions>()
    val checkInTimes = koinInject<FakeCheckInTimes>()
    val clock = koinInject<Clock>()
    val viewModel: DebugMenuViewModel = viewModel { DebugMenuViewModel(conditions, checkInTimes, clock) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    DebugMenuContent(state = state, onEvent = viewModel::onEvent)
}

/**
 * The stateless debug menu: a title, then who to view the app as, then the latency and failure choices, then the Offline and Small pages switches,
 * then the event day and "Check me in", then Reset. Each control sends a [DebugMenuEvent] through [onEvent] and shows [state], so it holds no state of its own.
 */
@Composable
fun DebugMenuContent(
    state: DebugMenuUiState,
    onEvent: (DebugMenuEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val latencyLabels =
        listOf(
            stringResource(Android254Strings.DebugMenuLatencyNone),
            stringResource(Android254Strings.DebugMenuLatencyShort),
            stringResource(Android254Strings.DebugMenuLatencyLong),
        )
    // Same order as DebugFailure.entries: None, Network, Forbidden, Unknown.
    val failureLabels =
        listOf(
            stringResource(Android254Strings.DebugMenuFailureNone),
            stringResource(Android254Strings.DebugMenuFailureNetwork),
            stringResource(Android254Strings.DebugMenuFailureForbidden),
            stringResource(Android254Strings.DebugMenuFailureUnknown),
        )
    Android254Scaffold(modifier = modifier) { padding ->
        Column(
            Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            Text(
                text = stringResource(Android254Strings.DebugMenuTitle),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuViewAs))
                SegmentedButton(
                    options = ViewerRole.entries.map { stringResource(it.label()) },
                    selectedIndex = state.viewerRole.ordinal,
                    onSelect = { onEvent(DebugMenuEvent.ViewerRoleSelected(ViewerRole.entries[it])) },
                )
                Text(
                    text = stringResource(state.viewerRole.description()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuLatency))
                SegmentedButton(
                    options = latencyLabels,
                    selectedIndex = state.latency.ordinal,
                    onSelect = { onEvent(DebugMenuEvent.LatencySelected(DebugLatency.entries[it])) },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuReadFailure))
                SegmentedButton(
                    options = failureLabels,
                    selectedIndex = state.readFailure.ordinal,
                    onSelect = { onEvent(DebugMenuEvent.ReadFailureSelected(DebugFailure.entries[it])) },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuWriteFailure))
                SegmentedButton(
                    options = failureLabels,
                    selectedIndex = state.writeFailure.ordinal,
                    onSelect = { onEvent(DebugMenuEvent.WriteFailureSelected(DebugFailure.entries[it])) },
                )
            }
            SettingsRow(
                title = stringResource(Android254Strings.DebugMenuOffline),
                trailing =
                    SettingsRowTrailing.Switch(
                        checked = state.offline,
                        onCheckedChange = { onEvent(DebugMenuEvent.OfflineChanged(it)) },
                    ),
            )
            SettingsRow(
                title = stringResource(Android254Strings.DebugMenuSmallPages),
                trailing =
                    SettingsRowTrailing.Switch(
                        checked = state.smallPages,
                        onCheckedChange = { onEvent(DebugMenuEvent.SmallPagesChanged(it)) },
                    ),
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuRsvpScenario))
                val scenarios = RsvpScenario.entries
                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    scenarios.forEach { scenario ->
                        SelectableCard(
                            selected = scenario == state.rsvpScenario,
                            title = stringResource(scenario.label()),
                            description = null,
                            onClick = { onEvent(DebugMenuEvent.RsvpScenarioSelected(scenario)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuEventDay))
                Text(
                    text = stringResource(state.viewerRole.eventDayDescription()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    (listOf(null) + EventDayScenario.entries).forEach { scenario ->
                        SelectableCard(
                            selected = scenario == state.eventDay,
                            title = scenario.title(),
                            description =
                                if (scenario == EventDayScenario.CheckInClosed) {
                                    stringResource(Android254Strings.DebugMenuEventDayClosedDescription)
                                } else {
                                    null
                                },
                            onClick = { onEvent(DebugMenuEvent.EventDaySelected(scenario)) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SectionHeader(title = stringResource(Android254Strings.DebugMenuCheckIn))
                Text(
                    text = stringResource(Android254Strings.DebugMenuCheckInDescription),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    text = stringResource(Android254Strings.DebugMenuCheckInAction),
                    onClick = { onEvent(DebugMenuEvent.CheckMeInClicked) },
                    style = ButtonStyle.Tonal,
                )
            }
            Button(
                text = stringResource(Android254Strings.DebugMenuReset),
                onClick = { onEvent(DebugMenuEvent.ResetClicked) },
                style = ButtonStyle.Tonal,
            )
        }
    }
}

/** The menu states the previews show: the defaults, a failing fake, and an offline fake. */
class DebugMenuPreviewProvider : PreviewParameterProvider<DebugMenuUiState> {
    override val values: Sequence<DebugMenuUiState> =
        sequenceOf(
            DebugMenuUiState(
                latency = DebugLatency.None,
                readFailure = DebugFailure.None,
                writeFailure = DebugFailure.None,
                offline = false,
                smallPages = false,
                rsvpScenario = RsvpScenario.Going,
                eventDay = null,
                viewerRole = ViewerRole.Organiser,
            ),
            DebugMenuUiState(
                latency = DebugLatency.Long,
                readFailure = DebugFailure.Network,
                writeFailure = DebugFailure.Forbidden,
                offline = false,
                smallPages = true,
                rsvpScenario = RsvpScenario.Failure,
                eventDay = EventDayScenario.CheckInOpen,
                viewerRole = ViewerRole.Organiser,
            ),
            DebugMenuUiState(
                latency = DebugLatency.Short,
                readFailure = DebugFailure.None,
                writeFailure = DebugFailure.None,
                offline = true,
                smallPages = false,
                rsvpScenario = RsvpScenario.TimeoutWithSuccess,
                eventDay = EventDayScenario.BeforeDoors,
                viewerRole = ViewerRole.Member,
            ),
        )
}

@Composable
private fun RsvpScenario.label() =
    when (this) {
        RsvpScenario.Going -> Android254Strings.DebugMenuRsvpGoing
        RsvpScenario.Waitlisted -> Android254Strings.DebugMenuRsvpWaitlisted
        RsvpScenario.WaitlistPromoted -> Android254Strings.DebugMenuRsvpWaitlistPromoted
        RsvpScenario.Failure -> Android254Strings.DebugMenuRsvpFailure
        RsvpScenario.TimeoutWithSuccess -> Android254Strings.DebugMenuRsvpTimeoutSuccess
        RsvpScenario.TimeoutWithoutSuccess -> Android254Strings.DebugMenuRsvpTimeoutNoSuccess
        RsvpScenario.UnresolvedStatus -> Android254Strings.DebugMenuRsvpUnresolved
        RsvpScenario.CancelledEventRace -> Android254Strings.DebugMenuRsvpCancelledEventRace
    }

private fun ViewerRole.label() =
    when (this) {
        ViewerRole.Organiser -> Android254Strings.DebugMenuViewAsOrganiser
        ViewerRole.Member -> Android254Strings.DebugMenuViewAsMember
    }

private fun ViewerRole.description() =
    when (this) {
        ViewerRole.Organiser -> Android254Strings.DebugMenuViewAsOrganiserDescription
        ViewerRole.Member -> Android254Strings.DebugMenuViewAsMemberDescription
    }

private fun ViewerRole.eventDayDescription() =
    when (this) {
        ViewerRole.Organiser -> Android254Strings.DebugMenuEventDayOrganiserDescription
        ViewerRole.Member -> Android254Strings.DebugMenuEventDayMemberDescription
    }

@Composable
private fun EventDayScenario?.title(): String =
    when (this) {
        null -> stringResource(Android254Strings.DebugMenuEventDayOff)
        EventDayScenario.BeforeDoors -> stringResource(Android254Strings.DebugMenuEventDayBeforeDoors, clockStart().formatEatClockTime())
        EventDayScenario.CheckInOpen -> stringResource(Android254Strings.DebugMenuEventDayCheckInOpen, clockStart().formatEatClockTime())
        EventDayScenario.CheckInClosed -> stringResource(Android254Strings.DebugMenuEventDayCheckInClosed, clockStart().formatEatClockTime())
    }

@Android254ComponentPreviews
@Composable
private fun DebugMenuContentPreview(
    @PreviewParameter(DebugMenuPreviewProvider::class) state: DebugMenuUiState,
) {
    ScreenPreviewWrapper {
        DebugMenuContent(state = state, onEvent = {})
    }
}
