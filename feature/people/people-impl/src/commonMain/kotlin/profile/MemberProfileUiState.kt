package ke.kotlinke.android254.feature.people.impl.profile

import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.people.ProfileLinkType
import ke.kotlinke.android254.feature.people.impl.PeopleLabels

/** What the Member profile screen shows. */
sealed interface MemberProfileUiState {
    /** The member is loading. */
    data object Loading : MemberProfileUiState

    /** The member couldn't be read. The screen offers Retry. */
    data object Error : MemberProfileUiState

    /**
     * The member's profile.
     *
     * @property tagBadge the member's tag labels as the server sent them, or null when there are none.
     * @property isMe whether this is the viewer's own profile, which has no Connect and no mentorship.
     * @property confirmingRemove whether the remove-connection dialog is showing.
     * @property inCommon the names of the topics the member shares with the viewer.
     * @property mentorshipVisible whether the member accepts mentees and this isn't the viewer.
     * @property requestingMentorship whether a mentorship request is on its way.
     */
    data class Loaded(
        val name: String,
        val avatarUrl: String?,
        val headline: String?,
        val tagBadge: String?,
        val links: List<LinkModel>,
        val isMe: Boolean,
        val connection: ConnectionStatus,
        val confirmingRemove: Boolean,
        val inCommon: List<String>,
        val talks: List<TalkModel>,
        val mentorshipVisible: Boolean,
        val requestingMentorship: Boolean,
    ) : MemberProfileUiState
}

/** A link chip: the site [type], the [label] shown and the address [url] it opens. */
data class LinkModel(
    val type: ProfileLinkType,
    val label: String,
    val url: String,
)

/** A talk row for the session [sessionId]: the [overline] ("UPCOMING · 24 JAN"), the [title] and the [meta] ("<event> · 30 min"). */
data class TalkModel(
    val sessionId: SessionId,
    val overline: String,
    val title: String,
    val meta: String,
)

/** Where the viewer stands with the member. */
enum class ConnectionStatus {
    Connected,
    NotConnected,

    /** A connect or remove is on its way. */
    Busy,
}

/** Things the profile can ask for. */
sealed interface MemberProfileEvent {
    data object Connect : MemberProfileEvent

    /** The Connected button was tapped, which asks before removing. */
    data object ConnectedTapped : MemberProfileEvent

    data object ConfirmRemove : MemberProfileEvent

    data object CancelRemove : MemberProfileEvent

    data object RequestMentorship : MemberProfileEvent

    data object Share : MemberProfileEvent

    data class OpenLink(
        val url: String,
    ) : MemberProfileEvent

    data object Retry : MemberProfileEvent

    data class TalkClicked(
        val sessionId: SessionId,
    ) : MemberProfileEvent

    /** The Route's resolved strings. The screen stays loading until they arrive. */
    data class LabelsResolved(
        val labels: PeopleLabels,
    ) : MemberProfileEvent
}

/** One-off things the screen does. The Route shows each toast. */
sealed interface MemberProfileEffect {
    data class OpenUrl(
        val url: String,
    ) : MemberProfileEffect

    data class OpenSession(
        val sessionId: SessionId,
    ) : MemberProfileEffect

    /** "Sign in to connect". */
    data object SignInToConnect : MemberProfileEffect

    /** "Couldn't connect. Try again." */
    data object ConnectFailed : MemberProfileEffect

    /** "Couldn't remove the connection. Try again." */
    data object RemoveFailed : MemberProfileEffect

    /** "Mentorship requested". */
    data object MentorshipSent : MemberProfileEffect

    /** "You've already asked <first name>". */
    data class MentorshipAlready(
        val firstName: String,
    ) : MemberProfileEffect

    /** "Couldn't send the request. Try again." */
    data object MentorshipFailed : MemberProfileEffect
}
