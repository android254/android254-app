package ke.kotlinke.android254.core.domain.result

/**
 * Why an operation failed, in terms the domain understands. The data layer maps transport and storage errors to these
 * cases, so features never see HTTP codes or exceptions.
 */
sealed interface DomainError {
    /** The device couldn't reach the server, or the connection failed. */
    data object Network : DomainError

    /** The caller isn't signed in, or its session has expired. */
    data object Unauthorized : DomainError

    /** The requested item doesn't exist. */
    data object NotFound : DomainError

    /**
     * A value the user supplied was rejected.
     *
     * @property field the name of the field that failed, or null when the error isn't about one field.
     * @property reason a short explanation of why the value was rejected.
     */
    data class Validation(
        val field: String?,
        val reason: String,
    ) : DomainError

    /**
     * An error that doesn't fit any other case.
     *
     * @property message a description of the error, or null when there isn't one.
     */
    data class Unknown(
        val message: String?,
    ) : DomainError
}
