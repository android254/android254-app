package ke.kotlinke.android254.feature.organise.impl.session

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.organise.api.SessionFormKey
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SPEAKER_QUERY_MIN
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionFormEffect
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionFormEvent
import ke.kotlinke.android254.feature.organise.impl.session.viewmodel.SessionFormViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun SessionFormRoute(key: SessionFormKey) {
    val viewModel: SessionFormViewModel = koinViewModel(parameters = { parametersOf(key) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val found = viewModel.speakerResults.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val addedMessage = stringResource(Android254Strings.OrganiseSessionAdded)
    val savedMessage = stringResource(Android254Strings.OrganiseSessionSaved)
    val checkMessage = stringResource(Android254Strings.OrganiseFormCheck)
    val refusedMessage = stringResource(Android254Strings.OrganiseSessionGone)
    val failedMessage = stringResource(Android254Strings.OrganiseFormSaveFailed)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { viewModel.onEvent(SessionFormEvent.BackClicked) },
    )
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SessionFormEffect.Close -> {
                navigator.goBack()
            }

            is SessionFormEffect.Saved -> {
                toasts.showAppScoped(ToastMessage(addedMessage.takeIf { effect.isNew } ?: savedMessage, ToastTone.Success))
                navigator.goBack()
            }

            SessionFormEffect.CheckAnswers -> {
                toasts.show(ToastMessage(checkMessage, ToastTone.Error))
            }

            SessionFormEffect.SaveRefused -> {
                toasts.show(ToastMessage(refusedMessage, ToastTone.Error))
            }

            is SessionFormEffect.SaveFailed -> {
                toasts.show(ToastMessage(failedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }
        }
    }
    SessionFormContent(state = state, results = found.toResults(state.speakerQuery), onEvent = viewModel::onEvent, onRetrySearch = found::retry)
}

private fun LazyPagingItems<Member>.toResults(query: String): SpeakerResults =
    when {
        query.trim().length < SPEAKER_QUERY_MIN -> SpeakerResults.Idle
        loadState.refresh is LoadState.Loading -> SpeakerResults.Loading
        loadState.refresh is LoadState.Error -> SpeakerResults.Failed
        else -> SpeakerResults.Found(itemSnapshotList.items.map { it.toMatch() })
    }

private fun Member.toMatch(): SpeakerMatch = SpeakerMatch(id = id, name = displayName, supporting = headline ?: "@$githubHandle", avatarUrl = avatarUrl)
