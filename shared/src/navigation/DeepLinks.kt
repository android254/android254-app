package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.DeepLink
import ke.kotlinke.android254.core.navigation.TopLevelDestination

private const val SCHEME_PREFIX = "android254://"
private const val DETAIL_SEGMENT = "detail"
private const val MIN_DETAIL_DEPTH = 1
private const val MAX_DETAIL_DEPTH = 10

/**
 * Parses an `android254://` URI into the tab and back stack it opens. Accepted forms are
 * `<tab>` and `<tab>/detail/<depth>` with a depth from 1 to 10, where `<tab>` is `home`, `events`,
 * `community` or `profile`. Matching is exact and lowercase, and one trailing `/` is allowed.
 * Anything else returns `null`.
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

        3 -> {
            if (segments[1] != DETAIL_SEGMENT) {
                return null
            }
            val depth = parseDepth(segments[2]) ?: return null
            val stack =
                buildList<NavKey> {
                    add(root)
                    for (level in MIN_DETAIL_DEPTH..depth) add(PlaceholderDetail(tab, level))
                }
            DeepLink(tab, stack)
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

/** Digits only, so signs and whitespace are rejected, then limited to the allowed range. */
private fun parseDepth(text: String): Int? {
    if (text.isEmpty() || text.any { it !in '0'..'9' }) {
        return null
    }
    return text.toIntOrNull()?.takeIf { it in MIN_DETAIL_DEPTH..MAX_DETAIL_DEPTH }
}
