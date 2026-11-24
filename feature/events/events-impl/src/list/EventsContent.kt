package ke.kotlinke.android254.feature.events.impl.list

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.common.CappedList
import ke.kotlinke.android254.core.domain.events.Event
import ke.kotlinke.android254.core.domain.events.EventLocation
import ke.kotlinke.android254.core.domain.events.EventStatus
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.time.toEatDate
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.AppLogo
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.EventCardCompact
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.InlineNote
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
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.events.impl.calendar.EventsCalendarMode
import ke.kotlinke.android254.feature.events.impl.calendar.EventsTimeFilter
import ke.kotlinke.android254.feature.events.impl.calendar.startOfSundayWeek
import ke.kotlinke.android254.feature.events.impl.calendar.visibleCalendarDates
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsEvent
import ke.kotlinke.android254.feature.events.impl.list.viewmodel.EventsUiState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EventsContent(
    state: EventsUiState,
    onEvent: (EventsEvent) -> Unit,
    onRetry: () -> Unit,
    onOpenEvent: (Event) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wideLayout = rememberWideLayout()
    val sideMargin = wideLayout.sideMargin()
    Android254Scaffold(modifier = modifier) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = sideMargin)) {
            EventsHeader(onOpenMenu, onOpenNotifications)
            Filters(state, onEvent)
            CalendarPanel(state, onEvent)
            if (state.isError) {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    SelectedDayHeading(state.selectedDate)
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.EventsErrorTitle),
                            body = stringResource(Android254Strings.EventsErrorBody),
                            actionLabel = stringResource(Android254Strings.EventsTryAgain),
                            onAction = onRetry,
                        )
                    }
                }
            } else {
                if (state.isOffline) {
                    InlineNote(
                        text = stringResource(Android254Strings.EventsOfflineNote),
                        actionLabel = stringResource(Android254Strings.EventsTryAgain),
                        onAction = onRetry,
                    )
                }
                if (state.isLoading || (state.events.isEmpty() && !state.rangeCovered)) {
                    Column(Modifier.weight(1f)) {
                        SelectedDayHeading(state.selectedDate)
                        EventSkeletons(Modifier.weight(1f))
                    }
                } else {
                    SelectedDayList(state, onOpenEvent, onEvent, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun EventsHeader(
    onOpenMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = Android254Theme.spacing.space12), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.inlineGap)) {
        IconButton(Android254Icons.Menu, contentDescription = "Open menu", onClick = onOpenMenu)
        AppLogo()
        Text(stringResource(Android254Strings.EventsTitle), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        IconButton(Android254Icons.Notifications, contentDescription = stringResource(Android254Strings.EventsNotifications), onClick = onOpenNotifications)
    }
}

@Composable
private fun Filters(
    state: EventsUiState,
    onEvent: (EventsEvent) -> Unit,
) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Chip(stringResource(Android254Strings.EventsMyChapter), onClick = {}, style = ChipStyle.Assist, leadingIcon = Android254Icons.Groups, enabled = false)
        Chip(stringResource(Android254Strings.EventsUpcoming), onClick = { onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Upcoming)) }, style = ChipStyle.Filter, selected = state.timeFilter == EventsTimeFilter.Upcoming, animateSelection = false)
        Chip(stringResource(Android254Strings.EventsPast), onClick = { onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Past)) }, style = ChipStyle.Filter, selected = state.timeFilter == EventsTimeFilter.Past, animateSelection = false)
    }
}

@Composable
private fun CalendarPanel(
    state: EventsUiState,
    onEvent: (EventsEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    Column(Modifier.fillMaxWidth().padding(vertical = spacing.space12), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButtonLabel(Android254Icons.ChevronLeft, stringResource(Android254Strings.EventsPrevious), { onEvent(EventsEvent.Previous) })
            Text(
                if (state.calendarMode == EventsCalendarMode.Week) {
                    weekLabel(state.selectedDate)
                } else {
                    monthTitle(state)
                },
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButtonLabel(Android254Icons.ChevronRight, stringResource(Android254Strings.EventsNext), { onEvent(EventsEvent.Next) })
            val currentMode =
                stringResource(
                    if (state.calendarMode == EventsCalendarMode.Week) {
                        Android254Strings.EventsWeek
                    } else {
                        Android254Strings.EventsMonth
                    },
                )
            TextButton(
                onClick = {
                    onEvent(
                        EventsEvent.SetCalendarMode(
                            if (state.calendarMode == EventsCalendarMode.Week) {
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
                        if (state.calendarMode == EventsCalendarMode.Week) {
                            Android254Strings.EventsMonth
                        } else {
                            Android254Strings.EventsWeek
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(
                    painterResource(
                        if (state.calendarMode == EventsCalendarMode.Week) {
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
        if (state.calendarMode == EventsCalendarMode.Week || state.calendarMode == EventsCalendarMode.Month) {
            CalendarGrid(state, onEvent)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space16), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(color = MaterialTheme.colorScheme.primary, label = stringResource(Android254Strings.EventsMeetupLegend), square = false)
            LegendDot(color = Android254Theme.extendedColors.success, label = stringResource(Android254Strings.EventsWorkshopLegend), square = true)
        }
    }
}

@Composable
private fun CalendarGrid(
    state: EventsUiState,
    onEvent: (EventsEvent) -> Unit,
) {
    val dates = visibleCalendarDates(state.selectedDate, state.calendarMode)
    val today = state.now.toEatDate()
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
        Row(Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = Android254Theme.monoTypography.meta, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        dates.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    val count = state.events.count { it.startsAt.toEatDate() == date }
                    val isSelected = state.selectedDate == date
                    val isToday = date == today
                    Column(
                        Modifier.weight(1f).padding(vertical = Android254Theme.spacing.space2),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(Android254Theme.sizes.touchMin)
                                .clip(CircleShape)
                                .semantics {
                                    val todayDescription =
                                        if (isToday) {
                                            ", today"
                                        } else {
                                            ""
                                        }
                                    val selectedDescription =
                                        if (isSelected) {
                                            ", selected"
                                        } else {
                                            ""
                                        }
                                    contentDescription =
                                        if (state.rangeCovered) {
                                            "$date$todayDescription, $count events$selectedDescription"
                                        } else {
                                            "$date$todayDescription$selectedDescription"
                                        }
                                    stateDescription =
                                        when {
                                            isToday && isSelected -> "Today, selected"
                                            isToday -> "Today"
                                            isSelected -> "Selected"
                                            else -> "Not selected"
                                        }
                                }.selectable(selected = isSelected, role = Role.RadioButton) { onEvent(EventsEvent.SelectDate(date)) },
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
                                Text(
                                    date.day.toString(),
                                    color =
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.onSecondaryContainer
                                            date.month != state.selectedDate.month || date.year != state.selectedDate.year -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space2), modifier = Modifier.padding(top = Android254Theme.spacing.space2)) {
                            if (count > 0) {
                                Box(Modifier.size(Android254Theme.sizes.badgeDot).background(MaterialTheme.colorScheme.primary, CircleShape))
                            }
                            if (state.events.any { it.startsAt.toEatDate() == date && it.id in state.workshopEventIds }) {
                                Box(Modifier.size(Android254Theme.sizes.badgeDot).background(Android254Theme.extendedColors.success, MaterialTheme.shapes.extraSmall))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconButtonLabel(
    icon: org.jetbrains.compose.resources.DrawableResource,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(icon = icon, contentDescription = description, onClick = onClick)
}

@Composable
private fun LegendDot(
    color: androidx.compose.ui.graphics.Color,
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
    state: EventsUiState,
    onOpenEvent: (Event) -> Unit,
    onEvent: (EventsEvent) -> Unit,
    modifier: Modifier,
) {
    val date = state.selectedDate
    val dateEvents = state.selectedEvents
    val listScrollState = remember(date, state.timeFilter) { androidx.compose.foundation.ScrollState(0) }
    Column(modifier.fillMaxWidth().verticalScroll(listScrollState).padding(vertical = Android254Theme.spacing.space8), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Text(
            (
                if (dateEvents.isEmpty()) {
                    stringResource(Android254Strings.EventsNoEvents)
                } else {
                    stringResource(Android254Strings.EventsCount, dateEvents.size)
                }
            ).uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(dayHeading(date), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        when {
            state.isEmptyDay -> {
                val nextDate =
                    state.events
                        .map { it.startsAt.toEatDate() }
                        .filter { it > date }
                        .minOrNull()
                val suffix = nextDate?.let { " ${stringResource(Android254Strings.EventsEmptyNext, dayHeading(it))}" } ?: ""
                StateMessage(type = StateMessageType.Empty, title = stringResource(Android254Strings.EventsEmptyTitle), body = stringResource(Android254Strings.EventsEmptyBody, suffix), actionLabel = stringResource(Android254Strings.EventsShowUpcoming), onAction = { onEvent(EventsEvent.SetTimeFilter(EventsTimeFilter.Upcoming)) })
            }

            else -> {
                dateEvents.forEach { event ->
                    val eventDate = event.startsAt.toEatDate()
                    val localTime = event.startsAt.toLocalDateTime(TimeZone.of("Africa/Nairobi")).time
                    val hour =
                        (localTime.hour % 12).let {
                            if (it == 0) {
                                12
                            } else {
                                it
                            }
                        }
                    val time =
                        "$hour:${localTime.minute.toString().padStart(2, '0')} ${if (localTime.hour < 12) {
                            "AM"
                        } else {
                            "PM"
                        }} EAT"
                    EventCardCompact(
                        month = eventDate.month.name.take(3),
                        day = eventDate.day.toString(),
                        title = event.title,
                        metaLine = event.locationLabel() + " · " + time,
                        rsvpBadge =
                            if (event.id in state.rsvpedEventIds) {
                                { StatusBadge("You're RSVP'd", tone = StatusBadgeTone.Success, showIcon = true) }
                            } else {
                                null
                            },
                        onClick = { onOpenEvent(event) },
                    )
                }
            }
        }
        if (state.appendLoading && !state.rangeCovered) {
            repeat(2) { SkeletonListItem() }
        }
    }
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

private fun monthTitle(state: EventsUiState) = "${state.selectedDate.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${state.selectedDate.year}"

private fun weekLabel(date: LocalDate): String {
    val start = date.startOfWeek()
    val end = start.plus(kotlinx.datetime.DatePeriod(days = 6))
    val startMonth =
        start.month.name
            .take(3)
            .lowercase()
            .replaceFirstChar { it.uppercase() }
    val endMonth =
        end.month.name
            .take(3)
            .lowercase()
            .replaceFirstChar { it.uppercase() }
    return if (start.month == end.month) {
        "${start.day} – ${end.day} $endMonth"
    } else {
        "$startMonth ${start.day} – $endMonth ${end.day}"
    }
}

private fun dayHeading(date: LocalDate): String = "${date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }}, ${date.day} ${date.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }}"

private fun Event.locationLabel(): String =
    when (val value = location) {
        is ke.kotlinke.android254.core.domain.events.EventLocation.InPerson -> value.venue.name
        is ke.kotlinke.android254.core.domain.events.EventLocation.Online -> "Online"
    }

private fun LocalDate.startOfWeek() = startOfSundayWeek()

private class EventsPreviewProvider : PreviewParameterProvider<EventsUiState> {
    override val values: Sequence<EventsUiState> =
        sequenceOf(
            previewState(),
            previewState().copy(calendarMode = EventsCalendarMode.Month),
            previewState().copy(events = listOf(previewEvent(kotlin.time.Instant.parse("2027-02-06T06:30:00Z"))), refreshLoading = false, rangeCovered = true),
            previewState().copy(events = emptyList(), refreshLoading = false, refreshError = false, rangeCovered = true, endOfPaginationReached = true),
            previewState().copy(events = emptyList(), refreshLoading = false, refreshError = true),
            previewState().copy(events = emptyList(), refreshLoading = true),
            previewState().copy(events = listOf(previewEvent()), refreshLoading = false, refreshError = true, rangeCovered = true),
        )
}

private fun previewState() = EventsUiState(selectedDate = LocalDate(2027, 1, 24), now = kotlin.time.Instant.parse("2027-01-01T08:00:00Z"), events = listOf(previewEvent()), workshopEventIds = setOf(previewEvent().id), rangeCovered = true, refreshLoading = false, homeChapterLoading = false)

private fun previewEvent(startsAt: kotlin.time.Instant = kotlin.time.Instant.parse("2027-01-24T06:30:00Z")) = Event(EventId("preview-event"), ChapterId("nairobi"), "January Android254 & Kotlin Meetup", "", startsAt, startsAt + kotlin.time.Duration.parse("90m"), startsAt - kotlin.time.Duration.parse("30m"), EventLocation.Online("https://example.org"), null, CappedList(emptyList(), 0), 1, EventStatus.Scheduled, emptyList(), null)

@Android254ScreenPreviews
@Composable
private fun EventsContentPreview(
    @PreviewParameter(EventsPreviewProvider::class) state: EventsUiState,
) {
    ScreenPreviewWrapper { EventsContent(state, {}, {}, {}, {}, {}) }
}

@Android254WidePreviews
@Composable
private fun EventsContentWidePreview(
    @PreviewParameter(EventsPreviewProvider::class) state: EventsUiState,
) {
    ScreenPreviewWrapper { EventsContent(state, {}, {}, {}, {}, {}) }
}
