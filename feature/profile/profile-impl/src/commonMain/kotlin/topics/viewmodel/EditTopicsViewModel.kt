package ke.kotlinke.android254.feature.profile.impl.topics.viewmodel

import androidx.lifecycle.viewModelScope
import ke.kotlinke.android254.core.domain.people.MAX_CUSTOM_TOPICS
import ke.kotlinke.android254.core.domain.people.MAX_TOPICS
import ke.kotlinke.android254.core.domain.people.NEW_TOPICS_FIELD
import ke.kotlinke.android254.core.domain.repository.TopicRepository
import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.onFailure
import ke.kotlinke.android254.core.domain.result.onSuccess
import ke.kotlinke.android254.core.ui.mvi.Android254ViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class EditTopicsViewModel(
    private val topicRepository: TopicRepository,
) : Android254ViewModel<EditTopicsUiState, EditTopicsEvent, EditTopicsEffect>(EditTopicsUiState()) {
    private var session: Job? = null

    override fun onEvent(event: EditTopicsEvent) {
        when (event) {
            EditTopicsEvent.Opened -> open()
            EditTopicsEvent.Closed -> close()
            is EditTopicsEvent.QueryChanged -> setState { copy(query = event.query, problem = null) }
            is EditTopicsEvent.TopicToggled -> toggle(event.name)
            EditTopicsEvent.AddClicked -> add()
            EditTopicsEvent.ResetClicked -> setState { copy(added = emptyList(), selected = savedNames(), problem = null) }
            EditTopicsEvent.SaveClicked -> save()
        }
    }

    private fun open() {
        if (session != null) {
            return
        }
        session =
            viewModelScope.launch {
                val mine = topicRepository.observeMyTopics().first()
                setState { copy(loading = false, saved = mine, selected = mine.map { it.name }.toSet()) }
                topicRepository.observeTopics().collect { topics -> setState { copy(catalogue = topics) } }
            }
    }

    private fun close() {
        session?.cancel()
        session = null
        setState { EditTopicsUiState() }
    }

    private fun toggle(name: String) {
        val current = state.value
        val problem =
            when {
                name in current.selected -> null
                current.isOwn(name) -> limitFor(own = true)
                else -> limitFor(own = false)
            }
        when {
            problem != null -> setState { copy(problem = problem) }
            name in current.selected -> setState { copy(selected = selected - name, problem = null) }
            else -> setState { copy(selected = selected + name, problem = null) }
        }
    }

    private fun add() {
        val name = state.value.addable ?: return
        val problem = limitFor(own = true)
        if (problem != null) {
            setState { copy(problem = problem) }
        } else {
            setState { copy(added = added + name, selected = selected + name, query = "", problem = null) }
        }
    }

    private fun limitFor(own: Boolean): EditTopicsProblem? =
        when {
            state.value.selectedCount >= MAX_TOPICS -> EditTopicsProblem.TooManyTopics
            own && state.value.ownSelectedCount() >= MAX_CUSTOM_TOPICS -> EditTopicsProblem.TooManyOwnTopics
            else -> null
        }

    private fun save() {
        val current = state.value
        if (current.saving || current.loading) {
            return
        }
        val ids = (current.saved + current.catalogue).distinctBy { it.id }.filter { it.name in current.selected }.map { it.id }
        val newTopics = current.added.filter { it in current.selected }
        setState { copy(saving = true, problem = null) }
        viewModelScope.launch {
            topicRepository
                .setMyTopics(ids, newTopics)
                .onSuccess {
                    setState { copy(saving = false) }
                    sendEffect(EditTopicsEffect.Saved)
                }.onFailure { error -> setState { copy(saving = false, problem = error.problem()) } }
        }
    }

    private fun DomainError.problem(): EditTopicsProblem =
        when {
            this is DomainError.Validation && field == NEW_TOPICS_FIELD -> EditTopicsProblem.NameRejected
            this == DomainError.Network -> EditTopicsProblem.SaveFailed
            else -> EditTopicsProblem.ServerFailed
        }
}

private fun EditTopicsUiState.savedNames(): Set<String> = saved.map { it.name }.toSet()
