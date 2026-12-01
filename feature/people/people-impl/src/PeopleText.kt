package ke.kotlinke.android254.feature.people.impl

import ke.kotlinke.android254.core.domain.people.MemberTag
import ke.kotlinke.android254.core.domain.people.MemberTalk
import ke.kotlinke.android254.core.domain.people.Topic
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private const val SEPARATOR = " · "
private const val SHARED_TOPIC_NAMES = 2
private const val EAT_OFFSET_HOURS = 3

private val eat: TimeZone = UtcOffset(hours = EAT_OFFSET_HOURS).asTimeZone()

/**
 * The resolved fixed strings the people text needs, so the mapping stays pure. Templates hold [COUNT_TOKEN] where the
 * number goes. Tag labels and topic names come from the server and are never part of this.
 */
data class PeopleLabels(
    val openToWork: String,
    val sharedCount: String,
    val sharedTopicsOne: String,
    val sharedTopicsMany: String,
    val upcoming: String,
    val past: String,
    val minutes: String,
) {
    companion object {
        /** The placeholder the templates carry for the number. */
        const val COUNT_TOKEN = "{count}"
    }
}

/**
 * The overline on a member row: "OPEN TO WORK", then each tag's label in capitals, then "<n> SHARED" when [sharedCount]
 * is above zero, joined with " · ". Null when there is nothing to show.
 */
fun memberOverline(
    tags: List<MemberTag>,
    openToWork: Boolean,
    sharedCount: Int,
    labels: PeopleLabels,
): String? =
    buildList {
        if (openToWork) {
            add(labels.openToWork)
        }
        tags.forEach { add(it.label.uppercase()) }
        if (sharedCount > 0) {
            add(labels.sharedCount.withCount(sharedCount))
        }
    }.takeIf { it.isNotEmpty() }?.joinToString(SEPARATOR)

/** The overline on a card: the first tag's label in capitals, or null when there are no tags. */
fun cardOverline(tags: List<MemberTag>): String? = tags.firstOrNull()?.label?.uppercase()

/** "<n> shared topics · A, B" naming the first two topics, or "1 shared topic" in the singular. */
fun sharedTopicsLine(
    topics: List<Topic>,
    labels: PeopleLabels,
): String {
    val count = topics.size
    val head =
        if (count == 1) {
            labels.sharedTopicsOne
        } else {
            labels.sharedTopicsMany.withCount(count)
        }
    val names = topics.take(SHARED_TOPIC_NAMES).joinToString(", ") { it.name }
    return if (names.isEmpty()) {
        head
    } else {
        "$head$SEPARATOR$names"
    }
}

/** The tag labels as the server sent them, joined with " · ", or null when there are none. */
fun tagBadge(tags: List<MemberTag>): String? = tags.takeIf { it.isNotEmpty() }?.joinToString(SEPARATOR) { it.label }

/**
 * "UPCOMING · 24 JAN" when the talk starts at or after [now], else "PAST · OCT 2026". Dates are in East Africa Time.
 */
fun talkOverline(
    talk: MemberTalk,
    now: Instant,
    labels: PeopleLabels,
): String {
    val date = talk.startsAt.toLocalDateTime(eat)
    val month = date.month.shortName()
    return if (talk.startsAt >= now) {
        "${labels.upcoming}$SEPARATOR${date.day} $month"
    } else {
        "${labels.past}$SEPARATOR$month ${date.year}"
    }
}

/** "<eventTitle> · <n> min". */
fun talkMeta(
    talk: MemberTalk,
    labels: PeopleLabels,
): String = "${talk.eventTitle}$SEPARATOR${labels.minutes.withCount(talk.minutes)}"

private fun Month.shortName(): String = name.take(3)

private fun String.withCount(count: Int): String = replace(PeopleLabels.COUNT_TOKEN, count.toString())
