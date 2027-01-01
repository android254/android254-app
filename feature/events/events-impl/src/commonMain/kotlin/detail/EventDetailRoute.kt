package ke.kotlinke.android254.feature.events.impl.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.EventId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.permission.NotificationPermissionStatus
import ke.kotlinke.android254.core.platform.permission.rememberNotificationPermission
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.checkin.api.CheckInKey
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.events.api.TicketKey
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailEffect
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailEvent
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailUiState
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventDetailViewModel
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventUpdatesEvent
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.EventUpdatesViewModel
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.RsvpSignInEffect
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.RsvpSignInEvent
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.RsvpSignInViewModel
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.SavedSessionsEffect
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.SavedSessionsEvent
import ke.kotlinke.android254.feature.events.impl.detail.viewmodel.SavedSessionsViewModel
import ke.kotlinke.android254.feature.organise.api.ManageMeetupKey
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EventDetailRoute(eventId: String) {
    val id = EventId(eventId)
    val viewModel: EventDetailViewModel = koinViewModel(key = id.value) { parametersOf(id) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updatesViewModel: EventUpdatesViewModel = koinViewModel(key = "updates-${id.value}") { parametersOf(id) }
    val updates by updatesViewModel.state.collectAsStateWithLifecycle()
    val savedSessionsViewModel: SavedSessionsViewModel = koinViewModel()
    val savedSessions by savedSessionsViewModel.state.collectAsStateWithLifecycle()
    val signInViewModel: RsvpSignInViewModel = koinViewModel()
    val signIn by signInViewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val notificationPermission = rememberNotificationPermission()
    var celebrationActionId by remember { mutableLongStateOf(0L) }
    val refreshFailedMessage = stringResource(Android254Strings.EventDetailRefreshFailed)
    val calendarFailedMessage = stringResource(Android254Strings.EventDetailCalendarFailed)
    val waitlistPromotedMessage = stringResource(Android254Strings.EventDetailWaitlistPromoted)
    val viewTicketLabel = stringResource(Android254Strings.EventDetailViewTicket)
    val saveFailedMessage = stringResource(Android254Strings.SessionDetailToastSaveFailed)
    val signInFailedMessage = stringResource(Android254Strings.ProfileSignInFailed)
    val openLinkFailedMessage = stringResource(Android254Strings.ProfileOpenLinkFailed)

    val isOnline = (state as? EventDetailUiState.Content)?.isOnline
    val signInBody =
        if (isOnline == true) {
            Android254Strings.EventDetailOnlineSignInBody
        } else {
            Android254Strings.EventDetailSignInBody
        }

    @Suppress("TooGenericExceptionCaught")
    fun openLink(url: String) {
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
            toasts.show(ToastMessage(openLinkFailedMessage, tone = ToastTone.Error))
        }
    }

    LaunchedEffect(id) { viewModel.onEvent(EventDetailEvent.EventChanged(id)) }
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(EventDetailEvent.Resumed)
        onPauseOrDispose { viewModel.onEvent(EventDetailEvent.Paused) }
    }
    LifecycleResumeEffect(updatesViewModel, (state as? EventDetailUiState.Content)?.rsvp) {
        updatesViewModel.onEvent(EventUpdatesEvent.Shown)
        onPauseOrDispose { updatesViewModel.onEvent(EventUpdatesEvent.Hidden) }
    }
    LifecycleResumeEffect(signInViewModel) {
        signInViewModel.onEvent(RsvpSignInEvent.Shown)
        onPauseOrDispose { signInViewModel.onEvent(RsvpSignInEvent.Hidden) }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is EventDetailEffect.PlayCelebration -> {
                celebrationActionId = effect.actionId
            }

            EventDetailEffect.RefreshFailed -> {
                toasts.show(ToastMessage(refreshFailedMessage, tone = ToastTone.Error))
            }

            EventDetailEffect.AddToCalendarFailed -> {
                toasts.show(ToastMessage(calendarFailedMessage, tone = ToastTone.Error))
            }

            EventDetailEffect.OpenCheckIn -> {
                navigator.push(CheckInKey(id.value))
            }

            EventDetailEffect.OpenManage -> {
                navigator.push(ManageMeetupKey(id.value))
            }

            EventDetailEffect.AskForNotifications -> {
                if (notificationPermission.status == NotificationPermissionStatus.NotGranted) {
                    notificationPermission.request()
                    viewModel.onEvent(EventDetailEvent.NotificationPromptShown)
                }
            }

            EventDetailEffect.SignInToRsvp -> {
                signInViewModel.onEvent(RsvpSignInEvent.SignInNeeded)
            }

            is EventDetailEffect.OpenLink -> {
                openLink(effect.url)
            }

            EventDetailEffect.WaitlistPromoted -> {
                val openTicket = { navigator.push(TicketKey(id.value)) }
                toasts.show(
                    ToastMessage(
                        message = waitlistPromotedMessage,
                        tone = ToastTone.Celebrate,
                        actionLabel = viewTicketLabel.takeIf { isOnline == false },
                        onAction = openTicket.takeIf { isOnline == false },
                    ),
                )
            }
        }
    }

    CollectEffects(savedSessionsViewModel.effects) { effect ->
        when (effect) {
            SavedSessionsEffect.SaveFailed -> toasts.show(ToastMessage(saveFailedMessage, tone = ToastTone.Error))
        }
    }

    CollectEffects(signInViewModel.effects) { effect ->
        when (effect) {
            is RsvpSignInEffect.OpenSignIn -> {
                openLink(effect.url)
            }

            RsvpSignInEffect.SignInFailed -> {
                toasts.show(ToastMessage(signInFailedMessage, tone = ToastTone.Error))
            }
        }
    }

    EventDetailContent(
        state = state,
        onBack = { navigator.goBack() },
        onRetry = { viewModel.onEvent(EventDetailEvent.Retry) },
        onEvent = viewModel::onEvent,
        onSessionClick = { navigator.push(SessionDetailKey(it.value)) },
        onShowTicket = { navigator.push(TicketKey(id.value)) },
        updates = updates.updates,
        savedSessionIds = savedSessions.savedIds,
        onSaveSession = { savedSessionsViewModel.onEvent(SavedSessionsEvent.SaveToggled(it)) },
        celebrationActionId = celebrationActionId.takeIf { it > 0L },
    )
    if (signIn.asking) {
        ConfirmDialog(
            title = stringResource(Android254Strings.EventDetailSignInTitle),
            body = stringResource(signInBody),
            confirmLabel = stringResource(Android254Strings.EventDetailSignInAction),
            dismissLabel = stringResource(Android254Strings.EventDetailSignInNotNow),
            onConfirm = { signInViewModel.onEvent(RsvpSignInEvent.SignInClicked) },
            onDismiss = { signInViewModel.onEvent(RsvpSignInEvent.Dismissed) },
            icon = Android254Icons.BrandGithub,
        )
    }
}
