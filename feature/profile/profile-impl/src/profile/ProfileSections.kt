package ke.kotlinke.android254.feature.profile.impl.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onFirstVisible
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.core.domain.talks.TalkFormat
import ke.kotlinke.android254.core.domain.talks.TalkSubmissionStatus
import ke.kotlinke.android254.core.ui.components.AchievementBadge
import ke.kotlinke.android254.core.ui.components.Avatar
import ke.kotlinke.android254.core.ui.components.AvatarSize
import ke.kotlinke.android254.core.ui.components.Button
import ke.kotlinke.android254.core.ui.components.ButtonStyle
import ke.kotlinke.android254.core.ui.components.Chip
import ke.kotlinke.android254.core.ui.components.ChipStyle
import ke.kotlinke.android254.core.ui.components.SectionHeader
import ke.kotlinke.android254.core.ui.components.SettingsRow
import ke.kotlinke.android254.core.ui.components.SettingsRowTrailing
import ke.kotlinke.android254.core.ui.components.StatTile
import ke.kotlinke.android254.core.ui.components.StatTileTone
import ke.kotlinke.android254.core.ui.components.StatusBadge
import ke.kotlinke.android254.core.ui.components.StatusBadgeTone
import ke.kotlinke.android254.core.ui.preview.Android254ComponentPreviews
import ke.kotlinke.android254.core.ui.preview.ComponentPreviewWrapper
import ke.kotlinke.android254.core.ui.resources.Android254Icons
import ke.kotlinke.android254.core.ui.resources.Android254Strings
import ke.kotlinke.android254.core.ui.theme.Android254Theme
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileBadge
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileBadgeIcon
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileBadgeStatus
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileHeader
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileJourney
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileLinkChip
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileMentorships
import ke.kotlinke.android254.feature.profile.impl.profile.viewmodel.ProfileTopic
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

private const val LARGE_FONT_SCALE = 1.5f
private const val BADGE_COLUMNS = 3
private const val LARGE_FONT_BADGE_COLUMNS = 2
private const val BADGE_VISIBLE_FRACTION = 0.7f

internal fun Modifier.bleed(horizontal: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = horizontal.roundToPx()
        val width = constraints.maxWidth + extra * 2
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
    }

@Composable
private fun largeFont(): Boolean = LocalDensity.current.fontScale >= LARGE_FONT_SCALE

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileHeaderSection(
    header: ProfileHeader,
    onLinkClick: (String) -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.space8),
    ) {
        Avatar(name = header.name, size = AvatarSize.XL, model = header.avatarUrl)
        Text(
            text = header.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        roleAndLocation(header.role, header.location)?.let { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (header.organiser) {
            StatusBadge(stringResource(Android254Strings.ProfileOrganiser), tone = StatusBadgeTone.Primary, showIcon = true)
        }
        if (header.newMember) {
            StatusBadge(stringResource(Android254Strings.ProfileNewMember), tone = StatusBadgeTone.Neutral, showIcon = true)
        }
        if (header.openToCollaborate) {
            StatusBadge(stringResource(Android254Strings.ProfileOpenToCollaborate), tone = StatusBadgeTone.Success, showIcon = true)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8, Alignment.CenterHorizontally)) {
            header.links.forEach { link ->
                Chip(
                    label = stringResource(link.type.label()),
                    onClick = { onLinkClick(link.url) },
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
        Button(
            text = stringResource(Android254Strings.ProfileEdit),
            onClick = onEditClick,
            style = ButtonStyle.Outlined,
            leadingIcon = Android254Icons.Edit,
        )
    }
}

@Composable
private fun roleAndLocation(
    role: String?,
    location: String?,
): String? =
    if (role != null && location != null) {
        stringResource(Android254Strings.ProfileRoleAndLocation, role, location)
    } else {
        role ?: location
    }

private fun ProfileLinkType.label(): StringResource =
    when (this) {
        ProfileLinkType.LinkedIn -> Android254Strings.PeopleLinkLinkedin
        ProfileLinkType.X -> Android254Strings.PeopleLinkX
        else -> Android254Strings.PeopleLinkGithub
    }

@Composable
internal fun ProfileJourneySection(
    journey: ProfileJourney,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.ProfileJourney),
            overline = stringResource(Android254Strings.ProfileSeason, journey.season),
        )
        if (largeFont()) {
            JourneyTiles(journey) { Modifier.fillMaxWidth() }
        } else {
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                JourneyTiles(journey) { Modifier.weight(1f).fillMaxHeight() }
            }
        }
    }
}

@Composable
private fun JourneyTiles(
    journey: ProfileJourney,
    tileModifier: () -> Modifier,
) {
    StatTile(
        value = journey.meetups.toString(),
        label = stringResource(Android254Strings.ProfileMeetups),
        modifier = tileModifier(),
        tone = StatTileTone.Primary,
    )
    StatTile(
        value = journey.sessions.toString(),
        label = stringResource(Android254Strings.ProfileSessions),
        modifier = tileModifier(),
    )
    StatTile(
        value = journey.topicsExplored.toString(),
        label = stringResource(Android254Strings.ProfileTopicsExplored),
        modifier = tileModifier(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileTopicsSection(
    topics: List<ProfileTopic>,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        if (topics.isEmpty()) {
            SectionHeader(
                title = stringResource(Android254Strings.ProfileTopTopics),
                overline = stringResource(Android254Strings.ProfilePersonalise),
            )
            Button(
                text = stringResource(Android254Strings.ProfilePickTopics),
                onClick = onEditClick,
                modifier = Modifier.fillMaxWidth(),
                style = ButtonStyle.Tonal,
            )
        } else {
            SectionHeader(
                title = stringResource(Android254Strings.ProfileTopTopics),
                overline = pluralStringResource(Android254Strings.ProfileTracks, topics.size, topics.size),
                actionLabel = stringResource(Android254Strings.ProfileEditTopics),
                onAction = onEditClick,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                topics.forEach { topic ->
                    Chip(label = topic.name, onClick = onEditClick, style = ChipStyle.Topic, count = topic.count?.toString())
                }
            }
        }
    }
}

@Composable
internal fun ProfileBadgesSection(
    badges: List<ProfileBadge>,
    onBadgeShown: (BadgeId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = Android254Theme.spacing
    val columns =
        if (largeFont()) {
            LARGE_FONT_BADGE_COLUMNS
        } else {
            BADGE_COLUMNS
        }
    val unlocked = badges.count { it.status != ProfileBadgeStatus.Locked }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
        SectionHeader(
            title = stringResource(Android254Strings.ProfileBadges),
            overline = stringResource(Android254Strings.ProfileBadgesUnlocked, unlocked, badges.size),
        )
        badges.chunked(columns).forEach { row ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                row.forEach { badge ->
                    BadgeTile(badge = badge, onShown = { onBadgeShown(badge.id) }, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BadgeTile(
    badge: ProfileBadge,
    onShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibility =
        if (badge.status == ProfileBadgeStatus.ReadyToUnlock) {
            Modifier.onFirstVisible(minFractionVisible = BADGE_VISIBLE_FRACTION, callback = onShown)
        } else {
            Modifier
        }
    AchievementBadge(
        title = badge.name,
        caption =
            if (badge.earnedToday) {
                stringResource(Android254Strings.ProfileBadgeEarnedToday)
            } else {
                badge.description
            },
        icon = badge.icon.resource(),
        earned = badge.status == ProfileBadgeStatus.Earned || badge.status == ProfileBadgeStatus.Unlocking,
        modifier = modifier.then(visibility),
        unlocking = badge.status == ProfileBadgeStatus.Unlocking,
    )
}

private fun ProfileBadgeIcon.resource(): DrawableResource =
    when (this) {
        ProfileBadgeIcon.Event -> Android254Icons.Event
        ProfileBadgeIcon.Bolt -> Android254Icons.Bolt
        ProfileBadgeIcon.TrendingUp -> Android254Icons.TrendingUp
        ProfileBadgeIcon.Mic -> Android254Icons.Mic
        ProfileBadgeIcon.School -> Android254Icons.School
        ProfileBadgeIcon.Groups -> Android254Icons.Groups
        ProfileBadgeIcon.Rocket -> Android254Icons.RocketLaunch
    }

@Composable
internal fun ProfileMentorshipsRow(
    mentorships: ProfileMentorships?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val requests = mentorships?.requests ?: 0
    SettingsRow(
        title = stringResource(Android254Strings.ProfileMentorships),
        modifier = modifier,
        subtitle = mentorships?.summary(),
        icon = Android254Icons.School,
        trailing =
            if (requests > 0) {
                SettingsRowTrailing.Value(stringResource(Android254Strings.ProfileMentorshipsNew, requests))
            } else {
                SettingsRowTrailing.Chevron
            },
        onClick = onClick,
    )
}

@Composable
private fun ProfileMentorships.summary(): String {
    val mentorLine = pluralStringResource(Android254Strings.ProfileMentors, mentors, mentors)
    val requestLine = pluralStringResource(Android254Strings.ProfileMentorshipRequests, requests, requests)
    return when {
        mentors > 0 && requests > 0 -> stringResource(Android254Strings.ProfileMentorshipSummary, mentorLine, requestLine)
        mentors > 0 -> mentorLine
        requests > 0 -> requestLine
        else -> stringResource(Android254Strings.ProfileMentorshipsNone)
    }
}

@Composable
internal fun ProfileAccountSection(
    account: String,
    signingOut: Boolean,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Android254Theme.spacing.space8),
    ) {
        Button(
            text = stringResource(Android254Strings.ProfileSignOut),
            onClick = onSignOutClick,
            modifier = Modifier.fillMaxWidth(),
            style = ButtonStyle.Outlined,
            enabled = !signingOut,
        )
        Text(
            text = stringResource(Android254Strings.ProfileSignedInAs, account),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ProfileDebugSection(
    showDebugMenu: Boolean,
    showPanelInvite: Boolean,
    showMyTalks: Boolean,
    onDebugMenuClick: () -> Unit,
    onPanelInviteClick: () -> Unit,
    onMyTalksClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (showMyTalks) {
            Button(
                text = stringResource(Android254Strings.TalksMineTitle),
                onClick = onMyTalksClick,
                style = ButtonStyle.Text,
            )
        }
        if (showPanelInvite) {
            Button(
                text = stringResource(Android254Strings.HomePanelInviteDemo),
                onClick = onPanelInviteClick,
                style = ButtonStyle.Text,
            )
        }
        if (showDebugMenu) {
            Button(
                text = stringResource(Android254Strings.DebugMenuOpen),
                onClick = onDebugMenuClick,
                style = ButtonStyle.Text,
            )
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun ProfileHeaderSectionPreview() {
    ComponentPreviewWrapper { ProfileHeaderSection(header = ProfilePreviewData.header, onLinkClick = {}, onEditClick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ProfileJourneySectionPreview() {
    ComponentPreviewWrapper { ProfileJourneySection(journey = ProfilePreviewData.journey) }
}

@Android254ComponentPreviews
@Composable
private fun ProfileTopicsSectionPreview() {
    ComponentPreviewWrapper { ProfileTopicsSection(topics = ProfilePreviewData.topics, onEditClick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ProfileNoTopicsPreview() {
    ComponentPreviewWrapper { ProfileTopicsSection(topics = emptyList(), onEditClick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ProfileBadgesSectionPreview() {
    ComponentPreviewWrapper { ProfileBadgesSection(badges = ProfilePreviewData.badges, onBadgeShown = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ProfileMentorshipsRowPreview() {
    ComponentPreviewWrapper {
        Column {
            ProfileMentorshipsRow(mentorships = ProfileMentorships(mentors = 1, requests = 1), onClick = {})
            ProfileMentorshipsRow(mentorships = ProfileMentorships(mentors = 0, requests = 0), onClick = {})
        }
    }
}

@Android254ComponentPreviews
@Composable
private fun ProfileAccountSectionPreview() {
    ComponentPreviewWrapper { ProfileAccountSection(account = "zawadi@example.com", signingOut = false, onSignOutClick = {}) }
}

@Android254ComponentPreviews
@Composable
private fun ProfileDebugSectionPreview() {
    ComponentPreviewWrapper {
        ProfileDebugSection(
            showDebugMenu = true,
            showPanelInvite = true,
            showMyTalks = true,
            onDebugMenuClick = {},
            onPanelInviteClick = {},
            onMyTalksClick = {},
        )
    }
}

internal object ProfilePreviewData {
    val header =
        ProfileHeader(
            name = "Zawadi Ochieng",
            avatarUrl = null,
            role = "Android engineer",
            location = "Nairobi",
            organiser = true,
            newMember = false,
            openToCollaborate = false,
            links =
                listOf(ProfileLinkType.GitHub, ProfileLinkType.LinkedIn, ProfileLinkType.X).map {
                    ProfileLinkChip(type = it, url = "https://example.com")
                },
        )

    val journey = ProfileJourney(season = 2027, meetups = 8, sessions = 21, topicsExplored = 12)

    val topics =
        listOf("Compose" to 12, "Kotlin" to 9, "Coroutines" to 7, "KMP" to 5, "Ktor plugins" to null).map { (name, count) ->
            ProfileTopic(id = name, name = name, count = count)
        }

    val badges =
        listOf(
            badge("First meetup", "Attended your first meetup", ProfileBadgeIcon.Event, ProfileBadgeStatus.Earned),
            badge("Compose Champion", "10+ Compose sessions", ProfileBadgeIcon.Bolt, ProfileBadgeStatus.Earned),
            badge("5-meetup streak", "Five meetups in a row", ProfileBadgeIcon.TrendingUp, ProfileBadgeStatus.Earned),
            badge("First talk", "Give your first talk", ProfileBadgeIcon.Mic, ProfileBadgeStatus.Locked),
            badge("Mentor", "Mentor a first-time speaker", ProfileBadgeIcon.School, ProfileBadgeStatus.Locked),
            badge("Connector", "Make 10 connections", ProfileBadgeIcon.Groups, ProfileBadgeStatus.Locked),
        )

    val talks =
        ProfileTalks(
            items =
                listOf(
                    ProfileTalk(
                        id = TalkSubmissionId("talk-1"),
                        title = "Resilient Compose apps with WindowSizeClass",
                        format = TalkFormat.FullSession,
                        status = TalkSubmissionStatus.Accepted(submittedAt = Instant.parse("2026-12-01T09:00:00Z")),
                    ),
                ),
        )

    private fun badge(
        name: String,
        description: String,
        icon: ProfileBadgeIcon,
        status: ProfileBadgeStatus,
    ) = ProfileBadge(id = BadgeId(name), name = name, description = description, icon = icon, status = status)
}
