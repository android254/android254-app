package ke.kotlinke.android254.feature.organise.impl.agenda

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.permission.NotificationPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberNotificationPermission
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaEffect
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaEvent
import ke.kotlinke.android254.feature.organise.impl.agenda.viewmodel.AgendaViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun AgendaRoute(eventId: EventId) {
    val viewModel: AgendaViewModel = koinViewModel(parameters = { parametersOf(eventId) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val scope = rememberCoroutineScope()
    val notificationPermission = rememberNotificationPermission()
    val alertsBlocked = state.running && notificationPermission.status == NotificationPermissionStatus.NotGranted
    var askedForNotifications by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(alertsBlocked) {
        if (alertsBlocked && !askedForNotifications) {
            askedForNotifications = true
            notificationPermission.request()
        }
    }
    val breakSavedMessage = stringResource(Android254Strings.OrganiseBreakSaved)
    val timesSavedMessage = stringResource(Android254Strings.OrganiseTimesSaved)
    val removedMessage = stringResource(Android254Strings.OrganiseAgendaRemoved)
    val refusedMessage = stringResource(Android254Strings.OrganiseAgendaChanged)
    val failedMessage = stringResource(Android254Strings.OrganiseActionFailed)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(AgendaEvent.Opened)
        onPauseOrDispose { viewModel.onEvent(AgendaEvent.Paused) }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is AgendaEffect.Navigate -> {
                navigator.push(effect.key)
            }

            AgendaEffect.BreakSaved -> {
                toasts.show(ToastMessage(breakSavedMessage, ToastTone.Success))
            }

            is AgendaEffect.Started -> {
                scope.launch { toasts.show(ToastMessage(getString(Android254Strings.OrganiseOnNowStarted, effect.title), ToastTone.Success)) }
            }

            AgendaEffect.TimesSaved -> {
                toasts.show(ToastMessage(timesSavedMessage, ToastTone.Success))
            }

            AgendaEffect.Removed -> {
                toasts.show(ToastMessage(removedMessage, ToastTone.Success))
            }

            AgendaEffect.ChangeRefused -> {
                toasts.show(ToastMessage(refusedMessage, ToastTone.Error))
            }

            is AgendaEffect.ChangeFailed -> {
                toasts.show(ToastMessage(failedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }
        }
    }
    AgendaContent(
        state = state,
        alertsBlocked = alertsBlocked,
        onEvent = viewModel::onEvent,
        onOpenNotificationSettings = notificationPermission::openSettings,
        onBack = { navigator.goBack() },
    )
}
