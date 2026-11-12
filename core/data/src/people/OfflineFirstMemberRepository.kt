package ke.kotlinke.android254.core.data.people

import androidx.paging.PagingData
import ke.kotlinke.android254.core.data.error.toDomainResult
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

    /** Not implemented yet: member search is task 13. */
    override fun searchMembers(query: String): Flow<PagingData<Member>> = TODO("Task 13")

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

    /** Reads a stored member back as the domain [Member], with the chapters and topics cached so far. */
    private suspend fun loadMember(id: String): Member =
        requireNotNull(observeMemberDomain(memberDao.observeMember(id), chapterTopicDao).first()) {
            "Member $id was just stored"
        }
}
