package ke.kotlinke.android254.feature.onboarding.impl.steps.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.analytics.Analytics
import ke.kotlinke.android254.core.domain.ids.ChapterId
import ke.kotlinke.android254.core.domain.ids.TopicId
import ke.kotlinke.android254.core.domain.onboarding.OnboardingRepository
import ke.kotlinke.android254.core.domain.people.Chapter
import ke.kotlinke.android254.core.domain.people.ChapterKind
import ke.kotlinke.android254.core.domain.repository.ChapterRepository
import ke.kotlinke.android254.core.domain.repository.MemberRepository
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.getOrNull
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import ke.kotlinke.android254.feature.onboarding.impl.analytics.OnboardingEvents
import ke.kotlinke.android254.feature.onboarding.impl.analytics.trackOnboarding
import kotlinx.coroutines.launch

class OnboardingStepsViewModel(
    private val chapterRepository: ChapterRepository,
    private val memberRepository: MemberRepository,
    private val topicRepository: TopicRepository,
    private val onboardingRepository: OnboardingRepository,
    private val analytics: Analytics,
) : Android254ViewModel<OnboardingStepsUiState, OnboardingStepsEvent, OnboardingStepsEffect>(OnboardingStepsUiState()) {
    private var topicsTouched = false

    init {
        trackViewed(state.value.step)
        viewModelScope.launch {
            topicRepository.observeTopics().collect { topics -> setState { copy(topics = topics) } }
        }
        viewModelScope.launch {
            topicRepository.observeMyTopics().collect { mine ->
                if (!topicsTouched) {
                    setState { copy(selectedTopicIds = mine.map { it.id }.toSet()) }
                }
            }
        }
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
            is OnboardingStepsEvent.TopicToggled -> toggleTopic(event.id)
            OnboardingStepsEvent.Continue -> onContinue()
            OnboardingStepsEvent.Skip -> onSkip()
            OnboardingStepsEvent.Back -> moveBy(-1)
            OnboardingStepsEvent.GoHome -> completeOnboarding()
        }
    }

    private fun completeOnboarding() {
        val current = state.value
        if (!current.topicsSaved || current.saving) {
            return
        }
        viewModelScope.launch {
            setState { copy(saving = true) }
            onboardingRepository
                .completeOnboarding()
                .onSuccess {
                    analytics.trackOnboarding(
                        OnboardingEvents.ONBOARDING_COMPLETED,
                        OnboardingEvents.TOPICS to current.savedTopicIds.size,
                        OnboardingEvents.SIGNED_IN to true,
                    )
                }.onFailure { sendEffect(OnboardingStepsEffect.ShowError(OnboardingStepsMessage.CompleteFailed)) }
            setState { copy(saving = false) }
        }
    }

    private fun onContinue() {
        val current = state.value
        if (!current.canContinue) {
            return
        }
        when {
            current.step == OnboardingStep.Chapter -> current.selectedChapterId?.let(::saveChapter)
            current.isLastStep -> saveTopics()
            else -> moveBy(1)
        }
    }

    private fun onSkip() {
        analytics.trackOnboarding(OnboardingEvents.ONBOARDING_SKIPPED, OnboardingEvents.STEP to state.value.step.analyticsName)
        when (state.value.isLastStep) {
            true -> saveTopics()
            false -> moveBy(1)
        }
    }

    private fun saveTopics() {
        if (state.value.saving) {
            return
        }
        viewModelScope.launch {
            setState { copy(saving = true) }
            topicRepository
                .setMyTopics(state.value.savedTopicIds)
                .onSuccess { setState { copy(topicsSaved = true) } }
                .onFailure { showSaveFailure(it, OnboardingStepsMessage.TopicsSaveFailed) }
            setState { copy(saving = false) }
        }
    }

    private fun saveChapter(id: ChapterId) {
        viewModelScope.launch {
            setState { copy(saving = true) }
            chapterRepository
                .setHomeChapter(id)
                .onSuccess { moveBy(1) }
                .onFailure { showSaveFailure(it, OnboardingStepsMessage.ChapterSaveFailed) }
            setState { copy(saving = false) }
        }
    }

    private fun showSaveFailure(
        error: DomainError,
        whenOffline: OnboardingStepsMessage,
    ) {
        val message = whenOffline.takeIf { error == DomainError.Network } ?: OnboardingStepsMessage.ServerFailed
        sendEffect(OnboardingStepsEffect.ShowError(message))
    }

    private fun toggleTopic(id: TopicId) {
        topicsTouched = true
        if (id !in state.value.selectedTopicIds) {
            analytics.trackOnboarding(OnboardingEvents.INTEREST_SELECTED, OnboardingEvents.TOPIC to id.value)
        }
        setState {
            copy(
                selectedTopicIds =
                    when (id in selectedTopicIds) {
                        true -> selectedTopicIds - id
                        false -> selectedTopicIds + id
                    },
            )
        }
    }

    private fun moveBy(offset: Int) {
        val steps = OnboardingStep.entries
        val target = steps.getOrNull(state.value.step.ordinal + offset) ?: return
        setState { copy(step = target) }
        trackViewed(target)
    }

    private fun trackViewed(step: OnboardingStep) {
        analytics.trackOnboarding(OnboardingEvents.ONBOARDING_VIEWED, OnboardingEvents.STEP to step.analyticsName)
    }

    private val OnboardingStep.analyticsName: String get() = name.lowercase()

    private fun List<Chapter>.inPickerOrder(): List<Chapter> = sortedWith(compareBy<Chapter> { it.kind == ChapterKind.Online }.thenByDescending { it.memberCount })
}
