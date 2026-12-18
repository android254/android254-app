package ke.kotlinke.android254.core.domain.people

/**
 * The editable fields of the signed-in member's profile, as saved by `MemberRepository.updateProfile`.
 *
 * @property displayName the name shown on the profile and in lists.
 * @property headline a short line under the name, or null.
 * @property bio a longer description of the member, or null.
 * @property links the member's external profile links.
 * @property openToWork whether the member is looking for work, which shows on their profile.
 * @property location where the member is based. Null leaves it unchanged, and an empty string clears it.
 * @property showInNetwork whether others can find the member in search. Null leaves it unchanged.
 * @property openToCollaborate whether the member shows as open to collaborate. Null leaves it unchanged.
 * @property acceptsMentees whether the member mentors first-time speakers. Null leaves it unchanged.
 */
data class ProfileUpdate(
    val displayName: String,
    val headline: String?,
    val bio: String?,
    val links: List<ProfileLink>,
    val openToWork: Boolean,
    val location: String? = null,
    val showInNetwork: Boolean? = null,
    val openToCollaborate: Boolean? = null,
    val acceptsMentees: Boolean? = null,
)
