package ke.kotlinke.android254.core.domain.organiser.models

import ke.kotlinke.android254.core.domain.ids.SessionId
import kotlin.time.Instant

data class AgendaTimesDomain(
    val endsAt: Instant,
    val sessions: List<SessionTimesDomain>,
)

data class SessionTimesDomain(
    val id: SessionId,
    val startsAt: Instant,
    val endsAt: Instant,
)

data class TimesFormDomain(
    val startsAt: Instant,
    val endsAt: Instant,
    val previousStartsAt: Instant,
    val previousEndsAt: Instant,
    val moveLater: Boolean,
)
