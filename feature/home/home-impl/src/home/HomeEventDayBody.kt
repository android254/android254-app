package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEvent
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEventDay

@Composable
internal fun HomeEventDayBody(
    eventDay: HomeEventDay,
    firstName: String?,
    wideLayout: WideLayout,
    onEvent: (HomeEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    if (wideLayout == WideLayout.Expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
            EventDayHeader(doorsOpenAt = eventDay.doorsOpenAt, firstName = firstName)
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space24)) {
                Column(
                    Modifier.weight(EXPANDED_MAIN_WEIGHT),
                    verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
                ) {
                    EventDayTicketAndAgenda(eventDay, onEvent)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                    EventDayVenueAndHost(eventDay, onEvent)
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
            EventDayHeader(doorsOpenAt = eventDay.doorsOpenAt, firstName = firstName)
            EventDayTicketAndAgenda(eventDay, onEvent)
            EventDayVenueAndHost(eventDay, onEvent)
        }
    }
}

@Composable
private fun EventDayTicketAndAgenda(
    eventDay: HomeEventDay,
    onEvent: (HomeEvent) -> Unit,
) {
    eventDay.ticket?.let { ticket ->
        EventDayTicketSection(ticket = ticket, onClick = { onEvent(HomeEvent.TicketClicked) })
    }
    NowAndNextSection(
        hall = eventDay.ticket?.hall,
        floor = eventDay.ticket?.floor,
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

@Android254WidePreviews
@Composable
private fun HomeEventDayWidePreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState, onEvent = {})
    }
}
