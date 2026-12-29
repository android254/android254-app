package ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel

import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain

data class OnboardingStepsUiState(
    val step: OnboardingStep = OnboardingStep.Chapter,
    val firstName: String? = null,
    val chapters: List<Chapter> = emptyList(),
    val selectedChapterId: ChapterId? = null,
    val topics: List<Topic> = emptyList(),
    val selectedTopicIds: Set<TopicId> = emptySet(),
    val saving: Boolean = false,
    val topicsSaved: Boolean = false,
) {
    fun topicsIn(category: TopicCategoryDomain): List<Topic> = topics.filter { it.category == category }

    fun selectedCountIn(category: TopicCategoryDomain): Int = topicsIn(category).count { it.id in selectedTopicIds }

    val stepNumber: Int get() = step.ordinal + 1

    val stepCount: Int get() = OnboardingStep.entries.size

    val isFirstStep: Boolean get() = step == OnboardingStep.entries.first()

    val isLastStep: Boolean get() = step == OnboardingStep.entries.last()

    val savedTopicIds: List<TopicId> get() = topics.map { it.id }.filter { it in selectedTopicIds }

    val canContinue: Boolean
        get() =
            !saving &&
                when (val category = step.category) {
                    null -> selectedChapterId != null
                    else -> selectedCountIn(category) > 0
                }
}

enum class OnboardingStep(
    val category: TopicCategoryDomain?,
) {
    Chapter(null),
    Stack(TopicCategoryDomain.Stack),
    Architecture(TopicCategoryDomain.Architecture),
    Emerging(TopicCategoryDomain.Emerging),
}

sealed interface OnboardingStepsEvent {
    data class ChapterSelected(
        val id: ChapterId,
    ) : OnboardingStepsEvent

    data class TopicToggled(
        val id: TopicId,
    ) : OnboardingStepsEvent

    data object Continue : OnboardingStepsEvent

    data object Skip : OnboardingStepsEvent

    data object Back : OnboardingStepsEvent

    data object GoHome : OnboardingStepsEvent
}

sealed interface OnboardingStepsEffect {
    data class ShowError(
        val message: OnboardingStepsMessage,
    ) : OnboardingStepsEffect
}

enum class OnboardingStepsMessage {
    ChapterSaveFailed,
    TopicsSaveFailed,
    CompleteFailed,
    ServerFailed,
}
