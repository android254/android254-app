package ke.kotlinke.android254.feature.people.impl.connectionrequests

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ConnectionRequestsEffect
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ConnectionRequestsEvent
import ke.kotlinke.android254.feature.people.impl.connectionrequests.viewmodel.ConnectionRequestsViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val NAME_TOKEN = "{name}"

@Composable
internal fun ConnectionRequestsRoute() {
    val viewModel: ConnectionRequestsViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val nowConnected = stringResource(Android254Strings.PeopleToastNowConnected, NAME_TOKEN)
    val ignored = stringResource(Android254Strings.PeopleToastRequestIgnored, NAME_TOKEN)
    val blocked = stringResource(Android254Strings.PeopleToastBlocked, NAME_TOKEN)
    val view = stringResource(Android254Strings.PeopleToastView)
    val undo = stringResource(Android254Strings.PeopleToastUndo)
    val reportSent = stringResource(Android254Strings.PeopleToastReportSent)
    val somethingWrong = stringResource(Android254Strings.PeopleToastSomethingWrong)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ConnectionRequestsEffect.NowConnected -> {
                toasts.show(
                    ToastMessage(
                        message = nowConnected.replace(NAME_TOKEN, effect.firstName),
                        actionLabel = view,
                        onAction = { viewModel.onEvent(ConnectionRequestsEvent.View(effect.memberId)) },
                    ),
                )
            }

            is ConnectionRequestsEffect.Ignored -> {
                toasts.show(
                    ToastMessage(
                        message = ignored.replace(NAME_TOKEN, effect.firstName),
                        tone = ToastTone.Info,
                        actionLabel = undo,
                        onAction = { viewModel.onEvent(ConnectionRequestsEvent.UndoIgnore(effect.memberId)) },
                    ),
                )
            }

            ConnectionRequestsEffect.ReportSent -> {
                toasts.show(ToastMessage(reportSent))
            }

            is ConnectionRequestsEffect.Blocked -> {
                toasts.show(ToastMessage(blocked.replace(NAME_TOKEN, effect.firstName), ToastTone.Success))
            }

            ConnectionRequestsEffect.ActionFailed -> {
                toasts.show(ToastMessage(somethingWrong, ToastTone.Error))
            }

            is ConnectionRequestsEffect.OpenProfile -> {
                navigator.push(MemberProfileKey(effect.memberId.value))
            }
        }
    }
    ConnectionRequestsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}
