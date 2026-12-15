package ke.kotlinke.android254.feature.talks.impl.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsUiState
import ke.kotlinke.android254.feature.talks.impl.submit.callClosesLabel
import ke.kotlinke.android254.feature.talks.impl.submit.formatTitle
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Talk details screen without its ViewModel, after the Session detail frames. Loading shows skeletons and a failed
 * read shows a StateMessage with Try again. A loaded talk shows its status, format and length, title, topics, the panel
 * speakers (panels only), the abstract, what attendees will learn and the resource links. Empty sections are hidden, and
 * tapping a resource opens its link. The frames keep the same single column and 16dp margin at every width.
 */
@Composable
internal fun TalkDetailsContent(
    state: TalkDetailsUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.TalksSubmittedBarTitle),
                onBack = onBack,
            )
        },
    ) { padding ->
        when (state) {
            TalkDetailsUiState.Loading -> {
                TalkDetailsSkeleton(padding = padding)
            }

            TalkDetailsUiState.Error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.TalksDetailsLoadErrorTitle),
                    body = stringResource(Android254Strings.TalksDetailsLoadErrorBody),
                    actionLabel = stringResource(Android254Strings.TalksDetailsTryAgain),
                    onAction = onRetry,
                    modifier = Modifier.fillMaxWidth().padding(padding).padding(horizontal = Android254Theme.spacing.screenMargin),
                )
            }

            is TalkDetailsUiState.Loaded -> {
                TalkDetailsLoaded(state = state, padding = padding)
            }
        }
    }
}

/** Skeletons in the shape of the status badge, title, speakers and text. */
@Composable
private fun TalkDetailsSkeleton(padding: PaddingValues) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier
            .fillMaxWidth()
            .padding(padding)
            .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Skeleton(Modifier.height(spacing.space32).fillMaxWidth(SKELETON_BADGE_FRACTION), shape = Android254Theme.shapes.pill)
        Skeleton(Modifier.fillMaxWidth().height(spacing.space32))
        Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
        Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TalkDetailsLoaded(
    state: TalkDetailsUiState.Loaded,
    padding: PaddingValues,
) {
    val spacing = Android254Theme.spacing
    val submission = state.submission
    val margin = Modifier.padding(horizontal = spacing.screenMargin)
    val resources =
        listOf(
            Android254Strings.TalksDetailsSlides to Android254Icons.Link,
            Android254Strings.TalksDetailsDemo to Android254Icons.Code,
        ).mapIndexedNotNull { index, (label, icon) ->
            submission.materialLinks
                .getOrNull(index)
                ?.takeIf { it.isNotBlank() }
                ?.let { Resource(label, icon, it) }
        }
    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        Column(margin, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
            TalkStatusBadge(submission = submission, isSending = state.isSending)
            Text(
                text = overline(submission.format),
                style = Android254Theme.monoTypography.overline,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = submission.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (submission.topics.isNotEmpty()) {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                    verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                ) {
                    submission.topics.forEach { topic -> StatusBadge(label = topic.name) }
                }
            }
        }
        if (state.speakers.isNotEmpty()) {
            Column {
                SectionTitle(stringResource(Android254Strings.TalksDetailsPanelHeading, state.speakers.size), margin)
                state.speakers.forEach { speaker -> SpeakerRow(speaker) }
            }
        }
        if (submission.abstract.isNotBlank()) {
            TextSection(stringResource(Android254Strings.TalksDetailsAbout), submission.abstract, margin)
        }
        if (submission.outline.isNotBlank()) {
            TextSection(stringResource(Android254Strings.TalksDetailsLearn), submission.outline, margin)
        }
        if (resources.isNotEmpty()) {
            Column {
                SectionTitle(stringResource(Android254Strings.TalksDetailsResources), margin)
                val uriHandler = LocalUriHandler.current
                resources.forEach { resource ->
                    ListItem(
                        headline = stringResource(resource.label),
                        supporting = resource.url,
                        leading = { ListItemIcon(resource.icon) },
                        trailing = { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) },
                        onClick = { uriHandler.openUri(resource.url) },
                    )
                }
            }
        }
    }
}

/** One resource link: its label, icon and URL. */
private data class Resource(
    val label: StringResource,
    val icon: DrawableResource,
    val url: String,
)

@Composable
private fun SectionTitle(
    text: String,
    modifier: Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(bottom = Android254Theme.spacing.space8),
    )
}

@Composable
private fun TextSection(
    title: String,
    body: String,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(text = body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** "Sending…" while the change is queued, otherwise where the submission is in review. */
@Composable
private fun TalkStatusBadge(
    submission: TalkSubmission,
    isSending: Boolean,
) {
    val (label, tone) =
        if (isSending) {
            stringResource(Android254Strings.TalksPanelStatusSending) to StatusBadgeTone.Warning
        } else {
            when (submission.status) {
                is TalkSubmissionStatus.Draft -> {
                    stringResource(Android254Strings.TalksDetailsStatusDraft) to StatusBadgeTone.Neutral
                }

                is TalkSubmissionStatus.Submitted -> {
                    stringResource(Android254Strings.TalksDetailsStatusSubmitted, callClosesLabel(CallForSpeakers.closesAt)) to
                        StatusBadgeTone.Primary
                }

                is TalkSubmissionStatus.Accepted -> {
                    stringResource(Android254Strings.TalksDetailsStatusAccepted) to StatusBadgeTone.Success
                }

                is TalkSubmissionStatus.Declined -> {
                    stringResource(Android254Strings.TalksDetailsStatusDeclined) to StatusBadgeTone.Neutral
                }
            }
        }
    StatusBadge(label = label, tone = tone, showIcon = true)
}

/** "FULL SESSION · 35 MIN". */
@Composable
private fun overline(format: TalkFormat): String =
    stringResource(
        Android254Strings.TalksDetailsOverline,
        stringResource(formatTitle(format)),
        stringResource(Android254Strings.TalksFormatMinutes, format.minutes),
    ).uppercase()

/** One panel speaker: avatar, name, role and answer. TalkBack reads "name, role, status". */
@Composable
private fun SpeakerRow(speaker: PanelSpeaker) {
    val role = stringResource(roleLabelOf(speaker.role))
    val status = stringResource(statusLabelOf(speaker.status))
    val rowLabel = stringResource(Android254Strings.TalksDetailsSpeakerLabel, speaker.member.displayName, role, status)
    ListItem(
        headline = speaker.member.displayName,
        supporting = role,
        leading = { Avatar(name = speaker.member.displayName, model = speaker.member.avatarUrl) },
        trailing = { StatusBadge(label = status, tone = statusToneOf(speaker.status)) },
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = rowLabel },
    )
}

private fun roleLabelOf(role: PanelRole): StringResource =
    when (role) {
        PanelRole.Moderator -> Android254Strings.TalksPanelRoleModerator
        PanelRole.Panelist -> Android254Strings.TalksPanelRolePanelist
    }

private fun statusLabelOf(status: PanelInviteStatus): StringResource =
    when (status) {
        PanelInviteStatus.Pending -> Android254Strings.TalksPanelStatusInvited
        PanelInviteStatus.Accepted -> Android254Strings.TalksPanelStatusAccepted
        PanelInviteStatus.Declined -> Android254Strings.TalksPanelStatusDeclined
        PanelInviteStatus.Expired -> Android254Strings.TalksPanelStatusExpired
    }

private fun statusToneOf(status: PanelInviteStatus): StatusBadgeTone =
    when (status) {
        PanelInviteStatus.Pending -> StatusBadgeTone.Primary
        PanelInviteStatus.Accepted -> StatusBadgeTone.Success
        PanelInviteStatus.Declined -> StatusBadgeTone.Neutral
        PanelInviteStatus.Expired -> StatusBadgeTone.Warning
    }

private const val SKELETON_BADGE_FRACTION = 0.4f

private fun previewSubmission(format: TalkFormat) =
    TalkSubmission(
        id = TalkSubmissionId("tsb_01"),
        title = "Scaling Compose for East African fintech",
        format = format,
        abstract = "Foldables, tablets and Chromebooks are becoming common in Kenya. We’ll build layouts that adapt with WindowSizeClass.",
        outline = "Canonical layouts, then keeping recomposition in check as the hinge moves.",
        level = TalkLevel.Intermediate,
        topics = listOf(Topic(TopicId("compose"), "Compose"), Topic(TopicId("fintech"), "Fintech")),
        priorSpeaking = "",
        isFirstTimeSpeaker = false,
        materialLinks = listOf("https://slides.example.com/compose-foldables", "https://github.com/android254/compose-foldables"),
        panelists = emptyList(),
        status = TalkSubmissionStatus.Submitted(at = Instant.fromEpochSeconds(1_762_000_000)),
    )

private fun previewSpeaker(
    id: String,
    name: String,
    role: PanelRole,
    status: PanelInviteStatus,
) = PanelSpeaker(MemberSummary(MemberId(id), name, id, null, tags = emptyList()), role, status)

private fun previewLoaded(
    format: TalkFormat = TalkFormat.FullSession,
    speakers: List<PanelSpeaker> = emptyList(),
    sending: Boolean = false,
) = TalkDetailsUiState.Loaded(
    submission =
        previewSubmission(format).let { base ->
            if (sending) {
                base.copy(sync = SyncStatus.Pending)
            } else {
                base
            }
        },
    speakers = speakers,
    isSending = sending,
)

private val previewPanel =
    previewLoaded(
        format = TalkFormat.Panel,
        speakers =
            listOf(
                previewSpeaker("amina", "Amina Otieno", PanelRole.Moderator, PanelInviteStatus.Accepted),
                previewSpeaker("njeri", "Njeri Wambui", PanelRole.Panelist, PanelInviteStatus.Pending),
                previewSpeaker("brian", "Brian Kimani", PanelRole.Panelist, PanelInviteStatus.Declined),
            ),
    )

/** Every state the Talk details screen can show. */
private class TalkDetailsStatePreviewProvider : PreviewParameterProvider<TalkDetailsUiState> {
    override val values: Sequence<TalkDetailsUiState> =
        sequenceOf(
            previewLoaded(),
            previewPanel,
            previewLoaded(sending = true),
            TalkDetailsUiState.Loading,
            TalkDetailsUiState.Error,
        )
}

@Android254ScreenPreviews
@Composable
private fun TalkDetailsContentPreview(
    @PreviewParameter(TalkDetailsStatePreviewProvider::class) state: TalkDetailsUiState,
) {
    ScreenPreviewWrapper {
        TalkDetailsContent(state = state, onRetry = {}, onBack = {})
    }
}

/** The talk and the panel at the Foldable (673dp) and Expanded (840dp) widths. */
@Android254WidePreviews
@Composable
private fun TalkDetailsContentWidePreview(
    @PreviewParameter(TalkDetailsWidePreviewProvider::class) state: TalkDetailsUiState,
) {
    ScreenPreviewWrapper {
        TalkDetailsContent(state = state, onRetry = {}, onBack = {})
    }
}

private class TalkDetailsWidePreviewProvider : PreviewParameterProvider<TalkDetailsUiState> {
    override val values: Sequence<TalkDetailsUiState> = sequenceOf(previewLoaded(), previewPanel)
}
