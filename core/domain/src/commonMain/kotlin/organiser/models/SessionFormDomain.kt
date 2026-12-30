package ke.kotlinke.android254.core.domain.organiser.models

import ke.kotlinke.android254.core.domain.events.SessionFormat
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.ids.SessionId
import ke.kotlinke.android254.core.domain.ids.SpeakerId
import kotlin.time.Instant

data class SessionFormDomain(
    val title: String,
    val description: String,
    val format: SessionFormat,
    val startsAt: Instant,
    val endsAt: Instant,
    val room: String?,
    val speakers: List<SessionSpeakerDomain>,
)

sealed interface SessionSpeakerDomain {
    data class Listed(
        val id: SpeakerId,
    ) : SessionSpeakerDomain

    data class FromMember(
        val id: MemberId,
    ) : SessionSpeakerDomain

    data class Named(
        val name: String,
    ) : SessionSpeakerDomain
}

sealed interface SessionPlaceDomain {
    val other: SessionId

    data class Before(
        override val other: SessionId,
    ) : SessionPlaceDomain

    data class After(
        override val other: SessionId,
    ) : SessionPlaceDomain
}
