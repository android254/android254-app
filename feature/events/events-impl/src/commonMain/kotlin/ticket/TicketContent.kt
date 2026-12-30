package ke.kotlinke.android254.feature.events.impl.ticket

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.EntryType
import ke.kotlinke.android254.core.domain.attendance.Ticket
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.TicketId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.platform.qr.QrCode
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.TicketCard
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketEvent
import ke.kotlinke.android254.feature.events.impl.ticket.viewmodel.TicketUiState
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun TicketContent(
    state: TicketUiState,
    onEvent: (TicketEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.TicketTitle),
                onBack = onBack,
            )
        },
    ) { padding ->
        when (state) {
            TicketUiState.Loading -> {
                TicketSkeleton(Modifier.padding(padding))
            }

            TicketUiState.NoTicket -> {
                TicketMessage(
                    type = StateMessageType.Empty,
                    title = stringResource(Android254Strings.TicketNoTicketTitle),
                    body = stringResource(Android254Strings.TicketNoTicketBody),
                    onRetry = { onEvent(TicketEvent.Retry) },
                    modifier = Modifier.padding(padding),
                )
            }

            is TicketUiState.Error -> {
                TicketMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.TicketErrorTitle),
                    body = failureText(state.offline, whenOffline = Android254Strings.TicketErrorBody),
                    onRetry = { onEvent(TicketEvent.Retry) },
                    modifier = Modifier.padding(padding),
                )
            }

            is TicketUiState.Content -> {
                TicketLoaded(state, Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun TicketMessage(
    type: StateMessageType,
    title: String,
    body: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StateMessage(
                type = type,
                title = title,
                body = body,
                actionLabel = stringResource(Android254Strings.TicketTryAgain),
                onAction = onRetry,
            )
        }
    }
}

@Composable
private fun TicketLoaded(
    state: TicketUiState.Content,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val ticket = state.ticket
    val startsAt = state.event.startsAt
    val overline =
        if (state.today) {
            stringResource(Android254Strings.TicketOverlineToday)
        } else {
            stringResource(Android254Strings.TicketOverlineDay, ticketDay(startsAt).uppercase())
        }
    val footer =
        stringResource(
            Android254Strings.TicketFooter,
            stringResource(entryTypeLabel(ticket.entryType)).uppercase(),
            ticket.shortCode,
        )
    val qrDescription = stringResource(Android254Strings.TicketQrDescription)
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        TicketCard(
            overline = overline,
            name = ticket.attendeeName,
            detail = ticketDetailLine(state.event.title, startsAt),
            footer = footer,
            qr = { QrCode(ticket.qrPayload, qrDescription, Modifier.fillMaxSize()) },
            modifier = Modifier.fillMaxWidth(),
            badge =
                ticket.checkedInAt?.let { checkedInAt ->
                    {
                        StatusBadge(
                            label = stringResource(Android254Strings.TicketCheckedIn, checkedInAt.formatEatClockTime()),
                            tone = StatusBadgeTone.Success,
                            showIcon = true,
                            maxLines = Int.MAX_VALUE,
                        )
                    }
                },
        )
        if (state.offline) {
            InlineNote(
                title = stringResource(Android254Strings.TicketOfflineTitle),
                text = stringResource(Android254Strings.TicketOfflineBody),
                tone = InlineNoteTone.Neutral,
                icon = Android254Icons.CheckCircle,
            )
        } else {
            InlineNote(
                text = stringResource(Android254Strings.TicketNote),
                tone = InlineNoteTone.Neutral,
                icon = Android254Icons.Info,
            )
        }
    }
}

@Composable
private fun TicketSkeleton(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    val loadingLabel = stringResource(Android254Strings.TicketLoading)
    Column(
        modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = loadingLabel }
            .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.space12),
        ) {
            Skeleton(Modifier.fillMaxWidth(SKELETON_NARROW).height(spacing.space12))
            Skeleton(Modifier.height(Android254Theme.sizes.ticketQrFull).fillMaxWidth(), shape = Android254Theme.shapes.tile)
            Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space24))
            Skeleton(Modifier.fillMaxWidth(SKELETON_WIDE).height(spacing.space16))
            Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space16))
        }
        Skeleton(Modifier.fillMaxWidth().height(spacing.space48), shape = Android254Theme.shapes.card)
    }
}

private const val SKELETON_NARROW = 0.3f
private const val SKELETON_WIDE = 0.8f
private const val SKELETON_MEDIUM = 0.5f

private val previewVenue = Venue(VenueId("venue-preview"), "iHub Nairobi", "6th Floor, Senteu Plaza, Kilimani", null, null, null)

private val previewEvent =
    Event(
        id = EventId("event-ticket-preview"),
        chapterId = ChapterId("nairobi"),
        title = "January Android254 & Kotlin Meetup",
        description = "",
        startsAt = Instant.parse("2027-01-23T06:00:00Z"),
        endsAt = Instant.parse("2027-01-23T09:00:00Z"),
        doorsOpenAt = Instant.parse("2027-01-23T05:30:00Z"),
        location = EventLocation.InPerson(previewVenue),
        capacity = 100,
        attendees = CappedList(emptyList(), 0),
        sessionCount = 4,
        status = EventStatus.Scheduled,
        sponsors = emptyList(),
        coverImageUrl = null,
    )

private val previewTicket =
    Ticket(
        id = TicketId("ticket-preview"),
        eventId = previewEvent.id,
        attendeeName = "Njeri Kamau",
        entryType = EntryType.General,
        hall = null,
        floor = null,
        qrPayload = "kke254:ticket:preview-M4XK7Q",
        shortCode = "M4XK7Q",
    )

private class TicketPreviewProvider : PreviewParameterProvider<TicketUiState> {
    private val content = TicketUiState.Content(previewTicket, previewEvent, today = true)

    override val values: Sequence<TicketUiState> =
        sequenceOf(
            content,
            content.copy(today = false),
            content.copy(offline = true),
            content.copy(ticket = previewTicket.copy(checkedInAt = Instant.parse("2027-01-23T06:41:00Z"))),
            content.copy(ticket = previewTicket.copy(entryType = EntryType.Speaker)),
            TicketUiState.Loading,
            TicketUiState.NoTicket,
            TicketUiState.Error(offline = true),
            TicketUiState.Error(offline = false),
        )
}

@Android254ScreenPreviews
@Composable
private fun TicketContentPreview(
    @PreviewParameter(TicketPreviewProvider::class) state: TicketUiState,
) {
    ScreenPreviewWrapper {
        TicketContent(state = state, onEvent = {}, onBack = {})
    }
}
