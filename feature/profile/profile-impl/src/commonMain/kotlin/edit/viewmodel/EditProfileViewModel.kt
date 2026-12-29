package ke.kotlinke.android254.feature.profile.impl.edit.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileLink
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.people.hasOwnPhoto
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.map
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.profile.impl.edit.linkedinText
import ke.kotlinke.android254.feature.profile.impl.edit.linkedinUrl
import ke.kotlinke.android254.feature.profile.impl.edit.websiteText
import ke.kotlinke.android254.feature.profile.impl.edit.websiteUrl
import ke.kotlinke.android254.feature.profile.impl.edit.xText
import ke.kotlinke.android254.feature.profile.impl.edit.xUrl
import ke.kotlinke.android254.feature.profile.impl.toProfileUpdate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val MAX_NAME_LENGTH = 80
private const val MAX_ROLE_LENGTH = 120
private const val MAX_LOCATION_LENGTH = 80

class EditProfileViewModel(
    private val memberRepository: MemberRepository,
) : Android254ViewModel<EditProfileUiState, EditProfileEvent, EditProfileEffect>(EditProfileUiState()) {
    private var member: Member? = null
    private var savedForm = EditProfileForm()

    init {
        load()
    }

    override fun onEvent(event: EditProfileEvent) {
        when (event) {
            is EditProfileEvent.TextChanged -> changeText(event.field, event.text)
            is EditProfileEvent.ChoiceToggled -> toggle(event.choice)
            is EditProfileEvent.PhotoPicked -> setPhoto(event.photo)
            EditProfileEvent.GithubPhotoClicked -> savePhoto { memberRepository.removePhoto() }
            EditProfileEvent.SaveClicked -> save()
            EditProfileEvent.BackClicked -> back()
            EditProfileEvent.DiscardConfirmed -> discard()
            EditProfileEvent.DiscardDismissed -> setState { copy(confirmDiscard = false) }
            EditProfileEvent.RetryClicked -> load()
        }
    }

    private fun load() {
        setState { copy(loading = true, failed = false) }
        viewModelScope.launch {
            memberRepository
                .observeMe()
                .first()
                .onSuccess(::showForm)
                .onFailure { error -> setState { copy(loading = false, failed = true, offline = error == DomainError.Network) } }
        }
    }

    private fun showForm(me: Member) {
        member = me
        savedForm = me.toForm()
        setState {
            copy(
                loading = false,
                avatarUrl = me.avatarUrl,
                hasOwnPhoto = me.hasOwnPhoto(),
                savedName = me.displayName,
                githubHandle = me.githubHandle,
                chapterCity = me.homeChapter?.city,
                form = savedForm,
            )
        }
    }

    private fun setPhoto(photo: DomainResult<ByteArray>) {
        photo
            .onSuccess { jpeg -> savePhoto { memberRepository.setPhoto(jpeg) } }
            .onFailure { sendEffect(EditProfileEffect.PhotoUnreadable) }
    }

    private fun savePhoto(push: suspend () -> DomainResult<Member>) {
        if (state.value.savingPhoto) {
            return
        }
        setState { copy(savingPhoto = true) }
        viewModelScope.launch {
            push()
                .onSuccess { me ->
                    setState { copy(avatarUrl = me.avatarUrl, hasOwnPhoto = me.hasOwnPhoto()) }
                    sendEffect(EditProfileEffect.PhotoSaved)
                }.onFailure { sendEffect(EditProfileEffect.PhotoFailed(offline = it == DomainError.Network)) }
            setState { copy(savingPhoto = false) }
        }
    }

    private fun changeText(
        field: EditProfileField,
        text: String,
    ) {
        setState {
            when (field) {
                EditProfileField.Name -> copy(form = form.copy(name = text.take(MAX_NAME_LENGTH)), nameMissing = false)
                EditProfileField.Role -> copy(form = form.copy(role = text.take(MAX_ROLE_LENGTH)))
                EditProfileField.Location -> copy(form = form.copy(location = text.take(MAX_LOCATION_LENGTH)))
                EditProfileField.Linkedin -> copy(form = form.copy(linkedin = text), linkedinInvalid = false)
                EditProfileField.X -> copy(form = form.copy(x = text), xInvalid = false)
                EditProfileField.Website -> copy(form = form.copy(website = text), websiteInvalid = false)
            }
        }
    }

    private fun toggle(choice: EditProfileChoice) {
        setState {
            copy(
                form =
                    when (choice) {
                        EditProfileChoice.ShowInNetwork -> form.copy(showInNetwork = !form.showInNetwork)
                        EditProfileChoice.OpenToWork -> form.copy(openToWork = !form.openToWork)
                        EditProfileChoice.OpenToCollaborate -> form.copy(openToCollaborate = !form.openToCollaborate)
                        EditProfileChoice.Mentor -> form.copy(mentor = !form.mentor)
                    },
            )
        }
    }

    private fun back() {
        when {
            state.value.saving -> Unit
            state.value.form != savedForm -> setState { copy(confirmDiscard = true) }
            else -> sendEffect(EditProfileEffect.Close)
        }
    }

    private fun discard() {
        setState { copy(confirmDiscard = false) }
        sendEffect(EditProfileEffect.Close)
    }

    private fun save() {
        val me = member
        val current = state.value
        if (me == null || current.saving) {
            return
        }
        val form = current.form
        val linkedin = me.linkFor(ProfileLinkType.LinkedIn, form.linkedin, savedForm.linkedin, ::linkedinUrl)
        val x = me.linkFor(ProfileLinkType.X, form.x, savedForm.x, ::xUrl)
        val website = me.linkFor(ProfileLinkType.Website, form.website, savedForm.website, ::websiteUrl)
        val nameMissing = form.name.isBlank()
        val linkedinInvalid = linkedin is DomainResult.Failure
        val xInvalid = x is DomainResult.Failure
        val websiteInvalid = website is DomainResult.Failure
        setState { copy(nameMissing = nameMissing, linkedinInvalid = linkedinInvalid, xInvalid = xInvalid, websiteInvalid = websiteInvalid) }
        if (nameMissing || linkedinInvalid || xInvalid || websiteInvalid) {
            return
        }
        setState { copy(saving = true) }
        val links = me.links.filterNot { it.type in EDITED_LINKS } + listOfNotNull(linkedin.getOrNull(), x.getOrNull(), website.getOrNull())
        viewModelScope.launch {
            memberRepository
                .updateProfile(me.toUpdate(form, links))
                .onSuccess { sendEffect(EditProfileEffect.Saved) }
                .onFailure {
                    setState { copy(saving = false) }
                    sendEffect(EditProfileEffect.SaveFailed(offline = it == DomainError.Network))
                }
        }
    }
}

private val EDITED_LINKS = setOf(ProfileLinkType.LinkedIn, ProfileLinkType.X, ProfileLinkType.Website)

private fun Member.linkFor(
    type: ProfileLinkType,
    text: String,
    savedText: String,
    parse: (String) -> DomainResult<String>,
): DomainResult<ProfileLink?> =
    when {
        text == savedText -> DomainResult.Success(links.firstOrNull { it.type == type })
        text.isBlank() -> DomainResult.Success(null)
        else -> parse(text).map { ProfileLink(type, it) }
    }

private fun Member.toForm(): EditProfileForm =
    EditProfileForm(
        name = displayName,
        role = headline.orEmpty(),
        location = location.orEmpty(),
        linkedin = linkText(ProfileLinkType.LinkedIn, ::linkedinText),
        x = linkText(ProfileLinkType.X, ::xText),
        website = linkText(ProfileLinkType.Website, ::websiteText),
        showInNetwork = showInNetwork,
        openToWork = openToWork,
        openToCollaborate = openToCollaborate,
        mentor = acceptsMentees,
    )

private fun Member.linkText(
    type: ProfileLinkType,
    format: (String) -> String,
): String = links.firstOrNull { it.type == type }?.let { format(it.url) }.orEmpty()

private fun Member.toUpdate(
    form: EditProfileForm,
    links: List<ProfileLink>,
): ProfileUpdate =
    toProfileUpdate().copy(
        displayName = form.name.trim(),
        headline = form.role.trim().ifEmpty { null },
        links = links,
        location = form.location.trim(),
        showInNetwork = form.showInNetwork,
        openToWork = form.openToWork,
        openToCollaborate = form.openToCollaborate,
        acceptsMentees = form.mentor,
    )
