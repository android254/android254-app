package ke.kotlinke.android254.core.network.result

/**
 * The outcome of a network call: either a [Success] holding the decoded value, or a [Failure] holding a
 * [NetworkError]. Service functions return this instead of throwing.
 */
sealed interface NetworkResult<out T> {
    /**
     * The call succeeded.
     *
     * @property value the decoded reply body, or `Unit` for a `204` reply.
     */
    data class Success<T>(
        val value: T,
    ) : NetworkResult<T>

    /**
     * The call failed.
     *
     * @property error why the call failed.
     */
    data class Failure(
        val error: NetworkError,
    ) : NetworkResult<Nothing>
}
