package ke.kotlinke.android254.feature.events.impl.list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.events.Venue
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.VenueId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.ratings.models.RatingPromptDomain
import ke.kotlinke.android254.core.domain.time.formatEatClockTime
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.AppLogo
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.EventCardCompact
import ke.kotlinke.android254.core.ui.components.EventCardFeatured
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.NotificationsButton
import ke.kotlinke.android254.core.ui.components.RatePromptCard
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsDaySummary
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import ke.kotlinke.android254.feature.events.impl.calendar.selectedWeekRow
import ke.kotlinke.android254.feature.events.impl.calendar.startOfSundayWeek
import ke.kotlinke.android254.feature.events.impl.calendar.visibleCalendarDates
import ke.kotlinke.android254.feature.events.impl.fullMonth
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.CompactEventBadge
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.DayLeadUp
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEvent
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsUiState
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.FeaturedDayEvent
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.FeaturedDayEventKind
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.compactEventBadge
import ke.kotlinke.android254.feature.events.impl.month
import ke.kotlinke.android254.feature.events.impl.weekday
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Instant

@Composable
internal fun EventsContent(
    state: EventsUiState,
    onEvent: (EventsEvent) -> Unit,
    onRetry: () -> Unit,
    onOpenEvent: (Event) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    hasUnreadNotifications: Boolean = false,
) {
    val wideLayout = rememberWideLayout()
    val sideMargin = wideLayout.sideMargin()
    val ratePrompt = state.ratePrompt?.takeUnless { state.isError || state.isLoading }
    Android254Scaffold(modifier = modifier) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = sideMargin)) {
            EventsHeader(hasUnreadNotifications, onOpenNotifications)
            Filters(state.timeFilter, onEvent)
            if (ratePrompt == null) {
                CalendarPanel(state, onEvent)
            }
            if (state.isError) {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    SelectedDayHeading(state.selectedDate)
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.EventsErrorTitle),
                            body = failureText(state.offline, whenOffline = Android254Strings.EventsErrorBody),
                            actionLabel = stringResource(Android254Strings.EventsTryAgain),
                            onAction = onRetry,
                        )
                    }
                }
            } else {
                if (state.isStale) {
                    InlineNote(
                        text = failureText(state.offline, whenOffline = Android254Strings.EventsOfflineNote),
                        actionLabel = stringResource(Android254Strings.EventsTryAgain),
                        onAction = onRetry,
                    )
                }
                if (state.isLoading) {
                    Column(Modifier.weight(1f)) {
                        SelectedDayHeading(state.selectedDate)
                        EventSkeletons(Modifier.weight(1f))
                    }
                } else {
                    key(state.selectedDate.takeIf { ratePrompt == null }, state.timeFilter.takeIf { ratePrompt == null }) {
                        SelectedDayList(
                            top =
                                ratePrompt?.let { prompt ->
                                    {
                                        Column {
                                            RatePromptCard(
                                                month = prompt.month,
                                                closesOn = prompt.closesOn,
                                                onRate = { onEvent(EventsEvent.RateClicked) },
                                                modifier = Modifier.padding(vertical = Android254Theme.spacing.space8),
                                            )
                                            CalendarPanel(state, onEvent)
                                        }
                                    }
                                },
                            selectedDate = state.selectedDate,
                            events = state.selectedEvents,
                            featuredEvent = state.featuredEvent,
                            rsvpedEventIds = state.rsvpedEventIds,
                            isOrganiser = state.isOrganiser,
                            roleKnown = state.roleKnown,
                            now = state.now,
                            isEmptyDay = state.isEmptyDay,
                            dayLeadUp = state.dayLeadUp,
                            nextEventDate = state.nextEventDate,
                            onOpenEvent = onOpenEvent,
                            onEvent = onEvent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventsHeader(
    hasUnreadNotifications: Boolean,
    onOpenNotifications: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = Android254Theme.spacing.space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap)) {
        AppLogo()
        Text(stringResource(Android254Strings.EventsTitle), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        NotificationsButton(hasUnread = hasUnreadNotifications, onClick = onOpenNotifications)
    }
}

@Composable
private fun Filters(
    timeFilter: EventsTimeFilter,
    onEvent: (EventsEvent) -> Unit,
) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Chip(stringResource(Android254Strings.EventsUpcoming), onClick = { onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Upcoming)) }, style = ChipStyle.Filter, selected = timeFilter == EventsTimeFilter.Upcoming, animateSelection = false)
        Chip(stringResource(Android254Strings.EventsPast), onClick = { onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Past)) }, style = ChipStyle.Filter, selected = timeFilter == EventsTimeFilter.Past, animateSelection = false)
    }
}

@Composable
private fun CalendarPanel(
    state: EventsUiState,
    onEvent: (EventsEvent) -> Unit,
) {
    val selectedDate = state.selectedDate
    val calendarMode = state.calendarMode
    val spacing = Android254Theme.spacing
    Column(Modifier.fillMaxWidth().padding(vertical = spacing.space12), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(icon = Android254Icons.ChevronLeft, contentDescription = stringResource(Android254Strings.EventsPrevious), onClick = { onEvent(EventsEvent.Previous) })
            Text(
                if (calendarMode == EventsCalendarMode.Week) {
                    weekLabel(selectedDate)
                } else {
                    monthTitle(selectedDate)
                },
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(icon = Android254Icons.ChevronRight, contentDescription = stringResource(Android254Strings.EventsNext), onClick = { onEvent(EventsEvent.Next) })
            val currentMode =
                stringResource(
                    if (calendarMode == EventsCalendarMode.Week) {
                        Android254Strings.EventsWeek
                    } else {
                        Android254Strings.EventsMonth
                    },
                )
            TextButton(
                onClick = {
                    onEvent(
                        EventsEvent.SetCalendarMode(
                            if (calendarMode == EventsCalendarMode.Week) {
                                EventsCalendarMode.Month
                            } else {
                                EventsCalendarMode.Week
                            },
                        ),
                    )
                },
                modifier = Modifier.semantics { stateDescription = currentMode },
                contentPadding = PaddingValues(horizontal = spacing.space8),
            ) {
                Text(
                    stringResource(
                        if (calendarMode == EventsCalendarMode.Week) {
                            Android254Strings.EventsMonth
                        } else {
                            Android254Strings.EventsWeek
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(
                    painterResource(
                        if (calendarMode == EventsCalendarMode.Week) {
                            Android254Icons.ExpandMore
                        } else {
                            Android254Icons.ExpandLess
                        },
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(Android254Theme.sizes.iconSm),
                )
            }
        }
        CalendarGrid(
            selectedDate = selectedDate,
            calendarMode = calendarMode,
            today = state.now.toEatDate(),
            daySummaries = state.daySummaries,
            onEvent = onEvent,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space16), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = MaterialTheme.colorScheme.primary, label = stringResource(Android254Strings.EventsMeetupLegend), square = false)
            LegendDot(color = Android254Theme.extendedColors.success, label = stringResource(Android254Strings.EventsWorkshopLegend), square = true)
        }
    }
}

@Composable
private fun CalendarGrid(
    selectedDate: LocalDate,
    calendarMode: EventsCalendarMode,
    today: LocalDate,
    daySummaries: Map<LocalDate, EventsDaySummary>,
    onEvent: (EventsEvent) -> Unit,
) {
    val weekdayLetters =
        listOf(
            Android254Strings.EventsWeekdaySun,
            Android254Strings.EventsWeekdayMon,
            Android254Strings.EventsWeekdayTue,
            Android254Strings.EventsWeekdayWed,
            Android254Strings.EventsWeekdayThu,
            Android254Strings.EventsWeekdayFri,
            Android254Strings.EventsWeekdaySat,
        )
    val progress by animateFloatAsState(
        targetValue =
            if (calendarMode == EventsCalendarMode.Month) {
                1f
            } else {
                0f
            },
        animationSpec =
            if (Android254Theme.reduceMotion) {
                snap<Float>()
            } else {
                tween<Float>(
                    durationMillis = Android254MotionTokens.DURATION_MEDIUM_MILLIS,
                    easing = Android254MotionTokens.emphasizedDecelerate,
                )
            },
    )
    val weeks = visibleCalendarDates(selectedDate, EventsCalendarMode.Month).chunked(7)
    val selectedRow = selectedWeekRow(selectedDate)
    Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
        Row(Modifier.fillMaxWidth()) {
            weekdayLetters.forEach { Text(stringResource(it), Modifier.weight(1f), textAlign = TextAlign.Center, style = Android254Theme.monoTypography.meta, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        CalendarWeeksLayout(progress = progress, selectedRow = selectedRow) {
            weeks.forEachIndexed { index, week ->
                CalendarWeekRow(
                    week = week,
                    selectedDate = selectedDate,
                    today = today,
                    daySummaries = daySummaries,
                    interactive = calendarMode == EventsCalendarMode.Month || index == selectedRow,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@Composable
private fun CalendarWeeksLayout(
    progress: Float,
    selectedRow: Int,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = Modifier.selectableGroup().clipToBounds()) { measurables, constraints ->
        val rowConstraints = Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth)
        val rows = measurables.map { it.measure(rowConstraints) }
        val rowHeight = rows.maxOfOrNull { it.height } ?: 0
        val fullHeight = rowHeight * rows.size
        val visibleHeight = rowHeight + ((fullHeight - rowHeight) * progress).roundToInt()
        val offset = (selectedRow * rowHeight * (1f - progress)).roundToInt()
        layout(constraints.maxWidth, visibleHeight) {
            rows.forEachIndexed { index, row -> row.placeRelative(0, index * rowHeight - offset) }
        }
    }
}

@Composable
private fun CalendarWeekRow(
    week: List<LocalDate>,
    selectedDate: LocalDate,
    today: LocalDate,
    daySummaries: Map<LocalDate, EventsDaySummary>,
    interactive: Boolean,
    onEvent: (EventsEvent) -> Unit,
) {
    val todayText = stringResource(Android254Strings.EventsDayToday)
    val selectedText = stringResource(Android254Strings.EventsDaySelected)
    val cancelledText = stringResource(Android254Strings.EventDetailEventCancelled)
    val rowModifier =
        if (interactive) {
            Modifier
        } else {
            Modifier.clearAndSetSemantics {}
        }
    Row(Modifier.fillMaxWidth().then(rowModifier)) {
        week.forEach { date ->
            val summary = daySummaries[date]
            val count = summary?.eventCount ?: 0
            val isSelected = selectedDate == date
            val isToday = date == today
            val dayDescription =
                listOfNotNull(
                    date.toString(),
                    todayText.takeIf { isToday },
                    pluralStringResource(Android254Strings.EventsCount, count, count),
                    cancelledText.takeIf { summary?.allCancelled == true },
                    selectedText.takeIf { isSelected },
                ).joinToString(", ")
            val stateText =
                stringResource(
                    when {
                        isToday && isSelected -> Android254Strings.EventsStateTodaySelected
                        isToday -> Android254Strings.EventsStateToday
                        isSelected -> Android254Strings.EventsStateSelected
                        else -> Android254Strings.EventsStateNotSelected
                    },
                )
            Column(
                Modifier.weight(1f).padding(vertical = Android254Theme.spacing.space2),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(Android254Theme.sizes.touchMin)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = dayDescription
                            stateDescription = stateText
                        }.then(
                            if (interactive) {
                                Modifier.selectable(selected = isSelected, role = Role.RadioButton) { onEvent(EventsEvent.SelectDate(date)) }
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(Android254Theme.sizes.chipHeight)
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val dayStyle = MaterialTheme.typography.labelLarge
                        BasicText(
                            date.day.toString(),
                            style =
                                dayStyle.copy(
                                    color =
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                                            date.month != selectedDate.month || date.year != selectedDate.year -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    textAlign = TextAlign.Center,
                                ),
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = dayStyle.fontSize),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space2), modifier = Modifier.padding(top = Android254Theme.spacing.space2)) {
                    if (count > 0) {
                        val dotColor =
                            if (summary?.allCancelled == true) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        Box(Modifier.size(Android254Theme.sizes.badgeDot).background(dotColor, CircleShape))
                    }
                    if (summary?.hasWorkshop == true) {
                        Box(Modifier.size(Android254Theme.sizes.badgeDot).background(Android254Theme.extendedColors.success, MaterialTheme.shapes.extraSmall))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    square: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
        Box(
            Modifier
                .size(Android254Theme.sizes.badgeDot)
                .background(
                    color,
                    if (square) {
                        MaterialTheme.shapes.extraSmall
                    } else {
                        CircleShape
                    },
                ),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SelectedDayList(
    top: (@Composable () -> Unit)?,
    selectedDate: LocalDate,
    events: List<Event>,
    featuredEvent: FeaturedDayEvent?,
    rsvpedEventIds: Set<EventId>,
    isOrganiser: Boolean,
    roleKnown: Boolean,
    now: Instant,
    isEmptyDay: Boolean,
    dayLeadUp: DayLeadUp?,
    nextEventDate: LocalDate?,
    onOpenEvent: (Event) -> Unit,
    onEvent: (EventsEvent) -> Unit,
    modifier: Modifier,
) {
    val onlineLabel = stringResource(Android254Strings.EventsOnline)
    val rsvpdLabel = stringResource(Android254Strings.EventsRsvpd)
    val cancelledLabel = stringResource(Android254Strings.EventDetailEventCancelled)
    val organisingLabel = stringResource(Android254Strings.EventOrganising)
    val organisedLabel = stringResource(Android254Strings.EventOrganised)
    val rsvpdPastLabel = stringResource(Android254Strings.EventRsvpdPast)
    LazyColumn(
        modifier.fillMaxWidth(),
        state = rememberLazyListState(),
        contentPadding = PaddingValues(vertical = Android254Theme.spacing.space8),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
    ) {
        if (top != null) {
            item(key = "top") { top() }
        }
        item {
            Text(
                (
                    if (events.isEmpty()) {
                        stringResource(Android254Strings.EventsNoEvents)
                    } else {
                        listOfNotNull(
                            dayLeadUp?.let { leadUpLabel(it) },
                            pluralStringResource(Android254Strings.EventsCount, events.size, events.size),
                        ).joinToString(" · ")
                    }
                ).uppercase(),
                style = Android254Theme.monoTypography.overline,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        item {
            Text(dayHeading(selectedDate), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        if (isEmptyDay) {
            item {
                val suffix = nextEventDate?.let { " ${stringResource(Android254Strings.EventsEmptyNext, dayHeading(it))}" } ?: ""
                StateMessage(
                    type = StateMessageType.Empty,
                    title = stringResource(Android254Strings.EventsEmptyTitle),
                    body = stringResource(Android254Strings.EventsEmptyBody, suffix),
                    actionLabel = nextEventDate?.let { stringResource(Android254Strings.EventsGoToDate, dayHeading(it)) },
                    onAction = nextEventDate?.let { date -> { onEvent(EventsEvent.SelectDate(date)) } },
                )
            }
        } else {
            if (featuredEvent != null) {
                item(key = "featured-${featuredEvent.eventId.value}") {
                    FeaturedDayEventCard(
                        featuredEvent,
                        onOpen = { onEvent(EventsEvent.OpenEventClicked(featuredEvent.eventId)) },
                        onShowTicket = { onEvent(EventsEvent.ShowTicketClicked(featuredEvent.eventId)) },
                        onOpenScanner = { onEvent(EventsEvent.OpenScannerClicked(featuredEvent.eventId)) },
                    )
                }
            }
            items(events.filter { it.id != featuredEvent?.eventId }, key = { it.id.value }) { event ->
                val eventDate = event.startsAt.toEatDate()
                EventCardCompact(
                    month = eventDate.month.name.take(3),
                    day = eventDate.day.toString(),
                    title = event.title,
                    metaLine = event.locationLabel(onlineLabel) + " · " + event.startsAt.formatEatClockTime() + " EAT",
                    rsvpBadge =
                        compactEventBadge(event, isOrganiser, event.id in rsvpedEventIds, now)?.takeIf { roleKnown || it == CompactEventBadge.Cancelled }?.let { badge ->
                            val label =
                                when (badge) {
                                    CompactEventBadge.Cancelled -> cancelledLabel
                                    CompactEventBadge.Organising -> organisingLabel
                                    CompactEventBadge.Organised -> organisedLabel
                                    CompactEventBadge.Rsvpd -> rsvpdLabel
                                    CompactEventBadge.RsvpdPast -> rsvpdPastLabel
                                }
                            val tone =
                                if (badge == CompactEventBadge.Cancelled) {
                                    StatusBadgeTone.Error
                                } else {
                                    StatusBadgeTone.Success
                                }
                            { StatusBadge(label, tone = tone, showIcon = true, maxLines = Int.MAX_VALUE) }
                        },
                    onClick = { onOpenEvent(event) },
                )
            }
        }
    }
}

@Composable
private fun FeaturedDayEventCard(
    event: FeaturedDayEvent,
    onOpen: () -> Unit,
    onShowTicket: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    val showsTicket = event.going && !event.isOnline
    val kind =
        stringResource(
            when (event.kind) {
                FeaturedDayEventKind.Workshop -> Android254Strings.EventsKindWorkshop
                FeaturedDayEventKind.Meetup -> Android254Strings.EventsKindMeetup
            },
        )
    val badgeLabel =
        when {
            event.organising -> stringResource(Android254Strings.EventOrganising)
            event.going -> stringResource(Android254Strings.EventsRsvpd)
            else -> null
        }
    val venueLine =
        if (event.isOnline) {
            stringResource(Android254Strings.EventsOnline)
        } else {
            val doors = stringResource(Android254Strings.EventsDoors, event.doorsOpenAt.formatEatClockTime())
            listOfNotNull(event.venue, doors).joinToString(" · ")
        }
    EventCardFeatured(
        overline = "$kind · ${event.startsAt.formatEatClockTime()} – ${event.endsAt.formatEatClockTime()} EAT".uppercase(),
        title = event.title,
        venueLine = venueLine,
        rsvpBadge =
            badgeLabel?.let { label ->
                { StatusBadge(label, tone = StatusBadgeTone.Success, showIcon = true, maxLines = Int.MAX_VALUE) }
            },
        attendees = event.attendeeNames,
        extraAttendees = event.extraAttendees,
        sessionsLabel = pluralStringResource(Android254Strings.HomeMeetupSessions, event.sessionCount, event.sessionCount).uppercase(),
        actionLabel =
            stringResource(
                when {
                    event.opensScanner -> Android254Strings.OrganiserCheckInOpenScanner
                    showsTicket -> Android254Strings.EventsShowTicket
                    else -> Android254Strings.HomeMeetupAction
                },
            ).takeIf { event.roleKnown },
        onAction = {
            if (event.opensScanner) {
                onOpenScanner()
            } else if (showsTicket) {
                onShowTicket()
            } else {
                onOpen()
            }
        },
        onClick = onOpen,
    )
}

@Composable
private fun SelectedDayHeading(date: LocalDate) {
    Text(dayHeading(date), Modifier.padding(top = Android254Theme.spacing.space8), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun EventSkeletons(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = Android254Theme.spacing.space16), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        repeat(2) { SkeletonListItem() }
    }
}

private fun monthTitle(date: LocalDate) = "${fullMonth(date.month)} ${date.year}"

private fun weekLabel(date: LocalDate): String {
    val start = date.startOfSundayWeek()
    val end = start.plus(DatePeriod(days = 6))
    return if (start.month == end.month) {
        "${start.day} – ${end.day} ${month(end.month)}"
    } else {
        "${month(start.month)} ${start.day} – ${month(end.month)} ${end.day}"
    }
}

@Composable
private fun leadUpLabel(leadUp: DayLeadUp): String =
    when (leadUp) {
        DayLeadUp.Today -> stringResource(Android254Strings.EventsLeadUpToday)
        DayLeadUp.Tomorrow -> stringResource(Android254Strings.EventsLeadUpTomorrow)
        is DayLeadUp.InDays -> stringResource(Android254Strings.EventsLeadUpInDays, leadUp.days)
        DayLeadUp.NextUp -> stringResource(Android254Strings.EventsLeadUpNext)
    }

private fun dayHeading(date: LocalDate): String = "${weekday(date.dayOfWeek.isoDayNumber)}, ${date.day} ${month(date.month)}"

private fun Event.locationLabel(onlineLabel: String): String =
    when (val value = location) {
        is EventLocation.InPerson -> value.venue.name
        is EventLocation.Online -> onlineLabel
    }

private class EventsPreviewProvider : PreviewParameterProvider<EventsUiState> {
    override val values: Sequence<EventsUiState> =
        sequenceOf(
            previewState(),
            previewState().copy(calendarMode = EventsCalendarMode.Month),
            previewState().copy(timeFilter = EventsTimeFilter.Past),
            previewState().copy(windowEvents = listOf(previewEvent(Instant.parse("2027-02-06T06:30:00Z")))),
            previewState().copy(windowEvents = emptyList()),
            previewState().copy(windowEvents = emptyList(), refreshFailed = true),
            previewState().copy(windowEvents = emptyList(), refreshFailed = true, offline = true),
            previewState().copy(windowEvents = emptyList(), refreshing = true),
            previewState().copy(refreshFailed = true, offline = true),
            previewState().copy(selectedDate = LocalDate(2027, 1, 20)),
            previewState().copy(selectedDate = LocalDate(2027, 1, 30)),
            previewState().copy(selectedDate = LocalDate(2027, 1, 20), refreshFailed = true),
            previewState().copy(now = Instant.parse("2027-01-23T08:00:00Z")),
            previewState().copy(now = Instant.parse("2027-01-21T08:00:00Z")),
            previewState().copy(selectedDate = LocalDate(2027, 1, 24)),
            eventTodayPreviewState(),
            cancelledPreviewState(),
            cancelledPreviewState().copy(calendarMode = EventsCalendarMode.Month),
            eventTodayPreviewState().copy(isOrganiser = true),
            pastPreviewState(),
            pastPreviewState().copy(isOrganiser = true),
            previewState().copy(ratePrompt = RatingPromptDomain(EventId("preview-event"), Month.JANUARY, DayOfWeek.FRIDAY)),
        )
}

private fun pastPreviewState() = previewState().copy(timeFilter = EventsTimeFilter.Past, now = Instant.parse("2027-01-25T08:00:00Z"), rsvpedEventIds = setOf(previewEvent().id))

private fun eventTodayPreviewState(): EventsUiState {
    val meetupStart = Instant.parse("2027-01-24T06:30:00Z")
    val workshopStart = Instant.parse("2027-01-24T11:30:00Z")
    val venue = Venue(VenueId("preview-venue"), "iHub Nairobi, Senteu Plaza", "", null, null, null)
    val members = listOf("Amani Kimani", "Faith Jeptoo", "Mwangi Waweru").map { MemberSummary(MemberId(it), it, "", null, emptyList()) }
    val meetup =
        previewEvent(meetupStart).copy(
            id = EventId("preview-meetup-today"),
            location = EventLocation.InPerson(venue),
            attendees = CappedList(members, 45),
            sessionCount = 4,
        )
    val workshop = previewEvent(workshopStart).copy(id = EventId("preview-workshop-today"), title = "Compose Workshop", location = EventLocation.InPerson(venue))
    return previewState().copy(
        selectedDate = LocalDate(2027, 1, 24),
        now = Instant.parse("2027-01-24T01:00:00Z"),
        windowEvents = listOf(meetup, workshop),
        workshopEventIds = setOf(workshop.id),
        rsvpedEventIds = setOf(meetup.id),
    )
}

private fun cancelledPreviewState(): EventsUiState {
    val cancelled = previewEvent(Instant.parse("2027-01-26T06:30:00Z")).copy(id = EventId("preview-cancelled"), title = "Compose Workshop", status = EventStatus.Cancelled)
    val scheduled = previewEvent(Instant.parse("2027-01-27T06:30:00Z")).copy(id = EventId("preview-scheduled"))
    return previewState().copy(
        selectedDate = LocalDate(2027, 1, 26),
        windowEvents = listOf(cancelled, scheduled),
        workshopEventIds = emptySet(),
        rsvpedEventIds = setOf(cancelled.id),
    )
}

private fun previewState() = EventsUiState(selectedDate = LocalDate(2027, 1, 24), now = Instant.parse("2027-01-01T08:00:00Z"), windowEvents = listOf(previewEvent()), workshopEventIds = setOf(previewEvent().id), homeChapterLoading = false)

private fun previewEvent(startsAt: Instant = Instant.parse("2027-01-24T06:30:00Z")) = Event(EventId("preview-event"), ChapterId("nairobi"), "January Android254 & Kotlin Meetup", "", startsAt, startsAt + Duration.parse("90m"), startsAt - Duration.parse("30m"), EventLocation.Online("https://example.org"), null, CappedList(emptyList(), 0), 1, EventStatus.Scheduled, emptyList(), null)

@Android254ScreenPreviews
@Composable
private fun EventsContentPreview(
    @PreviewParameter(EventsPreviewProvider::class) state: EventsUiState,
) {
    ScreenPreviewWrapper { EventsContent(state, {}, {}, {}, {}) }
}

@Android254WidePreviews
@Composable
private fun EventsContentWidePreview(
    @PreviewParameter(EventsPreviewProvider::class) state: EventsUiState,
) {
    ScreenPreviewWrapper { EventsContent(state, {}, {}, {}, {}) }
}
