package ke.kotlinke.android254.feature.people.impl.blockedmembers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersEffect
import ke.kotlinke.android254.feature.people.impl.blockedmembers.viewmodel.BlockedMembersViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val NAME_TOKEN = "{name}"

@Composable
internal fun BlockedMembersRoute() {
    val viewModel: BlockedMembersViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val unblocked = stringResource(Android254Strings.PeopleToastUnblocked, NAME_TOKEN)
    val somethingWrong = stringResource(Android254Strings.PeopleToastSomethingWrong)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is BlockedMembersEffect.Unblocked -> toasts.show(ToastMessage(unblocked.replace(NAME_TOKEN, effect.firstName), ToastTone.Success))
            BlockedMembersEffect.UnblockFailed -> toasts.show(ToastMessage(somethingWrong, ToastTone.Error))
        }
    }
    BlockedMembersContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
