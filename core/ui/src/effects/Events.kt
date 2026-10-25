package ke.kotlinke.android254.core.ui.effects

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext

/**
 * The one-off events of one ViewModel, such as "saved" or "sign-in failed". The ViewModel owns it, so it outlives the
 * screen. Events come out in the order sent, and one sent while no Route is collecting waits for the next collector.
 * Each event goes to one collector, once.
 */
class Events<E> {
    private val channel = Channel<E>(Channel.UNLIMITED)

    /** The stream of events, in the order sent. Each event is delivered to one collector only. */
    val flow: Flow<E> = channel.receiveAsFlow()

    /** Queues [event] without blocking, so it is kept until a collector takes it. */
    fun send(event: E) {
        channel.trySend(event)
    }
}

/**
 * Hands each event of [events] to [onEvent], in the order sent. Call it from the Route, which decides what an event
 * means on screen: show a toast through [rememberToastController], navigate, or both. [onEvent] always runs the latest
 * lambda, so it can read the Route's current state and callbacks.
 *
 * Events are handed over only while the screen is started. One sent while the app is in the background waits in
 * [events] and arrives when the user comes back.
 */
@Composable
fun <E> CollectEvents(
    events: Events<E>,
    onEvent: (E) -> Unit,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(events, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Main.immediate, so cancelling at a stop can't drop an event that was received but not yet handled.
            withContext(Dispatchers.Main.immediate) {
                events.flow.collect { currentOnEvent(it) }
            }
        }
    }
}
