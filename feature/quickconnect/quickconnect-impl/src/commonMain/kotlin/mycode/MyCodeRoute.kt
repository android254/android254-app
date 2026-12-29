package ke.kotlinke.android254.feature.quickconnect.impl.mycode

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCodeEffect
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCodeToast
import ke.kotlinke.android254.feature.quickconnect.impl.mycode.viewmodel.MyCodeViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MyCodeRoute(modifier: Modifier = Modifier) {
    val viewModel: MyCodeViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toasts = rememberToastController()
    val resetMessage = stringResource(Android254Strings.QuickConnectToastReset)
    val resetFailedMessage = stringResource(Android254Strings.QuickConnectToastResetFailed)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MyCodeEffect.ShowToast -> {
                val toast =
                    when (effect.kind) {
                        MyCodeToast.Reset -> ToastMessage(resetMessage, ToastTone.Info)
                        MyCodeToast.ResetFailed -> ToastMessage(resetFailedMessage, ToastTone.Error)
                    }
                toasts.show(toast)
            }
        }
    }
    MyCodeContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}
