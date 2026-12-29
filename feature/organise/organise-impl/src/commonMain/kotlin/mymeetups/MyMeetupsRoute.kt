package ke.kotlinke.android254.feature.organise.impl.mymeetups

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MyMeetupsEffect
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MyMeetupsEvent
import ke.kotlinke.android254.feature.organise.impl.mymeetups.viewmodel.MyMeetupsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MyMeetupsRoute() {
    val viewModel: MyMeetupsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val copiedMessage = stringResource(Android254Strings.OrganiseCalendarCopied)
    val copyFailedMessage = stringResource(Android254Strings.OrganiseCalendarCopyFailed)
    val refreshFailedMessage = stringResource(Android254Strings.OrganiseRefreshFailed)
    val serverErrorMessage = stringResource(Android254Strings.OrganiseServerError)
    LaunchedEffect(viewModel) { viewModel.onEvent(MyMeetupsEvent.Opened) }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MyMeetupsEffect.Navigate -> navigator.push(effect.key)
            MyMeetupsEffect.CalendarCopied -> toasts.show(ToastMessage(copiedMessage, ToastTone.Success))
            MyMeetupsEffect.CalendarCopyFailed -> toasts.show(ToastMessage(copyFailedMessage, ToastTone.Error))
            is MyMeetupsEffect.RefreshFailed -> toasts.show(ToastMessage(refreshFailedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
        }
    }
    MyMeetupsContent(state = state, onEvent = viewModel::onEvent, onBack = { navigator.goBack() })
}
