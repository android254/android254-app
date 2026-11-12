package ke.kotlinke.android254.core.data.people

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import ke.kotlinke.android254.core.data.error.toDomainResult
import ke.kotlinke.android254.core.data.paging.NetworkPagingSource
import ke.kotlinke.android254.core.data.read.cacheThenFetch
import ke.kotlinke.android254.core.data.write.WriteStrategy
import ke.kotlinke.android254.core.data.write.toDomainResult
import ke.kotlinke.android254.core.data.write.write
import ke.kotlinke.android254.core.domain.ids.MemberId
import ke.kotlinke.android254.core.domain.people.Member
import ke.kotlinke.android254.core.domain.people.ProfileUpdate
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.local.database.DatabaseTransactionRunner
import ke.kotlinke.android254.core.local.people.ChapterTopicDao
import ke.kotlinke.android254.core.local.people.MemberDao
import ke.kotlinke.android254.core.network.people.MemberDto
import ke.kotlinke.android254.core.network.people.MembersApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

/**
 * The offline-first [MemberRepository]. Reads come from the cache first, then from [MembersApi], and fresh replies are
 * stored in the cache that the observe functions read.
 *
 * Writes that return the viewer's profile store it as the viewer, so [observeMe] shows the change.
 *
 * Search ([searchMembers]) pages from the network, not the cache (design: search pages from the network). Each loaded
 * member and its summary are stored as their page loads, so their detail screens open from the cache later.
 */
class OfflineFirstMemberRepository(
    private val membersApi: MembersApi,
    private val memberDao: MemberDao,
    private val chapterTopicDao: ChapterTopicDao,
    private val transactionRunner: DatabaseTransactionRunner,
) : MemberRepository {
    override fun observeMe(): Flow<DomainResult<Member>> =
        cacheThenFetch(
            cached = observeMemberDomain(memberDao.observeViewer(), chapterTopicDao).distinctUntilChanged(),
            fetch = { membersApi.getMe() },
            store = { storeViewer(it) },
        )

    override fun observeMember(id: MemberId): Flow<DomainResult<Member>> =
        cacheThenFetch(
            cached = observeMemberDomain(memberDao.observeMember(id.value), chapterTopicDao).distinctUntilChanged(),
            fetch = { membersApi.getMember(id.value) },
            store = { storeMember(it) },
        )

    override fun searchMembers(query: String): Flow<PagingData<Member>> =
        Pager(PagingConfig(pageSize = SEARCH_PAGE_SIZE)) {
            NetworkPagingSource(
                fetch = { cursor, limit -> membersApi.searchMembers(query, cursor, limit) },
                onPage = { items -> storeSearchPage(items) },
            )
        }.flow

    override suspend fun updateProfile(update: ProfileUpdate): DomainResult<Member> {
        val saved =
            write(
                strategy = WriteStrategy.Persistent,
                remotePush = { membersApi.updateMe(update.toDto()) },
                onSynced = { storeViewer(it) },
                onNeedsAttention = {},
            ).toDomainResult()
        return when (saved) {
            is DomainResult.Success -> DomainResult.Success(loadMember(saved.value.id))
            is DomainResult.Failure -> DomainResult.Failure(saved.error)
        }
    }

    override suspend fun refresh(): DomainResult<Unit> = membersApi.getMe().toDomainResult { storeViewer(it) }

    /** Stores [dto] as the signed-in member, in one transaction with the viewer row. */
    private suspend fun storeViewer(dto: MemberDto) {
        transactionRunner.inTransaction {
            upsertMember(dto)
            memberDao.setViewer(dto.id)
        }
    }

    /** Stores [dto] without changing who the viewer is. */
    private suspend fun storeMember(dto: MemberDto) {
        upsertMember(dto)
    }

    private suspend fun upsertMember(dto: MemberDto) {
        val graph = dto.toEntities()
        memberDao.upsertMember(graph.member, graph.links, graph.chapterIds, graph.topicIds)
    }

    /** Stores one search page's members and their summaries in one transaction, then returns them as domain members. */
    private suspend fun storeSearchPage(items: List<MemberDto>): List<Member> {
        transactionRunner.inTransaction {
            items.forEach { upsertMember(it) }
            memberDao.upsertSummaries(items.map { it.toSummaryEntity() })
        }
        return items.map { loadMember(it.id) }
    }

    /** Reads a stored member back as the domain [Member], with the chapters and topics cached so far. */
    private suspend fun loadMember(id: String): Member =
        requireNotNull(observeMemberDomain(memberDao.observeMember(id), chapterTopicDao).first()) {
            "Member $id was just stored"
        }

    private companion object {
        const val SEARCH_PAGE_SIZE = 20
    }
}
