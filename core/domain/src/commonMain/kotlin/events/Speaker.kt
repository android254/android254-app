package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SpeakerId

/**
 * A person presenting in a [Session]. A speaker may or may not be a member of the community.
 *
 * @property id the speaker's identifier.
 * @property name the speaker's name.
 * @property headline a short line under the name, such as "Android lead", or null.
 * @property company the company the speaker works for, or null.
 * @property avatarUrl the URL of the speaker's photo, or null.
 * @property bio a longer description of the speaker, or null.
 * @property memberId the speaker's member profile, when they have one, or null.
 * @property tag a label shown above the speaker's name, such as "Google Developer Expert", or null.
 */
data class Speaker(
    val id: SpeakerId,
    val name: String,
    val headline: String?,
    val company: String?,
    val avatarUrl: String?,
    val bio: String?,
    val memberId: MemberId?,
    val tag: String? = null,
)
