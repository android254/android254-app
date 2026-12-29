package ke.kotlinke.android254.feature.profile.impl.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.LogoTopBar
import ke.kotlinke.android254.core.ui.components.NotificationsButton
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.layout.rememberWideLayout
import ke.kotlinke.android254.core.ui.layout.sideMargin
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.Android254WidePreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileBadgeStatus
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileEvent
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileHeader
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileJourney
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileMentorships
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileUiState
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_ROWS = 3
private const val SKELETON_AVATARS = 3
private const val OVERLINE_WIDTH = 0.45f
private const val TITLE_WIDTH = 0.85f
private const val SUBTITLE_WIDTH = 0.65f

@Composable
internal fun ProfileContent(
    state: ProfileUiState,
    talks: ProfileTalks,
    onEvent: (ProfileEvent) -> Unit,
    onRetryTalks: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    hasUnreadNotifications: Boolean = false,
) {
    val spacing = Android254Theme.spacing
    val margins = PaddingValues(horizontal = rememberWideLayout().sideMargin(), vertical = spacing.space16)
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            LogoTopBar(title = stringResource(Android254Strings.ProfileTitle)) {
                NotificationsButton(hasUnread = hasUnreadNotifications, onClick = onOpenNotifications)
            }
        },
    ) { padding ->
        val header = state.header
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(margins),
            verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
        ) {
            when {
                header != null -> {
                    SignedInProfile(
                        header = header,
                        state = state,
                        talks = talks,
                        onEvent = onEvent,
                        onRetryTalks = onRetryTalks,
                    )
                }

                state.loading -> {
                    ProfileLoading()
                }

                state.guest -> {
                    ProfileGuest(signingIn = state.signingIn, onSignInClick = { onEvent(ProfileEvent.SignInClicked) })
                }

                state.failed -> {
                    ProfileError(offline = state.offline, onRetry = { onEvent(ProfileEvent.RetryClicked) })
                }
            }
            if (!state.loading) {
                ProfileDebugSection(
                    showDebugMenu = state.showDebugMenu,
                    showPanelInvite = state.showPanelInvite,
                    onDebugMenuClick = { onEvent(ProfileEvent.DebugMenuClicked) },
                    onPanelInviteClick = { onEvent(ProfileEvent.PanelInviteClicked) },
                )
            }
        }
    }
}

@Composable
private fun SignedInProfile(
    header: ProfileHeader,
    state: ProfileUiState,
    talks: ProfileTalks,
    onEvent: (ProfileEvent) -> Unit,
    onRetryTalks: () -> Unit,
) {
    ProfileHeaderSection(
        header = header,
        onLinkClick = { onEvent(ProfileEvent.LinkClicked(it)) },
        onEditClick = { onEvent(ProfileEvent.EditProfileClicked) },
    )
    if (state.activityFailed) {
        InlineNote(
            text = failureText(state.activityOffline, whenOffline = Android254Strings.ProfileActivityError),
            tone = InlineNoteTone.Error,
            actionLabel = stringResource(Android254Strings.ProfileTryAgain),
            onAction = { onEvent(ProfileEvent.RetryClicked) },
        )
    }
    state.journey?.let { ProfileJourneySection(journey = it) }
    state.topics?.let { topics ->
        ProfileTopicsSection(topics = topics, onEditClick = { onEvent(ProfileEvent.EditTopicsClicked) })
    }
    if (state.badges.isNotEmpty()) {
        ProfileBadgesSection(badges = state.badges, onBadgeShown = { onEvent(ProfileEvent.BadgeShown(it)) })
    }
    ProfileTalksSection(
        talks = talks,
        onAllTalksClick = { onEvent(ProfileEvent.AllTalksClicked) },
        onTalkClick = { onEvent(ProfileEvent.TalkClicked(it)) },
        onRetryClick = onRetryTalks,
    )
    if (header.organiser) {
        SettingsRow(
            title = stringResource(Android254Strings.ProfileYourMeetups),
            modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
            subtitle = stringResource(Android254Strings.ProfileYourMeetupsBody),
            icon = Android254Icons.Event,
            onClick = { onEvent(ProfileEvent.MeetupsClicked) },
        )
    }
    ProfileMentorshipsRow(
        mentorships = state.mentorships,
        onClick = { onEvent(ProfileEvent.MentorshipsClicked) },
        modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
    )
    SettingsRow(
        title = stringResource(Android254Strings.ProfileSettings),
        modifier = Modifier.bleed(Android254Theme.spacing.screenMargin),
        subtitle = stringResource(Android254Strings.ProfileSettingsBody),
        icon = Android254Icons.Settings,
        onClick = { onEvent(ProfileEvent.SettingsClicked) },
    )
    ProfileAccountSection(
        account = state.account,
        signingOut = state.signingOut,
        onSignOutClick = { onEvent(ProfileEvent.SignOutClicked) },
    )
}

@Composable
private fun ProfileLoading() {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
        Android254Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
                SkeletonBar(width = OVERLINE_WIDTH, height = spacing.space12)
                SkeletonBar(width = TITLE_WIDTH, height = spacing.space24)
                SkeletonBar(width = SUBTITLE_WIDTH, height = spacing.space12)
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    repeat(SKELETON_AVATARS) {
                        Skeleton(Modifier.size(sizes.avatarSm), shape = Android254Theme.shapes.pill)
                    }
                }
                Skeleton(Modifier.fillMaxWidth().height(sizes.touchMin), shape = Android254Theme.shapes.pill)
            }
        }
        repeat(SKELETON_ROWS) { SkeletonListItem() }
    }
}

@Composable
private fun SkeletonBar(
    width: Float,
    height: Dp,
) {
    Skeleton(Modifier.fillMaxWidth(width).height(height), shape = Android254Theme.shapes.pill)
}

@Composable
private fun ProfileError(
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

@Composable
private fun ProfileGuest(
    signingIn: Boolean,
    onSignInClick: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(vertical = Android254Theme.spacing.space64), contentAlignment = Alignment.Center) {
        StateMessage(
            type = StateMessageType.Empty,
            title = stringResource(Android254Strings.ProfileGuestTitle),
            body = stringResource(Android254Strings.ProfileGuestBody),
            icon = Android254Icons.Person,
            actionLabel = stringResource(Android254Strings.ProfileGuestAction),
            onAction = {
                if (!signingIn) {
                    onSignInClick()
                }
            },
        )
    }
}

private class ProfileStateProvider : PreviewParameterProvider<ProfileUiState> {
    private val loaded =
        ProfileUiState(
            loading = false,
            header = ProfilePreviewData.header,
            topics = ProfilePreviewData.topics,
            journey = ProfilePreviewData.journey,
            badges = ProfilePreviewData.badges,
            mentorships = ProfileMentorships(mentors = 1, requests = 1),
            account = "zawadi@example.com",
        )

    override val values: Sequence<ProfileUiState> =
        sequenceOf(
            loaded,
            loaded.copy(
                header = ProfilePreviewData.header.copy(organiser = false, newMember = true),
                topics = emptyList(),
                journey = ProfileJourney(season = 2027, meetups = 0, sessions = 0, topicsExplored = 0),
                badges = ProfilePreviewData.badges.map { it.copy(status = ProfileBadgeStatus.Locked) },
                mentorships = ProfileMentorships(mentors = 0, requests = 0),
            ),
            loaded.copy(journey = null, badges = emptyList(), mentorships = null, activityFailed = true),
            ProfileUiState(loading = true),
            ProfileUiState(loading = false, failed = true),
            ProfileUiState(loading = false, failed = true, offline = true),
            ProfileUiState(loading = false, guest = true, showDebugMenu = true, showPanelInvite = true),
        )
}

@Android254ScreenPreviews
@Composable
private fun ProfileContentPreview(
    @PreviewParameter(ProfileStateProvider::class) state: ProfileUiState,
) {
    ScreenPreviewWrapper {
        ProfileContent(
            state = state,
            talks = ProfilePreviewData.talks,
            onEvent = {},
            onRetryTalks = {},
            onOpenNotifications = {},
        )
    }
}

@Android254WidePreviews
@Composable
private fun ProfileContentWidePreview() {
    ScreenPreviewWrapper {
        ProfileContent(
            state = ProfileStateProvider().values.first(),
            talks = ProfilePreviewData.talks,
            onEvent = {},
            onRetryTalks = {},
            onOpenNotifications = {},
        )
    }
}
