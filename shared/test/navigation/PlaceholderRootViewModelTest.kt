package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.navigation.TopLevelDestination
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlaceholderRootViewModelTest {
    @Test
    fun `home starts without a supporting pane`() {
        val viewModel = PlaceholderRootViewModel(TopLevelDestination.Home)

        assertFalse(viewModel.state.value.showSupporting)
    }

    @Test
    fun `community starts with a supporting pane`() {
        val viewModel = PlaceholderRootViewModel(TopLevelDestination.Community)

        assertTrue(viewModel.state.value.showSupporting)
    }

    @Test
    fun `open detail navigates to the first detail of the tab`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Events)

            viewModel.onEvent(PlaceholderRootEvent.OpenDetailClicked)

            assertEquals(
                PlaceholderRootEffect.Navigate(PlaceholderDetail(TopLevelDestination.Events, 1)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `open sheet navigates to the sheet of the tab`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Profile)

            viewModel.onEvent(PlaceholderRootEvent.OpenSheetClicked)

            assertEquals(
                PlaceholderRootEffect.Navigate(PlaceholderSheet(TopLevelDestination.Profile)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `open supporting pane navigates on community`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Community)

            viewModel.onEvent(PlaceholderRootEvent.OpenSupportingClicked)

            assertEquals(
                PlaceholderRootEffect.Navigate(PlaceholderSupporting(TopLevelDestination.Community)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `open supporting pane sends nothing on home`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Home)

            viewModel.onEvent(PlaceholderRootEvent.OpenSupportingClicked)
            viewModel.onEvent(PlaceholderRootEvent.OpenSheetClicked)

            // The ignored event leaves no effect, so the first one out is the sheet.
            assertEquals(
                PlaceholderRootEffect.Navigate(PlaceholderSheet(TopLevelDestination.Home)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `say hello sends the hello effect`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Home)

            viewModel.onEvent(PlaceholderRootEvent.SayHelloClicked)

            assertEquals(PlaceholderRootEffect.ShowHello, viewModel.effects.flow.first())
        }
}
