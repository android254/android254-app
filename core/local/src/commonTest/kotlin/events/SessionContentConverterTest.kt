package ke.kotlinke.android254.core.local.events

import kotlin.test.Test
import kotlin.test.assertEquals

class SessionContentConverterTest {
    private val converter = SessionContentConverter()

    @Test
    fun topicsRoundTripInOrderWithQuotesAndNulls() {
        val topics =
            listOf(
                SessionTopicEntry("compose", "Compose \"UI\", fast", "Android", null),
                SessionTopicEntry("architecture", "Architecture", null, "Layers, \"clean\""),
            )

        assertEquals(topics, converter.toTopics(converter.fromTopics(topics)))
    }

    @Test
    fun takeawaysRoundTripInOrderWithQuotesAndNulls() {
        val takeaways =
            listOf(
                SessionTakeawayEntry("Use \"previews\"", "They're, like, great"),
                SessionTakeawayEntry("No description", null),
            )

        assertEquals(takeaways, converter.toTakeaways(converter.fromTakeaways(takeaways)))
    }

    @Test
    fun resourcesRoundTripInOrderWithQuotesAndNulls() {
        val resources =
            listOf(
                SessionResourceEntry("SLIDES", "https://example.com/a", "PDF \"14\" MB"),
                SessionResourceEntry("RECORDING", null, null),
            )

        assertEquals(resources, converter.toResources(converter.fromResources(resources)))
    }

    @Test
    fun emptyListsRoundTrip() {
        assertEquals(emptyList(), converter.toTopics(converter.fromTopics(emptyList())))
        assertEquals(emptyList(), converter.toTakeaways(converter.fromTakeaways(emptyList())))
        assertEquals(emptyList(), converter.toResources(converter.fromResources(emptyList())))
    }

    @Test
    fun malformedTextReadsAsEmpty() {
        assertEquals(emptyList(), converter.toTopics("not json"))
        assertEquals(emptyList(), converter.toTakeaways(""))
        assertEquals(emptyList(), converter.toResources("[{\"kind\":1}]"))
    }
}
