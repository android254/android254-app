package ke.kotlinke.android254.core.data.write

import ke.kotlinke.android254.core.data.error.toDomainError
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * Pushes a row that is already stored, under the [WriteStrategy.OfflineFirst] rules. Retries as [pushWithRetry] does. A
 * success runs [onSynced] with the value and returns [WriteResult.Synced]. A retriable failure that is still failing
 * when the retries run out returns [WriteResult.Pending] and runs neither callback, so the row stays unsynced for a
 * later re-send. Any other failure runs [onNeedsAttention] with the mapped error and returns
 * [WriteResult.NeedsAttention].
 *
 * Callers keep their `Idempotency-Key` on their own row and send that same key from [remotePush], so a re-send is the
 * same write to the server.
 */
internal suspend fun <T> resendWrite(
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
            if (result.error.isRetriable) {
                WriteResult.Pending
            } else {
                val error = result.error.toDomainError()
                onNeedsAttention(error)
                WriteResult.NeedsAttention(error)
            }
        }
    }

/**
 * Sends a write under the [WriteStrategy.OfflineFirst] rules: stores the row with [localWrite] first, then pushes it with
 * [resendWrite]. If [localWrite] throws, nothing is pushed and the exception propagates.
 *
 * Callers keep a `synced` flag and their `Idempotency-Key` on their own row, so a row left [WriteResult.Pending] can be
 * re-sent later with [resendWrite].
 */
@Suppress("UNUSED_PARAMETER")
internal suspend fun <T> write(
    strategy: WriteStrategy.OfflineFirst,
    localWrite: suspend () -> Unit,
    remotePush: suspend () -> NetworkResult<T>,
    onSynced: suspend (T) -> Unit,
    onNeedsAttention: suspend (DomainError) -> Unit,
    policy: RetryPolicy = RetryPolicy(),
): WriteResult<T> {
    localWrite()
    return resendWrite(remotePush, onSynced, onNeedsAttention, policy)
}
