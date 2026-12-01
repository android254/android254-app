package ke.kotlinke.android254.core.local.events

import kotlin.test.Test
import kotlin.test.assertEquals

class MemberSummaryTagsConverterTest {
    private val converter = MemberSummaryTagsConverter()

    @Test
    fun tagsWithSeparatorsQuotesAndCommasRoundTripInOrder() {
        val tags =
            listOf(
                MemberSummaryTag("mentor", "Men\u001Etor\u001F"),
                MemberSummaryTag("id\u001F\u001E", "He said \"hi\", ok"),
                MemberSummaryTag("gde", "GDE"),
            )

        assertEquals(tags, converter.toTags(converter.fromTags(tags)))
    }

    @Test
    fun emptyListRoundTrips() {
        assertEquals(emptyList(), converter.toTags(converter.fromTags(emptyList())))
    }

    @Test
    fun malformedOrLegacyValuesReadAsEmpty() {
        assertEquals(emptyList(), converter.toTags(""))
        assertEquals(emptyList(), converter.toTags("not json"))
        assertEquals(emptyList(), converter.toTags("mentor\u001FMentor\u001Egde\u001FGDE"))
        assertEquals(emptyList(), converter.toTags("[{\"tagId\":1}]"))
    }
}
