package ke.kotlinke.android254.core.data.paging

import androidx.paging.PagingSource
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import ke.kotlinke.android254.core.network.common.PageDto
import ke.kotlinke.android254.core.network.result.NetworkError
import ke.kotlinke.android254.core.network.result.NetworkResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class NetworkPagingSourceTest {
    private val requestedCursors = mutableListOf<String?>()
    private val mapped = mutableListOf<String>()
    private var reply: NetworkResult<PageDto<String>> = NetworkResult.Success(PageDto(emptyList(), null))

    private val source =
        NetworkPagingSource<String, String>(
            fetch = { cursor, _ ->
                requestedCursors += cursor
                reply
            },
            onPage = { items ->
                mapped += items
                items.map { it.uppercase() }
            },
        )

    @Test
    fun firstPageReturnsMappedItemsAndItsNextCursor() =
        runTest {
            reply = NetworkResult.Success(PageDto(listOf("a", "b"), nextCursor = "c2"))

            val result = source.load(refresh(key = null))

            val page = assertIs<PagingSource.LoadResult.Page<String, String>>(result)
            assertEquals(listOf("A", "B"), page.data)
            assertEquals(listOf("a", "b"), mapped)
            assertEquals(null, page.prevKey)
            assertEquals("c2", page.nextKey)
        }

    @Test
    fun appendPassesTheCursorThrough() =
        runTest {
            reply = NetworkResult.Success(PageDto(listOf("c"), nextCursor = "c3"))

            val result = source.load(append(key = "c2"))

            assertEquals("c3", assertIs<PagingSource.LoadResult.Page<String, String>>(result).nextKey)
            assertEquals(listOf<String?>("c2"), requestedCursors)
        }

    @Test
    fun nullNextCursorEndsTheList() =
        runTest {
            reply = NetworkResult.Success(PageDto(listOf("d"), nextCursor = null))

            val result = source.load(append(key = "c3"))

            assertEquals(null, assertIs<PagingSource.LoadResult.Page<String, String>>(result).nextKey)
        }

    @Test
    fun unreachableGivesAnErrorHoldingANetworkDomainError() =
        runTest {
            reply = NetworkResult.Failure(NetworkError.Unreachable)

            val result = source.load(refresh(key = null))

            assertEquals(DomainError.Network, domainErrorOf(result))
        }

    @Test
    fun validationGivesAnErrorHoldingAValidationDomainError() =
        runTest {
            reply = NetworkResult.Failure(NetworkError.Validation(field = "query", message = "too short"))

            val result = source.load(refresh(key = null))

            assertEquals(DomainError.Validation("query", "too short"), domainErrorOf(result))
        }

    @Test
    fun refreshKeyIsAlwaysNull() {
        val state =
            androidx.paging.PagingState<String, String>(
                pages = emptyList(),
                anchorPosition = null,
                config = androidx.paging.PagingConfig(pageSize = 20),
                leadingPlaceholderCount = 0,
            )

        assertEquals(null, source.getRefreshKey(state))
    }

    private fun refresh(key: String?) = PagingSource.LoadParams.Refresh(key = key, loadSize = 20, placeholdersEnabled = false)

    private fun append(key: String) = PagingSource.LoadParams.Append(key = key, loadSize = 20, placeholdersEnabled = false)

    private fun domainErrorOf(result: PagingSource.LoadResult<String, String>): DomainError {
        val error = assertIs<PagingSource.LoadResult.Error<String, String>>(result)
        return assertIs<DomainException>(error.throwable).error
    }
}
