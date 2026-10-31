package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel

/** What a placeholder tab root shows. [showSupporting] is true only for Community, the one root with a supporting pane. */
data class PlaceholderRootUiState(
    val tab: TopLevelDestination,
    val showSupporting: Boolean,
)

/** What a placeholder tab root's screen sends in. */
sealed interface PlaceholderRootEvent {
    data object OpenDetailClicked : PlaceholderRootEvent

    data object OpenSheetClicked : PlaceholderRootEvent

    data object OpenSupportingClicked : PlaceholderRootEvent

    data object SayHelloClicked : PlaceholderRootEvent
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

/** Drives a tab's placeholder root. Each tab gets its own instance through its Route. */
class PlaceholderRootViewModel(
    tab: TopLevelDestination,
) : Android254ViewModel<PlaceholderRootUiState, PlaceholderRootEvent, PlaceholderRootEffect>(
        PlaceholderRootUiState(
            tab = tab,
            showSupporting = tab == TopLevelDestination.Community,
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
        }
    }
}
