package ke.kotlinke.android254.feature.organise.impl.updates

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
import ke.kotlinke.android254.feature.organise.impl.updates.viewmodel.MeetupUpdatesEffect
import ke.kotlinke.android254.feature.organise.impl.updates.viewmodel.MeetupUpdatesEvent
import ke.kotlinke.android254.feature.organise.impl.updates.viewmodel.MeetupUpdatesViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun MeetupUpdatesRoute(eventId: EventId) {
    val viewModel: MeetupUpdatesViewModel = koinViewModel(parameters = { parametersOf(eventId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val scope = rememberCoroutineScope()
    val refusedMessage = stringResource(Android254Strings.OrganiseUpdatesRefused)
    val failedMessage = stringResource(Android254Strings.OrganiseActionFailed)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    LaunchedEffect(viewModel) { viewModel.onEvent(MeetupUpdatesEvent.Opened) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MeetupUpdatesEffect.Sent -> {
                scope.launch {
                    val message = getPluralString(Android254Strings.OrganiseUpdatesSent, effect.notifiedCount, effect.notifiedCount)
                    toasts.show(ToastMessage(message, ToastTone.Success))
                }
            }

            MeetupUpdatesEffect.SendRefused -> {
                toasts.show(ToastMessage(refusedMessage, ToastTone.Error))
            }

            is MeetupUpdatesEffect.SendFailed -> {
                toasts.show(ToastMessage(failedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }
        }
    }
    MeetupUpdatesContent(state = state, onEvent = viewModel::onEvent, onBack = { navigator.goBack() })
}
