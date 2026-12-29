package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.TalkField
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkLevel
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.StepProgressHeader
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.MotionSpeed
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Submit a talk screen without its ViewModel. The top bar with the step progress sits in the scaffold's top slot, and
 * the action bar in its bottom slot, so the current step scrolls between them. Loading shows skeletons and a failed start
 * shows a StateMessage with Retry; neither shows the progress header or the action bar.
 */
@Composable
internal fun SubmitTalkContent(
    state: SubmitTalkUiState,
    onEvent: (SubmitTalkEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    SubmitTalkScreen(state = state, onEvent = onEvent, modifier = modifier)
    if (state.showDiscardDialog) {
        ConfirmDialog(
            title = stringResource(Android254Strings.TalksEditDiscardTitle),
            body = stringResource(Android254Strings.TalksEditDiscardBody),
            confirmLabel = stringResource(Android254Strings.TalksEditDiscard),
            dismissLabel = stringResource(Android254Strings.TalksEditKeepEditing),
            onConfirm = { onEvent(SubmitTalkEvent.DiscardClicked) },
            onDismiss = { onEvent(SubmitTalkEvent.KeepEditingClicked) },
            destructive = true,
        )
    }
}

/** The submit screen before it's submitted: the scaffold with the top bar, the step header and the action bar around the step. */
@Composable
private fun SubmitTalkScreen(
    state: SubmitTalkUiState,
    onEvent: (SubmitTalkEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val ready = !state.loading && !state.error
    val layout = rememberWideLayout()
    val margin = layout.submitSideMargin(state.currentStep)
    val editing = state.mode == SubmitMode.EditSubmitted
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                TopBar(
                    title = stringResource(screenTitle(editing)),
                    onBack = { onEvent(SubmitTalkEvent.Back) },
                )
                if (ready) {
                    SubmitStepHeader(state = state, margin = margin)
                }
            }
        },
        bottomBar = {
            if (ready) {
                SubmitActionBar(state = state, onEvent = onEvent)
            }
        },
    ) { padding ->
        when {
            state.loading -> {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(padding)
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
                    body = failureText(state.offline, whenOffline = Android254Strings.TalksSubmitLoadErrorBody),
                    actionLabel = stringResource(Android254Strings.TalksSubmitTryAgain),
                    onAction = { onEvent(SubmitTalkEvent.Retry) },
                    modifier = Modifier.fillMaxWidth().padding(padding).padding(horizontal = spacing.screenMargin),
                )
            }

            else -> {
                SubmitStepTransition(
                    state = state,
                    layout = layout,
                    padding = padding,
                    onEvent = onEvent,
                )
            }
        }
    }
}

/** The step progress header, which sits under the top bar. */
@Composable
private fun SubmitStepHeader(
    state: SubmitTalkUiState,
    margin: Dp,
) {
    val steps = state.steps
    val spacing = Android254Theme.spacing
    val inset = margin - spacing.screenMargin
    StepProgressHeader(
        step = (steps.indexOf(state.currentStep) + 1).coerceIn(1, steps.size),
        total = steps.size,
        label = stringResource(stepLabel(state.currentStep)),
        modifier = Modifier.padding(top = spacing.space8, start = inset, end = inset),
    )
    if (state.mode == SubmitMode.EditSubmitted) {
        StatusBadge(
            label = stringResource(Android254Strings.TalksEditBadge),
            tone = StatusBadgeTone.Success,
            showIcon = true,
            modifier = Modifier.padding(top = spacing.space8, start = margin, end = margin),
        )
    }
}

/** The action bar for the current step, which sits in the scaffold's bottom slot. */
@Composable
private fun SubmitActionBar(
    state: SubmitTalkUiState,
    onEvent: (SubmitTalkEvent) -> Unit,
) {
    val steps = state.steps
    val isLastStep = state.currentStep == steps.last()
    val editing = state.mode == SubmitMode.EditSubmitted
    val firstStep = state.currentStep == steps.first()
    BottomActionBar(
        secondaryLabel = stringResource(secondaryLabel(editing = editing, firstStep = firstStep)),
        onSecondary = {
            onEvent(
                when {
                    !editing -> SubmitTalkEvent.SaveDraft
                    firstStep -> SubmitTalkEvent.CancelClicked
                    else -> SubmitTalkEvent.Back
                },
            )
        },
        primaryLabel = stringResource(primaryLabel(isLastStep = isLastStep, editing = editing)),
        onPrimary = {
            onEvent(
                if (isLastStep) {
                    SubmitTalkEvent.Submit
                } else {
                    SubmitTalkEvent.Continue
                },
            )
        },
        primaryEnabled = !state.saving,
    )
}

/**
 * The current step's body, which slides between steps. A step forward slides in from the end edge and a step back from
 * the start edge, and the outgoing step slides out the same way. Only the content moves: the top bar, step header and
 * action bar stay in the scaffold.
 */
@Composable
private fun SubmitStepTransition(
    state: SubmitTalkUiState,
    layout: WideLayout,
    padding: PaddingValues,
    onEvent: (SubmitTalkEvent) -> Unit,
) {
    val reduceMotion = Android254Theme.reduceMotion
    val steps = state.steps
    AnimatedContent(
        targetState = state.currentStep,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val forward = steps.indexOf(targetState) >= steps.indexOf(initialState)
            val towards =
                when (forward) {
                    true -> SlideDirection.Start
                    false -> SlideDirection.End
                }
            val slide = Android254MotionTokens.spatialSpec<IntOffset>(MotionSpeed.Default, reduceMotion)
            val fade = Android254MotionTokens.effectsSpec<Float>(MotionSpeed.Default, reduceMotion)
            (slideIntoContainer(towards, slide) + fadeIn(fade)) togetherWith
                (slideOutOfContainer(towards, slide) + fadeOut(fade))
        },
        label = "SubmitStep",
    ) { step ->
        SubmitStepContent(
            state = state,
            step = step,
            layout = layout,
            padding = padding,
            onEvent = onEvent,
        )
    }
}

/** The scrolling body of [step], inset by the scaffold's [padding] and the step's side margin. */
@Composable
private fun SubmitStepContent(
    state: SubmitTalkUiState,
    step: SubmitTalkStep,
    layout: WideLayout,
    padding: PaddingValues,
    onEvent: (SubmitTalkEvent) -> Unit,
) {
    val margin = layout.submitSideMargin(step)
    when (step) {
        SubmitTalkStep.Pitch -> {
            StepScroll(padding = padding, margin = margin) {
                PitchStep(
                    title = state.title,
                    titleError = TalkField.Title in state.fieldErrors,
                    format = state.format,
                    isReturningSpeaker = state.isReturningSpeaker,
                    greeting = state.greeting,
                    formatColumns = layout.formatColumns,
                    editing = state.mode == SubmitMode.EditSubmitted,
                    openMonths = state.openMonths,
                    preferredMonth = state.preferredMonth,
                    monthError = TalkField.PreferredMonth in state.fieldErrors,
                    onTitleChange = { onEvent(SubmitTalkEvent.TitleChanged(it)) },
                    onFormatSelect = { onEvent(SubmitTalkEvent.FormatSelected(it)) },
                    onMonthSelect = { onEvent(SubmitTalkEvent.MonthSelected(it)) },
                    showTopics = state.topicsOnPitch,
                    topics = state.topics,
                    selectedTopics = state.selectedTopics,
                    topicsError = TalkField.Topics in state.fieldErrors,
                    onTopicToggle = { onEvent(SubmitTalkEvent.TopicToggled(it)) },
                )
            }
        }

        SubmitTalkStep.Content -> {
            StepScroll(padding = padding, margin = margin) {
                ContentStep(
                    showTopics = !state.topicsOnPitch,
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
            StepScroll(padding = padding, margin = margin) {
                ExperienceStep(
                    isFirstTimeSpeaker = state.isFirstTimeSpeaker,
                    priorSpeaking = state.priorSpeaking,
                    onFirstTimeSpeakerSelect = { onEvent(SubmitTalkEvent.FirstTimeSpeakerSelected(it)) },
                    onPriorSpeakingChange = { onEvent(SubmitTalkEvent.PriorSpeakingChanged(it)) },
                )
            }
        }

        SubmitTalkStep.Materials -> {
            StepScroll(padding = padding, margin = margin) {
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
            StepScroll(padding = padding, margin = margin) {
                PanelSpeakersStep(
                    greeting = state.greeting,
                    ownRole = state.ownRole,
                    invites = state.invites,
                    inviteFailed = state.inviteFailed,
                    inviteOffline = state.inviteOffline,
                    ruleBroken = TalkField.Panelists in state.fieldErrors || TalkField.Moderator in state.fieldErrors,
                    loading = false,
                    onOwnRoleChange = { onEvent(SubmitTalkEvent.OwnRoleChanged(it)) },
                    onRetry = { onEvent(SubmitTalkEvent.RetryInvite(it)) },
                    onInvite = { onEvent(SubmitTalkEvent.OpenInviteSheet) },
                )
            }
        }
    }
}

/** The scrolling body of a step: the scaffold's padding, then the layout's side [margin]. */
@Composable
private fun StepScroll(
    padding: PaddingValues,
    margin: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = margin, vertical = Android254Theme.spacing.space16),
        content = content,
    )
}

private fun primaryLabel(
    isLastStep: Boolean,
    editing: Boolean,
): StringResource =
    when {
        isLastStep && editing -> Android254Strings.TalksEditSaveChanges
        isLastStep -> Android254Strings.TalksSubmitSubmit
        else -> Android254Strings.TalksSubmitContinue
    }

private fun secondaryLabel(
    editing: Boolean,
    firstStep: Boolean,
): StringResource =
    when {
        !editing -> Android254Strings.TalksSubmitSaveDraft
        firstStep -> Android254Strings.TalksEditCancel
        else -> Android254Strings.TalksEditBack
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

private val previewMonths = (1..10).map { month -> YearMonth(2027, month) }

private class SubmitTalkPreviewProvider : PreviewParameterProvider<SubmitTalkUiState> {
    override val values: Sequence<SubmitTalkUiState> =
        sequenceOf(
            SubmitTalkUiState(loading = false, topics = previewTopics),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                title = PREVIEW_TITLE,
                openMonths = previewMonths,
                preferredMonth = previewMonths[2],
            ),
            SubmitTalkUiState(loading = false, topics = previewTopics, fieldErrors = setOf(TalkField.Title)),
            SubmitTalkUiState(loading = false, topics = previewTopics, isReturningSpeaker = true),
            SubmitTalkUiState(loading = false, topics = previewTopics, isReturningSpeaker = true, greeting = Greeting.Named("Amina")),
            SubmitTalkUiState(loading = false, topics = previewTopics, format = TalkFormat.Panel, title = PREVIEW_TITLE),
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
                title = PREVIEW_TITLE,
                abstract = "We dissect Compose internals across high-throughput lists in a Nairobi fintech app.",
                takeaways = listOf("Zero-recomposition state with strong skipping", "Baseline Profiles on low-spec devices"),
                level = TalkLevel.Intermediate,
                selectedTopics = listOf(previewTopics[0], previewTopics[1]),
            ),
            // Topic limit reached: the fourth chip renders disabled.
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                currentStep = SubmitTalkStep.Content,
                title = PREVIEW_TITLE,
                selectedTopics = listOf(previewTopics[0], previewTopics[1], previewTopics[2]),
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
            SubmitTalkUiState(loading = true),
            SubmitTalkUiState(loading = false, error = true),
            SubmitTalkUiState(loading = false, error = true, offline = true),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                mode = SubmitMode.EditSubmitted,
                title = PREVIEW_TITLE,
            ),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                mode = SubmitMode.EditSubmitted,
                currentStep = SubmitTalkStep.Materials,
                slideDeckLink = "https://speakerdeck.com/amina/zero-recomposition",
                hasUnsavedChanges = true,
            ),
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                mode = SubmitMode.EditSubmitted,
                title = PREVIEW_TITLE,
                hasUnsavedChanges = true,
                showDiscardDialog = true,
            ),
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

private class SubmitTalkWidePreviewProvider : PreviewParameterProvider<SubmitTalkUiState> {
    override val values: Sequence<SubmitTalkUiState> =
        sequenceOf(
            // Expanded step 1: the tracks sit on the pitch, under the format cards.
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                topicsOnPitch = true,
                title = PREVIEW_TITLE,
                selectedTopics = listOf(previewTopics[0], previewTopics[1]),
            ),
            // Expanded step 1 at the topic limit: the fourth chip renders disabled.
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                topicsOnPitch = true,
                title = PREVIEW_TITLE,
                selectedTopics = listOf(previewTopics[0], previewTopics[1], previewTopics[2]),
            ),
            // Expanded step 2: no topics, since they were picked on the pitch.
            SubmitTalkUiState(
                loading = false,
                topics = previewTopics,
                topicsOnPitch = true,
                currentStep = SubmitTalkStep.Content,
                title = PREVIEW_TITLE,
                abstract = "We dissect Compose internals across high-throughput lists in a Nairobi fintech app.",
                takeaways = listOf("Zero-recomposition state with strong skipping", "Baseline Profiles on low-spec devices"),
                level = TalkLevel.Intermediate,
                selectedTopics = listOf(previewTopics[0], previewTopics[1]),
            ),
        )
}

@Android254WidePreviews
@Composable
private fun SubmitTalkContentWidePreview(
    @PreviewParameter(SubmitTalkWidePreviewProvider::class) state: SubmitTalkUiState,
) {
    ScreenPreviewWrapper {
        SubmitTalkContent(state = state, onEvent = {})
    }
}

private const val PREVIEW_TITLE = "Zero-recomposition UI"

private fun screenTitle(editing: Boolean): StringResource =
    when (editing) {
        true -> Android254Strings.TalksEditTitle
        false -> Android254Strings.TalksSubmitTitle
    }
