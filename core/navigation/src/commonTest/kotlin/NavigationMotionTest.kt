package ke.kotlinke.android254.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class NavigationMotionTest {
    @Test
    fun `moving from home to events slides left`() {
        assertEquals(
            NavigationMotion.SlideLeft,
            navigationMotionFor(TopLevelDestination.Home, TopLevelDestination.Events, isPop = false),
        )
    }

    @Test
    fun `moving from profile to community slides right`() {
        assertEquals(
            NavigationMotion.SlideRight,
            navigationMotionFor(TopLevelDestination.Profile, TopLevelDestination.Community, isPop = false),
        )
    }

    @Test
    fun `popping from events to home slides right`() {
        assertEquals(
            NavigationMotion.SlideRight,
            navigationMotionFor(TopLevelDestination.Events, TopLevelDestination.Home, isPop = true),
        )
    }

    @Test
    fun `pushing within events zooms in`() {
        assertEquals(
            NavigationMotion.ZoomIn,
            navigationMotionFor(TopLevelDestination.Events, TopLevelDestination.Events, isPop = false),
        )
    }

    @Test
    fun `popping within events zooms out`() {
        assertEquals(
            NavigationMotion.ZoomOut,
            navigationMotionFor(TopLevelDestination.Events, TopLevelDestination.Events, isPop = true),
        )
    }

    @Test
    fun `a null tab on the from side zooms in when pushing`() {
        assertEquals(
            NavigationMotion.ZoomIn,
            navigationMotionFor(null, TopLevelDestination.Events, isPop = false),
        )
    }

    @Test
    fun `a null tab on the to side zooms out when popping`() {
        assertEquals(
            NavigationMotion.ZoomOut,
            navigationMotionFor(TopLevelDestination.Events, null, isPop = true),
        )
    }
}
