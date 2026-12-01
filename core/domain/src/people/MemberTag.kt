package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.ids.TagId

/**
 * A label on a member, such as "GDE" or "Mentor".
 *
 * Tags are an open set that the server defines and can change at any time, so they are not an enum and no behaviour
 * keys off a particular tag. Show [label] as given; use flags such as [Member.acceptsMentees] for behaviour.
 *
 * @property id the tag's identifier, used to filter the directory.
 * @property label the text shown on the chip.
 */
data class MemberTag(
    val id: TagId,
    val label: String,
)
