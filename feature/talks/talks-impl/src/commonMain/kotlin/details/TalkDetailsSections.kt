package ke.kotlinke.android254.feature.talks.impl.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.talks.PanelInviteStatus
import ke.kotlinke.android254.core.domain.talks.PanelRole
import ke.kotlinke.android254.core.domain.talks.PanelSpeaker
import ke.kotlinke.android254.core.domain.talks.models.TalkSlotDomain
import ke.kotlinke.android254.core.ui.components.Android254Card
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.components.StatusTimeline
import ke.kotlinke.android254.core.ui.components.StatusTimelineStep
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.talks.impl.mytalks.MyTalkText
import ke.kotlinke.android254.feature.talks.impl.mytalks.joined
import ke.kotlinke.android254.feature.talks.impl.mytalks.resolve
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TalkHeaderSection(
    badge: TalkBadge,
    title: String,
    meta: List<MyTalkText>,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        StatusBadge(label = badge.text.resolve(), tone = badge.tone, showIcon = true)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = meta.joined().uppercase(),
            style = Android254Theme.monoTypography.overline,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
internal fun TalkNoteSection(
    note: TalkNote,
    modifier: Modifier = Modifier,
) {
    InlineNote(
        text = note.body.resolve(),
        title = note.title?.resolve(),
        tone = note.tone,
        icon = note.icon,
        modifier = modifier,
    )
}

@Composable
internal fun TalkSessionSection(
    slot: TalkSlotDomain,
    saveCount: Int,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(title = stringResource(Android254Strings.TalksYourSessionTitle), overline = slot.eventTitle.uppercase())
        Android254Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space4)) {
                Text(
                    text = slotLabel(slot.startsAt),
                    style = Android254Theme.monoTypography.meta,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = slot.venueName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Android254Strings.TalksYourSessionLive),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (saveCount > 0) {
                    Text(
                        text = pluralStringResource(Android254Strings.SessionDetailSaveCount, saveCount, saveCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
internal fun TalkTextSection(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8)) {
        SectionHeader(title = title)
        Text(text = body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TalkTopicsSection(
    topics: List<Topic>,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.TalksYourTopicsTitle))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            topics.forEach { topic -> Chip(label = topic.name, onClick = null, style = ChipStyle.Topic) }
        }
    }
}

@Composable
internal fun TalkProgressSection(
    steps: List<TalkTimelineStep>,
    modifier: Modifier = Modifier,
) {
    val resolved = steps.map { StatusTimelineStep(it.title.resolve(), it.supporting?.resolve(), it.state) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space12)) {
        SectionHeader(
            title = stringResource(Android254Strings.TalksYourProgressTitle),
            overline = stringResource(Android254Strings.TalksYourProgressOverline).uppercase(),
        )
        StatusTimeline(steps = resolved)
    }
}

@Composable
internal fun TalkOutlineSection(
    takeaways: List<String>,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(title = stringResource(Android254Strings.TalksYourOutlineTitle))
        takeaways.forEachIndexed { index, takeaway ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space12), verticalAlignment = Alignment.Top) {
                Text(
                    text = "${index + 1}",
                    style = Android254Theme.monoTypography.meta,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = takeaway,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
internal fun TalkPanelSection(
    speakers: List<PanelSpeaker>,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionHeader(
            title = stringResource(Android254Strings.TalksYourPanelTitle),
            modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin),
        )
        speakers.forEach { speaker -> TalkSpeakerRow(speaker) }
    }
}

@Composable
private fun TalkSpeakerRow(speaker: PanelSpeaker) {
    val role = stringResource(roleLabelOf(speaker.role))
    val status = stringResource(statusLabelOf(speaker.status))
    val rowLabel = stringResource(Android254Strings.TalksDetailsSpeakerLabel, speaker.member.displayName, role, status)
    ListItem(
        headline = speaker.member.displayName,
        supporting = role,
        leading = { Avatar(name = speaker.member.displayName, model = speaker.member.avatarUrl) },
        trailing = { StatusBadge(label = status, tone = statusToneOf(speaker.status)) },
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = rowLabel },
    )
}

@Composable
internal fun TalkResourcesSection(
    resources: List<TalkResource>,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    Column(modifier) {
        SectionHeader(
            title = stringResource(Android254Strings.TalksYourResourcesTitle),
            modifier = Modifier.padding(horizontal = Android254Theme.spacing.screenMargin),
        )
        resources.forEach { resource ->
            ListItem(
                headline = stringResource(resource.label),
                supporting = resource.url,
                leading = { ListItemIcon(resource.icon) },
                trailing = { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) },
                onClick = { uriHandler.openUri(resource.url) },
            )
        }
    }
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
