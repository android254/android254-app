package ke.kotlinke.android254.feature.talks.impl.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import ke.kotlinke.android254.core.domain.common.SyncStatus
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.MemberSummary
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.talks.PanelInvite
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.InlineNoteTone
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.SegmentedButton
import ke.kotlinke.android254.core.ui.components.SkeletonListItem
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.resources.failureText
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private val roles = listOf(PanelRole.Panelist, PanelRole.Moderator)

/**
 * The panel speakers step: the author (with a role choice), each invited speaker with a status, an "Invite a speaker"
 * button and the panel rule. Loading shows skeleton rows. A failed invite shows Retry on its row.
 */
@Composable
internal fun PanelSpeakersStep(
    greeting: Greeting,
    ownRole: PanelRole,
    invites: List<PanelInvite>,
    inviteFailed: Boolean,
    inviteOffline: Boolean,
    ruleBroken: Boolean,
    loading: Boolean,
    onOwnRoleChange: (PanelRole) -> Unit,
    onRetry: (MemberId) -> Unit,
    onInvite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.stackGap)) {
        Text(
            text = stringResource(Android254Strings.TalksPanelHeadline),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(Android254Strings.TalksPanelIntro),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = stringResource(Android254Strings.TalksPanelOverline).uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = colors.primary,
        )
        Text(
            text = stringResource(Android254Strings.TalksPanelSectionTitle),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurface,
        )
        if (loading) {
            repeat(SKELETON_ROWS) { SkeletonListItem() }
            return@Column
        }
        OwnSpeakerRow(greeting = greeting, ownRole = ownRole, onOwnRoleChange = onOwnRoleChange)
        invites.forEach { invite ->
            InviteRow(invite = invite, onRetry = { onRetry(invite.member.id) })
        }
        Button(
            text = stringResource(Android254Strings.TalksPanelInviteAction),
            onClick = onInvite,
            style = ButtonStyle.Tonal,
            modifier = Modifier.fillMaxWidth(),
        )
        if (inviteFailed) {
            InlineNote(
                title = stringResource(Android254Strings.TalksPanelInviteFailedTitle),
                text = failureText(inviteOffline, whenOffline = Android254Strings.TalksPanelInviteFailedBody),
                tone = InlineNoteTone.Error,
            )
        }
        InlineNote(
            title = stringResource(Android254Strings.TalksPanelRuleTitle),
            text = stringResource(Android254Strings.TalksPanelRuleBody),
            tone =
                if (ruleBroken) {
                    InlineNoteTone.Error
                } else {
                    InlineNoteTone.Neutral
                },
        )
    }
}

/**
 * The author's own row. A signed-in member sees their display name, with "You · <role>" beneath it; a guest sees "You"
 * with the role. TalkBack reads a named row as "<name>, you, <role>, accepted".
 */
@Composable
private fun OwnSpeakerRow(
    greeting: Greeting,
    ownRole: PanelRole,
    onOwnRoleChange: (PanelRole) -> Unit,
) {
    val spacing = Android254Theme.spacing
    val you = stringResource(Android254Strings.TalksPanelYou)
    val roleLabel = stringResource(Android254Strings.TalksPanelRoleLabel)
    val accepted = stringResource(Android254Strings.TalksPanelStatusAccepted)
    val optionLabels = roles.map { stringResource(roleLabelOf(it)) }
    val roleText = optionLabels[roles.indexOf(ownRole)]
    val name = (greeting as? Greeting.Named)?.displayName
    val headline = name ?: you
    val supporting = name?.let { stringResource(Android254Strings.TalksPanelYouRole, roleText) } ?: roleText
    val rowLabel = name?.let { stringResource(Android254Strings.TalksPanelOwnRowLabel, it, roleText, accepted) }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        ListItem(
            headline = headline,
            supporting = supporting,
            leading = { Avatar(name = headline) },
            trailing = { StatusBadge(label = accepted, tone = StatusBadgeTone.Success) },
            modifier =
                Modifier.semantics(mergeDescendants = true) {
                    if (rowLabel != null) {
                        contentDescription = rowLabel
                    }
                },
        )
        Text(
            text = roleLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SegmentedButton(
            options = optionLabels,
            selectedIndex = roles.indexOf(ownRole),
            onSelect = { onOwnRoleChange(roles[it]) },
        )
    }
}

@Composable
private fun InviteRow(
    invite: PanelInvite,
    onRetry: () -> Unit,
) {
    val label = stringResource(statusLabelOf(invite))
    val failed = invite.sync is SyncStatus.Failed
    ListItem(
        headline = invite.member.displayName,
        supporting = stringResource(roleLabelOf(invite.role)),
        leading = {
            Avatar(name = invite.member.displayName, model = invite.member.avatarUrl)
        },
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                StatusBadge(label = label, tone = statusToneOf(invite))
                if (failed) {
                    Button(
                        text = stringResource(Android254Strings.TalksPanelRetry),
                        onClick = onRetry,
                        style = ButtonStyle.Text,
                    )
                }
            }
        },
        // A failed row keeps its Retry button as its own node; the others read as one line, "name, role, status".
        modifier =
            if (failed) {
                Modifier
            } else {
                Modifier.semantics(mergeDescendants = true) {}
            },
    )
}

private fun roleLabelOf(role: PanelRole): StringResource =
    when (role) {
        PanelRole.Panelist -> Android254Strings.TalksPanelRolePanelist
        PanelRole.Moderator -> Android254Strings.TalksPanelRoleModerator
    }

/** The status shown for [invite]: a queued invite reads Sending, a rejected one Invite failed, otherwise its answer. */
private fun statusLabelOf(invite: PanelInvite): StringResource =
    when {
        invite.sync == SyncStatus.Pending -> {
            Android254Strings.TalksPanelStatusSending
        }

        invite.sync is SyncStatus.Failed -> {
            Android254Strings.TalksPanelStatusFailed
        }

        else -> {
            when (invite.status) {
                PanelInviteStatus.Pending -> Android254Strings.TalksPanelStatusInvited
                PanelInviteStatus.Accepted -> Android254Strings.TalksPanelStatusAccepted
                PanelInviteStatus.Declined -> Android254Strings.TalksPanelStatusDeclined
                PanelInviteStatus.Expired -> Android254Strings.TalksPanelStatusExpired
            }
        }
    }

private fun statusToneOf(invite: PanelInvite): StatusBadgeTone =
    when {
        invite.sync == SyncStatus.Pending -> {
            StatusBadgeTone.Neutral
        }

        invite.sync is SyncStatus.Failed -> {
            StatusBadgeTone.Error
        }

        else -> {
            when (invite.status) {
                PanelInviteStatus.Pending -> StatusBadgeTone.Primary
                PanelInviteStatus.Accepted -> StatusBadgeTone.Success
                PanelInviteStatus.Declined -> StatusBadgeTone.Neutral
                PanelInviteStatus.Expired -> StatusBadgeTone.Warning
            }
        }
    }

private const val SKELETON_ROWS = 3

private const val AMINA_ID = "amina"
private const val AMINA_NAME = "Amina Otieno"
private const val BRIAN_ID = "brian"
private const val BRIAN_NAME = "Brian Kimani"

private val previewExpiry = Instant.fromEpochSeconds(1_762_000_000)

private fun previewInvite(
    id: String,
    name: String,
    status: PanelInviteStatus,
    role: PanelRole = PanelRole.Panelist,
    sync: SyncStatus = SyncStatus.Synced,
) = PanelInvite(
    member = MemberSummary(MemberId(id), name, id, null, tags = emptyList()),
    status = status,
    role = role,
    expiresAt = previewExpiry,
    sync = sync,
)

/** One PanelSpeakersStep preview state. */
data class PanelSpeakersStepSample(
    val greeting: Greeting = Greeting.Anonymous,
    val ownRole: PanelRole = PanelRole.Panelist,
    val invites: List<PanelInvite> = emptyList(),
    val inviteFailed: Boolean = false,
    val inviteOffline: Boolean = false,
    val ruleBroken: Boolean = false,
    val loading: Boolean = false,
)

private class PanelSpeakersStepPreviewProvider : PreviewParameterProvider<PanelSpeakersStepSample> {
    override val values: Sequence<PanelSpeakersStepSample> =
        sequenceOf(
            // 435:4442 / 441:46488
            PanelSpeakersStepSample(
                greeting = Greeting.Named(firstName = "Amina", displayName = "Amina Yusuf"),
                invites =
                    listOf(
                        previewInvite(AMINA_ID, AMINA_NAME, PanelInviteStatus.Pending),
                        previewInvite(BRIAN_ID, BRIAN_NAME, PanelInviteStatus.Accepted, PanelRole.Moderator),
                    ),
            ),
            // Guest: the row reads "You".
            PanelSpeakersStepSample(
                greeting = Greeting.Anonymous,
                invites =
                    listOf(
                        previewInvite(AMINA_ID, AMINA_NAME, PanelInviteStatus.Pending),
                    ),
            ),
            // A long display name, which wraps at 200% font.
            PanelSpeakersStepSample(
                greeting =
                    Greeting.Named(
                        firstName = "Wanjiku",
                        displayName = "Wanjiku Nyambura Mwangi-Kamau de la Fontaine",
                    ),
                ownRole = PanelRole.Moderator,
                invites =
                    listOf(
                        previewInvite(AMINA_ID, AMINA_NAME, PanelInviteStatus.Pending),
                        previewInvite(BRIAN_ID, BRIAN_NAME, PanelInviteStatus.Accepted),
                    ),
            ),
            // 441:46504
            PanelSpeakersStepSample(loading = true),
            PanelSpeakersStepSample(ruleBroken = true),
            PanelSpeakersStepSample(
                greeting = Greeting.Named(firstName = "Amina", displayName = "Amina Yusuf"),
                ownRole = PanelRole.Moderator,
                inviteFailed = true,
                inviteOffline = true,
                invites =
                    listOf(
                        previewInvite(AMINA_ID, AMINA_NAME, PanelInviteStatus.Pending, sync = SyncStatus.Pending),
                        previewInvite(BRIAN_ID, BRIAN_NAME, PanelInviteStatus.Pending, sync = SyncStatus.Failed(DomainError.Network)),
                        previewInvite("wanjiru", "Wanjiru Mwangi", PanelInviteStatus.Declined),
                        previewInvite("kevin", "Kevin Odhiambo", PanelInviteStatus.Expired),
                    ),
            ),
        )
}

@Android254ComponentPreviews
@Composable
private fun PanelSpeakersStepPreview(
    @PreviewParameter(PanelSpeakersStepPreviewProvider::class) sample: PanelSpeakersStepSample,
) {
    ComponentPreviewWrapper {
        PanelSpeakersStep(
            greeting = sample.greeting,
            ownRole = sample.ownRole,
            invites = sample.invites,
            inviteFailed = sample.inviteFailed,
            inviteOffline = sample.inviteOffline,
            ruleBroken = sample.ruleBroken,
            loading = sample.loading,
            onOwnRoleChange = {},
            onRetry = {},
            onInvite = {},
        )
    }
}
