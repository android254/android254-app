package ke.kotlinke.android254.feature.events.impl.session

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.events.impl.session.viewmodel.SessionDetailEffect
import ke.kotlinke.android254.feature.events.impl.session.viewmodel.SessionDetailEvent
import ke.kotlinke.android254.feature.events.impl.session.viewmodel.SessionDetailViewModel
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun SessionDetailRoute(sessionId: String) {
    val viewModel: SessionDetailViewModel = koinViewModel(key = sessionId) { parametersOf(SessionId(sessionId)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val openLinkFailed = stringResource(Android254Strings.SessionDetailToastOpenLinkFailed)
    val saveFailed = stringResource(Android254Strings.SessionDetailToastSaveFailed)
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(SessionDetailEvent.Shown)
        onPauseOrDispose { viewModel.onEvent(SessionDetailEvent.Hidden) }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SessionDetailEffect.OpenMember -> {
                navigator.push(MemberProfileKey(effect.memberId.value))
            }

            is SessionDetailEffect.OpenLink -> {
                @Suppress("TooGenericExceptionCaught")
                try {
                    uriHandler.openUri(effect.url)
                } catch (_: Exception) {
                    toasts.show(ToastMessage(openLinkFailed, ToastTone.Error))
                }
            }

            SessionDetailEffect.SaveFailed -> {
                toasts.show(ToastMessage(saveFailed, ToastTone.Error))
            }
        }
    }
    SessionDetailContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
