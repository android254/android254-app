package ke.kotlinke.android254.feature.organise.impl.meetup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.ManageMeetupEffect
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.ManageMeetupEvent
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.ManageMeetupViewModel
import ke.kotlinke.android254.feature.organise.impl.meetup.viewmodel.MeetupAction
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun ManageMeetupRoute(eventId: EventId) {
    val viewModel: ManageMeetupViewModel = koinViewModel(parameters = { parametersOf(eventId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val scope = rememberCoroutineScope()
    val publishedMessage = stringResource(Android254Strings.OrganisePublished)
    val cancelledMessage = stringResource(Android254Strings.OrganiseCancelled)
    val removedMessage = stringResource(Android254Strings.OrganiseRemoved)
    val failedMessage = stringResource(Android254Strings.OrganiseActionFailed)
    val refreshFailedMessage = stringResource(Android254Strings.OrganiseRefreshFailed)
    val serverErrorMessage = stringResource(Android254Strings.OrganiseServerError)
    val refusedMessages =
        mapOf(
            MeetupAction.Publish to stringResource(Android254Strings.OrganisePublishRefused),
            MeetupAction.Announce to stringResource(Android254Strings.OrganiseAnnounceRefused),
            MeetupAction.Cancel to stringResource(Android254Strings.OrganiseCancelRefused),
            MeetupAction.Remove to stringResource(Android254Strings.OrganiseRemoveRefused),
        )
    LaunchedEffect(viewModel) { viewModel.onEvent(ManageMeetupEvent.Opened) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ManageMeetupEffect.Navigate -> {
                navigator.push(effect.key)
            }

            ManageMeetupEffect.Published -> {
                toasts.show(ToastMessage(publishedMessage, ToastTone.Success))
            }

            is ManageMeetupEffect.Announced -> {
                scope.launch {
                    val message = getPluralString(Android254Strings.OrganiseAnnounced, effect.notifiedCount, effect.notifiedCount)
                    toasts.show(ToastMessage(message, ToastTone.Success))
                }
            }

            ManageMeetupEffect.Cancelled -> {
                toasts.show(ToastMessage(cancelledMessage, ToastTone.Success))
            }

            ManageMeetupEffect.Removed -> {
                toasts.showAppScoped(ToastMessage(removedMessage, ToastTone.Success))
                navigator.goBack()
            }

            is ManageMeetupEffect.ActionRefused -> {
                toasts.show(ToastMessage(refusedMessages.getValue(effect.action), ToastTone.Error))
            }

            is ManageMeetupEffect.ActionFailed -> {
                toasts.show(ToastMessage(failedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }

            is ManageMeetupEffect.RefreshFailed -> {
                toasts.show(ToastMessage(refreshFailedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }
        }
    }
    ManageMeetupContent(state = state, onEvent = viewModel::onEvent, onBack = { navigator.goBack() })
}
