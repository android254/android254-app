package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEvent
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeEventDay
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HomeEventDayBody(
    eventDay: HomeEventDay,
    firstName: String?,
    offline: Boolean,
    wideLayout: WideLayout,
    onEvent: (HomeEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    if (wideLayout == WideLayout.Expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
            EventDayOfflineNote(offline)
            EventDayHeader(doorsOpenAt = eventDay.doorsOpenAt, firstName = firstName)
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
            EventDayOfflineNote(offline)
            EventDayHeader(doorsOpenAt = eventDay.doorsOpenAt, firstName = firstName)
            EventDayTicketAndAgenda(eventDay, onEvent)
            EventDayVenueAndHost(eventDay, onEvent)
        }
    }
}

@Composable
private fun EventDayOfflineNote(offline: Boolean) {
    if (offline) {
        LaunchedEffect(Unit) {
            println("OfflineNoteScroll note composed ts=${System.currentTimeMillis()}")
        }
        InlineNote(
            text = stringResource(Android254Strings.HomeOfflineNote),
            modifier =
                Modifier.onGloballyPositioned { coordinates ->
                    val top = coordinates.positionInRoot().y
                    val bottom = top + coordinates.size.height
                    println("OfflineNoteScroll note ts=${System.currentTimeMillis()} top=$top bottom=$bottom")
                },
            tone = InlineNoteTone.Neutral,
            icon = Android254Icons.Warning,
        )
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

@Android254ScreenPreviews
@Composable
private fun HomeEventDayOfflinePreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState.copy(offline = true), onEvent = {})
    }
}

@Android254WidePreviews
@Composable
private fun HomeEventDayWidePreview() {
    ScreenPreviewWrapper {
        HomeContent(state = eventDayState, onEvent = {})
    }
}
