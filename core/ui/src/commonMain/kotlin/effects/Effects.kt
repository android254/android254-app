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
 * The read-only side of [Effects], which is what a Route collects. A ViewModel exposes an [EffectFlow] and sends only
 * through its own `sendEffect`, so a Route can read effects but never send one.
 */
interface EffectFlow<E> {
    /** The stream of effects, in the order sent. Each effect is delivered to one collector only. */
    val flow: Flow<E>
}

/**
 * The one-off effects of one ViewModel, such as "saved" or "sign-in failed". An effect is output the screen acts on
 * once: a toast, a navigation. The ViewModel owns it, so it outlives the screen. Effects come out in the order sent, and
 * one sent while no Route is collecting waits for the next collector. Each effect goes to one collector, once.
 */
class Effects<E> : EffectFlow<E> {
    private val channel = Channel<E>(Channel.UNLIMITED)

    /** The stream of effects, in the order sent. Each effect is delivered to one collector only. */
    override val flow: Flow<E> = channel.receiveAsFlow()

    /** Queues [effect] without blocking, so it is kept until a collector takes it. */
    fun send(effect: E) {
        channel.trySend(effect)
    }
}

/**
 * Hands each effect of [effects] to [onEffect], in the order sent. Call it from the Route, which decides what an effect
 * means on screen: show a toast through [rememberToastController], navigate, or both. [onEffect] always runs the latest
 * lambda, so it can read the Route's current state and callbacks.
 *
 * Effects are handed over only while the screen is started. One sent while the app is in the background waits in
 * [effects] and arrives when the user comes back.
 */
@Composable
fun <E> CollectEffects(
    effects: EffectFlow<E>,
    onEffect: (E) -> Unit,
) {
    val currentOnEffect by rememberUpdatedState(onEffect)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Main.immediate, so cancelling at a stop can't drop an effect that was received but not yet handled.
            withContext(Dispatchers.Main.immediate) {
                effects.flow.collect { currentOnEffect(it) }
            }
        }
    }
}
