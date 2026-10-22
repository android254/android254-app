package ke.kotlinke.android254.core.domain.people

/**
 * The editable fields of the signed-in member's profile, as saved by `MemberRepository.updateProfile`.
 *
 * @property displayName the name shown on the profile and in lists.
 * @property headline a short line under the name, or null.
 * @property bio a longer description of the member, or null.
 * @property links the member's external profile links.
 * @property openToWork whether the member is looking for work, which shows on their profile.
 */
data class ProfileUpdate(
    val displayName: String,
    val headline: String?,
    val bio: String?,
    val links: List<ProfileLink>,
    val openToWork: Boolean,
)
