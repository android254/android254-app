package ke.kotlinke.android254.feature.profile.impl.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SelectableCard
import ke.kotlinke.android254.core.ui.components.SelectableCardControl
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TextField
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileChoice
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileEvent
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileField
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileForm
import ke.kotlinke.android254.feature.profile.impl.edit.viewmodel.EditProfileUiState
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 4

@Composable
internal fun EditProfileContent(
    state: EditProfileUiState,
    onEvent: (EditProfileEvent) -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val ready = !state.loading && !state.failed
    Android254Scaffold(
        modifier = modifier.imePadding(),
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.EditProfileTitle),
                onBack = { onEvent(EditProfileEvent.BackClicked) },
                navigationIcon = Android254Icons.Close,
                navigationDescription = stringResource(Android254Strings.TopBarClose),
            )
        },
        bottomBar = {
            BottomActionBar(
                secondaryLabel = stringResource(Android254Strings.EditProfileCancel),
                onSecondary = { onEvent(EditProfileEvent.BackClicked) },
                primaryLabel = stringResource(Android254Strings.EditProfileSave),
                onPrimary = { onEvent(EditProfileEvent.SaveClicked) },
                primaryEnabled = ready && !state.saving,
                primaryTrailingIcon = null,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16)),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            when {
                state.failed -> EditProfileError(offline = state.offline, onRetry = { onEvent(EditProfileEvent.RetryClicked) })
                state.loading -> repeat(SKELETON_ROWS) { SkeletonListItem() }
                else -> EditProfileFields(state, onEvent, onPickPhoto)
            }
        }
    }
    if (state.confirmDiscard) {
        ConfirmDialog(
            title = stringResource(Android254Strings.EditProfileDiscardTitle),
            body = stringResource(Android254Strings.EditProfileDiscardBody),
            confirmLabel = stringResource(Android254Strings.EditProfileDiscard),
            dismissLabel = stringResource(Android254Strings.EditProfileKeepEditing),
            onConfirm = { onEvent(EditProfileEvent.DiscardConfirmed) },
            onDismiss = { onEvent(EditProfileEvent.DiscardDismissed) },
            destructive = true,
        )
    }
}

@Composable
private fun EditProfileFields(
    state: EditProfileUiState,
    onEvent: (EditProfileEvent) -> Unit,
    onPickPhoto: () -> Unit,
) {
    val onText = { field: EditProfileField, text: String -> onEvent(EditProfileEvent.TextChanged(field, text)) }
    PhotoSection(
        name = state.savedName,
        avatarUrl = state.avatarUrl,
        hasOwnPhoto = state.hasOwnPhoto,
        saving = state.savingPhoto,
        onPickPhoto = onPickPhoto,
        onUseGithubPhoto = { onEvent(EditProfileEvent.GithubPhotoClicked) },
    )
    AboutSection(
        form = state.form,
        nameMissing = state.nameMissing,
        chapterCity = state.chapterCity,
        onText = onText,
    )
    LinksSection(
        githubHandle = state.githubHandle,
        linkedin = state.form.linkedin,
        linkedinInvalid = state.linkedinInvalid,
        x = state.form.x,
        xInvalid = state.xInvalid,
        website = state.form.website,
        websiteInvalid = state.websiteInvalid,
        onText = onText,
    )
    VisibilitySection(
        showInNetwork = state.form.showInNetwork,
        openToWork = state.form.openToWork,
        openToCollaborate = state.form.openToCollaborate,
        mentor = state.form.mentor,
        onToggle = { onEvent(EditProfileEvent.ChoiceToggled(it)) },
    )
}

@Composable
private fun PhotoSection(
    name: String,
    avatarUrl: String?,
    hasOwnPhoto: Boolean,
    saving: Boolean,
    onPickPhoto: () -> Unit,
    onUseGithubPhoto: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
    ) {
        Avatar(name = name, size = AvatarSize.XL, model = avatarUrl)
        Text(
            text = stringResource(Android254Strings.EditProfilePhoto),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            text =
                when (saving) {
                    true -> stringResource(Android254Strings.EditProfilePhotoSaving)
                    false -> stringResource(Android254Strings.EditProfilePhotoChange)
                },
            onClick = onPickPhoto,
            style = ButtonStyle.Outlined,
            enabled = !saving,
        )
        if (hasOwnPhoto && !saving) {
            Button(
                text = stringResource(Android254Strings.EditProfilePhotoGithub),
                onClick = onUseGithubPhoto,
                style = ButtonStyle.Text,
            )
        }
    }
}

@Composable
private fun AboutSection(
    form: EditProfileForm,
    nameMissing: Boolean,
    chapterCity: String?,
    onText: (EditProfileField, String) -> Unit,
) {
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
        SectionHeader(title = stringResource(Android254Strings.EditProfileAbout))
        TextField(
            value = form.name,
            onValueChange = { onText(EditProfileField.Name, it) },
            label = stringResource(Android254Strings.EditProfileName),
            modifier = Modifier.fillMaxWidth(),
            errorText = stringResource(Android254Strings.EditProfileNameRequired).takeIf { nameMissing },
            keyboardOptions = words,
        )
        TextField(
            value = form.role,
            onValueChange = { onText(EditProfileField.Role, it) },
            label = stringResource(Android254Strings.EditProfileRole),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.EditProfileRoleHelp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        TextField(
            value = form.location,
            onValueChange = { onText(EditProfileField.Location, it) },
            label = stringResource(Android254Strings.EditProfileLocation),
            modifier = Modifier.fillMaxWidth(),
            placeholder = chapterCity,
            keyboardOptions = words,
        )
    }
}

@Composable
private fun LinksSection(
    githubHandle: String,
    linkedin: String,
    linkedinInvalid: Boolean,
    x: String,
    xInvalid: Boolean,
    website: String,
    websiteInvalid: Boolean,
    onText: (EditProfileField, String) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space16)) {
        SectionHeader(title = stringResource(Android254Strings.EditProfileLinks))
        TextField(
            value = "@$githubHandle",
            onValueChange = {},
            label = stringResource(Android254Strings.EditProfileGithub),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.EditProfileGithubHelp),
            enabled = false,
        )
        TextField(
            value = linkedin,
            onValueChange = { onText(EditProfileField.Linkedin, it) },
            label = stringResource(Android254Strings.EditProfileLinkedin),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.EditProfileLinkedinHelp),
            errorText = stringResource(Android254Strings.EditProfileLinkedinError).takeIf { linkedinInvalid },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
        )
        TextField(
            value = x,
            onValueChange = { onText(EditProfileField.X, it) },
            label = stringResource(Android254Strings.EditProfileX),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.EditProfileXHelp),
            errorText = stringResource(Android254Strings.EditProfileXError).takeIf { xInvalid },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
        )
        TextField(
            value = website,
            onValueChange = { onText(EditProfileField.Website, it) },
            label = stringResource(Android254Strings.EditProfileWebsite),
            modifier = Modifier.fillMaxWidth(),
            supportingText = stringResource(Android254Strings.EditProfileWebsiteHelp),
            errorText = stringResource(Android254Strings.EditProfileWebsiteError).takeIf { websiteInvalid },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        )
    }
}

@Composable
private fun VisibilitySection(
    showInNetwork: Boolean,
    openToWork: Boolean,
    openToCollaborate: Boolean,
    mentor: Boolean,
    onToggle: (EditProfileChoice) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.EditProfileVisibility))
        VisibilityCard(
            selected = showInNetwork,
            title = stringResource(Android254Strings.EditProfileNetwork),
            description = stringResource(Android254Strings.EditProfileNetworkBody),
            onClick = { onToggle(EditProfileChoice.ShowInNetwork) },
        )
        VisibilityCard(
            selected = openToWork,
            title = stringResource(Android254Strings.EditProfileWork),
            description = stringResource(Android254Strings.EditProfileWorkBody),
            onClick = { onToggle(EditProfileChoice.OpenToWork) },
        )
        VisibilityCard(
            selected = openToCollaborate,
            title = stringResource(Android254Strings.EditProfileCollaborate),
            description = stringResource(Android254Strings.EditProfileCollaborateBody),
            onClick = { onToggle(EditProfileChoice.OpenToCollaborate) },
        )
        VisibilityCard(
            selected = mentor,
            title = stringResource(Android254Strings.EditProfileMentor),
            description = stringResource(Android254Strings.EditProfileMentorBody),
            onClick = { onToggle(EditProfileChoice.Mentor) },
        )
    }
}

@Composable
private fun VisibilityCard(
    selected: Boolean,
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    SelectableCard(
        selected = selected,
        title = title,
        description = description,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        control = SelectableCardControl.Checkbox,
    )
}

@Composable
private fun EditProfileError(
    offline: Boolean,
    onRetry: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(vertical = Android254Theme.spacing.space64), contentAlignment = Alignment.Center) {
        StateMessage(
            type = StateMessageType.Error,
            title = stringResource(Android254Strings.ProfileErrorTitle),
            body = failureText(offline, whenOffline = Android254Strings.ProfileErrorBody),
            icon = Android254Icons.Warning,
            actionLabel = stringResource(Android254Strings.ProfileTryAgain),
            onAction = onRetry,
        )
    }
}

private class EditProfileStateProvider : PreviewParameterProvider<EditProfileUiState> {
    private val filled =
        EditProfileUiState(
            loading = false,
            savedName = "Zawadi Ochieng",
            githubHandle = "zawadi-ochieng",
            chapterCity = "Nairobi",
            form =
                EditProfileForm(
                    name = "Zawadi Ochieng",
                    role = "Android engineer",
                    linkedin = "linkedin.com/in/zawadi-ochieng",
                    x = "@zawadi_dev",
                    mentor = true,
                ),
        )

    override val values: Sequence<EditProfileUiState> =
        sequenceOf(
            filled,
            filled.copy(hasOwnPhoto = true, form = filled.form.copy(website = "zawadi.dev", openToWork = true)),
            filled.copy(savingPhoto = true),
            filled.copy(form = filled.form.copy(name = "", linkedin = "zawadi"), nameMissing = true, linkedinInvalid = true),
            EditProfileUiState(),
            EditProfileUiState(loading = false, failed = true),
            EditProfileUiState(loading = false, failed = true, offline = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun EditProfileContentPreview(
    @PreviewParameter(EditProfileStateProvider::class) state: EditProfileUiState,
) {
    ScreenPreviewWrapper { EditProfileContent(state = state, onEvent = {}, onPickPhoto = {}) }
}
