package ke.kotlinke.android254.core.data.write

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.result.NetworkError
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * How a write reaches the server. Pick the strategy per write; the repository's `write` overloads take one.
 */
internal sealed interface WriteStrategy {
    /**
     * The write goes to the server first and is stored only after the server confirms it. Use it when the user must
     * not see a change that never reached the server, such as RSVPs and check-ins. Nothing is kept if the app stops
     * mid-retry, so the write is lost.
     */
    data object Persistent : WriteStrategy

    /**
     * The write is stored locally first, then pushed. Use it when the user must be able to act while offline. A push
     * that can't finish is left pending on the stored row for a later re-send.
     */
    data object OfflineFirst : WriteStrategy
}

/**
 * How many times a push is tried and how long to wait between tries. A retry waits [initialDelay], then multiplies the
 * wait by [factor] each time, never longer than [maxDelay].
 *
 * @property maxAttempts the total number of attempts, including the first one.
 * @property initialDelay the wait before the second attempt.
 * @property factor the multiplier applied to the wait after each retry.
 * @property maxDelay the longest wait between two attempts.
 */
internal data class RetryPolicy(
    val maxAttempts: Int = 3,
    val initialDelay: Duration = 1.seconds,
    val factor: Double = 2.0,
    val maxDelay: Duration = 10.seconds,
)

/**
 * The outcome of a write. [Synced] and [NeedsAttention] are final. [Pending] means the write is stored and will be
 * re-sent later.
 */
internal sealed interface WriteResult<out T> {
    /**
     * The server confirmed the write.
     *
     * @property value the value the server returned.
     */
    data class Synced<out T>(
        val value: T,
    ) : WriteResult<T>

    /** The write is stored but the server hasn't confirmed it yet, because the retries ran out on a retriable failure. */
    data object Pending : WriteResult<Nothing>

    /**
     * The write failed for good, and retrying won't change the answer.
     *
     * @property error why the write failed.
     */
    data class NeedsAttention(
        val error: DomainError,
    ) : WriteResult<Nothing>
}

/** Whether a failed call is worth retrying: true only for [NetworkError.Unreachable] and [NetworkError.Server]. */
internal val NetworkError.isRetriable: Boolean
    get() =
        when (this) {
            NetworkError.Unreachable -> true
            is NetworkError.Server -> true
            else -> false
        }

/**
 * Maps a [WriteResult] to the [DomainResult] a repository returns. [WriteResult.Synced] is a success,
 * [WriteResult.NeedsAttention] its error, and [WriteResult.Pending] a `Network` failure.
 */
internal fun <T> WriteResult<T>.toDomainResult(): DomainResult<T> =
    when (this) {
        is WriteResult.Synced -> DomainResult.Success(value)
        is WriteResult.Pending -> DomainResult.Failure(DomainError.Network)
        is WriteResult.NeedsAttention -> DomainResult.Failure(error)
    }
