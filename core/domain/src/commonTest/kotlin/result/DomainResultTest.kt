package ke.kotlinke.android254.core.domain.result

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DomainResultTest {
    @Test
    fun `only an unreachable server counts as a network failure`() {
        assertEquals(true, DomainException(DomainError.Network).isNetworkFailure())
        assertEquals(false, DomainException(DomainError.Unknown("server")).isNetworkFailure())
        assertEquals(false, IllegalStateException("boom").isNetworkFailure())
    }

    @Test
    fun `map transforms the value of a success`() {
        val result = DomainResult.Success(2).map { it * 10 }

        assertEquals(DomainResult.Success(20), result)
    }

    @Test
    fun `map keeps the same error on a failure`() {
        val result: DomainResult<Int> = DomainResult.Failure(DomainError.NotFound)

        assertEquals(DomainResult.Failure(DomainError.NotFound), result.map { it * 10 })
    }

    @Test
    fun `getOrNull gives the value of a success`() {
        assertEquals("ada", DomainResult.Success("ada").getOrNull())
    }

    @Test
    fun `getOrNull gives null for a failure`() {
        val result: DomainResult<String> = DomainResult.Failure(DomainError.Network)

        assertNull(result.getOrNull())
    }

    @Test
    fun `onSuccess runs only for a success and returns the same result`() {
        val calls = mutableListOf<String>()
        val success = DomainResult.Success("ada")
        val failure: DomainResult<String> = DomainResult.Failure(DomainError.Unauthorized)

        val returnedSuccess = success.onSuccess { calls += "success:$it" }
        val returnedFailure = failure.onSuccess { calls += "success:$it" }

        assertEquals(listOf("success:ada"), calls)
        assertEquals(success, returnedSuccess)
        assertEquals(failure, returnedFailure)
    }

    @Test
    fun `onFailure runs only for a failure and returns the same result`() {
        val calls = mutableListOf<DomainError>()
        val success = DomainResult.Success("ada")
        val failure: DomainResult<String> = DomainResult.Failure(DomainError.Unauthorized)

        val returnedSuccess = success.onFailure { calls += it }
        val returnedFailure = failure.onFailure { calls += it }

        assertEquals(listOf<DomainError>(DomainError.Unauthorized), calls)
        assertEquals(success, returnedSuccess)
        assertEquals(failure, returnedFailure)
    }
}
