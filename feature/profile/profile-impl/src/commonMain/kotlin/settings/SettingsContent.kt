package ke.kotlinke.android254.feature.profile.impl.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.domain.theme.models.ThemeDomain
import ke.kotlinke.android254.core.platform.permission.NotificationPermissionStatus
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.SettingsRowTrailing
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel.NotificationSettingsEvent
import ke.kotlinke.android254.feature.profile.impl.notificationsettings.viewmodel.NotificationSettingsUiState
import ke.kotlinke.android254.feature.profile.impl.profile.bleed
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsChapter
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsEvent
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsProfile
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsSheet
import ke.kotlinke.android254.feature.profile.impl.settings.viewmodel.SettingsUiState
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    notifications: NotificationSettingsUiState,
    notificationPermission: NotificationPermissionStatus,
    onEvent: (SettingsEvent) -> Unit,
    onNotificationsEvent: (NotificationSettingsEvent) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBlockedMembers: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val openSheet = { sheet: SettingsSheet -> onEvent(SettingsEvent.SheetOpened(sheet)) }
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.ProfileSettings), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16)),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            if (state.failed) {
                InlineNote(
                    text = failureText(state.offline, whenOffline = Android254Strings.SettingsLoadFailed),
                    tone = InlineNoteTone.Error,
                    actionLabel = stringResource(Android254Strings.ProfileTryAgain),
                    onAction = { onEvent(SettingsEvent.RetryClicked) },
                )
            }
            if (!state.failed) {
                PrivacySection(
                    showInNetwork = state.profile?.showInNetwork,
                    saving = state.savingNetwork,
                    onNetworkClick = { openSheet(SettingsSheet.Network) },
                    onBlockedClick = onOpenBlockedMembers,
                )
            }
            if (!state.failed && notificationPermission != NotificationPermissionStatus.Unavailable) {
                NotificationsSection(
                    meetupReminders = notifications.settings?.meetupReminders,
                    failed = notifications.failed,
                    blocked = notificationPermission == NotificationPermissionStatus.NotGranted,
                    onRemindersChange = { onNotificationsEvent(NotificationSettingsEvent.MeetupRemindersChanged(it)) },
                    onOpen = onOpenNotifications,
                )
            }
            AppSection(
                theme = state.theme,
                showChapter = state.profile != null,
                chapterName = state.homeChapter?.name,
                savingChapter = state.savingChapter,
                onThemeClick = { openSheet(SettingsSheet.Theme) },
                onChapterClick = { openSheet(SettingsSheet.Chapter) },
            )
            if (!state.failed || state.privacyPolicyUrl != null) {
                AccountSection(
                    githubHandle = state.profile?.githubHandle,
                    failed = state.failed,
                    showPrivacyPolicy = state.privacyPolicyUrl != null,
                    deleting = state.deleting,
                    onPrivacyPolicyClick = { onEvent(SettingsEvent.PrivacyPolicyClicked) },
                    onDeleteClick = { onEvent(SettingsEvent.DeleteClicked) },
                )
            }
            state.versionName?.let { AppVersion(versionName = it) }
        }
    }
    if (state.confirmDelete) {
        ConfirmDialog(
            title = stringResource(Android254Strings.SettingsDeleteTitle),
            body = stringResource(Android254Strings.SettingsDeleteConfirmBody),
            confirmLabel = stringResource(Android254Strings.SettingsDelete),
            dismissLabel = stringResource(Android254Strings.SettingsDeleteCancel),
            onConfirm = { onEvent(SettingsEvent.DeleteConfirmed) },
            onDismiss = { onEvent(SettingsEvent.DeleteDismissed) },
            destructive = true,
        )
    }
}

@Composable
private fun PrivacySection(
    showInNetwork: Boolean?,
    saving: Boolean,
    onNetworkClick: () -> Unit,
    onBlockedClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(Android254Strings.SettingsPrivacy))
        if (showInNetwork == null) {
            SkeletonListItem()
        } else {
            SettingsRow(
                title = stringResource(Android254Strings.SettingsNetwork),
                subtitle = stringResource(Android254Strings.SettingsNetworkBody),
                icon = Android254Icons.Visibility,
                trailing = valueOrSaving(stringResource(networkLabel(showInNetwork)), saving),
                onClick = onNetworkClick.takeUnless { saving },
                modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
            )
            SettingsRow(
                title = stringResource(Android254Strings.PeopleBlockedTitle),
                subtitle = stringResource(Android254Strings.PeopleBlockedRowBody),
                icon = Android254Icons.Lock,
                onClick = onBlockedClick,
                modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
            )
        }
    }
}

@Composable
private fun NotificationsSection(
    meetupReminders: Boolean?,
    failed: Boolean,
    blocked: Boolean,
    onRemindersChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowModifier = Modifier.bleed(Android254Theme.spacing.screenMargin)
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(Android254Strings.NotificationsTitle))
        if (meetupReminders != null) {
            SettingsRow(
                title = stringResource(Android254Strings.SettingsReminders),
                subtitle = stringResource(Android254Strings.SettingsRemindersBody),
                icon = Android254Icons.Event,
                trailing = SettingsRowTrailing.Switch(meetupReminders, onRemindersChange, enabled = !blocked),
                modifier = rowModifier,
            )
        } else if (!failed) {
            SkeletonListItem()
        }
        SettingsRow(
            title = stringResource(Android254Strings.SettingsNotify),
            subtitle =
                when {
                    blocked -> stringResource(Android254Strings.SettingsNotifyOff)
                    else -> stringResource(Android254Strings.SettingsNotifyBody)
                },
            icon = Android254Icons.Notifications,
            onClick = onOpen,
            modifier = rowModifier,
        )
    }
}

@Composable
private fun AppSection(
    theme: ThemeDomain?,
    showChapter: Boolean,
    chapterName: String?,
    savingChapter: Boolean,
    onThemeClick: () -> Unit,
    onChapterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowModifier = Modifier.bleed(Android254Theme.spacing.screenMargin)
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(Android254Strings.SettingsApp))
        SettingsRow(
            title = stringResource(Android254Strings.SettingsTheme),
            icon = Android254Icons.Palette,
            trailing = valueOrSaving(theme?.let { stringResource(it.label()) }, saving = false),
            onClick = onThemeClick,
            modifier = rowModifier,
        )
        if (showChapter) {
            SettingsRow(
                title = stringResource(Android254Strings.SettingsChapter),
                icon = Android254Icons.LocationCity,
                trailing = valueOrSaving(chapterName, savingChapter),
                onClick = onChapterClick.takeUnless { savingChapter },
                modifier = rowModifier,
            )
        }
    }
}

@Composable
private fun AccountSection(
    githubHandle: String?,
    failed: Boolean,
    showPrivacyPolicy: Boolean,
    deleting: Boolean,
    onPrivacyPolicyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowModifier = Modifier.bleed(Android254Theme.spacing.screenMargin)
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = stringResource(Android254Strings.SettingsAccount))
        if (githubHandle != null && !failed) {
            SettingsRow(
                title = stringResource(Android254Strings.SettingsSignedIn),
                subtitle = githubHandle,
                icon = Android254Icons.BrandGithub,
                trailing = SettingsRowTrailing.None,
                modifier = rowModifier,
            )
        } else if (!failed) {
            SkeletonListItem()
        }
        if (showPrivacyPolicy) {
            SettingsRow(
                title = stringResource(Android254Strings.SettingsPrivacyPolicy),
                icon = Android254Icons.Lock,
                trailing = SettingsRowTrailing.External,
                onClick = onPrivacyPolicyClick,
                modifier = rowModifier,
            )
        }
        if (githubHandle != null && !failed) {
            SettingsRow(
                title = stringResource(Android254Strings.SettingsDelete),
                subtitle =
                    when {
                        deleting -> stringResource(Android254Strings.SettingsDeleting)
                        else -> stringResource(Android254Strings.SettingsDeleteBody)
                    },
                icon = Android254Icons.Delete,
                trailing = SettingsRowTrailing.Destructive,
                onClick = onDeleteClick.takeUnless { deleting },
                modifier = rowModifier,
            )
        }
    }
}

@Composable
private fun AppVersion(
    versionName: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(Android254Strings.SettingsVersion, versionName),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun valueOrSaving(
    value: String?,
    saving: Boolean,
): SettingsRowTrailing =
    when {
        saving -> SettingsRowTrailing.Value(stringResource(Android254Strings.SettingsSaving))
        value != null -> SettingsRowTrailing.Value(value)
        else -> SettingsRowTrailing.Chevron
    }

private class SettingsStateProvider : PreviewParameterProvider<SettingsUiState> {
    private val loaded =
        SettingsUiState(
            loading = false,
            profile = SettingsProfile(githubHandle = "zawadi-ochieng", showInNetwork = true),
            theme = ThemeDomain.System,
            homeChapter = SettingsChapter(ChapterId("chp_nairobi"), "Nairobi"),
            versionName = "2.4.0",
            privacyPolicyUrl = "https://example.com/privacy",
        )

    override val values: Sequence<SettingsUiState> =
        sequenceOf(
            loaded,
            loaded.copy(savingNetwork = true, savingChapter = true),
            loaded.copy(confirmDelete = true),
            loaded.copy(deleting = true),
            SettingsUiState(theme = ThemeDomain.Dark, versionName = loaded.versionName),
            loaded.copy(profile = null, homeChapter = null, failed = true),
            loaded.copy(profile = null, homeChapter = null, failed = true, offline = true),
            loaded.copy(privacyPolicyUrl = null),
        )
}

@Android254ScreenPreviews
@Composable
private fun SettingsContentPreview(
    @PreviewParameter(SettingsStateProvider::class) state: SettingsUiState,
) {
    ScreenPreviewWrapper {
        SettingsContent(
            state = state,
            notifications = NotificationSettingsUiState(NotificationSettingsDomain(meetupReminders = true, events = true)),
            notificationPermission = NotificationPermissionStatus.Granted,
            onEvent = {},
            onNotificationsEvent = {},
            onOpenNotifications = {},
            onOpenBlockedMembers = {},
            onBack = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun NotificationsSectionPreview() {
    ComponentPreviewWrapper {
        NotificationsSection(meetupReminders = true, failed = false, blocked = true, onRemindersChange = {}, onOpen = {})
    }
}

@Android254ComponentPreviews
@Composable
private fun PrivacySectionPreview() {
    ComponentPreviewWrapper { PrivacySection(showInNetwork = false, saving = false, onNetworkClick = {}, onBlockedClick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun AppSectionPreview() {
    ComponentPreviewWrapper {
        AppSection(
            theme = ThemeDomain.Dark,
            showChapter = true,
            chapterName = null,
            savingChapter = false,
            onThemeClick = {},
            onChapterClick = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun AccountSectionPreview() {
    ComponentPreviewWrapper {
        AccountSection(
            githubHandle = "zawadi",
            failed = false,
            showPrivacyPolicy = true,
            deleting = false,
            onPrivacyPolicyClick = {},
            onDeleteClick = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun AppVersionPreview() {
    ComponentPreviewWrapper { AppVersion(versionName = "2.4.0") }
}
