package ke.kotlinke.android254.feature.events.impl.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import coil3.compose.SubcomposeAsyncImage
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventSponsor
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Session
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.events.Speaker
import ke.kotlinke.android254.core.domain.events.Sponsor
import ke.kotlinke.android254.core.domain.events.SponsorRole
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import ke.kotlinke.android254.core.domain.ids.SponsorId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.rules.CheckInPhase
import ke.kotlinke.android254.core.domain.rules.SeatStatus
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.ui.components.Android254BottomSheet
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.BottomSheetAction
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.CelebrationSection
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.OrganiserCheckInCard
import ke.kotlinke.android254.core.ui.components.PullToRefresh
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StatTile
import ke.kotlinke.android254.core.ui.components.StatTileTone
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.Toast
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.components.UpdateCard
import ke.kotlinke.android254.core.ui.components.colors
import ke.kotlinke.android254.core.ui.components.rememberCelebrationPlayback
import ke.kotlinke.android254.core.ui.motion.TimelinePlayback
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.AgendaStatus
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventCheckIn
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailEvent
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailUiState
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventUpdate
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.PendingAction
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun EventDetailContent(
    state: EventDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEvent: (EventDetailEvent) -> Unit = {},
    onSessionClick: (SessionId) -> Unit = {},
    onShowTicket: () -> Unit = {},
    updates: List<EventUpdate> = emptyList(),
    savedSessionIds: Set<SessionId> = emptySet(),
    onSaveSession: (SessionId) -> Unit = {},
    celebrationActionId: Long? = null,
) {
    Android254Scaffold(
        topBar = {
            EventDetailTopBar(
                onBack = onBack,
                onShare = { onEvent(EventDetailEvent.ShareClicked) }.takeIf { state is EventDetailUiState.Content },
            )
        },
    ) { insets ->
        when (state) {
            EventDetailUiState.Loading -> {
                EventDetailLoading(Modifier.fillMaxSize().padding(insets))
            }

            is EventDetailUiState.Error -> {
                Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.Center) {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.EventDetailErrorTitle),
                        body = failureText(state.offline, whenOffline = Android254Strings.EventDetailErrorBody),
                        actionLabel = stringResource(Android254Strings.EventDetailTryAgain),
                        onAction = onRetry,
                    )
                }
            }

            is EventDetailUiState.Content -> {
                EventDetailBody(
                    state,
                    Modifier.fillMaxSize().padding(insets),
                    onEvent,
                    onSessionClick,
                    onShowTicket,
                    updates,
                    savedSessionIds,
                    onSaveSession,
                    celebrationActionId,
                )
            }
        }
    }
}

@Composable
private fun EventDetailBody(
    state: EventDetailUiState.Content,
    modifier: Modifier = Modifier,
    onEvent: (EventDetailEvent) -> Unit,
    onSessionClick: (SessionId) -> Unit,
    onShowTicket: () -> Unit,
    updates: List<EventUpdate>,
    savedSessionIds: Set<SessionId>,
    onSaveSession: (SessionId) -> Unit,
    celebrationActionId: Long?,
) {
    val event = state.event
    val venue = inPersonVenue(event.location)
    val stats = eventStats(event)
    val dateTime = formatEatDateTime(event.startsAt, event.endsAt)
    val sponsors = sponsorAttributions(event.sponsors)
    val over = state.hasEnded && event.status != EventStatus.Cancelled
    PullToRefresh(
        refreshing = state.refreshing,
        onRefresh = { onEvent(EventDetailEvent.RefreshPulled) },
        refreshDescription = stringResource(Android254Strings.EventDetailRefreshStatus),
        modifier = modifier,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Android254Theme.spacing.screenMargin)
                .padding(top = Android254Theme.spacing.space8, bottom = Android254Theme.spacing.space32),
            verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.sectionGap),
        ) {
            event.coverImageUrl?.let { EventPoster(it) }
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                    if (state.roleKnown || event.status == EventStatus.Cancelled) {
                        when (eventBadge(event.status, state.rsvp, state.seatStatus, state.isOrganiser, state.hasEnded)) {
                            EventDetailBadge.Cancelled -> StatusBadge(stringResource(Android254Strings.EventDetailEventCancelled), tone = StatusBadgeTone.Error, showIcon = true)
                            EventDetailBadge.Organised -> StatusBadge(stringResource(Android254Strings.EventOrganised), tone = StatusBadgeTone.Success, showIcon = true)
                            EventDetailBadge.Attended -> StatusBadge(stringResource(Android254Strings.EventRsvpdPast), tone = StatusBadgeTone.Success, showIcon = true)
                            EventDetailBadge.WasWaitlisted -> StatusBadge(stringResource(Android254Strings.EventDetailWasWaitlisted), tone = StatusBadgeTone.Neutral, showIcon = true)
                            EventDetailBadge.Ended -> StatusBadge(stringResource(Android254Strings.EventDetailEnded), tone = StatusBadgeTone.Neutral, showIcon = true)
                            EventDetailBadge.Organising -> StatusBadge(stringResource(Android254Strings.EventOrganising), tone = StatusBadgeTone.Success, showIcon = true)
                            EventDetailBadge.Going -> StatusBadge(stringResource(Android254Strings.EventDetailRsvpd), tone = StatusBadgeTone.Success, showIcon = true)
                            EventDetailBadge.Waitlisted -> StatusBadge(stringResource(Android254Strings.EventDetailWaitlisted), tone = StatusBadgeTone.Warning, showIcon = true)
                            EventDetailBadge.Full -> StatusBadge(stringResource(Android254Strings.EventDetailStatusFull), tone = StatusBadgeTone.Error, showIcon = true)
                            EventDetailBadge.FewSeats -> StatusBadge(stringResource(Android254Strings.EventDetailStatusFewSeats), tone = StatusBadgeTone.Warning, showIcon = true)
                            EventDetailBadge.Open -> StatusBadge(stringResource(Android254Strings.EventDetailStatusOpen), tone = StatusBadgeTone.Success, showIcon = true)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                        val kind =
                            if (state.isOnline) {
                                Android254Strings.EventDetailOnline
                            } else {
                                Android254Strings.EventDetailInPerson
                            }
                        Text(stringResource(kind), style = Android254Theme.monoTypography.overline, color = MaterialTheme.colorScheme.primary)
                        Text(event.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                        Text(event.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16), verticalAlignment = Alignment.CenterVertically) {
                        ListItemIcon(Android254Icons.CalendarMonth)
                        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
                            Text(dateTime.date, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(dateTime.time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    venue?.let { detailVenue ->
                        val mapModifier =
                            when (detailVenue.mapUrl) {
                                null -> {
                                    Modifier
                                }

                                else -> {
                                    Modifier
                                        .clip(Android254Theme.shapes.card)
                                        .clickable(
                                            onClickLabel = stringResource(Android254Strings.EventDetailDirections),
                                            role = Role.Button,
                                            onClick = { onEvent(EventDetailEvent.MapClicked) },
                                        )
                                }
                            }
                        Row(mapModifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16), verticalAlignment = Alignment.CenterVertically) {
                            ListItemIcon(Android254Icons.LocationOn)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
                                Text(detailVenue.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(detailVenue.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (detailVenue.mapUrl != null) {
                                Icon(painterResource(Android254Icons.ChevronRight), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (state.isOnline) {
                        EventOnlinePlace(onlineHint(state))
                    }
                }
            }
            if (state.canManage) {
                Button(
                    text = stringResource(Android254Strings.EventDetailManage),
                    onClick = { onEvent(EventDetailEvent.ManageClicked) },
                    modifier = Modifier.fillMaxWidth(),
                    style = ButtonStyle.Tonal,
                )
            }
            checkInCardState(state.checkIn, event)?.let { cardState ->
                OrganiserCheckInCard(
                    state = cardState,
                    onOpenScanner = { onEvent(EventDetailEvent.CheckInClicked) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                if (state.showsSeats) {
                    Text(
                        stats.capacity?.let { stringResource(Android254Strings.EventDetailCapacity, it) } ?: stringResource(Android254Strings.EventDetailOpenCapacity),
                        style = Android254Theme.monoTypography.overline,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(stringResource(Android254Strings.EventDetailSeats), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                }
                val statTiles: @Composable (Modifier) -> Unit = { tileModifier ->
                    val goingLabel =
                        if (over) {
                            Android254Strings.EventDetailRsvpdStat
                        } else {
                            Android254Strings.EventDetailGoing
                        }
                    StatTile(stats.going, stringResource(goingLabel), tileModifier, StatTileTone.Primary)
                    if (!over && state.showsSeats) {
                        StatTile(stats.seatsLeft, stringResource(Android254Strings.EventDetailSeatsLeft), tileModifier, seatsLeftTone(state.seatStatus))
                    }
                    StatTile(stats.sessions, stringResource(Android254Strings.EventDetailSessions), tileModifier)
                }
                if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) {
                    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                        statTiles(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                        statTiles(Modifier.weight(1f))
                    }
                }
                EventRsvpActions(state, onEvent, onShowTicket)
            }
            if (updates.isNotEmpty()) {
                EventUpdatesSection(updates)
            }
            if (sponsors.isNotEmpty()) {
                EventSponsorStrip(sponsors)
            }
            if (event.topics.isNotEmpty()) {
                EventTopics(event.topics.map { it.name })
            }
            if (state.sessions.isNotEmpty() || state.agenda != AgendaStatus.Ready) {
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                    Text(
                        stringResource(Android254Strings.EventDetailSessionCount, event.sessionCount),
                        style = Android254Theme.monoTypography.overline,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(stringResource(Android254Strings.EventDetailAgenda), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                    AgendaNotice(state.agenda, onRetry = { onEvent(EventDetailEvent.AgendaRetryClicked) })
                    state.sessions.sortedBy { it.startsAt }.forEach { session ->
                        EventAgendaCard(
                            session = session,
                            live = session.id == state.liveSessionId,
                            saved = session.id in savedSessionIds,
                            onSave = { onSaveSession(session.id) },
                            onClick = { onSessionClick(session.id) },
                        )
                    }
                }
            }
            venue?.let { detailVenue ->
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
                    Text(stringResource(Android254Strings.EventDetailGettingThere), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                    Text(
                        buildString {
                            val doorsLabel =
                                if (over) {
                                    Android254Strings.EventDetailDoorsOpened
                                } else {
                                    Android254Strings.EventDetailDoorsOpen
                                }
                            append(stringResource(doorsLabel, event.doorsOpenAt.formatEatClockTime()))
                            detailVenue.directions?.let {
                                append(" ")
                                append(it)
                            }
                            detailVenue.wifiNetwork?.let {
                                append(" ")
                                append(stringResource(Android254Strings.EventDetailWifi))
                                append(": ")
                                append(it)
                            }
                            detailVenue.wifiPassword?.let {
                                append(" ")
                                append(stringResource(Android254Strings.EventDetailWifiPassword))
                                append(": ")
                                append(it)
                            }
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (event.organisers.isNotEmpty()) {
                EventOrganisers(event.organisers)
            }
        }
    }
    if (state.cancelDialog) {
        ConfirmDialog(
            title = stringResource(Android254Strings.EventDetailCancelTitle),
            body =
                when {
                    state.rsvp is RsvpStatus.Waitlisted -> stringResource(Android254Strings.EventDetailCancelWaitlistBody)
                    !state.showsSeats -> stringResource(Android254Strings.EventDetailOnlineCancelBody)
                    else -> stringResource(Android254Strings.EventDetailCancelBody)
                },
            confirmLabel = stringResource(Android254Strings.EventDetailConfirmCancel),
            dismissLabel = stringResource(Android254Strings.EventDetailKeepRsvp),
            onConfirm = { onEvent(EventDetailEvent.ConfirmCancelClicked) },
            onDismiss = { onEvent(EventDetailEvent.KeepRsvpClicked) },
            destructive = true,
        )
    }
    if (state.confirmationSheet) {
        ConfirmationSheet(state, celebrationActionId, onEvent)
    }
}

@Composable
private fun EventOnlinePlace(hint: OnlineHint?) {
    Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16), verticalAlignment = Alignment.CenterVertically) {
        ListItemIcon(Android254Icons.Link)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
            Text(stringResource(Android254Strings.EventsOnline), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (hint != null) {
                val text =
                    when (hint) {
                        OnlineHint.RsvpFirst -> Android254Strings.EventDetailOnlineRsvpFirst
                        OnlineHint.LinkMissing -> Android254Strings.EventDetailOnlineLinkMissing
                    }
                Text(stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EventRsvpActions(
    state: EventDetailUiState.Content,
    onEvent: (EventDetailEvent) -> Unit,
    onShowTicket: () -> Unit,
) {
    if (state.event.status == EventStatus.Cancelled || state.hasEnded || !state.roleKnown) {
        return
    }
    if (state.joinUrl != null) {
        Button(
            text = stringResource(Android254Strings.EventDetailOnlineJoin),
            onClick = { onEvent(EventDetailEvent.JoinClicked) },
            modifier = Modifier.fillMaxWidth(),
            style = ButtonStyle.Filled,
            leadingIcon = Android254Icons.Link,
            glow = true,
        )
    }
    if (state.isOrganiser) {
        AddToCalendarButton(onEvent)
        return
    }
    val actionPending = state.pendingAction
    val checkingLabel = stringResource(Android254Strings.EventDetailCheckingRsvp)
    when (state.rsvp) {
        RsvpStatus.Going, is RsvpStatus.Waitlisted -> {
            if (state.rsvp == RsvpStatus.Going && !state.isOnline) {
                Button(
                    text = stringResource(Android254Strings.EventDetailTicket),
                    onClick = onShowTicket,
                    modifier = Modifier.fillMaxWidth(),
                    style = ButtonStyle.Filled,
                    leadingIcon = Android254Icons.ConfirmationNumber,
                    glow = true,
                )
            }
            AddToCalendarButton(onEvent)
            RsvpActionButton(
                text = stringResource(Android254Strings.EventDetailCancelRsvp),
                pendingText =
                    if (state.checkingStatus) {
                        checkingLabel
                    } else {
                        stringResource(Android254Strings.EventDetailCancelPending)
                    },
                pending = actionPending == PendingAction.Cancel,
                onClick = { onEvent(EventDetailEvent.CancelClicked) },
                modifier = Modifier.fillMaxWidth(),
                style = ButtonStyle.Text,
                enabled = actionPending != PendingAction.Cancel && !state.checkingStatus && !state.unresolved,
            )
        }

        RsvpStatus.NotResponded, RsvpStatus.Cancelled -> {
            val fullEvent = state.seatStatus == SeatStatus.Full
            RsvpActionButton(
                text =
                    if (fullEvent) {
                        stringResource(Android254Strings.EventDetailJoinWaitlist)
                    } else {
                        stringResource(Android254Strings.EventDetailRsvp)
                    },
                pendingText =
                    if (state.checkingStatus) {
                        checkingLabel
                    } else {
                        stringResource(Android254Strings.EventDetailRsvpPending)
                    },
                pending = actionPending == PendingAction.Rsvp,
                onClick = { onEvent(EventDetailEvent.RsvpClicked) },
                modifier = Modifier.fillMaxWidth(),
                style =
                    if (fullEvent) {
                        ButtonStyle.Tonal
                    } else {
                        ButtonStyle.Filled
                    },
                enabled = actionPending != PendingAction.Rsvp && !state.checkingStatus && !state.unresolved,
            )
        }
    }
    if (state.checkingStatus && actionPending == null) {
        PendingRsvpProgress(checking = true)
    }
    if (state.actionError) {
        Text(stringResource(Android254Strings.EventDetailRsvpFailed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
    if (state.unresolved) {
        Text(stringResource(Android254Strings.EventDetailRsvpUnresolved), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AddToCalendarButton(onEvent: (EventDetailEvent) -> Unit) {
    Button(
        text = stringResource(Android254Strings.EventDetailAddCalendar),
        onClick = { onEvent(EventDetailEvent.AddToCalendarClicked) },
        modifier = Modifier.fillMaxWidth(),
        style = ButtonStyle.Tonal,
        leadingIcon = Android254Icons.CalendarMonth,
    )
}

@Composable
private fun RsvpActionButton(
    text: String,
    pendingText: String,
    pending: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Filled,
    enabled: Boolean = true,
) {
    val spacing = Android254Theme.spacing
    val scheme = MaterialTheme.colorScheme
    val styleColors = style.colors(scheme)
    val colors =
        styleColors.copy(
            disabledContainer =
                if (style == ButtonStyle.Filled) {
                    scheme.surfaceContainerHigh
                } else {
                    styleColors.disabledContainer
                },
            disabledContent = scheme.onSurfaceVariant,
            disabledBorder =
                if (style == ButtonStyle.Filled) {
                    scheme.outlineVariant
                } else {
                    styleColors.disabledBorder
                },
        )
    Box(modifier.fillMaxWidth()) {
        Button(
            text =
                if (pending) {
                    pendingText
                } else {
                    text
                },
            onClick = onClick,
            colors = colors,
            horizontalPadding =
                if (style == ButtonStyle.Text) {
                    spacing.space12
                } else {
                    spacing.space24
                },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            glow = style == ButtonStyle.Filled && enabled,
        )
        if (pending) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterStart).padding(start = spacing.space24).size(Android254Theme.sizes.iconSm),
                color = scheme.onSurfaceVariant,
                strokeWidth = Android254Theme.sizes.outlineBorder,
            )
        }
    }
}

@Composable
private fun PendingRsvpProgress(
    checking: Boolean = false,
    cancel: Boolean = false,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(Android254Theme.sizes.iconSm), strokeWidth = Android254Theme.sizes.outlineBorder)
        Text(
            stringResource(
                when {
                    checking -> Android254Strings.EventDetailCheckingRsvp
                    cancel -> Android254Strings.EventDetailCancelPending
                    else -> Android254Strings.EventDetailRsvpPending
                },
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmationSheet(
    state: EventDetailUiState.Content,
    actionId: Long?,
    onEvent: (EventDetailEvent) -> Unit,
) {
    val playback =
        if (actionId == null) {
            TimelinePlayback({ 1f })
        } else {
            rememberCelebrationPlayback(actionId)
        }
    val date = formatEatDateTime(state.event.startsAt, state.event.endsAt).date
    val time = state.event.startsAt.formatEatClockTime()
    val body =
        when (val venue = inPersonVenue(state.event.location)) {
            null -> stringResource(Android254Strings.EventDetailOnlineConfirmationBody, date, time)
            else -> stringResource(Android254Strings.EventDetailConfirmationBody, venue.name, date, time)
        }
    Android254BottomSheet(
        onDismissRequest = { onEvent(EventDetailEvent.ConfirmationDismissed) },
        title = stringResource(Android254Strings.EventDetailConfirmationTitle),
        closeContentDescription = stringResource(Android254Strings.SheetClose),
        primaryAction =
            BottomSheetAction(stringResource(Android254Strings.EventDetailAddCalendar)) {
                onEvent(EventDetailEvent.AddToCalendarClicked)
                onEvent(EventDetailEvent.ConfirmationDismissed)
            },
        secondaryAction = BottomSheetAction(stringResource(Android254Strings.EventDetailDone)) { onEvent(EventDetailEvent.ConfirmationDismissed) },
    ) {
        CelebrationSection(
            title = stringResource(Android254Strings.EventDetailYouAreIn),
            body = body,
            playback = playback,
        )
    }
}

@Composable
private fun EventSponsorStrip(sponsors: List<SponsorAttribution>) {
    val hosts = sponsors.filter { it.role == SponsorRole.Host }.joinToString(" + ") { it.name }
    val hasSupporters = sponsors.any { it.role == SponsorRole.Support }
    val label =
        when {
            hosts.isNotBlank() && hasSupporters -> stringResource(Android254Strings.EventDetailHostedBy, hosts) + " · " + stringResource(Android254Strings.EventDetailSupportedBy)
            hosts.isNotBlank() -> stringResource(Android254Strings.EventDetailHostedBy, hosts)
            else -> stringResource(Android254Strings.EventDetailSupportedBy)
        }
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Text(label, style = Android254Theme.monoTypography.overline, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        ) {
            sponsors.forEach { sponsor -> SponsorLogoCard(sponsor.name, sponsor.logoUrl) }
        }
    }
}

@Composable
private fun SponsorLogoCard(
    name: String,
    logoUrl: String?,
) {
    val sizes = Android254Theme.sizes
    Surface(
        modifier = Modifier.width(sizes.logoTile * 3).height(sizes.logoTile),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(sizes.outlineBorder, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (!logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = name,
                modifier = Modifier.fillMaxSize().padding(horizontal = Android254Theme.spacing.space8, vertical = Android254Theme.spacing.space4),
                loading = { SponsorFallback(name, logoUrl) },
                error = { SponsorFallback(name, logoUrl) },
            )
        } else {
            SponsorFallback(name, logoUrl)
        }
    }
}

@Composable
private fun SponsorFallback(
    name: String,
    logoUrl: String?,
) {
    val fallbackName = sponsorFallbackLabel(name, logoUrl, logoUnavailable = true) ?: return
    Box(Modifier.fillMaxSize().padding(horizontal = Android254Theme.spacing.space8), contentAlignment = Alignment.Center) {
        Text(fallbackName, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun EventUpdatesSection(updates: List<EventUpdate>) {
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = stringResource(Android254Strings.UpdatesTitle))
        updates.forEach { UpdateCard(text = it.text, sentAt = it.sentAt) }
    }
}

@Composable
private fun EventAgendaCard(
    session: Session,
    saved: Boolean,
    onSave: () -> Unit,
    onClick: () -> Unit,
    live: Boolean = false,
) {
    val duration = (session.endsAt - session.startsAt).inWholeMinutes
    val isBreak = session.format == SessionFormat.Break
    Column(
        Modifier
            .fillMaxWidth()
            .then(
                if (isBreak) {
                    Modifier
                } else {
                    Modifier.clip(Android254Theme.shapes.card).clickable(role = Role.Button, onClick = onClick)
                },
            ).background(MaterialTheme.colorScheme.surfaceContainerLowest, Android254Theme.shapes.card)
            .border(Android254Theme.sizes.outlineBorder, MaterialTheme.colorScheme.outlineVariant, Android254Theme.shapes.card)
            .padding(Android254Theme.spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16),
    ) {
        if (live) {
            StatusBadge(stringResource(Android254Strings.SessionDetailBadgeLive), tone = StatusBadgeTone.Success, showIcon = true)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${session.startsAt.formatEatClockTime()} – ${session.endsAt.formatEatClockTime()} EAT",
                Modifier.weight(1f),
                style = Android254Theme.monoTypography.meta,
                color = MaterialTheme.colorScheme.primary,
            )
            Text("$duration MIN", style = Android254Theme.monoTypography.meta, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(session.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        session.speakers.forEach { speaker ->
            Row(
                Modifier.clearAndSetSemantics {
                    contentDescription = listOfNotNull(speaker.name, speakerSubtitle(speaker)).joinToString(", ")
                },
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ke.kotlinke.android254.core.ui.components.Avatar(
                    name = speaker.name,
                    modifier = Modifier.size(Android254Theme.sizes.avatarMd),
                    size = ke.kotlinke.android254.core.ui.components.AvatarSize.MD,
                    model = speaker.avatarUrl,
                )
                Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space2)) {
                    Text(speaker.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    speakerSubtitle(speaker)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        val details =
            listOfNotNull(
                session.format
                    .takeIf { it != SessionFormat.Break }
                    ?.name
                    ?.lowercase()
                    ?.replaceFirstChar(Char::uppercase),
                session.room?.takeIf(String::isNotBlank),
            )
        if (details.isNotEmpty()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
                details.forEach { label ->
                    Surface(shape = Android254Theme.shapes.pill, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Text(label, Modifier.padding(horizontal = Android254Theme.spacing.space12, vertical = Android254Theme.spacing.space4), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (!isBreak) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Android254Strings.EventDetailTalkDetails), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                IconButton(
                    icon =
                        if (saved) {
                            Android254Icons.BookmarkFilled
                        } else {
                            Android254Icons.Bookmark
                        },
                    contentDescription =
                        stringResource(
                            if (saved) {
                                Android254Strings.SessionDetailSaved
                            } else {
                                Android254Strings.SessionDetailSave
                            },
                        ),
                    onClick = onSave,
                    selected = saved,
                )
            }
        }
    }
}

@Composable
private fun EventDetailTopBar(
    onBack: () -> Unit,
    onShare: (() -> Unit)?,
) {
    val sizes = Android254Theme.sizes
    val spacing = Android254Theme.spacing
    Row(
        Modifier.fillMaxWidth().padding(horizontal = spacing.space4).height(sizes.topBarHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        IconButton(Android254Icons.ArrowBack, stringResource(Android254Strings.TopBarBack), onBack)
        Text(
            text = stringResource(Android254Strings.EventDetailTitle),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        onShare?.let { IconButton(Android254Icons.Share, stringResource(Android254Strings.EventDetailShareLabel), it) }
    }
}

@Composable
private fun AgendaNotice(
    status: AgendaStatus,
    onRetry: () -> Unit,
) {
    when (status) {
        AgendaStatus.Ready -> {}

        AgendaStatus.Failed -> {
            InlineNote(
                text = stringResource(Android254Strings.EventDetailAgendaError),
                actionLabel = stringResource(Android254Strings.EventDetailTryAgain),
                onAction = onRetry,
            )
        }

        AgendaStatus.Retrying -> {
            val loadingLabel = stringResource(Android254Strings.EventDetailAgendaLoading)
            Column(
                Modifier.clearAndSetSemantics { contentDescription = loadingLabel },
                verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
            ) {
                repeat(2) { Skeleton(Modifier.fillMaxWidth().height(Android254Theme.sizes.skeletonListItemHeight)) }
            }
        }
    }
}

@Composable
private fun EventDetailLoading(modifier: Modifier = Modifier) {
    val loadingLabel = stringResource(Android254Strings.EventDetailLoading)
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(
        modifier
            .clearAndSetSemantics { contentDescription = loadingLabel }
            .verticalScroll(rememberScrollState())
            .padding(spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow, Android254Theme.shapes.card)
                .padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Skeleton(Modifier.fillMaxWidth(0.42f).height(sizes.skeletonLineSmall))
            Skeleton(Modifier.fillMaxWidth(0.86f).height(sizes.skeletonLineLarge))
            Skeleton(Modifier.fillMaxWidth().height(sizes.skeletonLineLarge))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                repeat(3) { Skeleton(Modifier.weight(1f).height(sizes.skeletonListItemHeight)) }
            }
        }
        repeat(2) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, Android254Theme.shapes.card)
                    .padding(spacing.cardPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                Skeleton(Modifier.fillMaxWidth(0.55f).height(sizes.skeletonLineSmall))
                Skeleton(Modifier.fillMaxWidth().height(sizes.skeletonLineLarge))
            }
        }
    }
}

private data class EventDetailPreview(
    val state: EventDetailUiState,
)

private class EventDetailPreviewProvider : PreviewParameterProvider<EventDetailPreview> {
    override val values =
        sequenceOf(
            EventDetailPreview(EventDetailUiState.Loading),
            EventDetailPreview(EventDetailUiState.Error(offline = true)),
            EventDetailPreview(EventDetailUiState.Error(offline = false)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going, isOrganiser = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, checkIn = EventCheckIn(CheckInPhase.Open, checkedIn = 12), isOrganiser = true, canManage = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, pendingAction = PendingAction.Rsvp)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, pendingAction = PendingAction.Rsvp, checkingStatus = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going, pendingAction = PendingAction.Cancel)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going, confirmationSheet = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going, cancelDialog = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Waitlisted(2))),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(attendees = CappedList(emptyList(), 168)), sampleSessions)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(attendees = CappedList(emptyList(), 180)), sampleSessions)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(attendees = CappedList(emptyList(), 180)), sampleSessions, pendingAction = PendingAction.Rsvp)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(attendees = CappedList(emptyList(), 180)), sampleSessions, rsvp = RsvpStatus.Waitlisted(2), cancelDialog = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, actionError = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, unresolved = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, agenda = AgendaStatus.Failed)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, agenda = AgendaStatus.Retrying)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(status = EventStatus.Cancelled), sampleSessions, rsvp = RsvpStatus.Going)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, refreshing = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent, sampleSessions)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent, sampleSessions, rsvp = RsvpStatus.Going)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent, sampleSessions, rsvp = RsvpStatus.Going, confirmationSheet = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent, sampleSessions, rsvp = RsvpStatus.Going, cancelDialog = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent.copy(location = EventLocation.Online(null)), sampleSessions, rsvp = RsvpStatus.Going)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent, sampleSessions, isOrganiser = true, canManage = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent.copy(capacity = 140), sampleSessions)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent.copy(capacity = 140), sampleSessions, rsvp = RsvpStatus.Waitlisted(2))),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent.copy(status = EventStatus.Cancelled), sampleSessions, rsvp = RsvpStatus.Going)),
            EventDetailPreview(EventDetailUiState.Content(sampleOnlineEvent, sampleSessions, rsvp = RsvpStatus.Going, hasEnded = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, checkIn = EventCheckIn(CheckInPhase.Closed, checkedIn = 120), isOrganiser = true, hasEnded = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going, hasEnded = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent, sampleSessions, hasEnded = true)),
            EventDetailPreview(EventDetailUiState.Content(sampleEvent.copy(location = EventLocation.InPerson(sampleVenue.copy(directions = null, wifi = null, mapUrl = null)), sponsors = emptyList(), capacity = null, sessionCount = 0), emptyList())),
        )
}

@Android254ScreenPreviews
@Composable
private fun EventDetailScreenPreview(
    @PreviewParameter(EventDetailPreviewProvider::class) sample: EventDetailPreview,
) = ScreenPreviewWrapper { EventDetailContent(sample.state, {}, {}) }

private val sampleVenue = Venue(VenueId("venue-demo"), "iHub Nairobi", "6th Floor, Senteu Plaza, Kilimani", "Take the lift to the 6th floor.", null, "https://maps.example.com/ihub")
private val sampleSponsor = Sponsor(SponsorId("sponsor-demo"), "Savanna Cloud", "", null, null)
private val sampleEvent =
    Event(
        id = EventId("event-detail-preview"),
        chapterId = ChapterId("nairobi"),
        title = "January Android254 & Kotlin Meetup",
        description = "Kick off 2027 with deep dives into Compose for large screens, coroutines in production and KMP architecture.",
        startsAt = Instant.parse("2027-01-24T06:30:00Z"),
        endsAt = Instant.parse("2027-01-24T10:30:00Z"),
        doorsOpenAt = Instant.parse("2027-01-24T06:00:00Z"),
        location = EventLocation.InPerson(sampleVenue),
        capacity = 180,
        attendees = CappedList(emptyList(), 140),
        sessionCount = 4,
        status = EventStatus.Scheduled,
        sponsors = listOf(EventSponsor(sampleSponsor, SponsorRole.Host)),
        coverImageUrl = null,
        topics = listOf(Topic(TopicId("compose"), "Compose"), Topic(TopicId("kmp"), "Kotlin Multiplatform")),
        organisers = listOf(MemberSummary(MemberId("njeri"), "Njeri Kariuki", "njerikariuki", null, tags = emptyList())),
    )
private val sampleOnlineEvent = sampleEvent.copy(title = "Compose testing clinic", location = EventLocation.Online("https://meet.example.com/clinic"), capacity = null)
private val sampleSpeaker = Speaker(SpeakerId("speaker-demo"), "Amina Otieno", "Android Engineer", "Savanna Cloud", null, null, null)
private val sampleFaith = Speaker(SpeakerId("speaker-faith"), "Faith Achieng", "Mobile lead, KMP", "Pwani Labs", null, "Shares one codebase between Android and iOS, and writes about what breaks.", null)
private val sampleJoseph = Speaker(SpeakerId("speaker-joseph"), "Joseph Mutua", null, null, null, null, null)
private const val SAMPLE_HALL_A = "Hall A"

private val sampleSessions =
    listOf(
        Session(SessionId("session-opening"), sampleEvent.id, "Compose previews that earn their place", "Which previews to write, and which ones to leave out.", SessionFormat.Talk, Instant.parse("2027-01-24T06:15:00Z"), Instant.parse("2027-01-24T06:45:00Z"), listOf(sampleSpeaker.copy(name = "Amina Yusuf", headline = "Staff engineer")), SAMPLE_HALL_A, null),
        Session(SessionId("session-break"), sampleEvent.id, "Tea and networking", "Tea, samosas and time to meet people.", SessionFormat.Break, Instant.parse("2027-01-24T06:45:00Z"), Instant.parse("2027-01-24T07:00:00Z"), emptyList(), null, null),
        Session(SessionId("session-panel"), sampleEvent.id, "Testing shared Kotlin code", "Two people who test shared code on Android and iOS, and what breaks.", SessionFormat.Panel, Instant.parse("2027-01-24T07:00:00Z"), Instant.parse("2027-01-24T07:45:00Z"), listOf(sampleFaith, sampleJoseph), SAMPLE_HALL_A, null),
        Session(SessionId("session-on-device"), sampleEvent.id, "Running models on the phone", "What fits on a phone, what does not, and how to tell the difference.", SessionFormat.Talk, Instant.parse("2027-01-24T07:45:00Z"), Instant.parse("2027-01-24T08:15:00Z"), listOf(sampleJoseph), SAMPLE_HALL_A, null),
    )

@Android254ScreenPreviews
@Composable
private fun EventDetailUpdatesPreview() =
    ScreenPreviewWrapper {
        EventDetailContent(
            state = EventDetailUiState.Content(sampleEvent, sampleSessions, rsvp = RsvpStatus.Going),
            onBack = {},
            onRetry = {},
            updates =
                listOf(
                    EventUpdate("upd_2", "Tea is ready next to reception.", "23 Jan, 10:40 AM"),
                    EventUpdate("upd_1", "We’ve moved to Hall B, on the second floor.", "23 Jan, 9:14 AM"),
                ),
        )
    }

@Android254ComponentPreviews
@Composable
private fun EventAgendaCardPreview() =
    ComponentPreviewWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
            EventAgendaCard(session = sampleSessions.first(), saved = true, onSave = {}, onClick = {})
            EventAgendaCard(session = sampleSessions.last(), saved = false, onSave = {}, onClick = {}, live = true)
        }
    }

@Android254ScreenPreviews
@Composable
private fun EventDetailWaitlistPromotedPreview() =
    ScreenPreviewWrapper {
        val message = stringResource(Android254Strings.EventDetailWaitlistPromoted)
        val viewTicket = stringResource(Android254Strings.EventDetailViewTicket)
        Box(Modifier.fillMaxSize()) {
            EventDetailContent(
                state =
                    EventDetailUiState.Content(
                        sampleEvent.copy(attendees = CappedList(emptyList(), 141)),
                        sampleSessions,
                        rsvp = RsvpStatus.Going,
                    ),
                onBack = {},
                onRetry = {},
            )
            Toast(
                message = message,
                tone = ToastTone.Celebrate,
                actionLabel = viewTicket,
                onAction = {},
                modifier = Modifier.align(Alignment.TopCenter).padding(Android254Theme.spacing.space8),
            )
        }
    }
