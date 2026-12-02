package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.DeepLink
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.feature.events.api.EventDetailKey

private const val SCHEME_PREFIX = "android254://"
private const val DETAIL_SEGMENT = "detail"
private const val MIN_DETAIL_DEPTH = 1
private const val MAX_DETAIL_DEPTH = 10
private const val MAX_EVENT_ID_LENGTH = 64
private val EVENT_ID_PATTERN = Regex("[a-z0-9_-]+")

/**
 * Parses an `android254://` URI into the tab and back stack it opens. Accepted forms are
 * `<tab>`, `<tab>/detail/<depth>` with a depth from 1 to 10, and `events/<eventId>` with an id of
 * 1 to 64 characters from `a-z`, `0-9`, `_` and `-`. `<tab>` is `home`, `events`, `community` or
 * `profile`. `detail` applies to Home, Community and Profile only. Matching is exact and
 * lowercase, and one trailing `/` is allowed. Anything else returns `null`.
 */
fun parseDeepLink(uri: String): DeepLink? {
    if (!uri.startsWith(SCHEME_PREFIX)) {
        return null
    }
    val segments = uri.removePrefix(SCHEME_PREFIX).removeSuffix("/").split("/")
    val tab = tabForHost(segments[0]) ?: return null
    val root = appRootKeys.getValue(tab)
    return when (segments.size) {
        1 -> {
            DeepLink(tab, listOf(root))
        }

        2 -> {
            eventLink(tab, segments[1])
        }

        3 -> {
            if (segments[1] == DETAIL_SEGMENT) {
                detailLink(tab, segments[2])
            } else {
                null
            }
        }

        else -> {
            null
        }
    }
}

private fun tabForHost(host: String): TopLevelDestination? =
    when (host) {
        "home" -> TopLevelDestination.Home
        "events" -> TopLevelDestination.Events
        "community" -> TopLevelDestination.Community
        "profile" -> TopLevelDestination.Profile
        else -> null
    }

/** The tab's root, then one placeholder detail per level up to the depth. Not for Events. */
private fun detailLink(
    tab: TopLevelDestination,
    text: String,
): DeepLink? {
    if (tab == TopLevelDestination.Events) {
        return null
    }
    val depth = parseInRange(text, MIN_DETAIL_DEPTH, MAX_DETAIL_DEPTH) ?: return null
    val stack =
        buildList<NavKey> {
            add(appRootKeys.getValue(tab))
            for (level in MIN_DETAIL_DEPTH..depth) add(PlaceholderDetail(tab, level))
        }
    return DeepLink(tab, stack)
}

/** Events' root with one event beside it, so a link never stacks details. Events only. */
private fun eventLink(
    tab: TopLevelDestination,
    eventId: String,
): DeepLink? {
    if (tab != TopLevelDestination.Events) {
        return null
    }
    if (eventId.length > MAX_EVENT_ID_LENGTH || !EVENT_ID_PATTERN.matches(eventId)) {
        return null
    }
    return DeepLink(tab, listOf<NavKey>(appRootKeys.getValue(tab), EventDetailKey(eventId)))
}

/** Digits only, so signs and whitespace are rejected, then limited to the range. */
private fun parseInRange(
    text: String,
    min: Int,
    max: Int,
): Int? {
    if (text.isEmpty() || text.any { it !in '0'..'9' }) {
        return null
    }
    return text.toIntOrNull()?.takeIf { it in min..max }
}
