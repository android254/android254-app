package ke.kotlinke.android254.core.navigation

/** How a screen change moves. The motion is chosen by [navigationMotionFor]. */
enum class NavigationMotion {
    /** The new screen enters from the right and the content moves left. Used when a tab is selected to the right of the current one. */
    SlideLeft,

    /** The new screen enters from the left and the content moves right. Used when a tab is selected to the left of the current one. */
    SlideRight,

    /** The new screen grows in from slightly smaller. Used when a screen is pushed within a tab. */
    ZoomIn,

    /** The new screen shrinks in from slightly larger. Used when a screen is popped within a tab. */
    ZoomOut,
}

/**
 * The motion for a change from a screen on tab [from] to a screen on tab [to]. Two different tabs
 * slide, in the direction of the tab order. Within one tab, or when either side has no tab, the
 * change zooms: out when [isPop], in otherwise.
 */
fun navigationMotionFor(
    from: TopLevelDestination?,
    to: TopLevelDestination?,
    isPop: Boolean,
): NavigationMotion {
    if (from != null && to != null && from != to) {
        if (to.ordinal > from.ordinal) {
            return NavigationMotion.SlideLeft
        }
        return NavigationMotion.SlideRight
    }
    if (isPop) {
        return NavigationMotion.ZoomOut
    }
    return NavigationMotion.ZoomIn
}
