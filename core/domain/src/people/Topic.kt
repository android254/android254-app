package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.ids.TopicId

/**
 * A subject members can list as an interest, such as "Jetpack Compose".
 *
 * @property id the topic's identifier.
 * @property name the display name of the topic.
 * @property category the onboarding group the topic belongs to. [TopicCategoryDomain.Other] when the backend sends none.
 * @property description a one-line summary shown under the name, such as "Declarative UI for Android", or null.
 */
data class Topic(
    val id: TopicId,
    val name: String,
    val category: TopicCategoryDomain = TopicCategoryDomain.Other,
    val description: String? = null,
)

/**
 * A [Topic] that is being talked about in a chapter, with how often it came up.
 *
 * @property topic the topic that is trending.
 * @property count how many times the topic came up in the period the backend counts over.
 */
data class TrendingTopic(
    val topic: Topic,
    val count: Int,
)
