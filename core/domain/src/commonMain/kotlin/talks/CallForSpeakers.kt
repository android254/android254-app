package ke.kotlinke.android254.core.domain.talks

import kotlin.time.Instant

/** Facts about the call for speakers that the app shows. */
object CallForSpeakers {
    /** When submissions close: 10 Feb 2027 at 23:59 East Africa Time (UTC+3). */
    val closesAt: Instant = Instant.parse("2027-02-10T20:59:00Z")
}
