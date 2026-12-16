package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.result.DomainError
import ke.kotlinke.android254.core.domain.result.DomainResult

const val MAX_TOPICS = 50
const val MAX_CUSTOM_TOPICS = 10
const val NEW_TOPICS_FIELD = "newTopics"
val TOPIC_NAME_LENGTH = 2..30

private val WHITESPACE = Regex("\\s+")
private val LINK = Regex("""://|\bwww\.|\.[a-z]{2,}/|\.com\b""", RegexOption.IGNORE_CASE)
private val HIDDEN_CHARACTERS = Regex("[\\u0000-\\u001F\\u007F\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u2069\\uFEFF]")

fun topicName(text: String): DomainResult<String> {
    val name = text.trim().replace(WHITESPACE, " ")
    return when {
        name.length !in TOPIC_NAME_LENGTH -> invalidTopicName("A topic name is 2 to 30 characters.")
        name.none { it.isLetterOrDigit() } || HIDDEN_CHARACTERS.containsMatchIn(name) -> invalidTopicName("Use letters or numbers in a topic name.")
        LINK.containsMatchIn(name) -> invalidTopicName("A topic name cannot be a link.")
        else -> DomainResult.Success(name)
    }
}

fun sameTopicName(
    first: String,
    second: String,
): Boolean = topicKey(first) == topicKey(second)

private fun topicKey(name: String): String = name.trim().replace(WHITESPACE, " ").lowercase()

private fun invalidTopicName(reason: String): DomainResult<String> = DomainResult.Failure(DomainError.Validation(field = NEW_TOPICS_FIELD, reason = reason))
