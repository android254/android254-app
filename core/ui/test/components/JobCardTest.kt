package ke.kotlinke.android254.core.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class JobCardTest {

    @Test
    fun `the highlighted tag is Success`() {
        assertEquals(StatusBadgeTone.Success, jobTagTone("Remote OK", highlightedTag = "Remote OK"))
    }

    @Test
    fun `other tags are Neutral`() {
        assertEquals(StatusBadgeTone.Neutral, jobTagTone("Kotlin", highlightedTag = "Remote OK"))
    }

    @Test
    fun `with no highlighted tag every tag is Neutral`() {
        assertEquals(StatusBadgeTone.Neutral, jobTagTone("Remote OK", highlightedTag = null))
    }
}
