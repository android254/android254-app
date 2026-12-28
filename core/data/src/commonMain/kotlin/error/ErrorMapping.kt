package ke.kotlinke.android254.core.data.error

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult

/**
 * Maps a [NetworkError] to the [DomainError] features see. `Server` and `Unknown` carry no domain-level meaning, so they
 * become [DomainError.Unknown] with the server's message, or `HTTP <status>` when the body had none.
 */
internal fun NetworkError.toDomainError(): DomainError =
    when (this) {
        NetworkError.Unreachable -> DomainError.Network
        NetworkError.Unauthorized -> DomainError.Unauthorized
        NetworkError.Forbidden -> DomainError.Forbidden
        NetworkError.NotFound -> DomainError.NotFound
        is NetworkError.Validation -> DomainError.Validation(field, message ?: "")
        is NetworkError.Conflict -> DomainError.Conflict(message)
        is NetworkError.Server -> DomainError.Unknown(message ?: "HTTP $status")
        is NetworkError.Unknown -> DomainError.Unknown(message ?: status?.let { "HTTP $it" })
    }

/** Transforms a [NetworkResult.Success] value with [transform], or maps a [NetworkResult.Failure] to a [DomainError]. */
internal inline fun <T, R> NetworkResult<T>.toDomainResult(transform: (T) -> R): DomainResult<R> =
    when (this) {
        is NetworkResult.Success -> DomainResult.Success(transform(value))
        is NetworkResult.Failure -> DomainResult.Failure(error.toDomainError())
    }
