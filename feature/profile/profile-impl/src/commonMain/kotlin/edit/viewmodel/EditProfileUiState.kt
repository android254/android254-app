package ke.kotlinke.android254.feature.profile.impl.edit.viewmodel

import ke.kotlinke.android254.core.domain.result.DomainResult

data class EditProfileUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val avatarUrl: String? = null,
    val savedName: String = "",
    val githubHandle: String = "",
    val chapterCity: String? = null,
    val form: EditProfileForm = EditProfileForm(),
    val nameMissing: Boolean = false,
    val linkedinInvalid: Boolean = false,
    val xInvalid: Boolean = false,
    val websiteInvalid: Boolean = false,
    val hasOwnPhoto: Boolean = false,
    val savingPhoto: Boolean = false,
    val saving: Boolean = false,
    val confirmDiscard: Boolean = false,
)

data class EditProfileForm(
    val name: String = "",
    val role: String = "",
    val location: String = "",
    val linkedin: String = "",
    val x: String = "",
    val website: String = "",
    val showInNetwork: Boolean = true,
    val openToWork: Boolean = false,
    val openToCollaborate: Boolean = false,
    val mentor: Boolean = false,
)

enum class EditProfileField {
    Name,
    Role,
    Location,
    Linkedin,
    X,
    Website,
}

enum class EditProfileChoice {
    ShowInNetwork,
    OpenToWork,
    OpenToCollaborate,
    Mentor,
}

sealed interface EditProfileEvent {
    data class TextChanged(
        val field: EditProfileField,
        val text: String,
    ) : EditProfileEvent

    data class ChoiceToggled(
        val choice: EditProfileChoice,
    ) : EditProfileEvent

    class PhotoPicked(
        val photo: DomainResult<ByteArray>,
    ) : EditProfileEvent

    data object GithubPhotoClicked : EditProfileEvent

    data object SaveClicked : EditProfileEvent

    data object BackClicked : EditProfileEvent

    data object DiscardConfirmed : EditProfileEvent

    data object DiscardDismissed : EditProfileEvent

    data object RetryClicked : EditProfileEvent
}

sealed interface EditProfileEffect {
    data object Close : EditProfileEffect

    data object Saved : EditProfileEffect

    data class SaveFailed(
        val offline: Boolean,
    ) : EditProfileEffect

    data object PhotoSaved : EditProfileEffect

    data class PhotoFailed(
        val offline: Boolean,
    ) : EditProfileEffect

    data object PhotoUnreadable : EditProfileEffect
}
