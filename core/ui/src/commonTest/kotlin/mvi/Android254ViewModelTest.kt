package ke.kotlinke.android254.core.ui.mvi

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Android254ViewModelTest {
    @Test
    fun `state starts at the initial state`() {
        assertEquals(0, CounterViewModel().state.value.count)
    }

    @Test
    fun `two increments give a count of two`() {
        val viewModel = CounterViewModel()

        viewModel.onEvent(CounterEvent.Increment)
        viewModel.onEvent(CounterEvent.Increment)

        assertEquals(2, viewModel.state.value.count)
    }

    @Test
    fun `announcing after one increment sends the count as an effect`() =
        runTest {
            val viewModel = CounterViewModel()

            viewModel.onEvent(CounterEvent.Increment)
            viewModel.onEvent(CounterEvent.Announce)

            assertEquals(CounterEffect.Announced(1), viewModel.effects.flow.first())
        }
}

private data class CounterState(
    val count: Int = 0,
)

private sealed interface CounterEvent {
    data object Increment : CounterEvent

    data object Announce : CounterEvent
}

private sealed interface CounterEffect {
    data class Announced(
        val count: Int,
    ) : CounterEffect
}

private class CounterViewModel : Android254ViewModel<CounterState, CounterEvent, CounterEffect>(CounterState()) {
    override fun onEvent(event: CounterEvent) {
        when (event) {
            CounterEvent.Increment -> setState { copy(count = count + 1) }
            CounterEvent.Announce -> sendEffect(CounterEffect.Announced(state.value.count))
        }
    }
}
