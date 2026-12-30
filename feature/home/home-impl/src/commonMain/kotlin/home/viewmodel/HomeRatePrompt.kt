package ke.kotlinke.android254.feature.home.impl.home.viewmodel

import ke.kotlinke.android254.core.domain.ratings.RatingRepository
import ke.kotlinke.android254.core.domain.ratings.models.RatingPromptDomain
import ke.kotlinke.android254.core.domain.ratings.models.prompt
import ke.kotlinke.android254.core.domain.result.DomainResult
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.map

internal suspend fun RatingRepository.unskippedPrompt(): DomainResult<RatingPromptDomain?> {
    val skipped = skippedMeetup().getOrNull()
    return meetupToRate().map { waiting -> waiting?.prompt()?.takeUnless { it.eventId == skipped } }
}
