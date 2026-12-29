package ke.kotlinke.android254.feature.onboarding.impl.steps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsEffect
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsEvent
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsMessage
import ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel.OnboardingStepsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingStepsRoute() {
    val viewModel: OnboardingStepsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toasts = rememberToastController()
    val chapterSaveFailed = stringResource(Android254Strings.OnboardingChapterSaveFailed)
    val topicsSaveFailed = stringResource(Android254Strings.OnboardingTopicsSaveFailed)
    val completeFailed = stringResource(Android254Strings.OnboardingCompleteFailed)
    val serverError = stringResource(Android254Strings.ServerError)
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = !state.isFirstStep,
        onBackCompleted = { viewModel.onEvent(OnboardingStepsEvent.Back) },
    )
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OnboardingStepsEffect.ShowError -> {
                val message =
                    when (effect.message) {
                        OnboardingStepsMessage.ChapterSaveFailed -> chapterSaveFailed
                        OnboardingStepsMessage.TopicsSaveFailed -> topicsSaveFailed
                        OnboardingStepsMessage.CompleteFailed -> completeFailed
                        OnboardingStepsMessage.ServerFailed -> serverError
                    }
                toasts.show(ToastMessage(message = message, tone = ToastTone.Error))
            }
        }
    }
    OnboardingStepsContent(state = state, onEvent = viewModel::onEvent)
}
