package ke.kotlinke.android254.feature.people.impl.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.events.api.SessionDetailKey
import ke.kotlinke.android254.feature.people.impl.network.rememberPeopleLabels
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The Member profile screen: builds its ViewModel for [memberId], hands it the resolved strings, shows its toasts,
 * opens links, goes back, and renders [MemberProfileContent].
 */
@Composable
internal fun MemberProfileRoute(memberId: String) {
    val viewModel: MemberProfileViewModel = koinViewModel(key = memberId) { parametersOf(MemberId(memberId)) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val labels = rememberPeopleLabels()
    LaunchedEffect(labels) {
        viewModel.onEvent(MemberProfileEvent.LabelsResolved(labels))
    }
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val toasts = rememberToastController()
    val signIn = stringResource(Android254Strings.PeopleToastSignInToConnect)
    val requestSent = stringResource(Android254Strings.PeopleToastRequestSent, NAME_TOKEN)
    val nowConnected = stringResource(Android254Strings.PeopleToastNowConnected, NAME_TOKEN)
    val requestIgnored = stringResource(Android254Strings.PeopleToastRequestIgnored, NAME_TOKEN)
    val requestWithdrawn = stringResource(Android254Strings.PeopleToastRequestWithdrawn, NAME_TOKEN)
    val undo = stringResource(Android254Strings.PeopleToastUndo)
    val reportSent = stringResource(Android254Strings.PeopleToastReportSent)
    val blocked = stringResource(Android254Strings.PeopleToastBlocked, NAME_TOKEN)
    val somethingWrong = stringResource(Android254Strings.PeopleToastSomethingWrong)
    val removeFailed = stringResource(Android254Strings.PeopleToastRemoveFailed)
    val mentorshipSent = stringResource(Android254Strings.PeopleToastMentorshipSent)
    val mentorshipFailed = stringResource(Android254Strings.PeopleToastMentorshipFailed)
    val openLinkFailed = stringResource(Android254Strings.PeopleToastOpenLinkFailed)
    // The effect carries the name, so resolve the template once with a token and fill the name in on arrival.
    val alreadyAsked = stringResource(Android254Strings.PeopleToastMentorshipAlready, NAME_TOKEN)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is MemberProfileEffect.OpenUrl -> {
                @Suppress("TooGenericExceptionCaught")
                try {
                    uriHandler.openUri(effect.url)
                } catch (_: Exception) {
                    toasts.show(ToastMessage(openLinkFailed, ToastTone.Error))
                }
            }

            is MemberProfileEffect.OpenSession -> {
                navigator.push(SessionDetailKey(effect.sessionId.value))
            }

            MemberProfileEffect.SignInToConnect -> {
                toasts.show(ToastMessage(signIn, ToastTone.Info))
            }

            MemberProfileEffect.RemoveFailed -> {
                toasts.show(ToastMessage(removeFailed, ToastTone.Error))
            }

            MemberProfileEffect.MentorshipSent -> {
                toasts.show(ToastMessage(mentorshipSent, ToastTone.Success))
            }

            MemberProfileEffect.MentorshipFailed -> {
                toasts.show(ToastMessage(mentorshipFailed, ToastTone.Error))
            }

            is MemberProfileEffect.RequestSent -> {
                toasts.show(
                    ToastMessage(
                        message = requestSent.replace(NAME_TOKEN, effect.firstName),
                        actionLabel = undo,
                        onAction = { viewModel.onEvent(MemberProfileEvent.UndoRequest) },
                    ),
                )
            }

            is MemberProfileEffect.NowConnected -> {
                toasts.show(ToastMessage(nowConnected.replace(NAME_TOKEN, effect.firstName)))
            }

            is MemberProfileEffect.RequestIgnored -> {
                toasts.show(
                    ToastMessage(
                        message = requestIgnored.replace(NAME_TOKEN, effect.firstName),
                        tone = ToastTone.Info,
                        actionLabel = undo,
                        onAction = { viewModel.onEvent(MemberProfileEvent.UndoIgnore) },
                    ),
                )
            }

            is MemberProfileEffect.RequestWithdrawn -> {
                toasts.show(ToastMessage(requestWithdrawn.replace(NAME_TOKEN, effect.firstName), ToastTone.Success))
            }

            MemberProfileEffect.RequestActionFailed -> {
                toasts.show(ToastMessage(somethingWrong, ToastTone.Error))
            }

            MemberProfileEffect.ReportSent -> {
                toasts.show(ToastMessage(reportSent))
            }

            is MemberProfileEffect.Blocked -> {
                toasts.showAppScoped(ToastMessage(blocked.replace(NAME_TOKEN, effect.firstName), ToastTone.Success))
                navigator.goBack()
            }

            is MemberProfileEffect.MentorshipAlready -> {
                toasts.show(ToastMessage(alreadyAsked.replace(NAME_TOKEN, effect.firstName), ToastTone.Info))
            }
        }
    }
    MemberProfileContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = { navigator.goBack() },
    )
}

private const val NAME_TOKEN = "{name}"
