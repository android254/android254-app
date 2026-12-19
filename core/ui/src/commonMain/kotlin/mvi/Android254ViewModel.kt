package ke.kotlinke.android254.core.ui.mvi

import androidx.lifecycle.ViewModel
import ke.kotlinke.android254.core.ui.effects.EffectFlow
import ke.kotlinke.android254.core.ui.effects.Effects
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Base ViewModel for a screen that follows the MVI convention. [S] is the immutable UI state, [E] the events the screen
 * sends in (via [onEvent]) and [F] the effects the ViewModel sends out (via [effects]). The Route collects [state] and
 * handles every effect; the ViewModel never receives callbacks, navigators or toast controllers. Navigation and toasts
 * are effects.
 */
abstract class Android254ViewModel<S, E, F>(
    initialState: S,
) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState)

    /** The screen's current state. It starts at the initial state passed to the constructor. */
    val state: StateFlow<S> = mutableState.asStateFlow()

    private val mutableEffects = Effects<F>()

    /** One-off effects for the Route to collect, in the order sent. Read-only: only [sendEffect] sends. */
    val effects: EffectFlow<F> = mutableEffects

    /** Handles an event from the screen. */
    abstract fun onEvent(event: E)

    /** Replaces the state with [reduce] applied to the current one. */
    protected fun setState(reduce: S.() -> S) {
        mutableState.update { it.reduce() }
    }

    /** Sends [effect] for the Route to handle. It is the only way to send an effect out of the ViewModel. */
    protected fun sendEffect(effect: F) {
        mutableEffects.send(effect)
    }
}
