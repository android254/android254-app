package ke.kotlinke.android254.navigation

import ke.kotlinke.android254.core.navigation.TopLevelDestination
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaceholderListViewModelTest {
    @Test
    fun `list starts with the placeholder items from 1`() {
        val viewModel = PlaceholderListViewModel()

        assertEquals((1..PLACEHOLDER_ITEM_COUNT).toList(), viewModel.state.value.items)
    }

    @Test
    fun `clicking an item navigates to that item`() =
        runTest {
            val viewModel = PlaceholderListViewModel()

            viewModel.onEvent(PlaceholderListEvent.ItemClicked(3))

            assertEquals(
                PlaceholderListEffect.Navigate(PlaceholderItem(TopLevelDestination.Events, 3)),
                viewModel.effects.flow.first(),
            )
        }

    @Test
    fun `open sheet navigates to the events sheet`() =
        runTest {
            val viewModel = PlaceholderListViewModel()

            viewModel.onEvent(PlaceholderListEvent.OpenSheetClicked)

            assertEquals(
                PlaceholderListEffect.Navigate(PlaceholderSheet(TopLevelDestination.Events)),
                viewModel.effects.flow.first(),
            )
        }
}
