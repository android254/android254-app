package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey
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

    @Test
    fun `profile in a debug build shows the debug menu entry`() {
        val viewModel = PlaceholderRootViewModel(TopLevelDestination.Profile, isDebugBuild = true)

        assertTrue(viewModel.state.value.showDebugMenu)
    }

    @Test
    fun `profile in a release build hides the debug menu entry`() {
        val viewModel = PlaceholderRootViewModel(TopLevelDestination.Profile, isDebugBuild = false)

        assertFalse(viewModel.state.value.showDebugMenu)
    }

    @Test
    fun `home in a debug build hides the debug menu entry`() {
        val viewModel = PlaceholderRootViewModel(TopLevelDestination.Home, isDebugBuild = true)

        assertFalse(viewModel.state.value.showDebugMenu)
    }

    @Test
    fun `open debug menu navigates to the debug menu on profile in a debug build`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Profile, isDebugBuild = true)

            viewModel.onEvent(PlaceholderRootEvent.OpenDebugMenuClicked)

            assertEquals(
                PlaceholderRootEffect.Navigate(DebugMenuKey),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `open debug menu sends nothing on profile in a release build`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Profile, isDebugBuild = false)

            viewModel.onEvent(PlaceholderRootEvent.OpenDebugMenuClicked)
            viewModel.onEvent(PlaceholderRootEvent.OpenSheetClicked)

            // The ignored event leaves no effect, so the first one out is the sheet.
            assertEquals(
                PlaceholderRootEffect.Navigate(PlaceholderSheet(TopLevelDestination.Profile)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `home shows the talk links and community does not`() {
        assertTrue(PlaceholderRootViewModel(TopLevelDestination.Home).state.value.showTalkLinks)
        assertFalse(PlaceholderRootViewModel(TopLevelDestination.Community).state.value.showTalkLinks)
    }

    @Test
    fun `call for speakers navigates to submit a talk on home`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Home)

            viewModel.onEvent(PlaceholderRootEvent.CallForSpeakersClicked)

            assertEquals(
                PlaceholderRootEffect.Navigate(SubmitTalkKey),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `panel invite demo navigates to the fixture invitation on home`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Home)

            viewModel.onEvent(PlaceholderRootEvent.PanelInviteDemoClicked)

            assertEquals(
                PlaceholderRootEffect.Navigate(PanelInviteKey(Fixtures.panelInvitationForMe.submissionId.value)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `talk links send nothing on other tabs`() =
        runTest {
            val viewModel = PlaceholderRootViewModel(TopLevelDestination.Events)

            viewModel.onEvent(PlaceholderRootEvent.CallForSpeakersClicked)
            viewModel.onEvent(PlaceholderRootEvent.PanelInviteDemoClicked)
            viewModel.onEvent(PlaceholderRootEvent.OpenSheetClicked)

            // The ignored events leave no effect, so the first one out is the sheet.
            assertEquals(
                PlaceholderRootEffect.Navigate(PlaceholderSheet(TopLevelDestination.Events)),
                viewModel.effects.flow.first(),
            )
        }
}
