package ke.kotlinke.android254.feature.people.impl.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.IconButton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.stringResource

/**
 * The Member profile screen: a top bar with Back and Share, then the member (header, Connect, what you have in common,
 * talks, mentorship), a loading skeleton or an error message. Empty sections are hidden.
 *
 * @param state what to show.
 * @param onEvent sends what the person did to the ViewModel.
 * @param onBack goes back. Beside the list it closes the profile and leaves the list in place.
 */
@Composable
internal fun MemberProfileContent(
    state: MemberProfileUiState,
    onEvent: (MemberProfileEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.PeopleProfileTitle),
                onBack = onBack,
                actions = {
                    IconButton(
                        icon = Android254Icons.Share,
                        contentDescription = stringResource(Android254Strings.PeopleProfileShare),
                        onClick = { onEvent(MemberProfileEvent.Share) },
                    )
                },
            )
        },
    ) { padding ->
        when (state) {
            MemberProfileUiState.Loading -> {
                ProfileSkeleton(Modifier.padding(padding).padding(top = Android254Theme.spacing.space16))
            }

            MemberProfileUiState.Error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.PeopleProfileErrorTitle),
                    body = stringResource(Android254Strings.PeopleProfileErrorBody),
                    actionLabel = stringResource(Android254Strings.PeopleTryAgain),
                    onAction = { onEvent(MemberProfileEvent.Retry) },
                    modifier = Modifier.padding(padding).fillMaxSize(),
                )
            }

            is MemberProfileUiState.Loaded -> {
                MemberProfileBody(state, padding, onEvent)
            }
        }
    }
}

@Composable
private fun MemberProfileBody(
    state: MemberProfileUiState.Loaded,
    padding: PaddingValues,
    onEvent: (MemberProfileEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    val firstName = state.name.trim().substringBefore(' ')
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(top = spacing.space8, bottom = spacing.space24),
        verticalArrangement = Arrangement.spacedBy(spacing.sectionGap),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space16)) {
                ProfileHeader(
                    name = state.name,
                    avatarUrl = state.avatarUrl,
                    headline = state.headline,
                    tagBadge = state.tagBadge,
                    links = state.links,
                    onOpenLink = { onEvent(MemberProfileEvent.OpenLink(it)) },
                )
                if (!state.isMe) {
                    ConnectButton(
                        status = state.connection,
                        onConnect = { onEvent(MemberProfileEvent.Connect) },
                        onConnected = { onEvent(MemberProfileEvent.ConnectedTapped) },
                    )
                }
            }
        }
        if (state.inCommon.isNotEmpty()) {
            item(key = "in_common") { InCommonSection(state.inCommon) }
        }
        if (state.talks.isNotEmpty()) {
            item(key = "talks") { TalksSection(state.talks, onTalkClick = { onEvent(MemberProfileEvent.TalkClicked(it)) }) }
        }
        if (state.mentorshipVisible) {
            item(key = "mentorship") {
                MentorshipSection(
                    firstName = firstName,
                    requesting = state.requestingMentorship,
                    onRequest = { onEvent(MemberProfileEvent.RequestMentorship) },
                )
            }
        }
    }
    if (state.confirmingRemove) {
        ConfirmDialog(
            title = stringResource(Android254Strings.PeopleProfileRemoveTitle),
            body = stringResource(Android254Strings.PeopleProfileRemoveBody, firstName),
            confirmLabel = stringResource(Android254Strings.PeopleProfileRemoveConfirm),
            dismissLabel = stringResource(Android254Strings.PeopleProfileRemoveCancel),
            onConfirm = { onEvent(MemberProfileEvent.ConfirmRemove) },
            onDismiss = { onEvent(MemberProfileEvent.CancelRemove) },
            destructive = true,
        )
    }
}

private val previewNotConnected =
    MemberProfileUiState.Loaded(
        name = "Amani Kimani",
        avatarUrl = null,
        headline = "Staff mobile engineer, M-KOPA",
        tagBadge = "GDE · Mentor",
        links =
            listOf(
                LinkModel(ProfileLinkType.GitHub, "github.com/amani", "https://github.com/amani"),
                LinkModel(ProfileLinkType.LinkedIn, "linkedin.com/in/amani", "https://linkedin.com/in/amani"),
                LinkModel(ProfileLinkType.X, "x.com/amani", "https://x.com/amani"),
            ),
        isMe = false,
        connection = ConnectionStatus.NotConnected,
        confirmingRemove = false,
        inCommon = listOf("Compose", "Coroutines", "KMP", "Architecture", "Testing", "Ktor"),
        talks =
            listOf(
                TalkModel(SessionId("session-preview-upcoming"), "UPCOMING · 24 JAN", "Kotlin coroutines in production: patterns & pitfalls", "January meetup · 45 min"),
                TalkModel(SessionId("session-preview-past"), "PAST · OCT 2026", "Testing coroutines without flaky tests", "October meetup · 35 min"),
            ),
        mentorshipVisible = false,
        requestingMentorship = false,
    )

private class MemberProfilePreviewProvider : PreviewParameterProvider<MemberProfileUiState> {
    override val values: Sequence<MemberProfileUiState> =
        sequenceOf(
            previewNotConnected,
            previewNotConnected.copy(connection = ConnectionStatus.Connected),
            previewNotConnected.copy(mentorshipVisible = true),
            previewNotConnected.copy(connection = ConnectionStatus.Connected, confirmingRemove = true),
            MemberProfileUiState.Loading,
            MemberProfileUiState.Error,
        )
}

@Android254ScreenPreviews
@Composable
private fun MemberProfileContentPreview(
    @PreviewParameter(MemberProfilePreviewProvider::class) state: MemberProfileUiState,
) {
    ScreenPreviewWrapper {
        MemberProfileContent(state = state, onEvent = {}, onBack = {})
    }
}
