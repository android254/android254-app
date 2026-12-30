package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.domain.events.models.EventUpdateDomain
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.formatEatShortDateTime
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.OrganiserCheckInCard
import ke.kotlinke.android254.core.ui.components.OrganiserCheckInCardState
import ke.kotlinke.android254.core.ui.components.UpdateCard
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeCheckIn
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEvent
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEventDay
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun HomeEventDayBody(
    eventDay: HomeEventDay,
    updates: List<EventUpdateDomain>,
    ratePrompt: @Composable () -> Unit,
    firstName: String?,
    offline: Boolean,
    wideLayout: WideLayout,
    onEvent: (HomeEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    if (wideLayout == WideLayout.Expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
            EventDayOfflineNote(offline, eventDay.ended)
            EventDayHeader(doorsOpenAt = eventDay.doorsOpenAt, firstName = firstName, ended = eventDay.ended)
            ratePrompt()
            EventDayUpdate(updates, onEvent)
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space24)) {
                Column(
                    Modifier.weight(EXPANDED_MAIN_WEIGHT),
                    verticalArrangement = Arrangement.spacedBy(spacing.space16),
                ) {
                    EventDayTicketAndAgenda(eventDay, onEvent)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
                    EventDayVenueAndHost(eventDay, onEvent)
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
            EventDayOfflineNote(offline, eventDay.ended)
            EventDayHeader(doorsOpenAt = eventDay.doorsOpenAt, firstName = firstName, ended = eventDay.ended)
            ratePrompt()
            EventDayUpdate(updates, onEvent)
            EventDayTicketAndAgenda(eventDay, onEvent)
            EventDayVenueAndHost(eventDay, onEvent)
        }
    }
}

@Composable
private fun EventDayOfflineNote(
    offline: Boolean,
    ended: Boolean,
) {
    if (offline) {
        InlineNote(
            text =
                if (ended) {
                    stringResource(Android254Strings.HomeOfflineNoteEnded)
                } else {
                    stringResource(Android254Strings.HomeOfflineNote)
                },
            tone = InlineNoteTone.Neutral,
            icon = Android254Icons.Warning,
        )
    }
}

@Composable
private fun EventDayUpdate(
    updates: List<EventUpdateDomain>,
    onEvent: (HomeEvent) -> Unit,
) {
    updates.firstOrNull()?.let { newest ->
        UpdateCard(
            text = newest.text,
            sentAt = newest.sentAt.formatEatShortDateTime(),
            actionLabel = stringResource(Android254Strings.UpdatesAll).takeIf { updates.size > 1 },
            onAction = { onEvent(HomeEvent.AgendaSeeAllClicked) },
        )
    }
}

@Composable
private fun EventDayTicketAndAgenda(
    eventDay: HomeEventDay,
    onEvent: (HomeEvent) -> Unit,
) {
    eventDay.checkIn?.let { checkIn ->
        OrganiserCheckInCard(
            state = organiserCardState(checkIn, eventDay.doorsOpenAt),
            onOpenScanner = { onEvent(HomeEvent.OpenScannerClicked) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    eventDay.ticket?.let { ticket ->
        EventDayTicketSection(ticket = ticket, onClick = { onEvent(HomeEvent.TicketClicked) })
    }
    NowAndNextSection(
        hall = eventDay.hall,
        floor = eventDay.floor,
        now = eventDay.now,
        next = eventDay.next,
        onSeeAllClick = { onEvent(HomeEvent.AgendaSeeAllClicked) },
        onSessionClick = { onEvent(HomeEvent.AgendaItemClicked(it)) },
    )
}

@Composable
private fun EventDayVenueAndHost(
    eventDay: HomeEventDay,
    onEvent: (HomeEvent) -> Unit,
) {
    VenueSection(
        venue = eventDay.venue,
        onCopyClick = { onEvent(HomeEvent.WifiCopyClicked) },
        onDirectionsClick = { onEvent(HomeEvent.DirectionsClicked) },
    )
    eventDay.host?.let { host ->
        HostSection(host = host, onClick = { onEvent(HomeEvent.HostClicked) })
    }
}

private fun organiserCardState(
    checkIn: HomeCheckIn,
    doorsOpenAt: Instant,
): OrganiserCheckInCardState =
    when (checkIn.phase) {
        CheckInPhase.BeforeDoors -> OrganiserCheckInCardState.BeforeDoors(doorsOpenAt.formatEatClockTime(), checkIn.expected)
        CheckInPhase.Open -> OrganiserCheckInCardState.Open(checkIn.checkedIn, checkIn.expected, checkIn.countFailed)
        CheckInPhase.Closed -> OrganiserCheckInCardState.Closed(checkIn.checkedIn, checkIn.expected, checkIn.countFailed)
    }

private val eventDayState =
    HomePreviewData.state.copy(loading = false, eventDay = HomePreviewData.eventDay)

@Android254ScreenPreviews
@Composable
private fun HomeEventDayFullPreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState, onEvent = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayUpdatesPreview() {
    val updates =
        listOf(
            EventUpdateDomain("upd_2", "Tea is ready next to reception.", Instant.parse("2027-01-24T07:40:00Z")),
            EventUpdateDomain("upd_1", "We’ve moved to Hall B, on the second floor.", Instant.parse("2027-01-24T06:14:00Z")),
        )
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState.copy(updates = updates), onEvent = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayCheckedInPreview() {
    val ticket = HomePreviewData.eventDay.ticket?.copy(checkedInAt = Instant.parse("2027-01-24T05:47:00Z"))
    ScreenPreviewWrapper {
        HomeContent(
            state = eventDayState.copy(eventDay = HomePreviewData.eventDay.copy(ticket = ticket)),
            onEvent = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayNoTicketPreview() {
    ScreenPreviewWrapper {
        HomeContent(
            state = eventDayState.copy(eventDay = HomePreviewData.eventDay.copy(ticket = null)),
            onEvent = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayAfterLastSessionPreview() {
    ScreenPreviewWrapper {
        HomeContent(
            state = eventDayState.copy(eventDay = HomePreviewData.eventDay.copy(now = null, next = null)),
            onEvent = {},
        )
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayOfflinePreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState.copy(offline = true), onEvent = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayOrganiserPreview() {
    ScreenPreviewWrapper {
        HomeContent(
            state =
                eventDayState.copy(
                    isOrganiser = true,
                    eventDay =
                        HomePreviewData.eventDay.copy(
                            isOrganiser = true,
                            checkIn = HomeCheckIn(CheckInPhase.Open, checkedIn = 12, expected = 45),
                        ),
                ),
            onEvent = {},
        )
    }
}

private val endedEventDay =
    HomePreviewData.eventDay.copy(ticket = null, now = null, next = null, ended = true)

@Android254ScreenPreviews
@Composable
private fun HomeEventDayEndedMemberPreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState.copy(eventDay = endedEventDay), onEvent = {})
    }
}

@Android254ScreenPreviews
@Composable
private fun HomeEventDayEndedOrganiserPreview() {
    ScreenPreviewWrapper {
        HomeContent(
            state =
                eventDayState.copy(
                    isOrganiser = true,
                    eventDay =
                        endedEventDay.copy(
                            isOrganiser = true,
                            checkIn = HomeCheckIn(CheckInPhase.Closed, checkedIn = 38, expected = 45),
                        ),
                ),
            onEvent = {},
        )
    }
}

@Android254WidePreviews
@Composable
private fun HomeEventDayWidePreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState, onEvent = {})
    }
}
