package ke.kotlinke.android254.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RefreshInvalidatedSourcesTest {
    private val created = mutableListOf<FakePagingSource>()
    private val sources = RefreshInvalidatedSources { FakePagingSource().also { created += it } }

    @Test
    fun invalidateInvalidatesTheSourceJustCreated() {
        val source = sources.newSource()

        sources.invalidate()

        assertTrue(source.invalid)
    }

    @Test
    fun invalidateInvalidatesTheNewestSourceOnly() {
        val first = sources.newSource()
        val second = sources.newSource()

        sources.invalidate()

        assertFalse(first.invalid)
        assertTrue(second.invalid)
    }

    @Test
    fun invalidateBeforeAnySourceExistsDoesNotThrow() {
        sources.invalidate()

        assertEquals(emptyList(), created)
    }

    @Test
    fun aSourceCreatedAfterAnEarlyInvalidateIsNotInvalid() {
        sources.invalidate()

        val source = sources.newSource()

        assertFalse(source.invalid)
    }

    private class FakePagingSource : PagingSource<Int, String>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, String> = LoadResult.Page(emptyList(), null, null)

        override fun getRefreshKey(state: PagingState<Int, String>): Int? = null
    }
}
