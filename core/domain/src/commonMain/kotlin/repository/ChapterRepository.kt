package ke.kotlinke.android254.core.domain.repository

import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlinx.coroutines.flow.Flow

/** Reads chapters and manages the viewer's home chapter and followed chapters. */
interface ChapterRepository {
    /**
     * Every chapter the app knows about.
     *
     * Emits: the cached list first when there is one, then the fresh list after [refresh] succeeds. Never fails; a
     * failed refresh leaves the cached list in place. Not paged: the chapter list is small and bounded, and the app
     * shows all of it at once. Ordered by `name`, A to Z.
     *
     * Guest: allowed (public).
     */
    fun observeChapters(): Flow<List<Chapter>>

    /**
     * The signed-in member's home chapter.
     *
     * Emits: the cached home chapter first when there is one, then the fresh one. Emits `Failure(NotFound)` when no
     * home chapter is set, and `Failure(Unauthorized)` when nobody is signed in.
     *
     * Guest: `Failure(Unauthorized)`.
     */
    fun observeHomeChapter(): Flow<DomainResult<Chapter>>

    /**
     * Sets the signed-in member's home chapter.
     *
     * Returns `Unit`, not the updated member: the backend replies with the updated `Member`, which the data layer
     * stores, so the new home chapter shows up in [observeHomeChapter] and in `MemberRepository.observeMe()`.
     *
     * Returns: `Success(Unit)` once saved. `Failure` with `NotFound` (no chapter with that [id]), `Validation` (the
     * chapter cannot be a home chapter), `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the chapter to make home.
     */
    suspend fun setHomeChapter(id: ChapterId): DomainResult<Unit>

    /**
     * Adds a chapter to the signed-in member's followed chapters.
     *
     * Returns `Unit`, not the updated member: the updated `Member` is stored and emitted by
     * `MemberRepository.observeMe()`.
     *
     * Returns: `Success(Unit)` once saved. `Failure` with `NotFound`, `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the chapter to follow.
     */
    suspend fun followChapter(id: ChapterId): DomainResult<Unit>

    /**
     * Removes a chapter from the signed-in member's followed chapters.
     *
     * Returns `Unit`, not the updated member: the updated `Member` is stored and emitted by
     * `MemberRepository.observeMe()`.
     *
     * Returns: `Success(Unit)` once saved. `Failure` with `NotFound`, `Unauthorized` or `Network`.
     *
     * Guest: `Failure(Unauthorized)`.
     *
     * @param id the chapter to unfollow.
     */
    suspend fun unfollowChapter(id: ChapterId): DomainResult<Unit>

    /**
     * Fetches the chapter list from the backend and updates the cache that [observeChapters] reads.
     *
     * Returns: `Success(Unit)` when the cache is up to date. `Failure` with `Network`, `Unauthorized` or `Unknown`.
     *
     * Guest: allowed (public).
     */
    suspend fun refresh(): DomainResult<Unit>
}
