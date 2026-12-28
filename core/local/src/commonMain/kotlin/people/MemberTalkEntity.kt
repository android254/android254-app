package ke.kotlinke.android254.core.local.people

import androidx.room.Entity
import kotlin.time.Instant

/**
 * A cached talk a member gives, keyed by member and session.
 *
 * There is no foreign key to `members`, because talks are cached for members whose profile isn't stored.
 *
 * @property memberId the member who gives the talk.
 * @property sessionId the session the talk is scheduled as.
 * @property eventId the event the session belongs to.
 * @property title the talk's title.
 * @property eventTitle the title of the event it is given at.
 * @property startsAt when the talk starts.
 * @property minutes how long the talk runs, in minutes.
 */
@Entity(
    tableName = "member_talks",
    primaryKeys = ["memberId", "sessionId"],
)
data class MemberTalkEntity(
    val memberId: String,
    val sessionId: String,
    val eventId: String,
    val title: String,
    val eventTitle: String,
    val startsAt: Instant,
    val minutes: Int,
)
