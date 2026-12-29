package ke.kotlinke.android254.feature.profile.impl.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ke.kotlinke.android254.core.navigation.LocalNavigator
import ke.kotlinke.android254.core.platform.photo.PhotoShape
import ke.kotlinke.android254.core.platform.photo.rememberPhotoPicker
import ke.kotlinke.android254.core.ui.components.ToastTone
import ke.kotlinke.android254.core.ui.effects.CollectEffects
import ke.kotlinke.android254.core.ui.effects.ToastMessage
import ke.kotlinke.android254.core.ui.effects.rememberToastController
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileEffect
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileEvent
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun EditProfileRoute() {
    val viewModel: EditProfileViewModel = koinViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val toasts = rememberToastController()
    val savedMessage = stringResource(Android254Strings.EditProfileSaved)
    val saveFailedMessage = stringResource(Android254Strings.EditProfileSaveFailed)
    val photoSavedMessage = stringResource(Android254Strings.EditProfilePhotoSaved)
    val photoFailedMessage = stringResource(Android254Strings.EditProfilePhotoFailed)
    val photoUnreadableMessage = stringResource(Android254Strings.EditProfilePhotoUnreadable)
    val serverErrorMessage = stringResource(Android254Strings.ServerError)
    val photoPicker = rememberPhotoPicker(PhotoShape.Profile) { photo -> viewModel.onEvent(EditProfileEvent.PhotoPicked(photo)) }
    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        isBackEnabled = true,
        onBackCompleted = { viewModel.onEvent(EditProfileEvent.BackClicked) },
    )
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            EditProfileEffect.Close -> {
                navigator.goBack()
            }

            EditProfileEffect.Saved -> {
                toasts.showAppScoped(ToastMessage(savedMessage))
                navigator.goBack()
            }

            is EditProfileEffect.SaveFailed -> {
                toasts.show(ToastMessage(saveFailedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }

            EditProfileEffect.PhotoSaved -> {
                toasts.show(ToastMessage(photoSavedMessage, ToastTone.Success))
            }

            is EditProfileEffect.PhotoFailed -> {
                toasts.show(ToastMessage(photoFailedMessage.takeIf { effect.offline } ?: serverErrorMessage, ToastTone.Error))
            }

            EditProfileEffect.PhotoUnreadable -> {
                toasts.show(ToastMessage(photoUnreadableMessage, ToastTone.Error))
            }
        }
    }
    EditProfileContent(state = state, onEvent = viewModel::onEvent, onPickPhoto = photoPicker::pick)
}
