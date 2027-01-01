package ke.kotlinke.android254.feature.profile.impl.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalHasUnreadNotifications
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.navigation.LocalOpenNotifications
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileEffect
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileEvent
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileMessage
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileViewModel
import ke.kotlinke.android254.feature.profile.impl.topics.EditTopicsRoute
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ProfileRoute() {
    val viewModel: ProfileViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val talks = viewModel.talks.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    val openNotifications = LocalOpenNotifications.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val signInFailedMessage = stringResource(Android254Strings.ProfileSignInFailed)
    val signOutFailedMessage = stringResource(Android254Strings.ProfileSignOutFailed)
    val openLinkFailedMessage = stringResource(Android254Strings.ProfileOpenLinkFailed)
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(ProfileEvent.Shown)
        onPauseOrDispose { viewModel.onEvent(ProfileEvent.Hidden) }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ProfileEffect.Navigate -> {
                navigator.push(effect.key)
            }

            is ProfileEffect.OpenUrl -> {
                @Suppress("TooGenericExceptionCaught")
                try {
                    uriHandler.openUri(effect.url)
                } catch (_: Exception) {
                    toasts.show(ToastMessage(openLinkFailedMessage, ToastTone.Error))
                }
            }

            is ProfileEffect.ShowMessage -> {
                when (effect.message) {
                    ProfileMessage.SignInFailed -> toasts.show(ToastMessage(signInFailedMessage, ToastTone.Error))
                    ProfileMessage.SignOutFailed -> toasts.show(ToastMessage(signOutFailedMessage, ToastTone.Error))
                }
            }
        }
    }
    ProfileContent(
        state = state,
        talks = talks.toProfileTalks(),
        onEvent = viewModel::onEvent,
        onRetryTalks = talks::retry,
        onOpenNotifications = openNotifications,
        hasUnreadNotifications = LocalHasUnreadNotifications.current,
    )
    if (state.editingTopics) {
        EditTopicsRoute(onClose = { viewModel.onEvent(ProfileEvent.TopicsSheetClosed) })
    }
}
