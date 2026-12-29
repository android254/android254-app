package ke.kotlinke.android254.feature.people.impl.network

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.people.api.ConnectionRequestsKey
import ke.kotlinke.android254.feature.people.api.ConnectionsKey
import ke.kotlinke.android254.feature.people.api.MemberProfileKey
import ke.kotlinke.android254.feature.people.impl.PeopleLabels
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectKey
import ke.kotlinke.android254.feature.quickconnect.api.QuickConnectSource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val NAME_TOKEN = "{name}"

/**
 * The Developer network screen: builds its ViewModel, hands it the resolved strings, shows its toasts, navigates to a
 * member's profile, and renders [DeveloperNetworkContent].
 */
@Composable
internal fun DeveloperNetworkRoute() {
    val viewModel: DeveloperNetworkViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val members = viewModel.members.collectAsLazyPagingItems()
    val labels = rememberPeopleLabels()
    LaunchedEffect(labels) {
        viewModel.onEvent(DeveloperNetworkEvent.LabelsResolved(labels))
    }
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val signInMessage = stringResource(Android254Strings.PeopleToastSignInToConnect)
    val requestSent = stringResource(Android254Strings.PeopleToastRequestSent, NAME_TOKEN)
    val nowConnected = stringResource(Android254Strings.PeopleToastNowConnected, NAME_TOKEN)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is DeveloperNetworkEffect.NavigateToMember -> {
                navigator.push(MemberProfileKey(effect.memberId.value))
            }

            DeveloperNetworkEffect.SignInToConnect -> {
                toasts.show(ToastMessage(signInMessage, ToastTone.Info))
            }

            DeveloperNetworkEffect.OpenConnectionRequests -> {
                navigator.push(ConnectionRequestsKey)
            }

            DeveloperNetworkEffect.OpenQuickConnect -> {
                navigator.push(QuickConnectKey(QuickConnectSource.People))
            }

            DeveloperNetworkEffect.OpenConnections -> {
                navigator.push(ConnectionsKey)
            }

            is DeveloperNetworkEffect.RequestSent -> {
                toasts.show(ToastMessage(requestSent.replace(NAME_TOKEN, effect.firstName)))
            }

            is DeveloperNetworkEffect.NowConnected -> {
                toasts.show(ToastMessage(nowConnected.replace(NAME_TOKEN, effect.firstName)))
            }
        }
    }
    val message = networkMessage(members.loadState.refresh, members.itemCount, state.query, state.filter, state.offline, state.guest)
    DeveloperNetworkContent(
        state = state,
        members = members,
        message = message,
        onEvent = viewModel::onEvent,
    )
}

/** The people strings, resolved from resources. The templates carry [PeopleLabels.COUNT_TOKEN] for the number. */
@Composable
internal fun rememberPeopleLabels(): PeopleLabels =
    PeopleLabels(
        openToWork = stringResource(Android254Strings.PeopleOpenToWork),
        sharedCount = stringResource(Android254Strings.PeopleSharedCount),
        sharedTopicsOne = stringResource(Android254Strings.PeopleSharedTopicsOne),
        sharedTopicsMany = stringResource(Android254Strings.PeopleSharedTopicsMany),
        upcoming = stringResource(Android254Strings.PeopleTalkUpcoming),
        past = stringResource(Android254Strings.PeopleTalkPast),
        minutes = stringResource(Android254Strings.PeopleTalkMinutes),
    )
