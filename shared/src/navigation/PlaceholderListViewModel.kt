package ke.kotlinke.android254.navigation

import androidx.navigation3.runtime.NavKey
import ke.kotlinke.android254.core.navigation.TopLevelDestination
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel

/** How many items Events' list shows. */
internal const val PLACEHOLDER_ITEM_COUNT = 10

/** What Events' placeholder list shows: the ids of its items, in order. */
data class PlaceholderListUiState(
    val items: List<Int>,
)

/** What Events' placeholder list sends in. */
sealed interface PlaceholderListEvent {
    data class ItemClicked(
        val id: Int,
    ) : PlaceholderListEvent

    data object OpenSheetClicked : PlaceholderListEvent
}

/** What Events' placeholder list sends out. The Route decides how each one happens on screen. */
sealed interface PlaceholderListEffect {
    /** Push [key] onto the back stack. */
    data class Navigate(
        val key: NavKey,
    ) : PlaceholderListEffect
}

/** Drives Events' placeholder list root. */
class PlaceholderListViewModel :
    Android254ViewModel<PlaceholderListUiState, PlaceholderListEvent, PlaceholderListEffect>(
        PlaceholderListUiState(items = (1..PLACEHOLDER_ITEM_COUNT).toList()),
    ) {
    override fun onEvent(event: PlaceholderListEvent) {
        when (event) {
            is PlaceholderListEvent.ItemClicked -> {
                sendEffect(PlaceholderListEffect.Navigate(PlaceholderItem(TopLevelDestination.Events, event.id)))
            }

            PlaceholderListEvent.OpenSheetClicked -> {
                sendEffect(PlaceholderListEffect.Navigate(PlaceholderSheet(TopLevelDestination.Events)))
            }
        }
    }
}
