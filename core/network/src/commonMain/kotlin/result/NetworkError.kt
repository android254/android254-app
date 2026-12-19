package ke.kotlinke.android254.core.network.result

/**
 * Why a network call failed. Each case maps one row of the contract's error table (`docs/api/contract.md` → Errors
 * and Mapping to `DomainError`), so callers see the HTTP outcome in backend terms and never a thrown exception.
 */
sealed interface NetworkError {
    /**
     * No response came back: the connection failed, timed out, or the host didn't resolve. Contract row: no response,
     * timeout or DNS failure.
     */
    data object Unreachable : NetworkError

    /**
     * The request was rejected as unauthenticated (401, code `UNAUTHORIZED`). Contract row: 401. Maps by status even
     * when the error body is empty or unreadable.
     */
    data object Unauthorized : NetworkError

    /**
     * The caller is signed in but not allowed to do this (403, code `FORBIDDEN`). Contract row: 403. Maps by status
     * even when the error body is empty or unreadable.
     */
    data object Forbidden : NetworkError

    /**
     * The requested item doesn't exist (404, code `NOT_FOUND`). Contract row: 404. Maps by status even when the error
     * body is empty or unreadable.
     */
    data object NotFound : NetworkError

    /**
     * A value in the request was rejected (400 or 422, code `VALIDATION_FAILED`). Contract row: 400 or 422.
     *
     * @property field the JSON name of the field at fault, or null when the error isn't about one field.
     * @property message a human-readable reason from the error body, or null when there isn't one.
     */
    data class Validation(
        val field: String?,
        val message: String?,
    ) : NetworkError

    /**
     * The request clashes with the server's current state (409, code `CONFLICT`). Contract row: 409.
     *
     * @property message a human-readable reason from the error body, or null when there isn't one.
     */
    data class Conflict(
        val message: String?,
    ) : NetworkError

    /**
     * The server failed (5xx, code `INTERNAL`). Contract row: 5xx.
     *
     * @property status the HTTP status code, from 500 to 599.
     * @property message a human-readable reason from the error body, or null when there isn't one.
     */
    data class Server(
        val status: Int,
        val message: String?,
    ) : NetworkError

    /**
     * Any status the table doesn't name, or a body the app can't parse. Contract row: any other status, or a body the
     * app cannot parse.
     *
     * @property status the HTTP status code, or null when no response came back.
     * @property message a human-readable reason from the error body, or null when the body is unreadable.
     */
    data class Unknown(
        val status: Int?,
        val message: String?,
    ) : NetworkError
}
