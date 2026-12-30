package ke.kotlinke.android254.feature.organise.impl.meetup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.platform.image.RemoteImage
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.organise.impl.MeetupStageBadge
import ke.kotlinke.android254.feature.organise.impl.POSTER_RATIO
import ke.kotlinke.android254.feature.organise.impl.loadFailedBody
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.ManageMeetupEvent
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.ManageMeetupUiState
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.MeetupAction
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.MeetupAnnouncement
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.MeetupDetails
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.MeetupOrganiser
import ke.kotlinke.android254.feature.organise.impl.seatsLabel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4

@Composable
internal fun ManageMeetupContent(
    state: ManageMeetupUiState,
    onEvent: (ManageMeetupEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.OrganiseManageTitle), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16),
            verticalArrangement = Arrangement.spacedBy(spacing.space24),
        ) {
            when {
                state.failed -> {
                    StateMessage(
                        type = StateMessageType.Error,
                        title = stringResource(Android254Strings.OrganiseMeetupError),
                        body = loadFailedBody(state.offline),
                        actionLabel = stringResource(Android254Strings.OrganiseTryAgain),
                        onAction = { onEvent(ManageMeetupEvent.RetryClicked) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                state.meetup == null -> {
                    repeat(SKELETON_ROWS) { SkeletonListItem() }
                }

                else -> {
                    MeetupSections(meetup = state.meetup, running = state.running, onEvent = onEvent)
                }
            }
        }
    }
    if (state.confirming != null && state.meetup != null) {
        ConfirmActionDialog(action = state.confirming, title = state.meetup.title, onEvent = onEvent)
    }
}

@Composable
private fun MeetupSections(
    meetup: MeetupDetails,
    running: MeetupAction?,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    if (meetup.posterUrl != null) {
        RemoteImage(
            url = meetup.posterUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO).clip(Android254Theme.shapes.card),
        )
    }
    MeetupHeader(meetup)
    MeetupButtons(canEdit = meetup.canEdit, hasPage = meetup.stage != EventStageDomain.Draft, enabled = running == null, onEvent = onEvent)
    if (meetup.stage == EventStageDomain.Draft) {
        MeetupSection(title = stringResource(Android254Strings.OrganisePublishSection)) {
            QuietText(stringResource(Android254Strings.OrganisePublishNote))
            ActionButton(action = MeetupAction.Publish, running = running, style = ButtonStyle.Filled, onEvent = onEvent)
        }
    }
    if (meetup.stage == EventStageDomain.Draft || meetup.stage == EventStageDomain.Upcoming) {
        MeetupSection(title = stringResource(Android254Strings.OrganiseAgenda)) {
            if (meetup.canRun) {
                QuietText(stringResource(Android254Strings.OrganiseAgendaNote))
                Button(
                    text = stringResource(Android254Strings.OrganiseAgendaOpen),
                    onClick = { onEvent(ManageMeetupEvent.AgendaClicked) },
                    style = ButtonStyle.Tonal,
                )
            } else {
                QuietText(stringResource(Android254Strings.OrganiseAgendaNotYours))
            }
        }
    }
    if (meetup.announcement != null) {
        AnnouncementSection(title = meetup.title, venue = meetup.venue, announcement = meetup.announcement, running = running, onEvent = onEvent)
    }
    if (meetup.stage == EventStageDomain.Upcoming) {
        MeetupSection(title = stringResource(Android254Strings.UpdatesTitle)) {
            if (meetup.canRun) {
                QuietText(stringResource(Android254Strings.OrganiseUpdatesNote))
                Button(
                    text = stringResource(Android254Strings.OrganiseUpdatesOpen),
                    onClick = { onEvent(ManageMeetupEvent.UpdatesClicked) },
                    style = ButtonStyle.Tonal,
                )
            } else {
                QuietText(stringResource(Android254Strings.OrganiseUpdatesNotYours))
            }
        }
    }
    if (meetup.stage == EventStageDomain.Past) {
        MeetupSection(title = stringResource(Android254Strings.FeedbackManageTitle)) {
            QuietText(stringResource(Android254Strings.FeedbackManageNote))
            Button(
                text = stringResource(Android254Strings.FeedbackSee),
                onClick = { onEvent(ManageMeetupEvent.FeedbackClicked) },
                style = ButtonStyle.Tonal,
            )
        }
    }
    MeetupSection(title = stringResource(Android254Strings.OrganiseAbout)) {
        Text(meetup.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
    TopicsSection(meetup.topics)
    OrganisersSection(meetup.organisers)
    if (meetup.canCancel || meetup.canRemove) {
        MeetupSection(title = stringResource(Android254Strings.OrganiseNotHappening)) {
            QuietText(
                when (meetup.canRemove) {
                    true -> stringResource(Android254Strings.OrganiseCanRemove)
                    false -> stringResource(Android254Strings.OrganiseOnlyCancel)
                },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
                verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            ) {
                if (meetup.canCancel) {
                    ActionButton(action = MeetupAction.Cancel, running = running, style = ButtonStyle.Outlined, onEvent = onEvent)
                }
                if (meetup.canRemove) {
                    ActionButton(action = MeetupAction.Remove, running = running, style = ButtonStyle.Outlined, onEvent = onEvent)
                }
            }
        }
    }
}

@Composable
private fun MeetupHeader(meetup: MeetupDetails) {
    val spacing = Android254Theme.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
        MeetupStageBadge(meetup.stage)
        Text(
            text = meetup.title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        MeetupFact(icon = Android254Icons.Event, text = meetup.date, note = meetup.time)
        MeetupFact(
            icon =
                when (meetup.venue) {
                    null -> Android254Icons.Link
                    else -> Android254Icons.LocationOn
                },
            text = meetup.venue ?: stringResource(Android254Strings.OrganiseOnline),
        )
        if (meetup.stage != EventStageDomain.Draft) {
            MeetupFact(icon = Android254Icons.Groups, text = seatsLabel(meetup.goingCount, meetup.capacity))
        }
    }
}

@Composable
private fun MeetupFact(
    icon: DrawableResource,
    text: String,
    note: String? = null,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(Android254Theme.sizes.iconMd),
            tint = MaterialTheme.colorScheme.primary,
        )
        Column {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            note?.let { QuietText(it) }
        }
    }
}

@Composable
private fun MeetupButtons(
    canEdit: Boolean,
    hasPage: Boolean,
    enabled: Boolean,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
    ) {
        if (canEdit) {
            Button(
                text = stringResource(Android254Strings.OrganiseEdit),
                onClick = { onEvent(ManageMeetupEvent.EditClicked) },
                style = ButtonStyle.Tonal,
                enabled = enabled,
            )
        }
        Button(
            text = stringResource(Android254Strings.OrganiseCopy),
            onClick = { onEvent(ManageMeetupEvent.CopyClicked) },
            style = ButtonStyle.Outlined,
            enabled = enabled,
        )
        if (hasPage) {
            Button(
                text = stringResource(Android254Strings.OrganiseViewPage),
                onClick = { onEvent(ManageMeetupEvent.ViewPageClicked) },
                style = ButtonStyle.Text,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun AnnouncementSection(
    title: String,
    venue: String?,
    announcement: MeetupAnnouncement,
    running: MeetupAction?,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    MeetupSection(
        title = stringResource(Android254Strings.OrganiseAnnouncement),
        overline = stringResource(Android254Strings.OrganiseAnnouncementSent).takeIf { announcement.sent },
    ) {
        if (announcement.canSend) {
            QuietText(stringResource(Android254Strings.OrganiseAnnouncementNotSent))
        }
        InlineNote(
            title = title,
            text =
                when (venue) {
                    null -> stringResource(Android254Strings.OrganiseAnnouncementOnline, announcement.day, announcement.time)
                    else -> stringResource(Android254Strings.OrganiseAnnouncementAtVenue, announcement.day, announcement.time, venue)
                },
            icon = Android254Icons.Notifications,
        )
        if (announcement.canSend) {
            ActionButton(action = MeetupAction.Announce, running = running, style = ButtonStyle.Filled, onEvent = onEvent)
        }
    }
}

@Composable
private fun TopicsSection(topics: List<String>) {
    MeetupSection(title = stringResource(Android254Strings.OrganiseTopics)) {
        if (topics.isEmpty()) {
            QuietText(stringResource(Android254Strings.OrganiseTopicsEmpty))
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
                verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
            ) {
                topics.forEach { StatusBadge(label = it) }
            }
        }
    }
}

@Composable
private fun OrganisersSection(organisers: List<MeetupOrganiser>) {
    MeetupSection(title = stringResource(Android254Strings.OrganiseOrganisers)) {
        organisers.forEach { organiser ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(name = organiser.name, size = AvatarSize.SM, model = organiser.avatarUrl)
                Text(organiser.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun MeetupSection(
    title: String,
    overline: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = title, overline = overline)
        content()
    }
}

@Composable
private fun QuietText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ActionButton(
    action: MeetupAction,
    running: MeetupAction?,
    style: ButtonStyle,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    val (label, runningLabel) =
        when (action) {
            MeetupAction.Publish -> Android254Strings.OrganisePublish to Android254Strings.OrganisePublishing
            MeetupAction.Announce -> Android254Strings.OrganiseAnnounce to Android254Strings.OrganiseAnnouncing
            MeetupAction.Cancel -> Android254Strings.OrganiseCancel to Android254Strings.OrganiseCancelling
            MeetupAction.Remove -> Android254Strings.OrganiseRemove to Android254Strings.OrganiseRemoving
        }
    Button(
        text = stringResource(runningLabel.takeIf { running == action } ?: label),
        onClick = { onEvent(ManageMeetupEvent.ActionClicked(action)) },
        style = style,
        enabled = running == null,
    )
}

@Composable
private fun ConfirmActionDialog(
    action: MeetupAction,
    title: String,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    val destructive = action == MeetupAction.Cancel || action == MeetupAction.Remove
    ConfirmDialog(
        title =
            when (action) {
                MeetupAction.Publish -> stringResource(Android254Strings.OrganisePublishConfirmTitle)
                MeetupAction.Announce -> stringResource(Android254Strings.OrganiseAnnounceConfirmTitle)
                MeetupAction.Cancel -> stringResource(Android254Strings.OrganiseCancelConfirmTitle)
                MeetupAction.Remove -> stringResource(Android254Strings.OrganiseRemoveConfirmTitle)
            },
        body =
            when (action) {
                MeetupAction.Publish -> stringResource(Android254Strings.OrganisePublishConfirmBody)
                MeetupAction.Announce -> stringResource(Android254Strings.OrganiseAnnounceConfirmBody)
                MeetupAction.Cancel -> stringResource(Android254Strings.OrganiseCancelConfirmBody)
                MeetupAction.Remove -> stringResource(Android254Strings.OrganiseRemoveConfirmBody, title)
            },
        confirmLabel =
            when (action) {
                MeetupAction.Publish -> stringResource(Android254Strings.OrganisePublish)
                MeetupAction.Announce -> stringResource(Android254Strings.OrganiseAnnounceConfirm)
                MeetupAction.Cancel -> stringResource(Android254Strings.OrganiseCancel)
                MeetupAction.Remove -> stringResource(Android254Strings.OrganiseRemove)
            },
        dismissLabel =
            when (destructive) {
                true -> stringResource(Android254Strings.OrganiseKeep)
                false -> stringResource(Android254Strings.OrganiseNotNow)
            },
        onConfirm = { onEvent(ManageMeetupEvent.ActionConfirmed) },
        onDismiss = { onEvent(ManageMeetupEvent.ActionDismissed) },
        destructive = destructive,
    )
}

private val previewMeetup =
    MeetupDetails(
        title = "Nairobi meetup: January 2027",
        description = "The monthly Nairobi meetup. Talks, a panel on shared Kotlin code, and time to talk over tea.",
        stage = EventStageDomain.Upcoming,
        date = "Sat 23 Jan 2027",
        time = "9:00 AM – 12:00 PM EAT",
        venue = "Westlands Tech Hub",
        goingCount = 90,
        capacity = 100,
        posterUrl = null,
        topics = listOf("Jetpack Compose", "Kotlin Multiplatform"),
        organisers = listOf(MeetupOrganiser("Njeri Mwangi", null), MeetupOrganiser("Brian Otieno", null)),
        announcement = MeetupAnnouncement(sent = false, canSend = true, day = "Sat 23 Jan", time = "9:00 AM"),
        canEdit = true,
        canCancel = true,
        canRemove = false,
    )

private class ManageMeetupPreviewProvider : PreviewParameterProvider<ManageMeetupUiState> {
    override val values =
        sequenceOf(
            ManageMeetupUiState(loading = false, meetup = previewMeetup),
            ManageMeetupUiState(
                loading = false,
                meetup = previewMeetup.copy(announcement = previewMeetup.announcement?.copy(sent = true, canSend = false), canRun = false),
                running = MeetupAction.Cancel,
            ),
            ManageMeetupUiState(
                loading = false,
                meetup =
                    previewMeetup.copy(
                        stage = EventStageDomain.Draft,
                        venue = null,
                        goingCount = 0,
                        topics = emptyList(),
                        announcement = null,
                        canCancel = false,
                        canRemove = true,
                    ),
            ),
            ManageMeetupUiState(
                loading = false,
                meetup = previewMeetup.copy(stage = EventStageDomain.Past, announcement = null, canEdit = false, canCancel = false),
            ),
            ManageMeetupUiState(),
            ManageMeetupUiState(loading = false, failed = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun ManageMeetupContentPreview(
    @PreviewParameter(ManageMeetupPreviewProvider::class) state: ManageMeetupUiState,
) {
    ScreenPreviewWrapper {
        ManageMeetupContent(state = state, onEvent = {}, onBack = {})
    }
}
