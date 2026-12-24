package ke.kotlinke.android254.core.domain.people

import ke.kotlinke.android254.core.domain.result.DomainResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TopicNameTest {
    @Test
    fun `extra spaces are tidied`() {
        assertEquals(DomainResult.Success("Kotlin Native"), topicName("  Kotlin   Native "))
    }

    @Test
    fun `names that are too short, too long, symbols or links are refused`() {
        listOf("a", "a".repeat(31), "!!!", "https://spam", "www.spam", "spam.com").forEach { text ->
            assertIs<DomainResult.Failure>(topicName(text), text)
        }
    }

    @Test
    fun `names that look technical are allowed`() {
        listOf("C++", "Node.js", ".NET MAUI", "CI/CD").forEach { text ->
            assertEquals(DomainResult.Success(text), topicName(text))
        }
    }

    @Test
    fun `names match whatever their case and spacing`() {
        assertTrue(sameTopicName("jetpack  compose", "Jetpack Compose"))
        assertFalse(sameTopicName("Compose", "Jetpack Compose"))
    }
}
