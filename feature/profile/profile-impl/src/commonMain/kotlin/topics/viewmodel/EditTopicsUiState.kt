package ke.kotlinke.android254.feature.profile.impl.topics.viewmodel

import ke.kotlinke.android254.core.domain.people.Topic
import ke.kotlinke.android254.core.domain.people.TopicCategoryDomain
import ke.kotlinke.android254.core.domain.people.sameTopicName
import ke.kotlinke.android254.core.domain.people.topicName
import ke.kotlinke.android254.core.domain.result.getOrNull

data class EditTopicsUiState(
    val loading: Boolean = true,
    val query: String = "",
    val catalogue: List<Topic> = emptyList(),
    val saved: List<Topic> = emptyList(),
    val added: List<String> = emptyList(),
    val selected: Set<String> = emptySet(),
    val saving: Boolean = false,
    val problem: EditTopicsProblem? = null,
) {
    private val ownNames: List<String> = saved.filter { it.isCustom }.map { it.name } + added

    private val listed: List<Topic> = (catalogue + saved.filterNot { it.isCustom }).distinctBy { it.id }

    private val allNames: List<String> = ownNames + listed.map { it.name }

    val selectedCount: Int = selected.size

    val changed: Boolean = added.isNotEmpty() || selected != saved.map { it.name }.toSet()

    val groups: List<TopicGroup> =
        buildList {
            add(TopicGroup(kind = TopicGroupKind.Mine, choices = choicesOf(ownNames)))
            TopicCategoryDomain.entries.forEach { category ->
                val names = listed.filter { it.category == category }.map { it.name }
                add(TopicGroup(kind = category.kind(), choices = choicesOf(names)))
            }
        }.filter { it.choices.isNotEmpty() }

    val addable: String? = topicName(query).getOrNull()?.takeIf { name -> allNames.none { sameTopicName(it, name) } }

    val nameInvalid: Boolean = query.isNotBlank() && groups.isEmpty() && topicName(query).getOrNull() == null

    private fun choicesOf(names: List<String>): List<TopicChoice> =
        names
            .filter { it.contains(query.trim(), ignoreCase = true) }
            .map { TopicChoice(name = it, selected = it in selected) }

    internal fun ownSelectedCount(): Int = ownNames.count { it in selected }

    internal fun isOwn(name: String): Boolean = name in ownNames
}

data class TopicGroup(
    val kind: TopicGroupKind,
    val choices: List<TopicChoice>,
)

data class TopicChoice(
    val name: String,
    val selected: Boolean,
)

enum class TopicGroupKind {
    Mine,
    Stack,
    Architecture,
    Emerging,
    Other,
}

enum class EditTopicsProblem {
    SaveFailed,
    ServerFailed,
    NameRejected,
    TooManyTopics,
    TooManyOwnTopics,
}

private fun TopicCategoryDomain.kind(): TopicGroupKind =
    when (this) {
        TopicCategoryDomain.Stack -> TopicGroupKind.Stack
        TopicCategoryDomain.Architecture -> TopicGroupKind.Architecture
        TopicCategoryDomain.Emerging -> TopicGroupKind.Emerging
        TopicCategoryDomain.Other -> TopicGroupKind.Other
    }

sealed interface EditTopicsEvent {
    data object Opened : EditTopicsEvent

    data object Closed : EditTopicsEvent

    data class QueryChanged(
        val query: String,
    ) : EditTopicsEvent

    data class TopicToggled(
        val name: String,
    ) : EditTopicsEvent

    data object AddClicked : EditTopicsEvent

    data object ResetClicked : EditTopicsEvent

    data object SaveClicked : EditTopicsEvent
}

sealed interface EditTopicsEffect {
    data object Saved : EditTopicsEffect
}
