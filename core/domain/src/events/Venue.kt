package ke.kotlinke.android254.core.domain.events

import ke.kotlinke.android254.core.domain.ids.VenueId

/**
 * The place an [Event] is held at.
 *
 * @property id the venue's identifier.
 * @property name the venue's display name, such as "Kasha Hub".
 * @property address the street address or area, shown under the name.
 * @property directions how to find the room once inside the building, or null when there are none.
 * @property wifi the guest Wi-Fi network for the venue, or null when there are no details to share.
 * @property mapUrl the URL of a map for the venue, or null when there is none.
 */
data class Venue(
    val id: VenueId,
    val name: String,
    val address: String,
    val directions: String?,
    val wifi: WifiInfo?,
    val mapUrl: String?,
)

/**
 * Guest Wi-Fi details for a [Venue], shown to members at the event.
 *
 * @property network the name of the Wi-Fi network.
 * @property password the password for the network.
 */
data class WifiInfo(
    val network: String,
    val password: String,
)
