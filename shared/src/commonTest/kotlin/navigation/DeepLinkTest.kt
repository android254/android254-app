package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.DeepLink
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.feature.events.api.EventDetailKey
import ke.kotlinke.android254.feature.home.api.HomeKey
import ke.kotlinke.android254.feature.profile.api.ProfileKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeepLinkTest {
    @Test
    fun `a debug menu link opens nothing`() {
        assertNull(parseDeepLink("android254://debug"))
    }

    @Test
    fun `a tab link opens the tab with only its root`() {
        assertEquals(
            DeepLink(TopLevelDestination.Events, listOf(EventsRoot)),
            parseDeepLink("android254://events"),
        )
    }

    @Test
    fun `a detail link opens the root and every detail up to its depth`() {
        assertEquals(
            DeepLink(
                TopLevelDestination.Profile,
                listOf<NavKey>(
                    ProfileKey,
                    PlaceholderDetail(TopLevelDestination.Profile, 1),
                    PlaceholderDetail(TopLevelDestination.Profile, 2),
                    PlaceholderDetail(TopLevelDestination.Profile, 3),
                ),
            ),
            parseDeepLink("android254://profile/detail/3"),
        )
    }

    @Test
    fun `a profile detail link to depth two opens details one and two`() {
        assertEquals(
            DeepLink(
                TopLevelDestination.Profile,
                listOf<NavKey>(
                    ProfileKey,
                    PlaceholderDetail(TopLevelDestination.Profile, 1),
                    PlaceholderDetail(TopLevelDestination.Profile, 2),
                ),
            ),
            parseDeepLink("android254://profile/detail/2"),
        )
    }

    @Test
    fun `an event link opens the root and that event`() {
        assertEquals(
            DeepLink(
                TopLevelDestination.Events,
                listOf<NavKey>(EventsRoot, EventDetailKey("evt_2701")),
            ),
            parseDeepLink("android254://events/evt_2701"),
        )
    }

    @Test
    fun `an event link with a trailing slash opens the same stack`() {
        assertEquals(
            listOf<NavKey>(EventsRoot, EventDetailKey("evt_2701")),
            parseDeepLink("android254://events/evt_2701/")?.stack,
        )
    }

    @Test
    fun `a trailing slash is accepted`() {
        assertEquals(
            DeepLink(TopLevelDestination.Home, listOf(HomeKey)),
            parseDeepLink("android254://home/"),
        )
        assertEquals(
            parseDeepLink("android254://profile/detail/3"),
            parseDeepLink("android254://profile/detail/3/"),
        )
    }

    @Test
    fun `a depth of one and ten are accepted`() {
        assertEquals(2, parseDeepLink("android254://community/detail/1")?.stack?.size)
        assertEquals(11, parseDeepLink("android254://community/detail/10")?.stack?.size)
    }

    @Test
    fun `a wrong scheme returns null`() {
        assertNull(parseDeepLink("https://events"))
    }

    @Test
    fun `an unknown tab returns null`() {
        assertNull(parseDeepLink("android254://jobs"))
    }

    @Test
    fun `matching is lowercase only`() {
        assertNull(parseDeepLink("android254://Events"))
    }

    @Test
    fun `a depth outside one to ten returns null`() {
        assertNull(parseDeepLink("android254://home/detail/0"))
        assertNull(parseDeepLink("android254://home/detail/11"))
    }

    @Test
    fun `a non-numeric depth returns null`() {
        assertNull(parseDeepLink("android254://community/detail/x"))
    }

    @Test
    fun `extra path segments return null`() {
        assertNull(parseDeepLink("android254://profile/detail/2/extra"))
    }

    @Test
    fun `events detail links return null`() {
        assertNull(parseDeepLink("android254://events/detail/2"))
    }

    @Test
    fun `the old events item link returns null`() {
        assertNull(parseDeepLink("android254://events/item/3"))
    }

    @Test
    fun `event ids with uppercase or encoded characters return null`() {
        assertNull(parseDeepLink("android254://events/EVT_1"))
        assertNull(parseDeepLink("android254://events/evt%201"))
    }

    @Test
    fun `an empty event id returns null`() {
        assertNull(parseDeepLink("android254://events//"))
    }

    @Test
    fun `an event id of 64 characters is accepted and 65 returns null`() {
        assertEquals(
            listOf<NavKey>(EventsRoot, EventDetailKey("a".repeat(64))),
            parseDeepLink("android254://events/${"a".repeat(64)}")?.stack,
        )
        assertNull(parseDeepLink("android254://events/${"a".repeat(65)}"))
    }

    @Test
    fun `event links for other tabs return null`() {
        assertNull(parseDeepLink("android254://profile/evt_2701"))
    }
}
