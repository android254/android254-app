package ke.kotlinke.android254.core.data.write

import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.delay

/**
 * Calls [push] and retries a retriable failure, waiting between attempts as [policy] says, until it succeeds, fails
 * with a permanent error, or runs out of attempts. Returns the last result. Cancellation is not caught, so a cancelled
 * caller stops at once.
 */
internal suspend fun <T> pushWithRetry(
    policy: RetryPolicy,
    push: suspend () -> NetworkResult<T>,
): NetworkResult<T> {
    var wait = policy.initialDelay.coerceAtMost(policy.maxDelay)
    var attempt = 1
    while (true) {
        val result = push()
        val retriable = result is NetworkResult.Failure && result.error.isRetriable
        if (!retriable || attempt >= policy.maxAttempts) {
            return result
        }
        delay(wait)
        wait = (wait * policy.factor).coerceAtMost(policy.maxDelay)
        attempt++
    }
}

/**
 * Sends a write under the [WriteStrategy.Persistent] rules: pushes first, retrying as [pushWithRetry] does, and stores
 * nothing beforehand. A success runs [onSynced] with the value and returns [WriteResult.Synced]. Any failure, including
 * retries running out, runs [onNeedsAttention] with the mapped error and returns [WriteResult.NeedsAttention]. Never
 * returns [WriteResult.Pending].
 */
@Suppress("UNUSED_PARAMETER")
internal suspend fun <T> write(
    strategy: WriteStrategy.Persistent,
    remotePush: suspend () -> NetworkResult<T>,
    onSynced: suspend (T) -> Unit,
    onNeedsAttention: suspend (DomainError) -> Unit,
    policy: RetryPolicy = RetryPolicy(),
): WriteResult<T> =
    when (val result = pushWithRetry(policy, remotePush)) {
        is NetworkResult.Success -> {
            onSynced(result.value)
            WriteResult.Synced(result.value)
        }

        is NetworkResult.Failure -> {
            val error = result.error.toDomainError()
            onNeedsAttention(error)
            WriteResult.NeedsAttention(error)
        }
    }
