package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.testing.fixtures.Fixtures
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.talks.api.PanelInviteKey
import ke.kotlinke.android254.feature.talks.api.SubmitTalkKey

/**
 * What a placeholder tab root shows. [showSupporting] is true only for Community, the one root with a supporting pane.
 * [showDebugMenu] is true only for Profile in a debug build. [showTalkLinks] is true only for Home, which links to the
 * talks feature.
 */
data class PlaceholderRootUiState(
    val tab: TopLevelDestination,
    val showSupporting: Boolean,
    val showDebugMenu: Boolean,
    val showTalkLinks: Boolean,
)

/** What a placeholder tab root's screen sends in. */
sealed interface PlaceholderRootEvent {
    data object OpenDetailClicked : PlaceholderRootEvent

    data object OpenSheetClicked : PlaceholderRootEvent

    data object OpenSupportingClicked : PlaceholderRootEvent

    data object SayHelloClicked : PlaceholderRootEvent

    data object OpenDebugMenuClicked : PlaceholderRootEvent

    data object CallForSpeakersClicked : PlaceholderRootEvent

    data object PanelInviteDemoClicked : PlaceholderRootEvent
}

/** What a placeholder tab root sends out. The Route decides how each one happens on screen. */
sealed interface PlaceholderRootEffect {
    /** Push [key] onto the back stack. */
    data class Navigate(
        val key: NavKey,
    ) : PlaceholderRootEffect

    /** Show the hello toast. The Route words it, since it names the tab. */
    data object ShowHello : PlaceholderRootEffect
}

/**
 * Drives a tab's placeholder root. Each tab gets its own instance through its Route. [isDebugBuild] shows the debug
 * menu entry on Profile, and the entry does nothing when it is false.
 */
class PlaceholderRootViewModel(
    tab: TopLevelDestination,
    isDebugBuild: Boolean = false,
) : Android254ViewModel<PlaceholderRootUiState, PlaceholderRootEvent, PlaceholderRootEffect>(
        PlaceholderRootUiState(
            tab = tab,
            showSupporting = tab == TopLevelDestination.Community,
            showDebugMenu = isDebugBuild && tab == TopLevelDestination.Profile,
            showTalkLinks = tab == TopLevelDestination.Home,
        ),
    ) {
    override fun onEvent(event: PlaceholderRootEvent) {
        val tab = state.value.tab
        when (event) {
            PlaceholderRootEvent.OpenDetailClicked -> {
                sendEffect(PlaceholderRootEffect.Navigate(PlaceholderDetail(tab, 1)))
            }

            PlaceholderRootEvent.OpenSheetClicked -> {
                sendEffect(PlaceholderRootEffect.Navigate(PlaceholderSheet(tab)))
            }

            PlaceholderRootEvent.OpenSupportingClicked -> {
                if (state.value.showSupporting) {
                    sendEffect(PlaceholderRootEffect.Navigate(PlaceholderSupporting(tab)))
                }
            }

            PlaceholderRootEvent.SayHelloClicked -> {
                sendEffect(PlaceholderRootEffect.ShowHello)
            }

            PlaceholderRootEvent.OpenDebugMenuClicked -> {
                if (state.value.showDebugMenu) {
                    sendEffect(PlaceholderRootEffect.Navigate(DebugMenuKey))
                }
            }

            PlaceholderRootEvent.CallForSpeakersClicked -> {
                if (state.value.showTalkLinks) {
                    sendEffect(PlaceholderRootEffect.Navigate(SubmitTalkKey))
                }
            }

            PlaceholderRootEvent.PanelInviteDemoClicked -> {
                if (state.value.showTalkLinks) {
                    val invitation = Fixtures.panelInvitationForMe
                    sendEffect(PlaceholderRootEffect.Navigate(PanelInviteKey(invitation.submissionId.value)))
                }
            }
        }
    }
}
