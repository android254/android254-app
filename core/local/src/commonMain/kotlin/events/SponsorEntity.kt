package ke.kotlinke.android254.core.local.events

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A cached sponsor, mirroring the domain `Sponsor`.
 *
 * @property id the sponsor's identifier.
 * @property name the sponsor's display name.
 * @property logoUrl the URL of the sponsor's logo.
 * @property websiteUrl the sponsor's website, or null when it has none.
 * @property description a short description of the sponsor, or null.
 */
@Entity(tableName = "sponsors")
data class SponsorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val logoUrl: String,
    val websiteUrl: String?,
    val description: String?,
)
