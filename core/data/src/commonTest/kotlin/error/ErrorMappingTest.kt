package ke.kotlinke.android254.core.data.error

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlin.test.Test
import kotlin.test.assertEquals

class ErrorMappingTest {
    @Test
    fun `unreachable maps to Network`() {
        assertEquals(DomainError.Network, NetworkError.Unreachable.toDomainError())
    }

    @Test
    fun `unauthorized maps to Unauthorized`() {
        assertEquals(DomainError.Unauthorized, NetworkError.Unauthorized.toDomainError())
    }

    @Test
    fun `forbidden maps to Forbidden`() {
        assertEquals(DomainError.Forbidden, NetworkError.Forbidden.toDomainError())
    }

    @Test
    fun `not found maps to NotFound`() {
        assertEquals(DomainError.NotFound, NetworkError.NotFound.toDomainError())
    }

    @Test
    fun `validation keeps the field and message`() {
        val error = NetworkError.Validation("title", "Too short.")

        assertEquals(DomainError.Validation("title", "Too short."), error.toDomainError())
    }

    @Test
    fun `validation with no field keeps a null field`() {
        val error = NetworkError.Validation(null, "Bad input.")

        assertEquals(DomainError.Validation(null, "Bad input."), error.toDomainError())
    }

    @Test
    fun `validation with no message becomes an empty reason`() {
        val error = NetworkError.Validation("title", null)

        assertEquals(DomainError.Validation("title", ""), error.toDomainError())
    }

    @Test
    fun `conflict keeps the message`() {
        assertEquals(DomainError.Conflict("Already going."), NetworkError.Conflict("Already going.").toDomainError())
    }

    @Test
    fun `conflict with no message keeps a null reason`() {
        assertEquals(DomainError.Conflict(null), NetworkError.Conflict(null).toDomainError())
    }

    @Test
    fun `server error keeps its message`() {
        assertEquals(DomainError.Unknown("Try later."), NetworkError.Server(503, "Try later.").toDomainError())
    }

    @Test
    fun `server error with no message uses the status`() {
        assertEquals(DomainError.Unknown("HTTP 503"), NetworkError.Server(503, null).toDomainError())
    }

    @Test
    fun `unknown error keeps its message`() {
        assertEquals(DomainError.Unknown("Teapot."), NetworkError.Unknown(418, "Teapot.").toDomainError())
    }

    @Test
    fun `unknown error with no message uses the status`() {
        assertEquals(DomainError.Unknown("HTTP 418"), NetworkError.Unknown(418, null).toDomainError())
    }

    @Test
    fun `unknown error with no status and no message maps to a null message`() {
        assertEquals(DomainError.Unknown(null), NetworkError.Unknown(null, null).toDomainError())
    }

    @Test
    fun `unknown error with no status keeps its message`() {
        assertEquals(DomainError.Unknown("Bad body."), NetworkError.Unknown(null, "Bad body.").toDomainError())
    }

    @Test
    fun `toDomainResult transforms a success value`() {
        val result: NetworkResult<Int> = NetworkResult.Success(21)

        val mapped = result.toDomainResult { it * 2 }

        assertEquals(DomainResult.Success(42), mapped)
    }

    @Test
    fun `toDomainResult maps a failure without running the transform`() {
        val result: NetworkResult<Int> = NetworkResult.Failure(NetworkError.Forbidden)
        var ran = false

        val mapped =
            result.toDomainResult {
                ran = true
                it * 2
            }

        assertEquals(DomainResult.Failure(DomainError.Forbidden), mapped)
        assertEquals(false, ran)
    }
}
