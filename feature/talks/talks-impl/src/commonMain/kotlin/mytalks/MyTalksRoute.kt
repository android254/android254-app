package ke.kotlinke.android254.feature.talks.impl.mytalks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksEffect
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksMessage
import ke.kotlinke.android254.feature.talks.impl.mytalks.viewmodel.MyTalksViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MyTalksRoute() {
    val viewModel: MyTalksViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val items = viewModel.rows.collectAsLazyPagingItems()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val deletedMessage = stringResource(Android254Strings.TalksDeleteDeleted)
    val deleteFailedMessage = stringResource(Android254Strings.TalksDeleteFailed)
    val deleteRefusedMessage = stringResource(Android254Strings.TalksDeleteAccepted)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MyTalksEffect.Navigate -> {
                navigator.push(effect.key)
            }

            is MyTalksEffect.ShowToast -> {
                val (text, tone) =
                    when (effect.message) {
                        MyTalksMessage.Deleted -> deletedMessage to ToastTone.Success
                        MyTalksMessage.DeleteFailed -> deleteFailedMessage to ToastTone.Error
                        MyTalksMessage.ServerFailed -> serverErrorMessage to ToastTone.Error
                        MyTalksMessage.DeleteRefused -> deleteRefusedMessage to ToastTone.Error
                    }
                toasts.show(ToastMessage(message = text, tone = tone))
            }
        }
    }
    MyTalksContent(
        state = state,
        items = items,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
