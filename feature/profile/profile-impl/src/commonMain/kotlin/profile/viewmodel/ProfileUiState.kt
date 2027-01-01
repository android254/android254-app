package ke.kotlinke.android254.feature.profile.impl.profile.viewmodel

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.domain.ids.BadgeId
import ke.kotlinke.android254.core.domain.ids.TalkSubmissionId
import ke.kotlinke.android254.core.domain.people.ProfileLinkType

data class ProfileUiState(
    val loading: Boolean = true,
    val guest: Boolean = false,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val header: ProfileHeader? = null,
    val topics: List<ProfileTopic>? = null,
    val journey: ProfileJourney? = null,
    val badges: List<ProfileBadge> = emptyList(),
    val mentorships: ProfileMentorships? = null,
    val activityFailed: Boolean = false,
    val activityOffline: Boolean = false,
    val account: String = "",
    val signingIn: Boolean = false,
    val signingOut: Boolean = false,
    val editingTopics: Boolean = false,
    val showDebugMenu: Boolean = false,
    val showPanelInvite: Boolean = false,
)

data class ProfileHeader(
    val name: String,
    val avatarUrl: String?,
    val role: String?,
    val location: String?,
    val organiser: Boolean,
    val newMember: Boolean,
    val openToCollaborate: Boolean,
    val links: List<ProfileLinkChip>,
)

data class ProfileLinkChip(
    val type: ProfileLinkType,
    val url: String,
)

data class ProfileTopic(
    val id: String,
    val name: String,
    val count: Int?,
)

data class ProfileJourney(
    val season: Int,
    val meetups: Int,
    val sessions: Int,
    val topicsExplored: Int,
)

data class ProfileMentorships(
    val mentors: Int,
    val requests: Int,
)

data class ProfileBadge(
    val id: BadgeId,
    val name: String,
    val description: String,
    val icon: ProfileBadgeIcon,
    val status: ProfileBadgeStatus,
    val earnedToday: Boolean = false,
)

enum class ProfileBadgeIcon {
    Event,
    Bolt,
    TrendingUp,
    Mic,
    School,
    Groups,
    Rocket,
}

enum class ProfileBadgeStatus {
    Locked,
    ReadyToUnlock,
    Unlocking,
    Earned,
}

enum class ProfileMessage {
    SignInFailed,
    SignOutFailed,
}

sealed interface ProfileEvent {
    data object Shown : ProfileEvent

    data object Hidden : ProfileEvent

    data object RetryClicked : ProfileEvent

    data object EditProfileClicked : ProfileEvent

    data object EditTopicsClicked : ProfileEvent

    data object TopicsSheetClosed : ProfileEvent

    data class LinkClicked(
        val url: String,
    ) : ProfileEvent

    data class BadgeShown(
        val id: BadgeId,
    ) : ProfileEvent

    data class TalkClicked(
        val id: TalkSubmissionId,
    ) : ProfileEvent

    data object AllTalksClicked : ProfileEvent

    data object MeetupsClicked : ProfileEvent

    data object MentorshipsClicked : ProfileEvent

    data object SettingsClicked : ProfileEvent

    data object SignInClicked : ProfileEvent

    data object SignOutClicked : ProfileEvent

    data object DebugMenuClicked : ProfileEvent

    data object PanelInviteClicked : ProfileEvent
}

sealed interface ProfileEffect {
    data class Navigate(
        val key: NavKey,
    ) : ProfileEffect

    data class OpenUrl(
        val url: String,
    ) : ProfileEffect

    data class ShowMessage(
        val message: ProfileMessage,
    ) : ProfileEffect
}
