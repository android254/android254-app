package ke.kotlinke.android254.core.data.sync

/**
 * Runs every [Resendable] in [resendables], in order. A feature that throws doesn't stop the rest. Cancellation is never
 * swallowed: a cancelled coroutine stops the run and rethrows.
 */
class ResendRunner(
    private val resendables: List<Resendable>,
) {
    suspend fun resendAll() {
        for (resendable in resendables) {
            suspendRunCatching { resendable.resendUnsynced() }
        }
    }
}
