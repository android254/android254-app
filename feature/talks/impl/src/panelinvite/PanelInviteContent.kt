package ke.kotlinke.android254.feature.talks.impl.panelinvite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.PanelInvitation
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Android254Scaffold
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.BottomActionBar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.ConfirmDialog
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StateMessage
import ke.kotlinke.android254.core.ui.components.StateMessageType
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.TopBar
import ke.kotlinke.android254.core.ui.preview.Android254ScreenPreviews
import ke.kotlinke.android254.core.ui.preview.ScreenPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.talks.impl.submit.SubmitWidePreviews
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * The Panel invite screen without its ViewModel. Loading shows skeletons, a failed load shows a StateMessage with Try
 * again, and a loaded invitation shows its header, the talk, the panel and an info note. Pending offers Decline and
 * Accept invite, Accepted offers Leave panel, and Declined and Expired show no actions. Leave panel asks for
 * confirmation first.
 */
@Composable
internal fun PanelInviteContent(
    state: PanelInviteUiState,
    onEvent: (PanelInviteEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Android254Scaffold(
        modifier = modifier,
        topBar = {
            TopBar(
                title = stringResource(Android254Strings.TalksPanelInviteTitle),
                onBack = onBack,
            )
        },
        bottomBar = {
            if (state is PanelInviteUiState.Loaded) {
                PanelInviteActionBar(state = state, onEvent = onEvent)
            }
        },
    ) { padding ->
        when (state) {
            PanelInviteUiState.Loading -> {
                PanelInviteSkeleton(padding = padding)
            }

            PanelInviteUiState.Error -> {
                StateMessage(
                    type = StateMessageType.Error,
                    title = stringResource(Android254Strings.TalksPanelInviteLoadErrorTitle),
                    body = stringResource(Android254Strings.TalksPanelInviteLoadErrorBody),
                    actionLabel = stringResource(Android254Strings.TalksPanelInviteTryAgain),
                    onAction = { onEvent(PanelInviteEvent.Retry) },
                    modifier = Modifier.fillMaxWidth().padding(padding).padding(horizontal = Android254Theme.spacing.screenMargin),
                )
            }

            is PanelInviteUiState.Loaded -> {
                PanelInviteLoaded(state = state, padding = padding, onEvent = onEvent)
            }
        }
    }
}

/** Three skeleton rows in the shape of the header, the talk card and the panel list. */
@Composable
private fun PanelInviteSkeleton(padding: PaddingValues) {
    val spacing = Android254Theme.spacing
    Column(
        Modifier
            .fillMaxWidth()
            .padding(padding)
            .padding(horizontal = spacing.screenMargin, vertical = spacing.space8),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Skeleton(Modifier.fillMaxWidth().height(spacing.space24))
        Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
        Skeleton(Modifier.fillMaxWidth().height(spacing.space64), shape = Android254Theme.shapes.card)
    }
}

/** The header, talk card, panel list and note, inset by the scaffold's [padding]. */
@Composable
private fun PanelInviteLoaded(
    state: PanelInviteUiState.Loaded,
    padding: PaddingValues,
    onEvent: (PanelInviteEvent) -> Unit,
) {
    val spacing = Android254Theme.spacing
    val invitation = state.invitation
    val copy = headerCopyFor(state)
    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenMargin, vertical = spacing.space16),
        verticalArrangement = Arrangement.spacedBy(spacing.stackGap),
    ) {
        Text(
            text = copy.overline,
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = copy.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        InviteCard(invitation = invitation)
        Text(
            text = stringResource(Android254Strings.TalksPanelInviteOnPanel),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        invitation.speakers.forEach { speaker -> SpeakerRow(speaker = speaker) }
        InlineNote(text = copy.note, tone = InlineNoteTone.Info)
    }
    if (state.showLeaveConfirm) {
        ConfirmDialog(
            title = stringResource(Android254Strings.TalksPanelInviteLeaveTitle),
            body = stringResource(Android254Strings.TalksPanelInviteLeaveBody),
            confirmLabel = stringResource(Android254Strings.TalksPanelInviteLeave),
            dismissLabel = stringResource(Android254Strings.TalksPanelInviteStay),
            onConfirm = { onEvent(PanelInviteEvent.ConfirmLeave) },
            onDismiss = { onEvent(PanelInviteEvent.DismissLeave) },
        )
    }
}

/** The loaded invitation's action bar for the scaffold's bottom slot: Decline and Accept, Leave panel, or none. */
@Composable
private fun PanelInviteActionBar(
    state: PanelInviteUiState.Loaded,
    onEvent: (PanelInviteEvent) -> Unit,
) {
    when (state.invitation.myStatus) {
        PanelInviteStatus.Pending -> {
            BottomActionBar(
                secondaryLabel = stringResource(Android254Strings.TalksPanelInviteDecline),
                onSecondary = { onEvent(PanelInviteEvent.Decline) },
                primaryLabel = stringResource(Android254Strings.TalksPanelInviteAccept),
                onPrimary = { onEvent(PanelInviteEvent.Accept) },
                primaryEnabled = !state.responding,
            )
        }

        PanelInviteStatus.Accepted -> {
            AcceptedActionBar(onLeave = { onEvent(PanelInviteEvent.Leave) })
        }

        PanelInviteStatus.Declined, PanelInviteStatus.Expired -> {}
    }
}

/**
 * The Accepted bottom area: one full-width outlined Leave panel button. It sits on the same surfaceContainer band and
 * outline rule as BottomActionBar and pads the navigation bar inset, which BottomActionBar cannot do with one action.
 */
@Composable
private fun AcceptedActionBar(onLeave: () -> Unit) {
    val spacing = Android254Theme.spacing
    val sizes = Android254Theme.sizes
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(sizes.outlineBorder)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Button(
            text = stringResource(Android254Strings.TalksPanelInviteLeave),
            onClick = onLeave,
            style = ButtonStyle.Outlined,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenMargin, vertical = spacing.screenMargin),
        )
    }
}

/** The overline, title and note for the viewer's answer. */
private data class PanelInviteHeaderCopy(
    val overline: String,
    val title: String,
    val note: String,
)

@Composable
private fun headerCopyFor(state: PanelInviteUiState.Loaded): PanelInviteHeaderCopy {
    val inviter = state.invitation.invitedBy.displayName
    return when (state.invitation.myStatus) {
        PanelInviteStatus.Pending -> {
            PanelInviteHeaderCopy(
                overline = stringResource(Android254Strings.TalksPanelInviteExpires, state.daysLeft).uppercase(),
                title = stringResource(Android254Strings.TalksPanelInviteInvitedBy, inviter),
                note = stringResource(Android254Strings.TalksPanelInviteNotePending),
            )
        }

        PanelInviteStatus.Accepted -> {
            PanelInviteHeaderCopy(
                overline = stringResource(Android254Strings.TalksPanelInviteAcceptedOverline).uppercase(),
                title = stringResource(Android254Strings.TalksPanelInviteAcceptedTitle),
                note = stringResource(Android254Strings.TalksPanelInviteNoteAccepted),
            )
        }

        PanelInviteStatus.Declined -> {
            PanelInviteHeaderCopy(
                overline = stringResource(Android254Strings.TalksPanelInviteDeclinedOverline).uppercase(),
                title = stringResource(Android254Strings.TalksPanelInviteDeclinedTitle),
                note = stringResource(Android254Strings.TalksPanelInviteNoteDeclined),
            )
        }

        PanelInviteStatus.Expired -> {
            PanelInviteHeaderCopy(
                overline = stringResource(Android254Strings.TalksPanelInviteExpiredOverline).uppercase(),
                title = stringResource(Android254Strings.TalksPanelInviteExpiredTitle),
                note = stringResource(Android254Strings.TalksPanelInviteNoteExpired, inviter),
            )
        }
    }
}

/** The talk the viewer is invited to: its title, who invited them, the panel size and its topics. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InviteCard(invitation: PanelInvitation) {
    val spacing = Android254Theme.spacing
    Android254Card(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
            Text(
                text = invitation.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(name = invitation.invitedBy.displayName, model = invitation.invitedBy.avatarUrl)
                Spacer(Modifier.width(spacing.inlineGap))
                Text(
                    text = stringResource(Android254Strings.TalksPanelInviteCardMeta, invitation.speakers.size),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            ) {
                invitation.topics.forEach { topic -> StatusBadge(label = topic.name) }
            }
        }
    }
}

/** One member on the panel: their avatar, name and role, with their answer as a badge. */
@Composable
private fun SpeakerRow(speaker: PanelSpeaker) {
    val status = stringResource(statusLabelOf(speaker.status))
    ListItem(
        headline = speaker.member.displayName,
        supporting = stringResource(roleLabelOf(speaker.role)),
        leading = { Avatar(name = speaker.member.displayName, model = speaker.member.avatarUrl) },
        trailing = { StatusBadge(label = status, tone = statusToneOf(speaker.status)) },
    )
}

private fun roleLabelOf(role: PanelRole): StringResource =
    when (role) {
        PanelRole.Moderator -> Android254Strings.TalksPanelRoleModerator
        PanelRole.Panelist -> Android254Strings.TalksPanelRolePanelist
    }

private fun statusLabelOf(status: PanelInviteStatus): StringResource =
    when (status) {
        PanelInviteStatus.Pending -> Android254Strings.TalksPanelStatusInvited
        PanelInviteStatus.Accepted -> Android254Strings.TalksPanelStatusAccepted
        PanelInviteStatus.Declined -> Android254Strings.TalksPanelStatusDeclined
        PanelInviteStatus.Expired -> Android254Strings.TalksPanelStatusExpired
    }

private fun statusToneOf(status: PanelInviteStatus): StatusBadgeTone =
    when (status) {
        PanelInviteStatus.Pending -> StatusBadgeTone.Primary
        PanelInviteStatus.Accepted -> StatusBadgeTone.Success
        PanelInviteStatus.Declined -> StatusBadgeTone.Neutral
        PanelInviteStatus.Expired -> StatusBadgeTone.Warning
    }

private val previewExpiry = Instant.fromEpochSeconds(1_762_000_000)

/** A loaded invitation for previews: two accepted speakers, and the viewer's own row at [myStatus]. */
private fun previewLoaded(
    myStatus: PanelInviteStatus,
    responding: Boolean = false,
    showLeaveConfirm: Boolean = false,
): PanelInviteUiState.Loaded {
    val speakers =
        listOf(
            PanelSpeaker(MemberSummary(MemberId("njeri"), "Njeri Wambui", "njeri", null), PanelRole.Moderator, PanelInviteStatus.Accepted),
            PanelSpeaker(MemberSummary(MemberId("brian"), "Brian Kimani", "brian", null), PanelRole.Panelist, PanelInviteStatus.Accepted),
            PanelSpeaker(MemberSummary(MemberId("asha"), "Asha Mohamed", "asha", null), PanelRole.Panelist, myStatus),
        )
    return PanelInviteUiState.Loaded(
        invitation =
            PanelInvitation(
                submissionId = TalkSubmissionId("tsb_02"),
                title = "Scaling Compose for East African fintech",
                format = TalkFormat.Panel,
                topics = listOf(Topic(TopicId("compose"), "Compose"), Topic(TopicId("adaptive"), "Adaptive")),
                invitedBy = MemberSummary(MemberId("amina"), "Amina Otieno", "amina", null),
                expiresAt = previewExpiry,
                myStatus = myStatus,
                myRole = PanelRole.Panelist,
                speakers = speakers,
            ),
        daysLeft =
            if (myStatus == PanelInviteStatus.Expired) {
                0
            } else {
                5
            },
        responding = responding,
        showLeaveConfirm = showLeaveConfirm,
    )
}

/** Every state the Panel invite screen can show. */
private class PanelInviteStatePreviewProvider : PreviewParameterProvider<PanelInviteUiState> {
    override val values: Sequence<PanelInviteUiState> =
        sequenceOf(
            PanelInviteUiState.Loading,
            PanelInviteUiState.Error,
            previewLoaded(PanelInviteStatus.Pending),
            previewLoaded(PanelInviteStatus.Pending, responding = true),
            previewLoaded(PanelInviteStatus.Accepted),
            previewLoaded(PanelInviteStatus.Accepted, showLeaveConfirm = true),
            previewLoaded(PanelInviteStatus.Declined),
            previewLoaded(PanelInviteStatus.Expired),
        )
}

@Android254ScreenPreviews
@Composable
private fun PanelInviteContentPreview(
    @PreviewParameter(PanelInviteStatePreviewProvider::class) state: PanelInviteUiState,
) {
    ScreenPreviewWrapper {
        PanelInviteContent(state = state, onEvent = {}, onBack = {})
    }
}

/** Pending and Accepted at the Foldable (673dp) and Expanded (840dp) widths; the layout keeps the compact margins, as in the frames. */
@SubmitWidePreviews
@Composable
private fun PanelInviteContentWidePreview(
    @PreviewParameter(PanelInviteWidePreviewProvider::class) state: PanelInviteUiState,
) {
    ScreenPreviewWrapper {
        PanelInviteContent(state = state, onEvent = {}, onBack = {})
    }
}

private class PanelInviteWidePreviewProvider : PreviewParameterProvider<PanelInviteUiState> {
    override val values: Sequence<PanelInviteUiState> =
        sequenceOf(previewLoaded(PanelInviteStatus.Pending), previewLoaded(PanelInviteStatus.Accepted))
}
