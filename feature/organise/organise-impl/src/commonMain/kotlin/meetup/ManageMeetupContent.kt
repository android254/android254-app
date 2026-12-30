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
import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.organiser.models.EventStageDomain
import ke.kotlinke.android254.core.platform.image.RemoteImage
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.MenuItem
import ke.kotlinke.android254.core.ui.components.OverflowMenuButton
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
import ke.kotlinke.android254.feature.organise.impl.POSTER_RATIO
import ke.kotlinke.android254.feature.organise.impl.agenda.details
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaItem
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
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.OrganiseManageTitle),
                onBack = onBack,
                actions = { state.meetup?.let { OverflowMenuButton(items = it.menu(onEvent)) } },
            )
        },
        bottomBar = {
            state.meetup?.nextAction?.let { action ->
                BottomActionBar(
                    primaryLabel = action.label(state.running),
                    onPrimary = { onEvent(ManageMeetupEvent.ActionClicked(action)) },
                    primaryEnabled = state.running == null,
                    trailingIcon = null,
                )
            }
        },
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
                    MeetupSections(state = state, meetup = state.meetup, onEvent = onEvent)
                }
            }
        }
    }
    if (state.confirming != null && state.meetup != null) {
        ConfirmActionDialog(action = state.confirming, meetup = state.meetup, onEvent = onEvent)
    }
}

@Composable
private fun MeetupDetails.menu(onEvent: (ManageMeetupEvent) -> Unit): List<MenuItem> =
    listOfNotNull(
        MenuItem(label = stringResource(Android254Strings.OrganiseViewPage), onClick = { onEvent(ManageMeetupEvent.ViewPageClicked) })
            .takeIf { stage != EventStageDomain.Draft },
        MenuItem(label = stringResource(Android254Strings.OrganiseCopy), onClick = { onEvent(ManageMeetupEvent.CopyClicked) }),
    )

@Composable
private fun MeetupSections(
    state: ManageMeetupUiState,
    meetup: MeetupDetails,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    val running = state.running
    if (meetup.posterUrl != null) {
        RemoteImage(
            url = meetup.posterUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(POSTER_RATIO).clip(Android254Theme.shapes.card),
        )
    }
    MeetupHeader(meetup)
    if (meetup.canEdit || meetup.canWriteUpdate) {
        MeetupButtons(meetup = meetup, enabled = running == null, onEvent = onEvent)
    }
    AgendaSection(state = state, meetup = meetup, onEvent = onEvent)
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
        when {
            meetup.stage == EventStageDomain.Draft -> {
                MeetupFact(icon = Android254Icons.Lock, text = stringResource(Android254Strings.OrganisePublishNote))
            }

            meetup.announcement != null -> {
                MeetupFact(
                    icon = Android254Icons.Campaign,
                    text =
                        stringResource(
                            when {
                                meetup.announcement.sent -> Android254Strings.OrganiseAnnouncementSent
                                else -> Android254Strings.OrganiseNotAnnounced
                            },
                        ),
                )
            }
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
    meetup: MeetupDetails,
    enabled: Boolean,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4),
    ) {
        if (meetup.canEdit) {
            Button(
                text = stringResource(Android254Strings.OrganiseEdit),
                onClick = { onEvent(ManageMeetupEvent.EditClicked) },
                style = ButtonStyle.Tonal,
                enabled = enabled,
            )
        }
        if (meetup.canWriteUpdate) {
            Button(
                text = stringResource(Android254Strings.OrganiseUpdatesOpen),
                onClick = { onEvent(ManageMeetupEvent.UpdatesClicked) },
                style = ButtonStyle.Tonal,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun AgendaSection(
    state: ManageMeetupUiState,
    meetup: MeetupDetails,
    onEvent: (ManageMeetupEvent) -> Unit,
) {
    val open = { onEvent(ManageMeetupEvent.AgendaClicked) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(
            title = stringResource(Android254Strings.OrganiseAgenda),
            actionLabel = stringResource(Android254Strings.OrganiseAgendaOpen),
            onAction = open.takeIf { meetup.canChangeAgenda },
        )
        when {
            state.agendaFailed -> {
                QuietText(stringResource(Android254Strings.OrganiseAgendaError))
            }

            state.agenda == null -> {
                SkeletonListItem()
            }

            state.agenda.isEmpty() -> {
                QuietText(stringResource(Android254Strings.OrganiseAgendaEmptyTitle))
            }

            else -> {
                Column { state.agenda.forEach { AgendaPreviewRow(it) } }
            }
        }
        if (!meetup.canRun && (meetup.stage == EventStageDomain.Draft || meetup.stage == EventStageDomain.Upcoming)) {
            QuietText(stringResource(Android254Strings.OrganiseAgendaNotYours))
        }
    }
}

@Composable
private fun AgendaPreviewRow(item: AgendaItem) {
    val live: @Composable () -> Unit = {
        StatusBadge(stringResource(Android254Strings.SessionDetailBadgeLive), tone = StatusBadgeTone.Success, showIcon = true)
    }
    ListItem(headline = item.title, overline = item.time, supporting = item.details(), status = live.takeIf { item.live })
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
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = title)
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
    Button(
        text = action.label(running),
        onClick = { onEvent(ManageMeetupEvent.ActionClicked(action)) },
        style = style,
        enabled = running == null,
    )
}

@Composable
private fun MeetupAction.label(running: MeetupAction?): String {
    val (label, runningLabel) =
        when (this) {
            MeetupAction.Publish -> Android254Strings.OrganisePublish to Android254Strings.OrganisePublishing
            MeetupAction.Announce -> Android254Strings.OrganiseAnnounce to Android254Strings.OrganiseAnnouncing
            MeetupAction.Cancel -> Android254Strings.OrganiseCancel to Android254Strings.OrganiseCancelling
            MeetupAction.Remove -> Android254Strings.OrganiseRemove to Android254Strings.OrganiseRemoving
        }
    return stringResource(runningLabel.takeIf { running == this } ?: label)
}

@Composable
private fun MeetupDetails.announcementText(): String {
    val rule = stringResource(Android254Strings.OrganiseAnnounceConfirmBody)
    val day = announcement?.day.orEmpty()
    val time = announcement?.time.orEmpty()
    val message =
        when (venue) {
            null -> stringResource(Android254Strings.OrganiseAnnouncementOnline, day, time)
            else -> stringResource(Android254Strings.OrganiseAnnouncementAtVenue, day, time, venue)
        }
    return "$rule\n\n$title\n$message"
}

@Composable
private fun ConfirmActionDialog(
    action: MeetupAction,
    meetup: MeetupDetails,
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
                MeetupAction.Announce -> meetup.announcementText()
                MeetupAction.Cancel -> stringResource(Android254Strings.OrganiseCancelConfirmBody)
                MeetupAction.Remove -> stringResource(Android254Strings.OrganiseRemoveConfirmBody, meetup.title)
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

private val previewAgenda =
    listOf(
        AgendaItem("ses_1", "Compose previews that earn their place", "9:15 AM – 9:45 AM EAT", SessionFormat.Talk, "Hall A", listOf("Amina Yusuf"), live = true),
        AgendaItem("ses_2", "Tea break", "9:45 AM – 10:00 AM EAT", SessionFormat.Break, null, emptyList()),
    )

private class ManageMeetupPreviewProvider : PreviewParameterProvider<ManageMeetupUiState> {
    override val values =
        sequenceOf(
            ManageMeetupUiState(loading = false, meetup = previewMeetup, agenda = previewAgenda),
            ManageMeetupUiState(loading = false, meetup = previewMeetup, agenda = previewAgenda, confirming = MeetupAction.Announce),
            ManageMeetupUiState(
                loading = false,
                agendaFailed = true,
                meetup = previewMeetup.copy(announcement = previewMeetup.announcement?.copy(sent = true, canSend = false), canRun = false),
                running = MeetupAction.Cancel,
            ),
            ManageMeetupUiState(
                loading = false,
                agenda = emptyList(),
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
