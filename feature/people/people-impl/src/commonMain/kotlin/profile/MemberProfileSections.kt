package ke.kotlinke.android254.feature.people.impl.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.InlineNote
import ke.kotlinke.android254.core.ui.components.ListItem
import ke.kotlinke.android254.core.ui.components.ListItemIcon
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.Skeleton
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The centred header: avatar, name, headline, tag badge and link chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileHeader(
    name: String,
    avatarUrl: String?,
    headline: String?,
    tagBadge: String?,
    links: List<LinkModel>,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Avatar(name = name, size = AvatarSize.LG, model = avatarUrl)
        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (headline != null) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (tagBadge != null) {
            StatusBadge(label = tagBadge, tone = StatusBadgeTone.Primary, showIcon = true)
        }
        if (links.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.space8, Alignment.CenterHorizontally),
                modifier = Modifier.fillMaxWidth(),
            ) {
                links.forEach { link ->
                    Chip(
                        label = link.chipLabel(),
                        onClick = { onOpenLink(link.url) },
                        style = ChipStyle.Assist,
                        leadingIcon =
                            if (link.type == ProfileLinkType.GitHub) {
                                Android254Icons.BrandGithub
                            } else {
                                Android254Icons.OpenInNew
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkModel.chipLabel(): String =
    when (type) {
        ProfileLinkType.GitHub -> stringResource(Android254Strings.PeopleLinkGithub)
        ProfileLinkType.LinkedIn -> stringResource(Android254Strings.PeopleLinkLinkedin)
        ProfileLinkType.X -> stringResource(Android254Strings.PeopleLinkX)
        ProfileLinkType.Website, ProfileLinkType.Other -> label
    }

/** Connect (Filled), Requested (Outlined, with the clock and a chevron), or Connected (Outlined, with the check). Disabled while a change is on its way. */
@Composable
internal fun ConnectButton(
    status: ConnectionStatus,
    onConnect: () -> Unit,
    onConnected: () -> Unit,
    onRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = status != ConnectionStatus.Busy
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        if (status == ConnectionStatus.Connected) {
            Button(
                text = stringResource(Android254Strings.MemberConnected),
                onClick = onConnected,
                style = ButtonStyle.Outlined,
                leadingIcon = Android254Icons.Check,
            )
        } else if (status == ConnectionStatus.Requested) {
            Button(
                text = stringResource(Android254Strings.MemberRequested),
                onClick = onRequested,
                style = ButtonStyle.Outlined,
                leadingIcon = Android254Icons.Schedule,
                trailingIcon = Android254Icons.ExpandMore,
            )
        } else {
            Button(
                text = stringResource(Android254Strings.MemberConnect),
                onClick = onConnect,
                enabled = enabled,
                leadingIcon = Android254Icons.Add,
            )
        }
    }
}

/** The topics the member shares with the viewer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InCommonSection(
    topics: List<String>,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
        SectionHeader(
            title = stringResource(Android254Strings.PeopleProfileInCommon),
            overline =
                if (topics.size == 1) {
                    stringResource(Android254Strings.PeopleProfileTopicsOverlineOne)
                } else {
                    stringResource(Android254Strings.PeopleProfileTopicsOverlineMany, topics.size)
                },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            topics.forEach { Chip(label = it, onClick = null, style = ChipStyle.Topic) }
        }
    }
}

/** The member's talks. Tapping a row opens its session through [onTalkClick]. */
@Composable
internal fun TalksSection(
    talks: List<TalkModel>,
    onTalkClick: (SessionId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth()) {
        SectionHeader(
            title = stringResource(Android254Strings.PeopleProfileTalks),
            modifier = Modifier.padding(horizontal = spacing.screenMargin),
        )
        talks.forEach { talk ->
            ListItem(
                headline = talk.title,
                overline = talk.overline,
                supporting = talk.meta,
                leading = { ListItemIcon(Android254Icons.Mic) },
                trailing = { Icon(painterResource(Android254Icons.ChevronRight), contentDescription = null) },
                onClick = { onTalkClick(talk.sessionId) },
            )
        }
    }
}

/** The mentorship callout with its Request mentorship button. */
@Composable
internal fun MentorshipSection(
    firstName: String,
    requesting: Boolean,
    onRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin), verticalArrangement = Arrangement.spacedBy(spacing.space12)) {
        InlineNote(
            title = stringResource(Android254Strings.PeopleProfileMentorTitle),
            text = stringResource(Android254Strings.PeopleProfileMentorBody, firstName),
            icon = Android254Icons.School,
        )
        Button(
            text = stringResource(Android254Strings.PeopleProfileRequestMentorship),
            onClick = onRequest,
            style = ButtonStyle.Tonal,
            enabled = !requesting,
            leadingIcon = Android254Icons.School,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The loading shape of the profile. */
@Composable
internal fun ProfileSkeleton(modifier: Modifier = Modifier) {
    val spacing = Android254Theme.spacing
    Column(
        modifier.fillMaxWidth().padding(horizontal = spacing.screenMargin),
        verticalArrangement = Arrangement.spacedBy(spacing.space12),
    ) {
        Skeleton(Modifier.fillMaxWidth(SKELETON_NARROW).height(spacing.space12))
        Skeleton(Modifier.fillMaxWidth(SKELETON_WIDE).height(spacing.space24))
        Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space16))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
            repeat(SKELETON_DOTS) { Skeleton(Modifier.size(spacing.space32), shape = Android254Theme.shapes.pill) }
        }
        Skeleton(Modifier.fillMaxWidth().height(spacing.space48), shape = Android254Theme.shapes.pill)
        repeat(SKELETON_ROWS) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space16)) {
                Skeleton(Modifier.size(spacing.space40))
                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    Skeleton(Modifier.fillMaxWidth(SKELETON_MEDIUM).height(spacing.space12))
                    Skeleton(Modifier.fillMaxWidth().height(spacing.space12))
                }
            }
        }
    }
}

private const val SKELETON_NARROW = 0.3f
private const val SKELETON_WIDE = 0.8f
private const val SKELETON_MEDIUM = 0.5f
private const val SKELETON_DOTS = 3
private const val SKELETON_ROWS = 2
