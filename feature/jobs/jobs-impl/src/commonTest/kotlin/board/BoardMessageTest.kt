package ke.kotlinke.android254.feature.jobs.impl.board

import androidx.paging.LoadState
import ke.kotlinke.android254.core.domain.community.EmploymentType
import ke.kotlinke.android254.core.domain.community.WorkMode
import ke.kotlinke.android254.core.domain.repository.JobFilters
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoardMessageTest {
    private val loading = LoadState.Loading
    private val idle = LoadState.NotLoading(endOfPaginationReached = false)
    private val failed = LoadState.Error(DomainException(DomainError.Network))

    @Test
    fun `a first page still loading shows loading`() {
        assertEquals(BoardMessage.Loading, boardMessage(loading, 0, "", JobFilters(), offline = false))
    }

    @Test
    fun `a failed load while online shows the error`() {
        val refused = LoadState.Error(DomainException(DomainError.Unknown(null)))

        assertEquals(BoardMessage.Error(unreachable = true), boardMessage(failed, 0, "", JobFilters(), offline = false))
        assertEquals(BoardMessage.Error(unreachable = false), boardMessage(refused, 0, "", JobFilters(), offline = false))
    }

    @Test
    fun `a failed load while offline shows offline`() {
        assertEquals(BoardMessage.Offline, boardMessage(failed, 0, "", JobFilters(), offline = true))
    }

    @Test
    fun `any job means the list shows, whatever the load state`() {
        assertNull(boardMessage(idle, 3, "", JobFilters(), offline = false))
        assertNull(boardMessage(failed, 1, "", JobFilters(), offline = true))
        assertNull(boardMessage(loading, 2, "", JobFilters(), offline = false))
    }

    @Test
    fun `no results for a query with one employment type names the type`() {
        val filters = JobFilters(employmentTypes = setOf(EmploymentType.Contract))

        assertEquals(
            BoardMessage.NoResults(NoResultsTitle.TypeAndQuery(EmploymentType.Contract, "kmp")),
            boardMessage(idle, 0, " kmp ", filters, offline = false),
        )
    }

    @Test
    fun `no results for a query with no or several employment types names only the query`() {
        val several = JobFilters(employmentTypes = setOf(EmploymentType.Contract, EmploymentType.FullTime))

        assertEquals(BoardMessage.NoResults(NoResultsTitle.Query("kmp")), boardMessage(idle, 0, "kmp", JobFilters(), offline = false))
        assertEquals(BoardMessage.NoResults(NoResultsTitle.Query("kmp")), boardMessage(idle, 0, "kmp", several, offline = false))
    }

    @Test
    fun `no results without a query names the filters`() {
        val filters = JobFilters(workModes = setOf(WorkMode.Remote))

        assertEquals(BoardMessage.NoResults(NoResultsTitle.Filters), boardMessage(idle, 0, "  ", filters, offline = false))
    }
}
