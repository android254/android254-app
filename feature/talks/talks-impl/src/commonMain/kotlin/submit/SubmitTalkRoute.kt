package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.layout.WideLayout
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.talks.api.TalkDetailsKey
import ke.kotlinke.android254.feature.talks.impl.invite.InviteSpeakerSheet
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Submit a talk screen: builds its ViewModel from the injected repositories, shows its toasts, and leaves the flow
 * through [LocalNavigator]. It renders [SubmitTalkContent], and the invite sheet over it while the author invites; when
 * the sheet closes the ViewModel reads the panel again.
 */
@Composable
internal fun SubmitTalkRoute(submissionId: TalkSubmissionId? = null) {
    val viewModel: SubmitTalkViewModel = koinViewModel { parametersOf(submissionId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onPitch = rememberWideLayout() == WideLayout.Expanded
    LaunchedEffect(onPitch) {
        viewModel.onEvent(SubmitTalkEvent.TopicsPlacementChanged(onPitch))
    }
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    var inviteSheetFor by remember { mutableStateOf<TalkSubmissionId?>(null) }
    val draftSavedMessage = stringResource(Android254Strings.TalksSubmitDraftSaved)
    val saveFailedMessage = stringResource(Android254Strings.TalksSubmitSaveFailed)
    val submitFailedMessage = stringResource(Android254Strings.TalksSubmitSubmitFailed)
    val submittedMessage = stringResource(Android254Strings.TalksSubmitSubmitted)
    val submittedQueuedMessage = stringResource(Android254Strings.TalksSubmitSubmittedQueued)
    val changesSavedMessage = stringResource(Android254Strings.TalksSubmitChangesSaved)
    val changesSaveFailedMessage = stringResource(Android254Strings.TalksSubmitChangesSaveFailed)
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = state.mode == SubmitMode.EditSubmitted,
        onBackCompleted = { viewModel.onEvent(SubmitTalkEvent.Back) },
    )
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SubmitTalkEffect.Close -> {
                navigator.goBack()
            }

            is SubmitTalkEffect.OpenDetails -> {
                // Pop the form and push its Talk details, so Back from the details goes to where the flow was opened.
                navigator.goBack()
                navigator.push(TalkDetailsKey(submissionId = effect.submissionId.value))
            }

            is SubmitTalkEffect.ReplaceWith -> {
                navigator.goBack()
                navigator.push(effect.key)
            }

            is SubmitTalkEffect.OpenInviteSheet -> {
                inviteSheetFor = effect.submissionId
            }

            is SubmitTalkEffect.ShowToast -> {
                val (text, tone) =
                    when (effect.message) {
                        SubmitTalkMessage.DraftSaved -> draftSavedMessage to ToastTone.Success
                        SubmitTalkMessage.SaveFailed -> saveFailedMessage to ToastTone.Error
                        SubmitTalkMessage.SubmitFailed -> submitFailedMessage to ToastTone.Error
                        SubmitTalkMessage.Submitted -> submittedMessage to ToastTone.Success
                        SubmitTalkMessage.SubmittedQueued -> submittedQueuedMessage to ToastTone.Success
                        SubmitTalkMessage.ChangesSaved -> changesSavedMessage to ToastTone.Success
                        SubmitTalkMessage.ChangesSaveFailed -> changesSaveFailedMessage to ToastTone.Error
                    }
                val toast = ToastMessage(message = text, tone = tone)
                when (effect.message) {
                    // The form can close right after these, so they have to outlive it.
                    SubmitTalkMessage.DraftSaved,
                    SubmitTalkMessage.Submitted,
                    SubmitTalkMessage.SubmittedQueued,
                    SubmitTalkMessage.ChangesSaved,
                    -> toasts.showAppScoped(toast)

                    else -> toasts.show(toast)
                }
            }
        }
    }
    SubmitTalkContent(state = state, onEvent = viewModel::onEvent)
    inviteSheetFor?.let { submissionId ->
        InviteSpeakerSheet(
            submissionId = submissionId,
            onDismiss = {
                inviteSheetFor = null
                viewModel.onEvent(SubmitTalkEvent.InvitesChanged)
            },
        )
    }
}
