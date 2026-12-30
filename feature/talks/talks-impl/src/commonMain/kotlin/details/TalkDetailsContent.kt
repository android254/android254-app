package ke.kotlinke.android254.feature.talks.impl.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.domain.talks.TalkSubmission
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.talks.impl.DeleteTalkDialog
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsEvent
import ke.kotlinke.android254.feature.talks.impl.details.viewmodel.TalkDetailsUiState
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun TalkDetailsContent(
    state: TalkDetailsUiState,
    onEvent: (TalkDetailsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loaded = state as? TalkDetailsUiState.Loaded
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title =
                    when (loaded?.deleting) {
                        true -> stringResource(Android254Strings.TalksDeleteDeleting)
                        else -> stringResource(Android254Strings.TalksSubmittedBarTitle)
                    },
                onBack = onBack,
                actions = {
                    if (loaded?.canDelete == true && !loaded.deleting) {
                        IconButton(
                            icon = Android254Icons.Delete,
                            contentDescription = stringResource(Android254Strings.TalksDeleteAction),
                            onClick = { onEvent(TalkDetailsEvent.DeleteClicked) },
                        )
                    }
                },
            )
        },
        bottomBar = {
            loaded?.takeUnless { it.deleting }?.let { TalkDetailsActionBar(state = it, onEvent = onEvent) }
        },
    ) { padding ->
        when (state) {
            TalkDetailsUiState.Loading -> {
                TalkDetailsSkeleton(padding = padding)
            }

            is TalkDetailsUiState.Error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.TalksDetailsLoadErrorTitle),
                    body = failureText(state.offline, whenOffline = Android254Strings.TalksDetailsLoadErrorBody),
                    actionLabel = stringResource(Android254Strings.TalksDetailsTryAgain),
                    onAction = { onEvent(TalkDetailsEvent.Retry) },
                    modifier = Modifier.fillMaxWidth().padding(padding).padding(horizontal = Android254Theme.spacing.screenMargin),
                )
            }

            is TalkDetailsUiState.Loaded -> {
                TalkDetailsLoaded(state = state, padding = padding)
            }
        }
    }
    if (loaded?.confirmingDelete == true) {
        DeleteTalkDialog(
            title = loaded.submission.title,
            submitted = loaded.submission.status is TalkSubmissionStatus.Submitted,
            onConfirm = { onEvent(TalkDetailsEvent.DeleteConfirmed) },
            onDismiss = { onEvent(TalkDetailsEvent.DeleteDismissed) },
        )
    }
}

@Composable
private fun TalkDetailsActionBar(
    state: TalkDetailsUiState.Loaded,
    onEvent: (TalkDetailsEvent) -> Unit,
) {
    val actions = state.submission.actions(given = state.given)
    val first = actions.firstOrNull() ?: return
    val second = actions.getOrNull(1)
    if (second == null) {
        BottomActionBar(
            primaryLabel = stringResource(first.kind.label()),
            onPrimary = { onEvent(first.kind.event()) },
            primaryStyle = first.style.buttonStyle(),
            trailingIcon = null,
        )
    } else {
        BottomActionBar(
            secondaryLabel = stringResource(first.kind.label()),
            onSecondary = { onEvent(first.kind.event()) },
            primaryLabel = stringResource(second.kind.label()),
            onPrimary = { onEvent(second.kind.event()) },
            primaryTrailingIcon = null,
        )
    }
}

private fun TalkActionKind.label() =
    when (this) {
        TalkActionKind.EditTalk -> Android254Strings.TalksYourActionEdit
        TalkActionKind.DiscardChange -> Android254Strings.TalksYourActionDiscard
        TalkActionKind.FixAndResend -> Android254Strings.TalksYourActionFixAndResend
        TalkActionKind.ShareNews -> Android254Strings.TalksYourActionShare
        TalkActionKind.ViewSession -> Android254Strings.TalksYourActionViewSession
        TalkActionKind.SeeFeedback -> Android254Strings.FeedbackSee
        TalkActionKind.ReuseAsDraft -> Android254Strings.TalksYourActionReuse
    }

private fun TalkActionKind.event() =
    when (this) {
        TalkActionKind.EditTalk -> TalkDetailsEvent.EditClicked
        TalkActionKind.DiscardChange -> TalkDetailsEvent.DiscardChangeClicked
        TalkActionKind.FixAndResend -> TalkDetailsEvent.FixAndResendClicked
        TalkActionKind.ShareNews -> TalkDetailsEvent.ShareNewsClicked
        TalkActionKind.ViewSession -> TalkDetailsEvent.ViewSessionClicked
        TalkActionKind.SeeFeedback -> TalkDetailsEvent.SeeFeedbackClicked
        TalkActionKind.ReuseAsDraft -> TalkDetailsEvent.ReuseClicked
    }

private fun TalkActionStyle.buttonStyle() =
    when (this) {
        TalkActionStyle.Filled -> ButtonStyle.Filled
        TalkActionStyle.Outlined -> ButtonStyle.Outlined
    }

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

@Composable
private fun TalkDetailsLoaded(
    state: TalkDetailsUiState.Loaded,
    padding: PaddingValues,
) {
    val spacing = Android254Theme.spacing
    val submission = state.submission
    val margin = Modifier.padding(horizontal = spacing.screenMargin)
    val slot = (submission.status as? TalkSubmissionStatus.Accepted)?.slot
    val note = submission.note()
    val steps = submission.timeline()
    val takeaways =
        submission.outline
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    val resources =
        listOf(
            Android254Strings.TalksDetailsSlides to Android254Icons.Link,
            Android254Strings.TalksDetailsDemo to Android254Icons.Code,
        ).mapIndexedNotNull { index, (label, icon) ->
            submission.materialLinks
                .getOrNull(index)
                ?.takeIf { it.isNotBlank() }
                ?.let { TalkResource(label, icon, it) }
        }
    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        TalkHeaderSection(
            badge = submission.badge(),
            title = submission.title,
            meta = submission.metaLine(),
            modifier = margin,
        )
        note?.let { TalkNoteSection(note = it, modifier = margin) }
        slot?.let { TalkSessionSection(slot = it, saveCount = state.saveCount, modifier = margin) }
        if (submission.abstract.isNotBlank()) {
            TalkTextSection(
                title = stringResource(Android254Strings.TalksYourAbstractTitle),
                body = submission.abstract,
                modifier = margin,
            )
        }
        if (submission.topics.isNotEmpty()) {
            TalkTopicsSection(topics = submission.topics, modifier = margin)
        }
        if (steps.isNotEmpty()) {
            TalkProgressSection(steps = steps, modifier = margin)
        }
        if (takeaways.isNotEmpty()) {
            TalkOutlineSection(takeaways = takeaways, modifier = margin)
        }
        if (state.speakers.isNotEmpty()) {
            TalkPanelSection(speakers = state.speakers)
        }
        if (resources.isNotEmpty()) {
            TalkResourcesSection(resources = resources)
        }
    }
}

private const val SKELETON_BADGE_FRACTION = 0.4f

private val previewEditedAt = Instant.fromEpochSeconds(1_770_000_000)
private val previewSubmittedAt = Instant.fromEpochSeconds(1_769_000_000)

private val previewSlot =
    TalkSlotDomain(
        eventId = EventId("evt_01"),
        sessionId = SessionId("ses_01"),
        eventTitle = "Droidcon Nairobi 2026",
        startsAt = Instant.fromEpochSeconds(1_771_870_200),
        venueName = "Main hall, Strathmore University",
    )

private fun previewSubmission(
    status: TalkSubmissionStatus,
    sync: SyncStatus = SyncStatus.Synced,
    format: TalkFormat = TalkFormat.FullSession,
) = TalkSubmission(
    id = TalkSubmissionId("tsb_01"),
    title = "Scaling Compose for East African fintech",
    format = format,
    abstract = "Foldables, tablets and Chromebooks are becoming common in Kenya. We’ll build layouts that adapt with WindowSizeClass.",
    outline = "Canonical layouts for every width\nKeeping recomposition in check as the hinge moves\nTesting adaptive screens with previews",
    level = TalkLevel.Intermediate,
    topics = listOf(Topic(TopicId("compose"), "Compose"), Topic(TopicId("fintech"), "Fintech")),
    priorSpeaking = "",
    isFirstTimeSpeaker = false,
    materialLinks = listOf("https://slides.example.com/compose-foldables", "https://github.com/android254/compose-foldables"),
    panelists = emptyList(),
    status = status,
    sync = sync,
)

private fun previewSpeaker(
    id: String,
    name: String,
    role: PanelRole,
    status: PanelInviteStatus,
) = PanelSpeaker(MemberSummary(MemberId(id), name, id, null, tags = emptyList()), role, status)

private fun previewLoaded(
    submission: TalkSubmission,
    speakers: List<PanelSpeaker> = emptyList(),
) = TalkDetailsUiState.Loaded(
    submission = submission,
    speakers = speakers,
    isSending = submission.sync is SyncStatus.Pending,
    canDelete = submission.status !is TalkSubmissionStatus.Accepted,
)

private val previewSubmitted = TalkSubmissionStatus.Submitted(at = previewSubmittedAt)

private val previewPanel =
    previewLoaded(
        submission = previewSubmission(previewSubmitted, format = TalkFormat.Panel),
        speakers =
            listOf(
                previewSpeaker("amina", "Amina Otieno", PanelRole.Moderator, PanelInviteStatus.Accepted),
                previewSpeaker("njeri", "Njeri Wambui", PanelRole.Panelist, PanelInviteStatus.Pending),
                previewSpeaker("brian", "Brian Kimani", PanelRole.Panelist, PanelInviteStatus.Declined),
            ),
    )

private class TalkDetailsStatePreviewProvider : PreviewParameterProvider<TalkDetailsUiState> {
    override val values: Sequence<TalkDetailsUiState> =
        sequenceOf(
            previewLoaded(previewSubmission(previewSubmitted)),
            previewLoaded(previewSubmission(TalkSubmissionStatus.Submitted(previewSubmittedAt, editedAt = previewEditedAt))),
            previewLoaded(previewSubmission(previewSubmitted).copy(preferredMonth = YearMonth(2027, 3))),
            previewLoaded(previewSubmission(previewSubmitted, sync = SyncStatus.Pending)),
            previewLoaded(
                previewSubmission(
                    previewSubmitted,
                    sync = SyncStatus.Failed(DomainError.Validation(field = "title", reason = "too long")),
                ),
            ),
            previewLoaded(previewSubmission(TalkSubmissionStatus.Accepted(previewSubmittedAt))),
            previewLoaded(previewSubmission(TalkSubmissionStatus.Accepted(previewSubmittedAt, previewSlot))),
            previewLoaded(previewSubmission(TalkSubmissionStatus.Accepted(previewSubmittedAt, previewSlot))).copy(saveCount = 12),
            previewLoaded(previewSubmission(TalkSubmissionStatus.Accepted(previewSubmittedAt, previewSlot))).copy(given = true),
            previewLoaded(previewSubmission(TalkSubmissionStatus.Declined(previewSubmittedAt))),
            previewPanel,
            previewLoaded(previewSubmission(previewSubmitted)).copy(deleting = true),
            TalkDetailsUiState.Loading,
            TalkDetailsUiState.Error(offline = true),
            TalkDetailsUiState.Error(offline = false),
        )
}

@Android254ScreenPreviews
@Composable
private fun TalkDetailsContentPreview(
    @PreviewParameter(TalkDetailsStatePreviewProvider::class) state: TalkDetailsUiState,
) {
    ScreenPreviewWrapper {
        TalkDetailsContent(state = state, onEvent = {}, onBack = {})
    }
}

@Android254WidePreviews
@Composable
private fun TalkDetailsContentWidePreview(
    @PreviewParameter(TalkDetailsWidePreviewProvider::class) state: TalkDetailsUiState,
) {
    ScreenPreviewWrapper {
        TalkDetailsContent(state = state, onEvent = {}, onBack = {})
    }
}

private class TalkDetailsWidePreviewProvider : PreviewParameterProvider<TalkDetailsUiState> {
    override val values: Sequence<TalkDetailsUiState> =
        sequenceOf(previewLoaded(previewSubmission(previewSubmitted)), previewPanel)
}
