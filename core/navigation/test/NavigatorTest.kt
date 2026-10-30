package ke.kotlinke.android254.core.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private data object HomeRootKey : NavKey

private data object EventsRootKey : ListPaneKey

private data object CommunityRootKey : NavKey

private data object ProfileRootKey : NavKey

private data class DetailKey(
    val label: String,
) : NavKey

private data class ItemKey(
    val id: Int,
) : DetailPaneKey

private data class SheetTestKey(
    val label: String,
) : SheetKey

class NavigatorTest {
    private val roots: Map<TopLevelDestination, NavKey> =
        mapOf(
            TopLevelDestination.Home to HomeRootKey,
            TopLevelDestination.Events to EventsRootKey,
            TopLevelDestination.Community to CommunityRootKey,
            TopLevelDestination.Profile to ProfileRootKey,
        )
    private val state =
        NavigationState(
            currentTabState = mutableStateOf(TopLevelDestination.Home),
            backStacks = roots.mapValues { (_, root) -> NavBackStack(root) },
        )
    private val navigator = AppNavigator(state)

    @Test
    fun `a detail pushed on events is still shown after switching away and back`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(DetailKey("event"))

        navigator.selectTab(TopLevelDestination.Profile)
        assertEquals(listOf(HomeRootKey, ProfileRootKey), state.visibleKeys)

        navigator.selectTab(TopLevelDestination.Events)
        assertEquals(
            listOf(HomeRootKey, EventsRootKey, DetailKey("event")),
            state.visibleKeys,
        )
        assertEquals(TopLevelDestination.Events, state.currentTab)
    }

    @Test
    fun `back pops a pushed detail`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(DetailKey("event"))

        assertTrue(navigator.goBack())

        assertEquals(TopLevelDestination.Events, state.currentTab)
        assertEquals(listOf(HomeRootKey, EventsRootKey), state.visibleKeys)
    }

    @Test
    fun `back at the events root goes to home with home's detail intact`() {
        navigator.push(DetailKey("home"))
        navigator.selectTab(TopLevelDestination.Events)

        assertTrue(navigator.goBack())

        assertEquals(TopLevelDestination.Home, state.currentTab)
        assertEquals(listOf(HomeRootKey, DetailKey("home")), state.visibleKeys)
    }

    @Test
    fun `back at home's root returns false and changes nothing`() {
        val before = state.visibleKeys

        assertFalse(navigator.goBack())

        assertEquals(TopLevelDestination.Home, state.currentTab)
        assertEquals(before, state.visibleKeys)
    }

    @Test
    fun `reselecting events pops it to its root and leaves home alone`() {
        navigator.push(DetailKey("home"))
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(DetailKey("event one"))
        navigator.push(DetailKey("event two"))

        navigator.selectTab(TopLevelDestination.Events)

        assertEquals(TopLevelDestination.Events, state.currentTab)
        assertEquals(
            listOf(HomeRootKey, DetailKey("home"), EventsRootKey),
            state.visibleKeys,
        )

        navigator.selectTab(TopLevelDestination.Home)
        assertEquals(listOf(HomeRootKey, DetailKey("home")), state.visibleKeys)
    }

    @Test
    fun `navigation is hidden after a push and shown after popping back`() {
        navigator.selectTab(TopLevelDestination.Events)
        assertTrue(state.showsNavigation(multiPane = false))

        navigator.push(DetailKey("event"))
        assertFalse(state.showsNavigation(multiPane = false))

        navigator.goBack()
        assertTrue(state.showsNavigation(multiPane = false))
    }

    @Test
    fun `pushing a second detail on a list root replaces the first`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(ItemKey(1))
        navigator.push(ItemKey(2))

        assertEquals(listOf(HomeRootKey, EventsRootKey, ItemKey(2)), state.visibleKeys)

        assertTrue(navigator.goBack())
        assertEquals(listOf(HomeRootKey, EventsRootKey), state.visibleKeys)
    }

    @Test
    fun `pushing a detail over a sheet over a detail replaces both`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(ItemKey(1))
        navigator.push(SheetTestKey("sheet"))

        navigator.push(ItemKey(2))

        assertEquals(listOf(HomeRootKey, EventsRootKey, ItemKey(2)), state.visibleKeys)
    }

    @Test
    fun `pushing a detail leaves another tab's stack unchanged`() {
        navigator.push(DetailKey("home"))
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(ItemKey(1))
        navigator.push(ItemKey(2))

        assertEquals(
            listOf(HomeRootKey, DetailKey("home")),
            state.backStacks.getValue(TopLevelDestination.Home).toList(),
        )
    }

    @Test
    fun `navigation shows for a plain detail only when the window has no panes`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(DetailKey("event"))

        assertFalse(state.showsNavigation(multiPane = false))
        assertFalse(state.showsNavigation(multiPane = true))
    }

    @Test
    fun `navigation is hidden for a detail pane unless the window is multi-pane`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(ItemKey(1))

        assertFalse(state.showsNavigation(multiPane = false))
        assertTrue(state.showsNavigation(multiPane = true))
    }

    @Test
    fun `navigation is shown for a sheet either way`() {
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(SheetTestKey("sheet"))

        assertTrue(state.showsNavigation(multiPane = false))
        assertTrue(state.showsNavigation(multiPane = true))
    }

    @Test
    fun `open replaces only the target tab's stack and selects it`() {
        navigator.push(DetailKey("home"))
        navigator.selectTab(TopLevelDestination.Events)
        navigator.push(DetailKey("event"))
        val detail1 = DetailKey("linked 1")
        val detail2 = DetailKey("linked 2")

        navigator.open(DeepLink(TopLevelDestination.Events, listOf(EventsRootKey, detail1, detail2)))

        assertEquals(TopLevelDestination.Events, state.currentTab)
        assertEquals(
            listOf(HomeRootKey, DetailKey("home"), EventsRootKey, detail1, detail2),
            state.visibleKeys,
        )
        assertEquals(
            listOf(HomeRootKey, DetailKey("home")),
            state.backStacks.getValue(TopLevelDestination.Home).toList(),
        )
    }

    @Test
    fun `back from a linked detail reaches the detail then the tab root then home`() {
        navigator.selectTab(TopLevelDestination.Events)
        val detail1 = DetailKey("linked 1")
        val detail2 = DetailKey("linked 2")
        navigator.open(DeepLink(TopLevelDestination.Events, listOf(EventsRootKey, detail1, detail2)))

        assertTrue(navigator.goBack())
        assertEquals(TopLevelDestination.Events, state.currentTab)
        assertEquals(listOf(HomeRootKey, EventsRootKey, detail1), state.visibleKeys)

        assertTrue(navigator.goBack())
        assertEquals(TopLevelDestination.Events, state.currentTab)
        assertEquals(listOf(HomeRootKey, EventsRootKey), state.visibleKeys)

        assertTrue(navigator.goBack())
        assertEquals(TopLevelDestination.Home, state.currentTab)
        assertEquals(listOf(HomeRootKey), state.visibleKeys)
    }
}
