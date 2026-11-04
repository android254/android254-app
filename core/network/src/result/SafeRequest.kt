package ke.kotlinke.android254.core.network.result

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import ke.kotlinke.android254.core.network.NetworkJson
import ke.kotlinke.android254.core.network.TokenRefreshFailure
import ke.kotlinke.android254.core.network.common.ApiErrorDto
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/**
 * Runs [block] and turns its outcome into a [NetworkResult]. A 2xx reply is passed to [decode]; any other reply has its
 * error body mapped by status (see [NetworkError]). Transport failures give [NetworkError.Unreachable]. Coroutine
 * cancellation is rethrown, and nothing else escapes.
 */
internal suspend fun <T> safeRequest(
    block: suspend () -> HttpResponse,
    decode: suspend (HttpResponse) -> T,
): NetworkResult<T> {
    val response =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: TokenRefreshFailure) {
            return NetworkResult.Failure(e.error)
        } catch (e: IOException) {
            return NetworkResult.Failure(NetworkError.Unreachable)
        } catch (e: Exception) {
            return NetworkResult.Failure(NetworkError.Unknown(status = null, message = e.message))
        }

    val status = response.status.value
    if (status !in 200..299) {
        return NetworkResult.Failure(response.toNetworkError())
    }

    return try {
        NetworkResult.Success(decode(response))
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        NetworkResult.Failure(NetworkError.Unreachable)
    } catch (e: Exception) {
        NetworkResult.Failure(NetworkError.Unknown(status = status, message = null))
    }
}

/**
 * Runs [block] for a call whose reply has no body that matters, such as a `204`. Any 2xx reply gives
 * `Success(Unit)`.
 */
internal suspend fun safeRequest(block: suspend () -> HttpResponse): NetworkResult<Unit> = safeRequest(block) { }

/**
 * Maps a non-2xx reply to a [NetworkError]. A 401, 403 or 404 maps by status alone, so an empty or unreadable body
 * still gives [NetworkError.Unauthorized], [NetworkError.Forbidden] or [NetworkError.NotFound]. Every other status
 * needs the error body: one that doesn't parse as [ApiErrorDto] gives [NetworkError.Unknown] with a null message.
 */
private suspend fun HttpResponse.toNetworkError(): NetworkError {
    val code = status.value
    when (code) {
        401 -> return NetworkError.Unauthorized
        403 -> return NetworkError.Forbidden
        404 -> return NetworkError.NotFound
    }

    val body =
        try {
            NetworkJson.decodeFromString<ApiErrorDto>(bodyAsText())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return NetworkError.Unknown(status = code, message = null)
        }

    return when (code) {
        400, 422 -> NetworkError.Validation(field = body.field, message = body.message)
        409 -> NetworkError.Conflict(message = body.message)
        in 500..599 -> NetworkError.Server(status = code, message = body.message)
        else -> NetworkError.Unknown(status = code, message = body.message)
    }
}
