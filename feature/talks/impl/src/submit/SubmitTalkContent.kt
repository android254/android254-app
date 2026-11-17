package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.CallForSpeakers
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StepProgressHeader
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/**
 * The Submit a talk screen without its ViewModel. Loading shows skeletons, a failed start shows a StateMessage with Retry,
 * and otherwise the current step sits under its progress header and the action bar.
 */
@Composable
internal fun SubmitTalkContent(
    state: SubmitTalkUiState,
    onEvent: (SubmitTalkEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    if (state.submitted) {
        SubmittedContent(onDone = { onEvent(SubmitTalkEvent.Back) }, modifier = modifier)
        return
    }
    Column(modifier.fillMaxSize()) {
        TopBar(
            title = stringResource(Android254Strings.TalksSubmitTitle),
            onBack = { onEvent(SubmitTalkEvent.Back) },
        )
        when {
            state.loading -> {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.screenMargin, vertical = spacing.space8),
                    verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
                ) {
                    Skeleton(Modifier.fillMaxWidth().height(spacing.space24))
                    Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
                    Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
                }
            }

            state.error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.TalksSubmitLoadErrorTitle),
                    body = stringResource(Android254Strings.TalksSubmitLoadErrorBody),
                    actionLabel = stringResource(Android254Strings.TalksSubmitTryAgain),
                    onAction = { onEvent(SubmitTalkEvent.Retry) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
                )
            }

            else -> {
                SubmitTalkSteps(state = state, onEvent = onEvent)
            }
        }
    }
}

/** The progress header, the current step and the action bar. */
@Composable
private fun ColumnScope.SubmitTalkSteps(
    state: SubmitTalkUiState,
    onEvent: (SubmitTalkEvent) -> Unit,
) {
    val steps = state.steps
    val spacing = Android254Theme.spacing
    val now = remember { Clock.System.now() }
    StepProgressHeader(
        step = (steps.indexOf(state.currentStep) + 1).coerceIn(1, steps.size),
        total = steps.size,
        label = stringResource(stepLabel(state.currentStep)),
        modifier = Modifier.padding(top = spacing.space8),
    )
    when (state.currentStep) {
        SubmitTalkStep.Pitch -> {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            ) {
                PitchStep(
                    title = state.title,
                    titleError = TalkField.Title in state.fieldErrors,
                    format = state.format,
                    isReturningSpeaker = state.isReturningSpeaker,
                    closesAt = CallForSpeakers.closesAt,
                    now = now,
                    onTitleChange = { onEvent(SubmitTalkEvent.TitleChanged(it)) },
                    onFormatSelect = { onEvent(SubmitTalkEvent.FormatSelected(it)) },
                )
            }
        }

        SubmitTalkStep.Content -> {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            ) {
                ContentStep(
                    abstract = state.abstract,
                    abstractError = TalkField.Abstract in state.fieldErrors,
                    takeaways = state.takeaways,
                    takeawaysError = TalkField.Outline in state.fieldErrors,
                    level = state.level,
                    levelError = TalkField.Level in state.fieldErrors,
                    topics = state.topics,
                    selectedTopics = state.selectedTopics,
                    topicsError = TalkField.Topics in state.fieldErrors,
                    onAbstractChange = { onEvent(SubmitTalkEvent.AbstractChanged(it)) },
                    onTakeawayChange = { index, text -> onEvent(SubmitTalkEvent.TakeawayChanged(index, text)) },
                    onTakeawayAdd = { onEvent(SubmitTalkEvent.TakeawayAdded) },
                    onLevelSelect = { onEvent(SubmitTalkEvent.LevelSelected(it)) },
                    onTopicToggle = { onEvent(SubmitTalkEvent.TopicToggled(it)) },
                )
            }
        }

        SubmitTalkStep.Experience -> {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            ) {
                ExperienceStep(
                    isFirstTimeSpeaker = state.isFirstTimeSpeaker,
                    priorSpeaking = state.priorSpeaking,
                    onFirstTimeSpeakerSelect = { onEvent(SubmitTalkEvent.FirstTimeSpeakerSelected(it)) },
                    onPriorSpeakingChange = { onEvent(SubmitTalkEvent.PriorSpeakingChanged(it)) },
                )
            }
        }

        SubmitTalkStep.Materials -> {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            ) {
                MaterialsStep(
                    slideDeckLink = state.slideDeckLink,
                    demoRepoLink = state.demoRepoLink,
                    linkErrors = state.linkErrors,
                    onSlideDeckLinkChange = { onEvent(SubmitTalkEvent.SlideDeckLinkChanged(it)) },
                    onDemoRepoLinkChange = { onEvent(SubmitTalkEvent.DemoRepoLinkChanged(it)) },
                )
            }
        }

        SubmitTalkStep.PanelSpeakers -> {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
            ) {
                PanelSpeakersStep(
                    ownRole = state.ownRole,
                    invites = state.invites,
                    inviteFailed = state.inviteFailed,
                    ruleBroken = TalkField.Panelists in state.fieldErrors || TalkField.Moderator in state.fieldErrors,
                    loading = false,
                    onOwnRoleChange = { onEvent(SubmitTalkEvent.OwnRoleChanged(it)) },
                    onRetry = { onEvent(SubmitTalkEvent.RetryInvite(it)) },
                    onInvite = { onEvent(SubmitTalkEvent.OpenInviteSheet) },
                )
            }
        }
    }
    BottomActionBar(
        secondaryLabel = stringResource(Android254Strings.TalksSubmitSaveDraft),
        onSecondary = { onEvent(SubmitTalkEvent.SaveDraft) },
        primaryLabel = stringResource(primaryLabel(isLastStep = state.currentStep == steps.last())),
        onPrimary = { onEvent(SubmitTalkEvent.Continue) },
        primaryEnabled = !state.saving,
    )
}

private fun primaryLabel(isLastStep: Boolean): StringResource =
    when (isLastStep) {
        true -> Android254Strings.TalksSubmitSubmit
        false -> Android254Strings.TalksSubmitContinue
    }

private fun stepLabel(step: SubmitTalkStep): StringResource =
    when (step) {
        SubmitTalkStep.Pitch -> Android254Strings.TalksStepPitch
        SubmitTalkStep.PanelSpeakers -> Android254Strings.TalksStepPanel
        SubmitTalkStep.Content -> Android254Strings.TalksStepContent
        SubmitTalkStep.Experience -> Android254Strings.TalksStepExperience
        SubmitTalkStep.Materials -> Android254Strings.TalksStepMaterials
    }

private val previewTopics =
    listOf(
        Topic(TopicId("compose"), "Jetpack Compose"),
        Topic(TopicId("kmp"), "Kotlin Multiplatform"),
        Topic(TopicId("arch"), "Architecture"),
        Topic(TopicId("ai"), "AI & ML"),
    )

private class SubmitTalkPreviewProvider : PreviewParameterProvider<SubmitTalkUiState> {
    override val values: Sequence<SubmitTalkUiState> =
        sequenceOf(
            SubmitTalkUiState(loading = false, topics = previewTopics),
            SubmitTalkUiState(loading = false, topics = previewTopics, fieldErrors = setOf(TalkField.Title)),
            SubmitTalkUiState(loading = false, topics = previewTopics, isReturningSpeaker = true),
            SubmitTalkUiState(loading = false, topics = previewTopics, format = TalkFormat.Panel, title = "Zero-recomposition UI"),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                format = TalkFormat.Panel,
                currentStep = SubmitTalkStep.PanelSpeakers,
                fieldErrors = setOf(TalkField.Moderator),
            ),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                currentStep = SubmitTalkStep.Content,
                title = "Zero-recomposition UI",
                abstract = "We dissect Compose internals across high-throughput lists in a Nairobi fintech app.",
                takeaways = listOf("Zero-recomposition state with strong skipping", "Baseline Profiles on low-spec devices"),
                level = TalkLevel.Intermediate,
                selectedTopics = listOf(previewTopics[0], previewTopics[1]),
            ),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                currentStep = SubmitTalkStep.Experience,
                isFirstTimeSpeaker = false,
                priorSpeaking = "DevFest Nairobi 2024",
            ),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                currentStep = SubmitTalkStep.Materials,
                slideDeckLink = "https://speakerdeck.com/amina/zero-recomposition",
                demoRepoLink = "not a link",
                linkErrors = setOf(MaterialLink.DemoRepo),
            ),
            SubmitTalkUiState(loading = false, submitted = true),
            SubmitTalkUiState(loading = true),
            SubmitTalkUiState(loading = false, error = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun SubmitTalkContentPreview(
    @PreviewParameter(SubmitTalkPreviewProvider::class) state: SubmitTalkUiState,
) {
    ScreenPreviewWrapper {
        SubmitTalkContent(state = state, onEvent = {})
    }
}
