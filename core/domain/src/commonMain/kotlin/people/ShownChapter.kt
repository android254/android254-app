package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

private const val DEFAULT_CHAPTER_NAME = "Nairobi"

fun ChapterRepository.observeShownChapter(): Flow<DomainResult<Chapter>> =
    combine(observeHomeChapter(), observeChapters()) { home, chapters ->
        val shown = home.getOrNull() ?: chapters.defaultChapter()
        shown?.let { DomainResult.Success(it) } ?: home
    }.distinctUntilChanged()

private fun List<Chapter>.defaultChapter(): Chapter? = firstOrNull { it.name == DEFAULT_CHAPTER_NAME } ?: minByOrNull { it.name }
