package ke.kotlinke.android254.feature.onboarding.impl.steps

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.StepProgressHeader
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254MotionTokens
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.core.ui.theme.MotionSpeed
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStep
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsEvent
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OnboardingStepsContent(
    state: OnboardingStepsUiState,
    onEvent: (OnboardingStepsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val layout = rememberWideLayout()
    val margin = layout.onboardingSideMargin()
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TopBar(
                    title = stringResource(Android254Strings.OnboardingStepsTitle),
                    onBack =
                        when (state.isFirstStep) {
                            true -> null
                            false -> ({ onEvent(OnboardingStepsEvent.Back) })
                        },
                )
                StepProgressHeader(
                    step = state.stepNumber,
                    total = state.stepCount,
                    label = stringResource(state.step.label),
                    modifier =
                        Modifier
                            .widthIn(max = MAX_CONTENT_WIDTH)
                            .fillMaxWidth()
                            .padding(top = Android254Theme.spacing.space8)
                            .padding(horizontal = margin - Android254Theme.spacing.screenMargin),
                )
            }
        },
        bottomBar = {
            BottomActionBar(
                secondaryLabel = stringResource(Android254Strings.OnboardingStepsSkip),
                onSecondary = { onEvent(OnboardingStepsEvent.Skip) },
                primaryLabel =
                    when (state.isLastStep) {
                        true -> stringResource(Android254Strings.OnboardingStepsEnterCommunity)
                        false -> stringResource(Android254Strings.OnboardingStepsContinue)
                    },
                onPrimary = { onEvent(OnboardingStepsEvent.Continue) },
                primaryEnabled = state.canContinue,
            )
        },
    ) { padding ->
        OnboardingStepTransition(state = state, margin = margin, padding = padding, onEvent = onEvent)
    }
    if (state.topicsSaved) {
        CompleteSheet(
            firstName = state.firstName,
            topicCount = state.savedTopicIds.size,
            onGoHome = { onEvent(OnboardingStepsEvent.GoHome) },
        )
    }
}

@Composable
private fun OnboardingStepTransition(
    state: OnboardingStepsUiState,
    margin: Dp,
    padding: PaddingValues,
    onEvent: (OnboardingStepsEvent) -> Unit,
) {
    val reduceMotion = Android254Theme.reduceMotion
    AnimatedContent(
        targetState = state.step,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            val towards =
                when (targetState.ordinal >= initialState.ordinal) {
                    true -> SlideDirection.Start
                    false -> SlideDirection.End
                }
            val slide = Android254MotionTokens.spatialSpec<IntOffset>(MotionSpeed.Default, reduceMotion)
            val fade = Android254MotionTokens.effectsSpec<Float>(MotionSpeed.Default, reduceMotion)
            (slideIntoContainer(towards, slide) + fadeIn(fade)) togetherWith
                (slideOutOfContainer(towards, slide) + fadeOut(fade))
        },
        label = "OnboardingStep",
    ) { step ->
        StepScroll(padding = padding, margin = margin) {
            when (step) {
                OnboardingStep.Chapter -> {
                    ChapterStep(
                        firstName = state.firstName,
                        chapters = state.chapters,
                        selectedChapterId = state.selectedChapterId,
                        onChapterSelect = { onEvent(OnboardingStepsEvent.ChapterSelected(it)) },
                    )
                }

                OnboardingStep.Stack -> {
                    StackStep(
                        firstName = state.firstName,
                        topics = state.topicsIn(TopicCategoryDomain.Stack),
                        selectedTopicIds = state.selectedTopicIds,
                        onTopicToggle = { onEvent(OnboardingStepsEvent.TopicToggled(it)) },
                    )
                }

                OnboardingStep.Architecture -> {
                    ArchitectureStep(
                        topics = state.topicsIn(TopicCategoryDomain.Architecture),
                        selectedTopicIds = state.selectedTopicIds,
                        onTopicToggle = { onEvent(OnboardingStepsEvent.TopicToggled(it)) },
                    )
                }

                OnboardingStep.Emerging -> {
                    EmergingStep(
                        firstName = state.firstName,
                        topics = state.topicsIn(TopicCategoryDomain.Emerging),
                        selectedTopicIds = state.selectedTopicIds,
                        onTopicToggle = { onEvent(OnboardingStepsEvent.TopicToggled(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StepScroll(
    padding: PaddingValues,
    margin: Dp,
    content: @Composable () -> Unit,
) {
    val spacing = Android254Theme.spacing
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            Modifier
                .widthIn(max = MAX_CONTENT_WIDTH)
                .fillMaxWidth()
                .padding(start = margin, end = margin, top = spacing.space8, bottom = spacing.space24),
        ) {
            content()
        }
    }
}

@Composable
private fun WideLayout.onboardingSideMargin(): Dp =
    when (this) {
        WideLayout.Medium -> Android254Theme.spacing.space24
        WideLayout.Compact, WideLayout.Expanded -> Android254Theme.spacing.screenMargin
    }

private val OnboardingStep.label: StringResource
    get() =
        when (this) {
            OnboardingStep.Chapter -> Android254Strings.OnboardingStepChapterLabel
            OnboardingStep.Stack -> Android254Strings.OnboardingStepStackLabel
            OnboardingStep.Architecture -> Android254Strings.OnboardingStepArchitectureLabel
            OnboardingStep.Emerging -> Android254Strings.OnboardingStepEmergingLabel
        }

private val MAX_CONTENT_WIDTH = 480.dp

private val previewState =
    OnboardingStepsUiState(
        firstName = "Zawadi",
        chapters = previewChapters,
        selectedChapterId = ChapterId("chapter-nairobi"),
        topics = previewStackTopics + previewArchitectureTopics + previewEmergingTopics,
        selectedTopicIds = (previewStackTopics.take(3) + previewArchitectureTopics.take(1)).map { it.id }.toSet(),
    )

private class OnboardingStepsPreviewProvider : PreviewParameterProvider<OnboardingStepsUiState> {
    override val values: Sequence<OnboardingStepsUiState> =
        sequenceOf(
            previewState,
            previewState.copy(firstName = null, selectedChapterId = null),
            previewState.copy(saving = true),
            previewState.copy(step = OnboardingStep.Stack),
            previewState.copy(step = OnboardingStep.Stack, selectedTopicIds = emptySet()),
            previewState.copy(step = OnboardingStep.Architecture),
            previewState.copy(step = OnboardingStep.Emerging),
        )
}

@Android254ScreenPreviews
@Composable
private fun OnboardingStepsContentPreview(
    @PreviewParameter(OnboardingStepsPreviewProvider::class) state: OnboardingStepsUiState,
) {
    ScreenPreviewWrapper {
        OnboardingStepsContent(state = state, onEvent = {})
    }
}

@Android254WidePreviews
@Composable
private fun OnboardingStepsContentWidePreview() {
    ScreenPreviewWrapper {
        OnboardingStepsContent(state = previewState, onEvent = {})
    }
}
