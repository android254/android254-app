package ke.kotlinke.android254.core.local.events

import androidx.room.Embedded
import androidx.room.Relation

/**
 * A session read with its speakers and, when it has one, its poll sponsor.
 *
 * @property session the session row.
 * @property speakerLinks the speaker links with their speakers, in storage order; read [speakers] for display order.
 * @property pollSponsor the sponsor of the session's poll, or null when the poll is not sponsored or none is cached.
 */
data class SessionWithSpeakers(
    @Embedded val session: SessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId", entity = SessionSpeakerCrossRef::class)
    val speakerLinks: List<SessionSpeakerWithSpeaker>,
    @Relation(parentColumn = "pollSponsorId", entityColumn = "id")
    val pollSponsor: SponsorEntity?,
) {
    /** The session's speakers in `position` order. */
    val speakers: List<SpeakerEntity>
        get() = speakerLinks.sortedBy { it.link.position }.map { it.speaker }
}

/** A speaker link read with its speaker. */
data class SessionSpeakerWithSpeaker(
    @Embedded val link: SessionSpeakerCrossRef,
    @Relation(parentColumn = "speakerId", entityColumn = "id")
    val speaker: SpeakerEntity,
)
