package ke.kotlinke.android254.feature.profile.impl.notificationsettings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.notifications.models.NotificationSettingsDomain
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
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
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NotificationSettingsContent(
    state: NotificationSettingsUiState,
    blocked: Boolean,
    onEvent: (NotificationSettingsEvent) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Android254Scaffold(
        modifier = modifier,
        topBar = { TopBar(title = stringResource(Android254Strings.NotificationsTitle), onBack = onBack) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16)),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            if (blocked) {
                BlockedNote(onOpenSystemSettings = onOpenSystemSettings)
            }
            if (state.failed) {
                InlineNote(
                    text = failureText(state.offline, whenOffline = Android254Strings.NotificationSettingsLoadFailed),
                    tone = InlineNoteTone.Error,
                    actionLabel = stringResource(Android254Strings.ProfileTryAgain),
                    onAction = { onEvent(NotificationSettingsEvent.RetryClicked) },
                )
            } else {
                SwitchSection(
                    overline = stringResource(Android254Strings.NotificationSettingsMeetups),
                    title = stringResource(Android254Strings.NotificationSettingsReminders),
                    rowTitle = stringResource(Android254Strings.SettingsReminders),
                    rowBody = stringResource(Android254Strings.SettingsRemindersBody),
                    checked = state.settings?.meetupReminders,
                    enabled = !blocked,
                    onCheckedChange = { onEvent(NotificationSettingsEvent.MeetupRemindersChanged(it)) },
                ) {
                    SwitchRow(
                        title = stringResource(Android254Strings.NotificationSettingsSavedSessions),
                        body = stringResource(Android254Strings.NotificationSettingsSavedSessionsBody),
                        checked = state.settings?.savedSessions,
                        enabled = !blocked,
                        onCheckedChange = { onEvent(NotificationSettingsEvent.SavedSessionsChanged(it)) },
                    )
                }
                SwitchSection(
                    overline = stringResource(Android254Strings.NotificationSettingsCategories),
                    title = stringResource(Android254Strings.SettingsNotify),
                    rowTitle = stringResource(Android254Strings.NotificationsFilterEvents),
                    rowBody = stringResource(Android254Strings.NotificationSettingsEventsBody),
                    checked = state.settings?.events,
                    enabled = !blocked,
                    onCheckedChange = { onEvent(NotificationSettingsEvent.EventsChanged(it)) },
                )
                if (state.isOrganiser) {
                    SwitchSection(
                        overline = stringResource(Android254Strings.NotificationSettingsOrganising),
                        title = stringResource(Android254Strings.NotificationSettingsYourMeetups),
                        rowTitle = stringResource(Android254Strings.NotificationSettingsRsvps),
                        rowBody = stringResource(Android254Strings.NotificationSettingsRsvpsBody),
                        checked = state.settings?.rsvps,
                        enabled = !blocked,
                        onCheckedChange = { onEvent(NotificationSettingsEvent.RsvpsChanged(it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedNote(
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        InlineNote(
            title = stringResource(Android254Strings.NotificationSettingsOffTitle),
            text = stringResource(Android254Strings.NotificationSettingsOffBody),
            tone = InlineNoteTone.Warning,
        )
        Button(
            text = stringResource(Android254Strings.NotificationSettingsOpenSystem),
            onClick = onOpenSystemSettings,
            style = ButtonStyle.Tonal,
            trailingIcon = Android254Icons.OpenInNew,
        )
    }
}

@Composable
private fun SwitchSection(
    overline: String,
    title: String,
    rowTitle: String,
    rowBody: String,
    checked: Boolean?,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    more: @Composable () -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = title, overline = overline.uppercase())
        SwitchRow(title = rowTitle, body = rowBody, checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
        more()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    body: String,
    checked: Boolean?,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    if (checked == null) {
        SkeletonListItem()
    } else {
        SettingsRow(
            title = title,
            subtitle = body,
            trailing = SettingsRowTrailing.Switch(checked, onCheckedChange, enabled),
            modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
        )
    }
}

private data class NotificationSettingsSample(
    val state: NotificationSettingsUiState,
    val blocked: Boolean = false,
)

private class NotificationSettingsSampleProvider : PreviewParameterProvider<NotificationSettingsSample> {
    private val loaded = NotificationSettingsUiState(NotificationSettingsDomain(meetupReminders = true, events = false))

    override val values: Sequence<NotificationSettingsSample> =
        sequenceOf(
            NotificationSettingsSample(loaded),
            NotificationSettingsSample(loaded.copy(isOrganiser = true)),
            NotificationSettingsSample(loaded, blocked = true),
            NotificationSettingsSample(NotificationSettingsUiState()),
            NotificationSettingsSample(NotificationSettingsUiState(failed = true)),
            NotificationSettingsSample(NotificationSettingsUiState(failed = true, offline = true)),
        )
}

@Android254ScreenPreviews
@Composable
private fun NotificationSettingsContentPreview(
    @PreviewParameter(NotificationSettingsSampleProvider::class) sample: NotificationSettingsSample,
) {
    ScreenPreviewWrapper {
        NotificationSettingsContent(
            state = sample.state,
            blocked = sample.blocked,
            onEvent = {},
            onOpenSystemSettings = {},
            onBack = {},
        )
    }
}

@Android254ComponentPreviews
@Composable
private fun BlockedNotePreview() {
    ComponentPreviewWrapper { BlockedNote(onOpenSystemSettings = {}) }
}

@Android254ComponentPreviews
@Composable
private fun SwitchSectionPreview() {
    ComponentPreviewWrapper {
        SwitchSection(
            overline = "Meetups",
            title = "Reminders",
            rowTitle = "Meetup reminders",
            rowBody = "For events you RSVP’d to",
            checked = true,
            enabled = true,
            onCheckedChange = {},
        )
    }
}
