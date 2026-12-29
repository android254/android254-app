package ke.kotlinke.android254.core.domain.organiser.models

import kotlin.time.Instant

enum class EventStageDomain {
    Draft,
    Upcoming,
    Past,
    Cancelled,
}

fun ManagedEventDomain.stageAt(now: Instant): EventStageDomain =
    when {
        status == ManagedEventStatusDomain.Draft -> EventStageDomain.Draft
        status == ManagedEventStatusDomain.Cancelled -> EventStageDomain.Cancelled
        endsAt <= now -> EventStageDomain.Past
        else -> EventStageDomain.Upcoming
    }

fun ManagedEventDomain.canEdit(now: Instant): Boolean = stageAt(now) == EventStageDomain.Draft || stageAt(now) == EventStageDomain.Upcoming

fun ManagedEventDomain.canAnnounce(now: Instant): Boolean = status == ManagedEventStatusDomain.Published && announcedAt == null && startsAt > now

fun ManagedEventDomain.canCancel(now: Instant): Boolean = stageAt(now) == EventStageDomain.Upcoming

fun ManagedEventDomain.canRemove(): Boolean = goingCount == 0
