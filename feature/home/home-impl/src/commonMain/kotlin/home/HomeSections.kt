package ke.kotlinke.android254.feature.home.impl.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.attendance.RsvpStatus
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.EventCardFeatured
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.ShortcutTile
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeGreeting
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeMeetup
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeSession
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.HomeTopic
import ke.kotlinke.android254.feature.home.impl.home.viewmodel.TimeOfDay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun HomeHeaderSection(
    chapterName: String?,
    greeting: HomeGreeting,
    onChapterSwitcherClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        if (chapterName != null) {
            ChapterSwitcher(chapterName = chapterName, onClick = onChapterSwitcherClick)
        }
        Text(
            text = greetingText(greeting),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (greeting.newMember) {
            Text(
                text = stringResource(Android254Strings.HomeGreetingNewBody),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Android254Theme.spacing.space4),
            )
        }
    }
}

@Composable
private fun ChapterSwitcher(
    chapterName: String,
    onClick: () -> Unit,
) {
    val overline = stringResource(Android254Strings.HomeChapterOverline, chapterName)
    val description = stringResource(Android254Strings.HomeChapterSwitcherDescription)
    Row(
        modifier =
            Modifier
                .defaultMinSize(minHeight = Android254Theme.sizes.touchMin)
                .clip(Android254Theme.shapes.pill)
                .clickable(role = Role.Button, onClick = onClick)
                .clearAndSetSemantics {
                    contentDescription = "$description, $overline"
                    role = Role.Button
                },
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = overline.uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            painter = painterResource(Android254Icons.ExpandMore),
            contentDescription = null,
            modifier = Modifier.size(Android254Theme.sizes.iconSm),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun greetingText(greeting: HomeGreeting): String {
    val name = greeting.firstName
    if (greeting.newMember && name != null) {
        return stringResource(Android254Strings.HomeGreetingNew, name)
    }
    return when (greeting.timeOfDay) {
        TimeOfDay.Morning -> name?.let { stringResource(Android254Strings.HomeGreetingMorningNamed, it) } ?: stringResource(Android254Strings.HomeGreetingMorning)
        TimeOfDay.Afternoon -> name?.let { stringResource(Android254Strings.HomeGreetingAfternoonNamed, it) } ?: stringResource(Android254Strings.HomeGreetingAfternoon)
        TimeOfDay.Evening -> name?.let { stringResource(Android254Strings.HomeGreetingEveningNamed, it) } ?: stringResource(Android254Strings.HomeGreetingEvening)
    }
}

@Composable
internal fun NextMeetupSection(
    meetup: HomeMeetup,
    onMeetupClick: () -> Unit,
    onAllEventsClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOrganiser: Boolean = false,
    roleKnown: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.HomeNextMeetup),
            actionLabel = stringResource(Android254Strings.HomeAllEvents),
            onAction = onAllEventsClick,
        )
        val place = meetup.venueName ?: stringResource(Android254Strings.HomeMeetupOnline)
        EventCardFeatured(
            overline = stringResource(Android254Strings.HomeMeetupOverline, meetupDateLabel(meetup.startsAt)).uppercase(),
            title = meetup.title,
            venueLine = stringResource(Android254Strings.HomeMeetupVenue, place, meetupTimeLabel(meetup.startsAt)),
            rsvpBadge = meetupBadge(meetup.rsvp, isOrganiser, roleKnown),
            attendees = meetup.attendeeNames,
            extraAttendees = meetup.extraAttendees,
            sessionsLabel = pluralStringResource(Android254Strings.HomeMeetupSessions, meetup.sessionCount, meetup.sessionCount).uppercase(),
            actionLabel = stringResource(Android254Strings.HomeMeetupAction),
            onAction = onMeetupClick,
            onClick = onMeetupClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun meetupBadge(
    rsvp: RsvpStatus,
    isOrganiser: Boolean,
    roleKnown: Boolean,
): (@Composable () -> Unit)? =
    if (!roleKnown) {
        null
    } else if (isOrganiser) {
        { StatusBadge(stringResource(Android254Strings.EventOrganising), tone = StatusBadgeTone.Success, showIcon = true) }
    } else {
        rsvpBadge(rsvp)
    }

private fun rsvpBadge(rsvp: RsvpStatus): (@Composable () -> Unit)? =
    when (rsvp) {
        RsvpStatus.Going -> {
            { StatusBadge(stringResource(Android254Strings.HomeMeetupRsvpGoing), tone = StatusBadgeTone.Success, showIcon = true) }
        }

        is RsvpStatus.Waitlisted -> {
            { StatusBadge(stringResource(Android254Strings.HomeMeetupRsvpWaitlisted, rsvp.position), tone = StatusBadgeTone.Warning, showIcon = true) }
        }

        RsvpStatus.NotResponded, RsvpStatus.Cancelled -> {
            null
        }
    }

@Composable
internal fun OpeningSessionSection(
    session: HomeSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.HomeOpeningSession))
        Android254Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                Text(
                    text = sessionTimeLabel(session.startsAt, session.endsAt),
                    style = Android254Theme.monoTypography.meta,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                session.speakerName?.let { name ->
                    Text(
                        text = listOfNotNull(name, session.speakerHeadline).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShortcutsSection(
    openRoles: Int?,
    callForSpeakersClosesAt: Instant?,
    columns: Int,
    onJobsClick: () -> Unit,
    onPeopleClick: () -> Unit,
    onQuickConnectClick: () -> Unit,
    onSubmitTalkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tiles: List<@Composable (Modifier) -> Unit> =
        listOf(
            { tileModifier ->
                ShortcutTile(
                    label = stringResource(Android254Strings.JobsLabel),
                    icon = Android254Icons.Work,
                    meta = openRoles?.let { pluralStringResource(Android254Strings.HomeJobsMeta, it, it) },
                    onClick = onJobsClick,
                    modifier = tileModifier,
                )
            },
            { tileModifier ->
                ShortcutTile(
                    label = stringResource(Android254Strings.PeopleLabel),
                    icon = Android254Icons.Groups,
                    onClick = onPeopleClick,
                    modifier = tileModifier,
                )
            },
            { tileModifier ->
                ShortcutTile(
                    label = stringResource(Android254Strings.HomeQuickConnect),
                    icon = Android254Icons.QrCodeScanner,
                    meta = stringResource(Android254Strings.HomeQuickConnectMeta),
                    onClick = onQuickConnectClick,
                    modifier = tileModifier,
                )
            },
            { tileModifier ->
                ShortcutTile(
                    label = stringResource(Android254Strings.TalksSubmitTitle),
                    icon = Android254Icons.Mic,
                    meta = callForSpeakersClosesAt?.let { stringResource(Android254Strings.HomeSubmitTalkMeta, shortDateLabel(it)) },
                    onClick = onSubmitTalkClick,
                    modifier = tileModifier,
                )
            },
        )
    val gap = Android254Theme.spacing.space8
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        tiles.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { tile -> tile(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrendingTopicsSection(
    topics: List<HomeTopic>,
    modifier: Modifier = Modifier,
) {
    val gap = Android254Theme.spacing.space8
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        SectionHeader(title = stringResource(Android254Strings.HomeTrendingTopics))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
            topics.forEach { topic ->
                Chip(
                    label = topic.name,
                    onClick = {},
                    style = ChipStyle.Topic,
                    count = topic.count.toString(),
                )
            }
        }
    }
}

private class HomeMeetupPreviewProvider : PreviewParameterProvider<HomeMeetup> {
    override val values: Sequence<HomeMeetup> =
        sequenceOf(
            HomePreviewData.meetup,
            HomePreviewData.meetup.copy(rsvp = RsvpStatus.Waitlisted(position = 3), venueName = null),
            HomePreviewData.meetup.copy(rsvp = RsvpStatus.NotResponded, attendeeNames = emptyList(), extraAttendees = 0),
        )
}

@Android254ComponentPreviews
@Composable
private fun HomeHeaderSectionPreview() {
    ComponentPreviewWrapper {
        HomeHeaderSection(
            chapterName = "Nairobi",
            greeting = HomeGreeting(TimeOfDay.Morning, "Zawadi"),
            onChapterSwitcherClick = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun NextMeetupSectionPreview(
    @PreviewParameter(HomeMeetupPreviewProvider::class) meetup: HomeMeetup,
) {
    ComponentPreviewWrapper {
        NextMeetupSection(meetup = meetup, onMeetupClick = {}, onAllEventsClick = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun OpeningSessionSectionPreview() {
    ComponentPreviewWrapper {
        OpeningSessionSection(session = HomePreviewData.session, onClick = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun ShortcutsSectionPreview() {
    ComponentPreviewWrapper {
        ShortcutsSection(
            openRoles = 48,
            callForSpeakersClosesAt = HomePreviewData.callClosesAt,
            columns = 2,
            onJobsClick = {},
            onPeopleClick = {},
            onQuickConnectClick = {},
            onSubmitTalkClick = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun TrendingTopicsSectionPreview() {
    ComponentPreviewWrapper {
        TrendingTopicsSection(topics = HomePreviewData.topics)
    }
}
