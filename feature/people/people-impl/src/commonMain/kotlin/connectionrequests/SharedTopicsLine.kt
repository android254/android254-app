package ke.kotlinke.android254.feature.people.impl.connectionrequests

import ke.kotlinke.android254.feature.people.impl.PeopleLabels

private const val SEPARATOR = " · "
private const val SHARED_TOPIC_NAMES = 3

internal data class SharedTopicsLabels(
    val one: String,
    val many: String,
)

internal fun sharedTopicsLine(
    topicNames: List<String>,
    labels: SharedTopicsLabels,
): String? {
    if (topicNames.isEmpty()) {
        return null
    }
    val count = topicNames.size
    val head =
        if (count == 1) {
            labels.one
        } else {
            labels.many.replace(PeopleLabels.COUNT_TOKEN, count.toString())
        }
    val shown = topicNames.take(SHARED_TOPIC_NAMES).joinToString(", ")
    val more = count - SHARED_TOPIC_NAMES
    val tail =
        if (more > 0) {
            "$shown +$more"
        } else {
            shown
        }
    return "$head$SEPARATOR$tail"
}
