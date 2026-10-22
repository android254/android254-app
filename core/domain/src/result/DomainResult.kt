package ke.kotlinke.android254.core.domain.result

/**
 * The outcome of an operation: either a [Success] holding a value, or a [Failure] holding a [DomainError]. Use the
 * extension functions in this file to transform and observe it.
 */
sealed interface DomainResult<out T> {
    /**
     * The operation succeeded.
     *
     * @property value the result of the operation.
     */
    data class Success<T>(
        val value: T,
    ) : DomainResult<T>

    /**
     * The operation failed.
     *
     * @property error why the operation failed.
     */
    data class Failure(
        val error: DomainError,
    ) : DomainResult<Nothing>
}

/**
 * Transforms the value of a [DomainResult.Success] with [transform]. A [DomainResult.Failure] passes through unchanged,
 * and [transform] doesn't run.
 */
fun <T, R> DomainResult<T>.map(transform: (T) -> R): DomainResult<R> =
    when (this) {
        is DomainResult.Success -> DomainResult.Success(transform(value))
        is DomainResult.Failure -> this
    }

/** Runs [action] with the value if this is a [DomainResult.Success]. Returns this result. */
fun <T> DomainResult<T>.onSuccess(action: (T) -> Unit): DomainResult<T> {
    if (this is DomainResult.Success) {
        action(value)
    }
    return this
}

/** Runs [action] with the error if this is a [DomainResult.Failure]. Returns this result. */
fun <T> DomainResult<T>.onFailure(action: (DomainError) -> Unit): DomainResult<T> {
    if (this is DomainResult.Failure) {
        action(error)
    }
    return this
}

/** Returns the value if this is a [DomainResult.Success], or null for a [DomainResult.Failure]. */
fun <T> DomainResult<T>.getOrNull(): T? =
    when (this) {
        is DomainResult.Success -> value
        is DomainResult.Failure -> null
    }
