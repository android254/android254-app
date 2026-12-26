package ke.kotlinke.android254.monitoring

import ke.kotlinke.android254.feature.home.api.HomeKey
import ke.kotlinke.android254.navigation.EventsRoot
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigationBreadcrumbsTest {
    @Test
    fun `a breadcrumb is recorded for each change of screen, with the previous screen as from`() {
        val recorder = RecordingBreadcrumbRecorder()
        val breadcrumbs = NavigationBreadcrumbs(recorder)

        listOf(HomeKey, HomeKey, EventsRoot, HomeKey).forEach(breadcrumbs::onVisible)

        assertEquals(
            listOf(
                null to "Home",
                "Home" to "Events",
                "Events" to "Home",
            ),
            recorder.navigations,
        )
    }

    private class RecordingBreadcrumbRecorder : BreadcrumbRecorder {
        val navigations = mutableListOf<Pair<String?, String>>()

        override fun navigation(
            from: String?,
            to: String,
        ) {
            navigations += from to to
        }
    }
}
