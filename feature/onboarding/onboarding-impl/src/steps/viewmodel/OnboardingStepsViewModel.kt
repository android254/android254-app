package ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.launch

class OnboardingStepsViewModel(
    private val chapterRepository: ChapterRepository,
    private val memberRepository: MemberRepository,
) : Android254ViewModel<OnboardingStepsUiState, OnboardingStepsEvent, OnboardingStepsEffect>(OnboardingStepsUiState()) {
    init {
        viewModelScope.launch {
            chapterRepository.observeChapters().collect { chapters ->
                setState { copy(chapters = chapters.inPickerOrder()) }
            }
        }
        viewModelScope.launch {
            chapterRepository.observeHomeChapter().collect { result ->
                val home = result.getOrNull() ?: return@collect
                setState { copy(selectedChapterId = selectedChapterId ?: home.id) }
            }
        }
        viewModelScope.launch {
            memberRepository.observeMe().collect { result ->
                val firstName =
                    result
                        .getOrNull()
                        ?.displayName
                        ?.trim()
                        ?.substringBefore(' ')
                        ?.takeIf { it.isNotEmpty() }
                setState { copy(firstName = firstName) }
            }
        }
    }

    override fun onEvent(event: OnboardingStepsEvent) {
        when (event) {
            is OnboardingStepsEvent.ChapterSelected -> setState { copy(selectedChapterId = event.id) }
            OnboardingStepsEvent.Continue -> onContinue()
            OnboardingStepsEvent.Skip -> moveBy(1)
            OnboardingStepsEvent.Back -> moveBy(-1)
        }
    }

    private fun onContinue() {
        val current = state.value
        if (!current.canContinue) {
            return
        }
        when (current.step) {
            OnboardingStep.Chapter -> current.selectedChapterId?.let(::saveChapter)
            else -> moveBy(1)
        }
    }

    private fun saveChapter(id: ChapterId) {
        viewModelScope.launch {
            setState { copy(saving = true) }
            chapterRepository
                .setHomeChapter(id)
                .onSuccess { moveBy(1) }
                .onFailure { sendEffect(OnboardingStepsEffect.ShowError(OnboardingStepsMessage.ChapterSaveFailed)) }
            setState { copy(saving = false) }
        }
    }

    private fun moveBy(offset: Int) {
        val steps = OnboardingStep.entries
        val target = steps.getOrNull(state.value.step.ordinal + offset) ?: return
        setState { copy(step = target) }
    }

    private fun List<Chapter>.inPickerOrder(): List<Chapter> = sortedWith(compareBy<Chapter> { it.kind == ChapterKind.Online }.thenByDescending { it.memberCount })
}
