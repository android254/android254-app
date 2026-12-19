package ke.kotlinke.android254.core.testing.conditions

import androidx.paging.PagingConfig
import androidx.paging.PagingSource.LoadResult
import androidx.paging.testing.TestPager
import androidx.paging.testing.asSnapshot
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FakePagingTest {
    private val items = listOf("a", "b", "c", "d", "e")

    @Test
    fun `five items at page size two load in order`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))

            val loaded = conditions.pager { items }.asSnapshot { scrollTo(items.lastIndex) }

            assertEquals(items, loaded)
        }

    @Test
    fun `a read failure fails the first load with a DomainException`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(readFailure = DomainError.Network, pageSize = 2))
            val pager = TestPager(PagingConfig(pageSize = 2), FakePagingSource({ items }, conditions))

            val result = pager.refresh()

            assertEquals(DomainError.Network, errorOf(result))
        }

    @Test
    fun `a read failure set after the first page keeps that page and fails the append`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val pager = TestPager(PagingConfig(pageSize = 2), FakePagingSource({ items }, conditions))
            val first = assertIs<LoadResult.Page<Int, String>>(pager.refresh())
            assertEquals(listOf("a", "b"), first.data)

            conditions.set(FakeConditionsState(pageSize = 2, readFailure = DomainError.Network))

            assertEquals(DomainError.Network, errorOf(pager.append()))
            assertEquals(listOf("a", "b"), pager.getPages().single().data)
        }

    @Test
    fun `the gate fails a load`() =
        runTest {
            val conditions = FakeConditions(FakeConditionsState(pageSize = 2))
            val pager =
                TestPager(
                    PagingConfig(pageSize = 2),
                    FakePagingSource({ items }, conditions, gate = { DomainError.Forbidden }),
                )

            assertEquals(DomainError.Forbidden, errorOf(pager.refresh()))
        }

    private fun errorOf(result: LoadResult<Int, String>?): DomainError {
        val error = assertIs<LoadResult.Error<Int, String>>(result)
        return assertIs<DomainException>(error.throwable).error
    }
}
