package ke.kotlinke.android254.feature.organise.impl.mymeetups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.EventCardCompact
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.MeetupStageBadge
import ke.kotlinke.android254.feature.organise.impl.loadFailedBody
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MeetupRow
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MyMeetupsEvent
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MyMeetupsUiState
import ke.kotlinke.android254.feature.organise.impl.seatsLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4

@Composable
internal fun MyMeetupsContent(
    state: MyMeetupsUiState,
    onEvent: (MyMeetupsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.OrganiseTitle), onBack = onBack) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space8),
            verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
        ) {
            when {
                state.loading -> {
                    items(count = SKELETON_ROWS, key = { "skeleton-$it" }) { SkeletonListItem() }
                }

                state.failed -> {
                    item(key = "error") {
                        StateMessage(
                            type = StateMessageType.Error,
                            title = stringResource(Android254Strings.OrganiseErrorTitle),
                            body = loadFailedBody(state.offline),
                            actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                            onAction = { onEvent(MyMeetupsEvent.RetryClicked) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> {
                    meetups(state, onEvent)
                }
            }
        }
    }
}

private fun LazyListScope.meetups(
    state: MyMeetupsUiState,
    onEvent: (MyMeetupsEvent) -> Unit,
) {
    item(key = "new") {
        Button(
            text = stringResource(Android254Strings.OrganiseNew),
            onClick = { onEvent(MyMeetupsEvent.NewClicked) },
            leadingIcon = Android254Icons.Add,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (state.drafts.isNotEmpty()) {
        item(key = "drafts") {
            MeetupsHeader(
                title = stringResource(Android254Strings.OrganiseDrafts),
                overline = stringResource(Android254Strings.OrganiseDraftsNote),
            )
        }
        rows(state.drafts, onEvent)
    }
    item(key = "upcoming") { MeetupsHeader(title = stringResource(Android254Strings.OrganiseUpcoming)) }
    if (state.upcoming.isEmpty()) {
        item(key = "upcoming-empty") {
            Text(
                text = stringResource(Android254Strings.OrganiseUpcomingEmpty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    rows(state.upcoming, onEvent)
    if (state.earlier.isNotEmpty()) {
        item(key = "earlier") { MeetupsHeader(title = stringResource(Android254Strings.OrganiseEarlier)) }
        rows(state.earlier, onEvent)
    }
    if (state.hasCalendar) {
        item(key = "calendar") {
            InlineNote(
                title = stringResource(Android254Strings.OrganiseCalendarTitle),
                text = stringResource(Android254Strings.OrganiseCalendarBody),
                icon = Android254Icons.CalendarMonth,
                actionLabel = stringResource(Android254Strings.OrganiseCalendarCopy),
                onAction = { onEvent(MyMeetupsEvent.CopyCalendarClicked) },
                modifier = Modifier.padding(top = Android254Theme.spacing.space16),
            )
        }
    }
}

@Composable
private fun MeetupsHeader(
    title: String,
    overline: String? = null,
) {
    SectionHeader(
        title = title,
        overline = overline,
        modifier = Modifier.padding(top = Android254Theme.spacing.space16),
    )
}

private fun LazyListScope.rows(
    meetups: List<MeetupRow>,
    onEvent: (MyMeetupsEvent) -> Unit,
) {
    items(meetups, key = { it.id }) { meetup ->
        MeetupListItem(meetup = meetup, onClick = { onEvent(MyMeetupsEvent.MeetupClicked(meetup.id)) })
    }
}

@Composable
private fun MeetupListItem(
    meetup: MeetupRow,
    onClick: () -> Unit,
) {
    val venue = meetup.venue ?: stringResource(Android254Strings.OrganiseOnline)
    val attendance =
        when (meetup.stage) {
            EventStageDomain.Upcoming -> seatsLabel(meetup.goingCount, meetup.capacity)
            EventStageDomain.Past -> pluralStringResource(Android254Strings.OrganiseRsvpd, meetup.goingCount, meetup.goingCount)
            EventStageDomain.Draft, EventStageDomain.Cancelled -> null
        }
    EventCardCompact(
        month = meetup.month,
        day = meetup.day,
        title = meetup.title,
        metaLine = "${meetup.timeOrYear} · $venue",
        spotsBadge = attendance?.let { { AttendanceLine(it) } },
        rsvpBadge =
            when {
                meetup.stage == EventStageDomain.Past || meetup.stage == EventStageDomain.Cancelled -> {
                    { MeetupStageBadge(meetup.stage) }
                }

                meetup.stage == EventStageDomain.Upcoming && !meetup.announced -> {
                    {
                        StatusBadge(
                            label = stringResource(Android254Strings.OrganiseNotAnnounced),
                            tone = StatusBadgeTone.Primary,
                            maxLines = 2,
                        )
                    }
                }

                else -> {
                    null
                }
            },
        onClick = onClick,
    )
}

@Composable
private fun AttendanceLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val previewUpcoming =
    MeetupRow(
        id = "january",
        title = "Nairobi meetup: January 2027",
        month = "JAN",
        day = "23",
        timeOrYear = "9:00 AM",
        venue = "Westlands Tech Hub",
        stage = EventStageDomain.Upcoming,
        announced = false,
        goingCount = 90,
        capacity = 100,
    )

private val previewState =
    MyMeetupsUiState(
        loading = false,
        drafts =
            listOf(
                previewUpcoming.copy(
                    id = "march",
                    title = "Nairobi meetup: March 2027",
                    month = "MAR",
                    day = "20",
                    stage = EventStageDomain.Draft,
                    goingCount = 0,
                ),
            ),
        upcoming = listOf(previewUpcoming, previewUpcoming.copy(id = "clinic", title = "Compose testing clinic", venue = null, announced = true, capacity = null)),
        earlier =
            listOf(
                previewUpcoming.copy(
                    id = "february",
                    title = "Nairobi meetup: February 2027",
                    month = "FEB",
                    day = "20",
                    timeOrYear = "2027",
                    stage = EventStageDomain.Cancelled,
                    goingCount = 0,
                ),
                previewUpcoming.copy(
                    id = "november",
                    title = "Nairobi meetup: November 2026",
                    month = "NOV",
                    day = "21",
                    timeOrYear = "2026",
                    stage = EventStageDomain.Past,
                    goingCount = 80,
                ),
            ),
        hasCalendar = true,
    )

private class MyMeetupsPreviewProvider : PreviewParameterProvider<MyMeetupsUiState> {
    override val values =
        sequenceOf(
            previewState,
            MyMeetupsUiState(loading = false, hasCalendar = true),
            MyMeetupsUiState(),
            MyMeetupsUiState(loading = false, failed = true),
            MyMeetupsUiState(loading = false, failed = true, offline = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun MyMeetupsContentPreview(
    @PreviewParameter(MyMeetupsPreviewProvider::class) state: MyMeetupsUiState,
) {
    ScreenPreviewWrapper {
        MyMeetupsContent(state = state, onEvent = {}, onBack = {})
    }
}
