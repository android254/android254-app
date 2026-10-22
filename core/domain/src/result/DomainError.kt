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

    /**
     * The caller is signed in but isn't allowed to do this, such as a member who isn't an organiser checking people in.
     * Signing in again won't change the answer.
     */
    data object Forbidden : DomainError

    /** The requested item doesn't exist. */
    data object NotFound : DomainError

    /**
     * The write clashes with the server's current state, such as RSVPing to an event the viewer already RSVP'd to, or
     * submitting a talk that was already submitted. Reloading the item shows what changed.
     *
     * @property reason a short explanation of the clash, or null when there isn't one.
     */
    data class Conflict(
        val reason: String?,
    ) : DomainError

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
