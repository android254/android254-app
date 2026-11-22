package ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel

import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter

data class OnboardingStepsUiState(
    val step: OnboardingStep = OnboardingStep.Chapter,
    val firstName: String? = null,
    val chapters: List<Chapter> = emptyList(),
    val selectedChapterId: ChapterId? = null,
    val saving: Boolean = false,
) {
    val stepNumber: Int get() = step.ordinal + 1

    val stepCount: Int get() = OnboardingStep.entries.size

    val isFirstStep: Boolean get() = step == OnboardingStep.entries.first()

    val canContinue: Boolean
        get() =
            !saving &&
                when (step) {
                    OnboardingStep.Chapter -> selectedChapterId != null
                    else -> true
                }
}

enum class OnboardingStep {
    Chapter,
    Stack,
    Architecture,
    Emerging,
}

sealed interface OnboardingStepsEvent {
    data class ChapterSelected(
        val id: ChapterId,
    ) : OnboardingStepsEvent

    data object Continue : OnboardingStepsEvent

    data object Skip : OnboardingStepsEvent

    data object Back : OnboardingStepsEvent
}

sealed interface OnboardingStepsEffect {
    data class ShowError(
        val message: OnboardingStepsMessage,
    ) : OnboardingStepsEffect
}

enum class OnboardingStepsMessage {
    ChapterSaveFailed,
}
