package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached venue, mirroring the domain `Venue`.
 *
 * The domain's optional `WifiInfo` is flattened into two nullable columns, [wifiNetwork] and [wifiPassword].
 *
 * @property id the venue's identifier.
 * @property name the venue's display name.
 * @property address the street address or area.
 * @property directions how to find the room inside the building, or null when there are none.
 * @property wifiNetwork the guest Wi-Fi network name, or null when there are no details to share.
 * @property wifiPassword the password for [wifiNetwork], or null when there are no details to share.
 * @property mapUrl the URL of a map for the venue, or null when there is none.
 */
@Entity(tableName = "venues")
data class VenueEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val directions: String?,
    val wifiNetwork: String?,
    val wifiPassword: String?,
    val mapUrl: String?,
)
