package ke.kotlinke.android254.core.domain.result

/**
 * Carries a [DomainError] as a [Throwable], for APIs that only accept exceptions, such as Paging's `LoadState.Error`.
 *
 * @property error why the operation failed.
 */
class DomainException(
    val error: DomainError,
) : Exception()

fun Throwable.isNetworkFailure(): Boolean = this is DomainException && error == DomainError.Network
