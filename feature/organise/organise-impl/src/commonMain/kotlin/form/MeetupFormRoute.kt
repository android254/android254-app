package ke.kotlinke.android254.feature.organise.impl.form

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.photo.PhotoShape
import ke.kotlinke.android254.core.platform.photo.rememberPhotoPicker
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.organise.api.ManageMeetupKey
import ke.kotlinke.android254.feature.organise.api.MeetupFormKey
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormEffect
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormEvent
import ke.kotlinke.android254.feature.organise.impl.form.viewmodel.MeetupFormViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun MeetupFormRoute(key: MeetupFormKey) {
    val viewModel: MeetupFormViewModel = koinViewModel(parameters = { parametersOf(key) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val createdMessage = stringResource(Android254Strings.OrganiseFormCreated)
    val savedMessage = stringResource(Android254Strings.OrganiseFormSaved)
    val withoutPosterMessage = stringResource(Android254Strings.OrganiseFormSavedWithoutPoster)
    val checkMessage = stringResource(Android254Strings.OrganiseFormCheck)
    val failedMessage = stringResource(Android254Strings.OrganiseFormSaveFailed)
    val serverErrorMessage = stringResource(Android254Strings.OrganiseServerError)
    val refusedMessage = stringResource(Android254Strings.OrganiseFormSaveRefused)
    val unreadableMessage = stringResource(Android254Strings.OrganiseFormPosterUnreadable)
    val posterPicker = rememberPhotoPicker(PhotoShape.Poster) { poster -> viewModel.onEvent(MeetupFormEvent.PosterPicked(poster.getOrNull())) }
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { viewModel.onEvent(MeetupFormEvent.BackClicked) },
    )
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            MeetupFormEffect.Close -> {
                navigator.goBack()
            }

            is MeetupFormEffect.Saved -> {
                val message =
                    when {
                        !effect.posterSaved -> ToastMessage(withoutPosterMessage, ToastTone.Error)
                        effect.isNew -> ToastMessage(createdMessage, ToastTone.Success)
                        else -> ToastMessage(savedMessage, ToastTone.Success)
                    }
                toasts.showAppScoped(message)
                navigator.goBack()
                if (effect.isNew) {
                    navigator.push(ManageMeetupKey(effect.eventId))
                }
            }

            MeetupFormEffect.CheckAnswers -> {
                toasts.show(ToastMessage(checkMessage, ToastTone.Error))
            }

            is MeetupFormEffect.SaveFailed -> {
                toasts.show(ToastMessage(failedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }

            MeetupFormEffect.SaveRefused -> {
                toasts.show(ToastMessage(refusedMessage, ToastTone.Error))
            }

            MeetupFormEffect.PosterUnreadable -> {
                toasts.show(ToastMessage(unreadableMessage, ToastTone.Error))
            }
        }
    }
    MeetupFormContent(state = state, onEvent = viewModel::onEvent, onPickPoster = posterPicker::pick)
}
